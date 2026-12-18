package com.gumlaybeg.nimbletune.ui.fresnel

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.modifier.ModifierLocalMap
import androidx.compose.ui.modifier.ModifierLocalModifierNode
import androidx.compose.ui.modifier.modifierLocalOf
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.gumlaybeg.nimbletune.ui.component.LocalAppBackdrop
import com.gumlaybeg.nimbletune.ui.component.LocalLiquidGlassEnabled
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.isGlassSupported
import com.gumlaybeg.nimbletune.ui.component.liquidGlass
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop as kyantRememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop as kyantRememberLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop as kyantLayerBackdrop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.tanh

/*
 * Fresnel Glass Adapters
 * Bridges Fresnel UI components directly into NimbleTune's existing LiquidGlass engine.
 * Fully compatible with Android 8.0+ (API 26+) with hardware-accelerated fallbacks.
 */

// Aliases matching upstream component signatures
typealias FresnelBackdrop = Backdrop
typealias FresnelLayerBackdrop = LayerBackdrop

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
fun supportsFresnelBlur(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = isGlassSupported(sdkInt)

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
fun supportsFresnelRefraction(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.TIRAMISU

enum class FresnelEmphasis {
    Regular,
    Prominent,
}
typealias GlassEmphasis = FresnelEmphasis

enum class FresnelGlassSurfaceStyle {
    Default,
    Navigation,
    Clear,
    Tinted,
}
typealias GlassSurfaceStyle = FresnelGlassSurfaceStyle

enum class NavigationGlassMaterial {
    Regular,
    RegularMedium,
    Prominent,
    Clear,
}

fun emptyBackdrop(): Backdrop = com.gumlaybeg.nimbletune.ui.component.NoOpBackdrop

@Composable
fun rememberLayerBackdrop(): LayerBackdrop = kyantRememberLayerBackdrop()

@Composable
fun rememberCombinedBackdrop(vararg backdrops: Backdrop): Backdrop {
    val nonNull = backdrops.filter { it !== emptyBackdrop() }
    return when (nonNull.size) {
        0 -> emptyBackdrop()
        1 -> nonNull[0]
        else -> kyantRememberCombinedBackdrop(*nonNull.toTypedArray())
    }
}

fun Modifier.layerBackdrop(backdrop: LayerBackdrop): Modifier = this.kyantLayerBackdrop(backdrop)

fun Modifier.conditionalLayerBackdrop(condition: Boolean, backdrop: LayerBackdrop): Modifier =
    if (condition) this.kyantLayerBackdrop(backdrop) else this

fun Modifier.drawPlainBackdrop(
    backdrop: Backdrop,
    shape: () -> Shape,
    tint: Color = Color.Transparent,
): Modifier = this

fun Modifier.drawDirectBackdrop(
    backdrop: Backdrop,
    shape: () -> Shape,
    tint: Color = Color.Transparent,
): Modifier = this

fun Modifier.glassBackdropSource(): Modifier = this

fun Modifier.progressiveBlurBackdrop(): Modifier = this

fun Modifier.scrollEdgeContentFade(): Modifier = this

fun ContinuousRoundedRectangle(size: Dp): CornerBasedShape = RoundedCornerShape(size)

fun ContinuousRoundedRectangle(px: Float): CornerBasedShape = RoundedCornerShape(px.coerceAtLeast(0f))

fun ContinuousRoundedRectangle(
    topStart: Dp = 0.dp,
    topEnd: Dp = 0.dp,
    bottomEnd: Dp = 0.dp,
    bottomStart: Dp = 0.dp,
): CornerBasedShape = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)

val Capsule: CornerBasedShape = CircleShape
fun Capsule(): CornerBasedShape = CircleShape

fun SkiaConvexShape(shape: Shape): Shape = shape

// Composition locals required by ported components
val LocalGlassBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }
val LocalBlurBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }
val LocalControlLensBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }
val LocalControlLensHostBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }
val LocalIosToolbarActionGroup = staticCompositionLocalOf { false }
val LocalToolbarActionSeparation = staticCompositionLocalOf { 0f }
val LocalBottomControlContact = staticCompositionLocalOf { false }
val LocalGlassSurfaceStyle = compositionLocalOf { FresnelGlassSurfaceStyle.Default }
val LocalGlassSurfaceBrightness = compositionLocalOf { 1f }

