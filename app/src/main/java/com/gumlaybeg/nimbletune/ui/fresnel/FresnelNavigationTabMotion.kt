package com.gumlaybeg.nimbletune.ui.fresnel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs

/** Advances the tab capsule, lens lift and flex on the same clock with independent springs. */
internal class FresnelNavigationTabMotion(
    private val animationScope: CoroutineScope,
    private val isTopBar: Boolean,
    private val density: Float,
    initialCenterPx: Float,
    initialWidthPx: Float,
    private val heightPx: Float,
    private val dragCoordinateSpace: () -> LayoutCoordinates?,
    private val onDragStarted: FresnelNavigationTabMotion.(position: Offset) -> Unit,
    private val onDragStopped: FresnelNavigationTabMotion.(position: Offset, isTap: Boolean) -> Unit,
    private val onDragCancelled: FresnelNavigationTabMotion.() -> Unit,
    private val onDrag: FresnelNavigationTabMotion.(position: Offset, amount: Offset) -> Unit,
    private val sharedPositionAnimation: Animatable<Float, AnimationVector1D>? = null,
    private val positionStepPx: Float = 1f,
) {
    private val center = FresnelSpringOscillator(0.05f * density, 0.5f * density).apply { reset(initialCenterPx) }
    private val width = FresnelSpringOscillator(0.05f * density, 0.5f * density).apply { reset(initialWidthPx) }
    private val lift = FresnelSpringOscillator(0.001f, 0.015f)
    private val horizontalFlex = FresnelSpringOscillator(0.001f, 0.015f).apply { reset(1f) }
    private val verticalFlex = FresnelSpringOscillator(0.001f, 0.015f).apply { reset(1f) }
    private val flexDrift = FresnelSpringOscillator(0.05f * density, 0.5f * density)
    private var targetCenter = initialCenterPx
    private var targetWidth = initialWidthPx
    private var tracking = false
    private var liftRequested = false
    private var releasePending = false
    private var liftedFor = 0f
    private var renderJob: Job? = null
    private var positionJob: Job? = null

    private var filteredPosition = initialCenterPx / density
    private var filteredVelocity = 0f
    private var filteredAcceleration = 0f
    private var movementPending = false
    private var flexSizeFraction = -1f
    private var flexSpec = FresnelLoupeFlexMotion()
    private var trackingFlexSpring = FresnelSpringSpec(0.90f, 0.50f)
    private var restingFlexSpring = FresnelSpringSpec(1f, 0.50f)

    private var animatedCenterPx by mutableFloatStateOf(initialCenterPx)
    val centerPx: Float get() = sharedPositionAnimation?.let { it.value * positionStepPx } ?: animatedCenterPx
    var widthPx by mutableFloatStateOf(initialWidthPx)
        private set
    private val liftProgress = mutableFloatStateOf(0f)
    val pressProgressState: State<Float> get() = liftProgress
    val pressProgress: Float get() = liftProgress.floatValue
    private var flexScale by mutableStateOf(Offset(1f, 1f))
    val scaleX: Float get() = flexScale.x
    val scaleY: Float get() = flexScale.y
    var flexOffsetPx by mutableFloatStateOf(0f)
        private set
    var isDragging = false
        private set
    private val isCenterMoving: Boolean get() = sharedPositionAnimation?.let {
        positionJob?.isActive == true || it.isRunning
    } ?: !center.isSettled
    val isMoving: Boolean get() = isCenterMoving || !width.isSettled

    private var inputCoordinates: LayoutCoordinates? = null

    fun gestureModifier(
        highlight: FresnelInteractiveHighlight? = null,
        canTrackFrom: ((Offset) -> Boolean)? = null,
        onPressChange: ((Offset?) -> Unit)? = null,
    ): Modifier = Modifier
        .onGloballyPositioned { inputCoordinates = it }
        .pointerInput(this, highlight, canTrackFrom, onPressChange) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val downPosition = inTabCoordinates(down.position)
                val tracksDrag = canTrackFrom?.invoke(downPosition) ?: true
                isDragging = tracksDrag
                try {
                    onPressChange?.invoke(downPosition)
                    if (tracksDrag) {
                        highlight?.startPress(down.position)
                        press()
                        onDragStarted(downPosition)
                    }
                    awaitHorizontalControlGesture(
                        down = down,
                        allowPointerHandoff = false,
                        onTap = { up ->
                            if (!tracksDrag) {
                                isDragging = true
                                press()
                            }
                            val isTap = !tracksDrag || up.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis
                            finishDrag(up.position, isTap)
                        },
                        onDrag = if (tracksDrag) { _, position, _ ->
                            if (isDragging) {
                                val current = inTabCoordinates(position)
                                onDrag(current, current - downPosition)
                            }
                        } else null,
                        onDragEnd = { _, position -> finishDrag(position, isTap = false) },
                    )
                } finally {
                    onPressChange?.invoke(null)
                    highlight?.endPress()
                    cancelDrag()
                }
            }
        }

    private fun inTabCoordinates(position: Offset): Offset {
        val source = inputCoordinates
        val destination = dragCoordinateSpace()
        return if (source?.isAttached == true && destination?.isAttached == true) {
            destination.localPositionOf(source, position)
        } else position
    }

    private fun finishDrag(position: Offset, isTap: Boolean) {
        if (!isDragging) return
        isDragging = false
        onDragStopped(inTabCoordinates(position), isTap)
        release()
    }

    private fun cancelDrag() {
        if (!isDragging) return
        isDragging = false
        onDragCancelled()
        release()
    }

    fun moveTo(centerPx: Float, widthPx: Float, tracking: Boolean = false) {
        if (targetCenter == centerPx && targetWidth == widthPx && this.tracking == tracking &&
            (sharedPositionAnimation == null || sharedPositionAnimation.targetValue == centerPx / positionStepPx)
        ) return
        targetCenter = centerPx
        targetWidth = widthPx
        this.tracking = tracking
        val centerSpring = when {
            tracking -> TrackingCenter
            isTopBar -> TopRestingCenter
            else -> BottomRestingCenter
        }
        if (sharedPositionAnimation == null) {
            center.target(centerPx, centerSpring)
        } else {
            val angularFrequency = (2 * PI / centerSpring.response).toFloat()
            positionJob = animationScope.launch {
                sharedPositionAnimation.animateTo(
                    centerPx / positionStepPx,
                    spring(centerSpring.dampingRatio, angularFrequency * angularFrequency, 0.05f * density / positionStepPx),
                )
            }
        }
        width.target(widthPx, when {
            !tracking -> RestingWidth
            isTopBar -> TopTrackingWidth
            else -> BottomTrackingWidth
        })
        requestFrames()
    }

    fun snapTo(centerPx: Float, widthPx: Float) {
        targetCenter = centerPx
        targetWidth = widthPx
        tracking = false
        center.reset(centerPx)
        if (sharedPositionAnimation != null) positionJob = animationScope.launch {
            sharedPositionAnimation.snapTo(centerPx / positionStepPx)
        }
        width.reset(widthPx)
        resetFlex()
        publish()
    }

    fun press() {
        releasePending = false
        if (!liftRequested) liftedFor = 0f
        liftRequested = true
        lift.target(1f, LensLift)
        requestFrames()
    }

    fun release() {
        if (!liftRequested) return
        releasePending = true
        requestFrames()
    }

    fun cancelPress() {
        isDragging = false
        liftRequested = false
        releasePending = false
        liftedFor = 0f
        lift.reset(0f)
        resetFlex()
        publish()
    }

    private val needsFrame: Boolean
        get() = isMoving || !lift.isSettled || releasePending ||
            (liftRequested && liftedFor < MinimumLiftSeconds) ||
            movementPending || !horizontalFlex.isSettled || !verticalFlex.isSettled || !flexDrift.isSettled

    private fun requestFrames() {
        if (renderJob?.isActive == true || !needsFrame) return
        renderJob = animationScope.launch {
            var previousFrame = 0L
            val motion = coroutineContext[MotionDurationScale]
            while (needsFrame) withFrameNanos { now ->
                val scale = motion?.scaleFactor ?: 1f
                if (scale <= 0f) {
                    center.finish()
                    width.finish()
                    if (releasePending) liftRequested = false
                    releasePending = false
                    liftedFor = MinimumLiftSeconds
                    lift.reset(if (liftRequested) 1f else 0f)
                    resetFlex()
                    publish()
                } else if (previousFrame != 0L) {
                    advance((now - previousFrame) / 1_000_000_000f / scale)
                }
                previousFrame = now
            }
        }
    }

    internal fun advance(seconds: Float) {
        if (seconds <= 0f) return
        val dt = seconds.coerceAtMost(0.1f)
        val positionWasMoving = isCenterMoving
        center.advance(dt)
        width.advance(dt)
        lift.advance(dt)
        if (liftRequested) liftedFor = (liftedFor + dt).coerceAtMost(MinimumLiftSeconds)
        if (releasePending && liftedFor >= MinimumLiftSeconds &&
            abs(currentCenter() - targetCenter) <= 8f * density
        ) {
            releasePending = false
            liftRequested = false
            lift.target(0f, LensLift)
        }
        if (positionWasMoving || movementPending) updateFlex(dt)
        horizontalFlex.advance(dt)
        verticalFlex.advance(dt)
        flexDrift.advance(dt)
        publish()
    }

    private fun currentCenter(): Float = if (sharedPositionAnimation == null) center.value else centerPx

    private fun updateFlex(dt: Float) {
        val position = currentCenter() / density
        val alpha = loupeLowPassAlpha(0.3f, dt)
        val nextPosition = lerp(filteredPosition, position, alpha)
        val nextVelocity = lerp(filteredVelocity, (nextPosition - filteredPosition) / dt, alpha)
        val acceleration = (abs(nextVelocity) - abs(filteredVelocity)) / dt
        filteredAcceleration = lerp(filteredAcceleration, acceleration, alpha)
        filteredPosition = nextPosition
        filteredVelocity = nextVelocity
        movementPending = isCenterMoving || abs(filteredPosition - position) > 0.01f ||
            abs(filteredVelocity) > 0.1f || abs(filteredAcceleration) > 2f
        val liveWidth = (width.value / density + 16f * lift.value).coerceAtLeast(1f)
        val liveHeight = heightPx / density + 16f * lift.value
        val sizeFraction = ((minOf(liveWidth, liveHeight) - 37f) / 33f).coerceIn(0f, 1f)
        if (sizeFraction != flexSizeFraction) {
            flexSizeFraction = sizeFraction
            flexSpec = FresnelLoupeFlexMotion(
                minScale = lerp(0.90f, 0.75f, sizeFraction),
                maxScale = lerp(1.10f, 1.15f, sizeFraction),
                scalePoints = lerp(10f, 100f, sizeFraction),
                normalization = lerp(2000f, 2500f, sizeFraction),
            )
            val response = lerp(0.444f, 0.50f, sizeFraction)
            trackingFlexSpring = FresnelSpringSpec(lerp(0.56f, 0.90f, sizeFraction), response)
            restingFlexSpring = FresnelSpringSpec(lerp(0.56f, 1f, sizeFraction), response)
        }
        val spring = if (tracking) trackingFlexSpring else restingFlexSpring
        val flex = if (movementPending) loupeFlex(
            acceleration = Offset(filteredAcceleration, 0f),
            velocity = Offset(filteredVelocity, 0f),
            width = liveWidth,
            height = liveHeight,
            motion = flexSpec,
        ) else FresnelLoupeFlex()
        horizontalFlex.target(flex.scale.x, spring)
        verticalFlex.target(flex.scale.y, spring)
        flexDrift.target(flex.drift.x * density, spring)
    }

    private fun resetFlex() {
        filteredPosition = currentCenter() / density
        filteredVelocity = 0f
        filteredAcceleration = 0f
        movementPending = false
        horizontalFlex.reset(1f)
        verticalFlex.reset(1f)
        flexDrift.reset(0f)
    }

    private fun publish() {
        animatedCenterPx = center.value
        widthPx = width.value
        liftProgress.floatValue = lift.value
        flexScale = Offset(horizontalFlex.value, verticalFlex.value)
        flexOffsetPx = flexDrift.value
    }

    private companion object {
        const val MinimumLiftSeconds = 0.22f
        val TrackingCenter = FresnelSpringSpec(0.85f, 0.20f)
        val TopRestingCenter = FresnelSpringSpec(0.90f, 0.40f)
        val BottomRestingCenter = FresnelSpringSpec(0.85f, 0.40f)
        val TopTrackingWidth = FresnelSpringSpec(0.90f, 0.30f)
        val BottomTrackingWidth = FresnelSpringSpec(0.85f, 0.30f)
        val RestingWidth = FresnelSpringSpec(0.85f, 0.60f)
        val LensLift = FresnelSpringSpec(1f, 0.25f)
    }
}