val ModifierLocalControlLensBackground = modifierLocalOf<(() -> Unit)?> { null }

interface ControlLensSurfaceSource
class ControlLensPaintedBackground

@Composable
fun Modifier.fresnelControlBackground(color: Color, shape: Shape = RectangleShape): Modifier =
    background(color, shape)

@Composable
fun Modifier.controlLensBackground(
    shape: Shape = RectangleShape,
    draw: () -> Unit,
): Modifier = this

// Interactive touch spring specifications
object FresnelSprings {
    val Default = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)
    val PressHighlight = spring<Float>(dampingRatio = 0.5f, stiffness = 300f, visibilityThreshold = 0.001f)
    val GlowIn = spring<Float>(dampingRatio = 1f, stiffness = 3947.8418f, visibilityThreshold = 0.001f)
    val GlowOut = spring<Float>(dampingRatio = 1f, stiffness = 157.91367f, visibilityThreshold = 0.001f)
    val LiftSwitch = spring<Float>(dampingRatio = 0.625f, stiffness = 541.54f, visibilityThreshold = 0.001f)
    val UnliftSwitch = spring<Float>(dampingRatio = 0.7f, stiffness = 157.91f, visibilityThreshold = 0.001f)
    val LiftTab = spring<Float>(dampingRatio = 1f, stiffness = 631.65f, visibilityThreshold = 0.001f)
    val SheetReveal = spring<Float>(dampingRatio = 0.88f, stiffness = 380f, visibilityThreshold = 0.001f)
    val SheetDismiss = spring<Float>(dampingRatio = 1f, stiffness = 460f, visibilityThreshold = 0.001f)
    val DampedValue = spring<Float>(dampingRatio = 1f, stiffness = 1000f)
    val DampedVelocity = spring<Float>(dampingRatio = 1f, stiffness = 200f)
}

/**
 * Real touch highlight tracker providing radial bloom, drag follow, and dissipation.
 */
@Stable
class FresnelInteractiveHighlight(
    private val animationScope: CoroutineScope,
) {
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val glowProgressAnimation = Animatable(0f, 0.001f)
    private val dissipationAnimation = Animatable(0f, 0.001f)
    private val positionAnimation = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)

    private var startPosition = Offset.Zero
    private var pressCancelled by mutableStateOf(false)
    var isPressed by mutableStateOf(false)
        private set

    val pressProgress: Float get() = if (pressCancelled) 0f else pressProgressAnimation.value
    val glowProgress: Float get() = if (pressCancelled) 0f else glowProgressAnimation.value
    val dissipationProgress: Float get() = if (pressCancelled) 0f else dissipationAnimation.value
    val pointerPosition: Offset get() = positionAnimation.value

    private var stopAtRest = false

    fun stopPressProgressAtRest() {
        stopAtRest = true
    }

    val gestureModifier: Modifier
        get() = Modifier.pointerInput(this) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                startPress(down.position)
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val active = event.changes.firstOrNull { it.id == down.id }
                        if (active == null || !active.pressed) break
                        movePress(active.position)
                    }
                } finally {
                    endPress()
                }
            }
        }

    fun startPress(position: Offset) {
        isPressed = true
        pressCancelled = false
        startPosition = position
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, FresnelSprings.PressHighlight) }
            launch { glowProgressAnimation.animateTo(1f, FresnelSprings.GlowIn) }
            launch { dissipationAnimation.snapTo(0f) }
            launch { positionAnimation.snapTo(position) }
        }
    }

    fun movePress(position: Offset) {
        if (!pressCancelled) {
            animationScope.launch {
                positionAnimation.snapTo(position)
            }
        }
    }

    fun endPress() {
        if (!isPressed) return
        isPressed = false
        if (!pressCancelled) {
            animationScope.launch {
                launch { pressProgressAnimation.animateTo(0f, FresnelSprings.PressHighlight) }
                launch { glowProgressAnimation.animateTo(0f, FresnelSprings.GlowOut) }
                if (!stopAtRest) {
                    launch { dissipationAnimation.animateTo(1f, FresnelSprings.GlowOut) }
                }
            }
        }
    }

    fun cancelPress() {
        if (!isPressed && !pressCancelled) return
        pressCancelled = true
        isPressed = false
        animationScope.launch {
            launch { pressProgressAnimation.snapTo(0f) }
            launch { glowProgressAnimation.snapTo(0f) }
            launch { dissipationAnimation.snapTo(1f) }
        }
    }
}
typealias InteractiveHighlight = FresnelInteractiveHighlight

/**
 * Damped Drag Animation state for elastic gestures (switches, sliders, drawers).
 */
@Stable
class FresnelDampedDragState(
    private val animationScope: CoroutineScope,
    initialValue: Float,
    val valueRange: ClosedFloatingPointRange<Float>,
    visibilityThreshold: Float = 0.001f,
    private val initialScale: Float = 1f,
    private val pressedScale: Float = 1.42f,
    private val canStartDrag: (Offset) -> Boolean = { true },
    private val onDragStarted: FresnelDampedDragState.(Offset) -> Unit = {},
    private val onDragStopped: FresnelDampedDragState.() -> Unit = {},
    private val onDragCancelled: FresnelDampedDragState.() -> Unit = {},
    private val onDrag: FresnelDampedDragState.(size: IntSize, dragAmount: Offset) -> Unit = { _, _ -> },
    consumeGestures: Boolean = true,
) {
    private val valueAnimation = Animatable(initialValue, visibilityThreshold)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)
    private val velocityAnimation = Animatable(0f, 0.001f)

    private var requestedTarget = initialValue
    private var targetRequest = 0L
    private var wantsLifted = false

    var isDragging by mutableStateOf(false)
        private set

    val targetValue: Float get() = requestedTarget
    val value: Float get() = valueAnimation.value
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    fun press() {
        wantsLifted = true
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, FresnelSprings.LiftSwitch) }
            launch { scaleXAnimation.animateTo(pressedScale, FresnelSprings.LiftSwitch) }
            launch { scaleYAnimation.animateTo(pressedScale, FresnelSprings.LiftSwitch) }
        }
    }

    fun release() {
        wantsLifted = false
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(0f, FresnelSprings.UnliftSwitch) }
            launch { scaleXAnimation.animateTo(initialScale, FresnelSprings.UnliftSwitch) }
            launch { scaleYAnimation.animateTo(initialScale, FresnelSprings.UnliftSwitch) }
        }
    }

    fun updateTarget(newValue: Float) {
        val target = newValue.coerceIn(valueRange)
        requestedTarget = target
        val request = ++targetRequest
        animationScope.launch {
            if (request == targetRequest) {
                valueAnimation.animateTo(target, FresnelSprings.DampedValue)
            }
        }
    }

    fun snapValue(newValue: Float) {
        val target = newValue.coerceIn(valueRange)
        requestedTarget = target
        ++targetRequest
        animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
            valueAnimation.snapTo(target)
        }
    }
}
typealias DampedDragAnimation = FresnelDampedDragState

/**
 * Universal Fresnel interactive glass surface.
 * Applies lift, squash-and-stretch physics, refraction when supported,
 * and high-contrast specular borders.
 */
fun Modifier.fresnelInteractiveSurface(
    shape: CornerBasedShape,
    interactionSource: InteractionSource? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    surfaceTint: Color? = null,
    fallbackColor: Color = Color.Unspecified,
    liftScale: Float = 1.032f,
    pressScale: Float = 0.962f,
    squashStrength: Float = 0.042f,
    liftOffsetDp: Dp = 2.5.dp,
    drawBorder: Boolean = true,
): Modifier = composed {
    if (!enabled) {
        val colors = LocalGlassColors.current
        if (surfaceTint == Color.Transparent && fallbackColor == Color.Transparent) {
            return@composed this.clip(shape)
        }
        val effectiveTint = surfaceTint ?: if (selected) colors.prominentContainer else colors.container
        val resolvedFallback = if (fallbackColor != Color.Unspecified) fallbackColor else effectiveTint
        return@composed this
            .clip(shape)
            .background(resolvedFallback, shape)
            .then(if (drawBorder) Modifier.border(0.5.dp, colors.subtleStroke, shape) else Modifier)
    }

    val colors = LocalGlassColors.current
    val appearance = LocalGlassAppearance.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { FresnelInteractiveHighlight(scope) }

    val isSourcePressed by (interactionSource?.collectIsPressedAsState() ?: remember { mutableStateOf(false) })
    val isSourceHovered by (interactionSource?.collectIsHoveredAsState() ?: remember { mutableStateOf(false) })
    var pointerPressed by remember { mutableStateOf(false) }
    var releasePulse by remember { mutableIntStateOf(0) }
    var wasPressed by remember { mutableStateOf(false) }
    val activePressed = enabled && (isSourcePressed || pointerPressed)

    LaunchedEffect(activePressed) {
        if (activePressed) {
            wasPressed = true
            releasePulse = 0
        } else if (wasPressed) {
            wasPressed = false
            releasePulse = 1
            delay(115L)
            releasePulse = 0
        }
    }

    val reduceMotion = appearance.reduceMotion
    val targetScaleX = when {
        reduceMotion -> 1f
        activePressed -> pressScale
        releasePulse == 1 -> (1f + squashStrength * 0.9f).coerceAtMost(1.08f)
        isSourceHovered -> liftScale
        else -> 1f
    }
    val targetScaleY = when {
        reduceMotion -> 1f
        activePressed -> (pressScale - squashStrength * 0.4f).coerceAtLeast(0.88f)
        releasePulse == 1 -> (1f - squashStrength * 0.5f).coerceAtLeast(0.92f)
        isSourceHovered -> liftScale
        else -> 1f
    }
    val targetLiftPx = with(density) {
        when {
            reduceMotion -> 0f
            activePressed -> (-liftOffsetDp).toPx()
            isSourceHovered -> (-liftOffsetDp * 0.5f).toPx()
            else -> 0f
        }
    }

    val scaleX by animateFloatAsState(targetScaleX, spring(dampingRatio = 0.62f, stiffness = 340f), label = "fresnelScaleX")
    val scaleY by animateFloatAsState(targetScaleY, spring(dampingRatio = 0.65f, stiffness = 360f), label = "fresnelScaleY")
    val translationY by animateFloatAsState(targetLiftPx, spring(dampingRatio = 0.68f, stiffness = 320f), label = "fresnelLiftY")

    val baseModifier = this
        .graphicsLayer {
            this.scaleX = scaleX
            this.scaleY = scaleY
            this.translationY = translationY
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pointerPressed = true
                highlight.startPress(down.position)
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val activeChange = event.changes.firstOrNull { it.id == down.id }
                    if (activeChange == null || !activeChange.pressed) break
                    highlight.movePress(activeChange.position)
                }
                pointerPressed = false
                highlight.endPress()
            }
        }

    if (surfaceTint == Color.Transparent) {
        return@composed baseModifier.clip(shape)
    }

    val effectiveTint = surfaceTint ?: if (selected) colors.prominentContainer else colors.container
    val resolvedFallback = if (fallbackColor != Color.Unspecified) fallbackColor else effectiveTint

    val useGlass = appearance.liquidGlassEnabled && !appearance.reduceTransparency && isGlassSupported()
    val isOpaqueSolid = surfaceTint != null && surfaceTint.alpha >= 0.85f
    if (!useGlass || isOpaqueSolid) {
        baseModifier
            .clip(shape)
            .background(resolvedFallback, shape)
            .then(if (drawBorder && !isOpaqueSolid) Modifier.border(0.5.dp, colors.subtleStroke, shape) else Modifier)
    } else {
        baseModifier.interactiveGlassSurface(
            shape = shape,
            selected = selected,
            surfaceTint = surfaceTint,
            fallbackColor = resolvedFallback,
        )
    }
}

/**
 * Renders an Apple-grade glass surface wrapper matching upstream Fresnel GlassSurface.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    shape: CornerBasedShape = ContinuousRoundedRectangle(16.dp),
    material: NavigationGlassMaterial = NavigationGlassMaterial.Regular,
    style: FresnelGlassSurfaceStyle = LocalGlassSurfaceStyle.current,
    elevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalGlassColors.current
    val appearance = LocalGlassAppearance.current
    val isGlass = appearance.liquidGlassEnabled && !appearance.reduceTransparency && isGlassSupported()

    val surfaceTint = when (material) {
        NavigationGlassMaterial.Prominent -> colors.prominentContainer
        NavigationGlassMaterial.Clear -> Color.Transparent
        else -> colors.container
    }

    val resolvedBackdrop = if (backdrop === emptyBackdrop()) null else backdrop
    val surfaceModifier = when {
        material == NavigationGlassMaterial.Clear -> Modifier
        material == NavigationGlassMaterial.Prominent -> Modifier.background(surfaceTint, shape)
        isGlass -> Modifier.interactiveGlassSurface(
            shape = shape,
            backdropOverride = resolvedBackdrop,
            surfaceTint = surfaceTint,
        )
        else -> Modifier
            .background(colors.elevatedBackground, shape)
            .border(0.5.dp, colors.separator, shape)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .then(surfaceModifier),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Top-level environment provider creating and cascading the Fresnel theme,
 * liquid glass backdrops, colors, and motion settings to child composables.
 */
@Composable
fun ProvideFresnelEnvironment(
    liquidGlassEnabled: Boolean,
    reduceTransparency: Boolean,
    reduceMotion: Boolean,
    performanceMode: Boolean,
    isDark: Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val colors = GlassColors.fromMaterial(colorScheme, isDark)
    val appearance = GlassAppearance(
        liquidGlassEnabled = liquidGlassEnabled,
        reduceTransparency = reduceTransparency,
        reduceMotion = reduceMotion,
        performanceMode = performanceMode,
    )

    val textStyles = rememberFresnelTextStyles()

    CompositionLocalProvider(
        LocalGlassColors provides colors,
        LocalGlassAppearance provides appearance,
        LocalFresnelTextStyles provides textStyles,
        LocalLiquidGlassEnabled provides (liquidGlassEnabled && !reduceTransparency),
        content = content,
    )
}

@Immutable
data class FresnelSpringSpec(
    val dampingRatio: Float,
    val response: Float,
)

class FresnelSpringOscillator(
    private val parkDistance: Float = 0.001f,
    private val parkSpeed: Float = 0.01f,
) {
    var value: Float = 0f
        private set
    var velocity: Float = 0f
        private set
    var target: Float = 0f
        private set
    private var dampingRatio: Float = 0.8f
    private var response: Float = 0.3f

    val isSettled: Boolean
        get() = abs(value - target) <= parkDistance && abs(velocity) <= parkSpeed

    fun reset(initialValue: Float) {
        value = initialValue
        target = initialValue
        velocity = 0f
    }

    fun target(nextTarget: Float, spec: FresnelSpringSpec, impulseSeconds: Float = 0f) {
        target = nextTarget
        dampingRatio = spec.dampingRatio
        response = spec.response.coerceAtLeast(0.01f)
        if (impulseSeconds > 0f && nextTarget != value) {
            val angular = (2f * Math.PI.toFloat()) / response
            velocity += angular * angular * (nextTarget - value) * impulseSeconds
        }
    }

    fun finish() {
        value = target
        velocity = 0f
    }

    fun advance(seconds: Float) {
        val dt = seconds.coerceIn(0f, 0.1f)
        if (dt <= 0f) return
        if (isSettled) {
            value = target
            velocity = 0f
            return
        }
        val angular = (2f * Math.PI.toFloat()) / response
        val stiffness = angular * angular
        val damping = 2f * dampingRatio * angular
        var remaining = dt
        val maxSubstep = 1f / 120f
        while (remaining > 0f) {
            val step = minOf(remaining, maxSubstep)
            velocity += (stiffness * (target - value) - damping * velocity) * step
            value += velocity * step
            remaining -= step
        }
        if (abs(value - target) <= parkDistance && abs(velocity) <= parkSpeed) {
            value = target
            velocity = 0f
        }
    }
}

suspend fun AwaitPointerEventScope.awaitHorizontalControlGesture(
    down: PointerInputChange,
    allowPointerHandoff: Boolean = false,
    onTap: ((PointerInputChange) -> Unit)? = null,
    onDrag: ((PointerInputChange, Offset, Float) -> Unit)? = null,
    onDragEnd: ((PointerInputChange, Offset) -> Unit)? = null,
) {
    val touchSlop = viewConfiguration.touchSlop
    var totalDragX = 0f
    var isDragging = false
    var current = down

    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Main)
        val change = event.changes.firstOrNull { it.id == down.id } ?: break
        if (!change.pressed) {
            if (isDragging) {
                onDragEnd?.invoke(change, change.position)
            } else {
                onTap?.invoke(change)
            }
            break
        }
        val dx = change.position.x - current.position.x
        totalDragX += dx
        if (!isDragging) {
            if (onDrag != null && abs(totalDragX) >= touchSlop) {
                isDragging = true
                change.consume()
                onDrag.invoke(change, change.position, dx)
            }
        } else {
            change.consume()
            onDrag?.invoke(change, change.position, dx)
        }
        current = change
    }
}

