package com.gumlaybeg.nimbletune.ui.fresnel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sqrt
import kotlin.math.tanh

/** One display frame at 60 Hz: the cadence the loupe constants are expressed in. */
private const val ReferenceFrameSeconds = 1f / 60f

/** Largest frame gap accepted by an integrator, so a long stall cannot fling a lens across the screen. */
private const val MaxFrameSeconds = 0.1f

/**
 * Integration step keeping high-stiffness follow springs unconditionally stable at 30..144 Hz.
 */
private const val MaxSubstepSeconds = 1f / 120f

/** Distance under which the follower parks on its target instead of writing a new frame. */
private const val ParkDistance = 0.05f

/** Speed under which a parked follower discards its remaining velocity. */
private const val ParkSpeed = 0.5f

/** Line-break dismissal progress threshold at which the lens closes. */
internal const val LoupeDismissalThreshold = 0.85f

/** Distance, in dp, that counts as a full line break for [loupeLineBreakProgress]. */
internal const val LoupeLineBreakDistance = 39f

/**
 * Timing and spring constants for the glass caret loupe.
 *
 * Springs are declared with a damping ratio and response period and converted to Compose stiffness
 * with [loupeSpringStiffness].
 */
@Immutable
data class FresnelLoupeMotion(
    val followLowPass: Float = 0.3f,
    val followDampingRatio: Float = 0.7f,
    val followResponseSeconds: Float = 0.2f,
    val openRevealDampingRatio: Float = 1f,
    val openRevealResponseSeconds: Float = 0.4f,
    val openMorphDampingRatio: Float = 0.8f,
    val openMorphResponseSeconds: Float = 0.5f,
    val closeDampingRatio: Float = 1f,
    val closeResponseSeconds: Float = 0.23f,
    val flex: FresnelLoupeFlexMotion = FresnelLoupeFlexMotion(),
    val dismissalThreshold: Float = LoupeDismissalThreshold,
) {
    init {
        require(followLowPass > 0f && followLowPass <= 1f) { "Follow low-pass must be in (0, 1]." }
        require(followDampingRatio > 0f) { "Follow damping ratio must be positive." }
        require(followResponseSeconds > 0f) { "Follow response must be positive." }
        require(openRevealDampingRatio > 0f && openMorphDampingRatio > 0f && closeDampingRatio > 0f) {
            "Damping ratios must be positive."
        }
        require(openRevealResponseSeconds > 0f && openMorphResponseSeconds > 0f && closeResponseSeconds > 0f) {
            "Responses must be positive."
        }
        require(dismissalThreshold > 0f && dismissalThreshold <= 1f) { "Dismissal threshold must be in (0, 1]." }
    }
}

/** Acceleration-driven liquid deformation of the loupe body. */
@Immutable
data class FresnelLoupeFlexMotion(
    val minScale: Float = 0.75f,
    val maxScale: Float = 1.15f,
    val scalePoints: Float = 100f,
    val normalization: Float = 2500f,
    val dampingRatio: Float = 1f,
    val responseSeconds: Float = 0.5f,
    val trackingDampingRatio: Float = 0.9f,
    val activationSquash: Float = 0.02f,
    val activationStretch: Float = 0.012f,
    val activationEnabled: Boolean = true,
    val enabled: Boolean = true,
) {
    init {
        require(minScale > 0f && maxScale > 0f) { "Flex scales must be positive." }
        require(scalePoints >= 0f) { "Flex scale points must be non-negative." }
        require(normalization > 0f) { "Flex normalization must be positive." }
        require(dampingRatio > 0f && trackingDampingRatio > 0f) { "Flex damping ratios must be positive." }
        require(responseSeconds > 0f) { "Flex response must be positive." }
        require(activationSquash >= 0f && activationSquash < 1f) { "Activation squash must be in [0, 1)." }
        require(activationStretch >= 0f && activationStretch < 1f) { "Activation stretch must be in [0, 1)." }
    }
}

/** Non-uniform scale and leading-edge drift of the loupe body. */
@Immutable
data class FresnelLoupeFlex(
    val scale: Offset = Offset(1f, 1f),
    val drift: Offset = Offset.Zero,
) {
    val isIdentity: Boolean get() = scale == Offset(1f, 1f) && drift == Offset.Zero
}

/** Writing axis of the edited text. */
enum class FresnelLoupeOrientation {
    Horizontal,
    Vertical,
}

@Immutable
internal data class LoupeFollowFrame(
    val position: Offset,
    val velocity: Offset,
    val model: Offset,
)

internal fun loupeSpringStiffness(responseSeconds: Float): Float {
    val angular = 2f * PI.toFloat() / responseSeconds
    return angular * angular
}

internal fun loupeLowPassAlpha(alphaPerFrame: Float, elapsedSeconds: Float): Float {
    val frame = elapsedSeconds.coerceIn(0f, MaxFrameSeconds) / ReferenceFrameSeconds
    return 1f - (1f - alphaPerFrame).pow(frame)
}

internal fun loupeLowPass(current: Offset, target: Offset, alphaPerFrame: Float, elapsedSeconds: Float): Offset {
    if (current == target) return target
    val alpha = loupeLowPassAlpha(alphaPerFrame, elapsedSeconds)
    return Offset(
        current.x + (target.x - current.x) * alpha,
        current.y + (target.y - current.y) * alpha,
    )
}

internal fun loupeFollowStep(
    position: Offset,
    velocity: Offset,
    model: Offset,
    target: Offset,
    motion: FresnelLoupeMotion,
    elapsedSeconds: Float,
): LoupeFollowFrame {
    val dt = elapsedSeconds.coerceIn(0f, MaxFrameSeconds)
    if (dt <= 0f) return LoupeFollowFrame(position, velocity, model)
    if ((model - target).getDistance() < ParkDistance &&
        (position - model).getDistance() < ParkDistance &&
        velocity.getDistance() < ParkSpeed
    ) {
        return LoupeFollowFrame(target, Offset.Zero, target)
    }
    val goal = loupeLowPass(model, target, motion.followLowPass, dt)
    val stiffness = loupeSpringStiffness(motion.followResponseSeconds)
    val damping = 2f * motion.followDampingRatio * sqrt(stiffness)
    var integrated = position
    var current = velocity
    var remaining = dt
    while (remaining > 0f) {
        val step = minOf(remaining, MaxSubstepSeconds)
        current = Offset(
            current.x + (stiffness * (goal.x - integrated.x) - damping * current.x) * step,
            current.y + (stiffness * (goal.y - integrated.y) - damping * current.y) * step,
        )
        integrated += current * step
        remaining -= step
    }
    return LoupeFollowFrame(integrated, current, goal)
}

internal fun loupeLiftCenter(finger: Float, lift: Float, extent: Float, lower: Float, upper: Float): Float {
    val minimum = lower + extent / 2f
    val maximum = upper - extent / 2f
    if (maximum < minimum) return (lower + upper) / 2f
    return (finger - lift).coerceIn(minimum, maximum)
}

internal fun loupeClampX(x: Float, left: Float, right: Float, lensWidth: Float, inset: Float): Float {
    val radius = lensWidth / 2f
    val minimum = left + inset + radius
    val maximum = left + (right - left) - 2f * inset - radius
    if (maximum < minimum) return (left + right) / 2f
    return x.coerceIn(minimum, maximum)
}

internal fun loupeLerp(amount: Float, from: Float, to: Float): Float = (1f - amount) * from + amount * to

private const val SoftClampSlope = 0.55f

internal fun loupeSoftClamp(value: Float, lower: Float, upper: Float): Float {
    val margin = (upper - lower) / 3f
    if (margin <= 0f) return value.coerceIn(lower, upper)
    return when {
        value > upper -> upper + margin * tanh((value - upper) / margin * SoftClampSlope)
        value < lower -> {
            val floor = lower - margin
            floor + margin * (tanh((value - floor) / margin * SoftClampSlope - SoftClampSlope) + 1f)
        }
        else -> value
    }
}

private fun flexLowerBound(dimension: Float, motion: FresnelLoupeFlexMotion): Float =
    max(motion.minScale, (dimension - motion.scalePoints) / dimension)

private fun flexUpperBound(dimension: Float, motion: FresnelLoupeFlexMotion): Float =
    min(motion.maxScale, (dimension + motion.scalePoints) / dimension)

internal fun loupeFlex(
    acceleration: Offset,
    velocity: Offset,
    width: Float,
    height: Float,
    motion: FresnelLoupeFlexMotion,
    bodyScale: Offset = Offset(1f, 1f),
): FresnelLoupeFlex {
    if (!motion.enabled || acceleration == Offset.Zero) return FresnelLoupeFlex()
    val liveWidth = (width * bodyScale.x).coerceAtLeast(1f)
    val liveHeight = (height * bodyScale.y).coerceAtLeast(1f)
    val nx = acceleration.x / motion.normalization
    val ny = acceleration.y / motion.normalization
    var scaleX = 1f
    var scaleY = 1f
    var driftX = 0f
    var driftY = 0f
    if (nx != 0f) {
        val widthLower = flexLowerBound(liveWidth, motion)
        val widthUpper = flexUpperBound(liveWidth, motion)
        val stretch = loupeSoftClamp(loupeLerp(nx, 1f, widthUpper), widthLower, widthUpper)
        scaleX += stretch - 1f
        val heightLower = flexLowerBound(liveHeight, motion)
        val heightUpper = flexUpperBound(liveHeight, motion)
        val squeeze = loupeSoftClamp(loupeLerp(nx, 1f, heightLower), heightLower, heightUpper)
        scaleY += squeeze - 1f
        driftX = (1f - stretch) * 0.5f * liveWidth * sign(velocity.x)
    }
    if (ny != 0f) {
        val heightLower = flexLowerBound(liveHeight, motion)
        val heightUpper = flexUpperBound(liveHeight, motion)
        val stretch = loupeSoftClamp(loupeLerp(ny, 1f, heightUpper), heightLower, heightUpper)
        scaleY += stretch - 1f
        driftY = (1f - stretch) * 0.5f * liveHeight * sign(velocity.y)
    }
    return FresnelLoupeFlex(scale = Offset(scaleX, scaleY), drift = Offset(driftX, driftY))
}

internal fun loupeActivationScale(pulse: Float, motion: FresnelLoupeFlexMotion): Offset {
    if (!motion.enabled || !motion.activationEnabled || pulse == 0f) return Offset(1f, 1f)
    return Offset(1f - motion.activationSquash * pulse, 1f + motion.activationStretch * pulse)
}

@Stable
class FresnelLoupeFollowState internal constructor(initialPosition: Offset) {
    var position by mutableStateOf(initialPosition)
        private set

    var samplePosition by mutableStateOf(initialPosition)
        private set

    internal var velocity: Offset = Offset.Zero
        private set

    fun snapTo(target: Offset) {
        position = target
        samplePosition = target
        velocity = Offset.Zero
    }

    internal fun advance(target: Offset, motion: FresnelLoupeMotion, elapsedSeconds: Float) {
        val frame = loupeFollowStep(position, velocity, samplePosition, target, motion, elapsedSeconds)
        velocity = frame.velocity
        if (frame.position != position) position = frame.position
        if (frame.model != samplePosition) samplePosition = frame.model
    }
}

@Composable
fun rememberFresnelLoupeFollow(
    target: Offset,
    motion: FresnelLoupeMotion = FresnelLoupeMotion(),
    snapDistance: Float = Float.POSITIVE_INFINITY,
    enabled: Boolean = true,
): FresnelLoupeFollowState {
    val state = remember(motion) { FresnelLoupeFollowState(target) }
    val currentTarget = rememberUpdatedState(target)
    val currentSnap = rememberUpdatedState(snapDistance)
    LaunchedEffect(state, enabled) {
        if (!enabled) return@LaunchedEffect
        var lastFrame = 0L
        while (isActive) {
            val frameTime = withFrameNanos { it }
            val elapsed = if (lastFrame == 0L) ReferenceFrameSeconds
            else (frameTime - lastFrame) / 1_000_000_000f
            lastFrame = frameTime
            val next = currentTarget.value
            if ((state.position - next).getDistance() > currentSnap.value) state.snapTo(next)
            else state.advance(next, motion, elapsed)
        }
    }
    return state
}

@Immutable
internal data class LoupeVelocitySample(val velocity: Offset, val acceleration: Offset) {
    companion object {
        val Zero = LoupeVelocitySample(Offset.Zero, Offset.Zero)
    }
}

internal fun loupeWindowedVelocity(
    times: LongArray,
    positionsX: FloatArray,
    positionsY: FloatArray,
    size: Int,
    windowNanos: Long,
): Offset? {
    if (size < 2) return null
    val newest = times[size - 1]
    val oldest = newest - windowNanos
    var count = 0
    var sumT = 0.0
    var sumT2 = 0.0
    var sumX = 0.0
    var sumY = 0.0
    var sumTX = 0.0
    var sumTY = 0.0
    for (index in size - 1 downTo 0) {
        val time = times[index]
        if (time < oldest) break
        val t = (time - newest) / 1_000_000_000.0
        val x = positionsX[index].toDouble()
        val y = positionsY[index].toDouble()
        count++
        sumT += t
        sumT2 += t * t
        sumX += x
        sumY += y
        sumTX += t * x
        sumTY += t * y
    }
    if (count < 2) return null
    val denominator = count * sumT2 - sumT * sumT
    if (denominator <= 1e-12) return null
    return Offset(
        ((count * sumTX - sumT * sumX) / denominator).toFloat(),
        ((count * sumTY - sumT * sumY) / denominator).toFloat(),
    )
}

private const val VelocitySampleCapacity = 24
private const val VelocityWindowNanos = 56_000_000L
private const val AccelerationWindowNanos = 56_000_000L
private const val AccelerationSmoothingSeconds = 0.1f

internal fun loupeDirectionlessAcceleration(
    velocity: Offset,
    previousVelocity: Offset,
    spanSeconds: Float,
): Offset {
    if (spanSeconds <= 0f) return Offset.Zero
    return Offset(
        (abs(velocity.x) - abs(previousVelocity.x)) / spanSeconds,
        (abs(velocity.y) - abs(previousVelocity.y)) / spanSeconds,
    )
}

@Composable
internal fun rememberLoupeVelocitySample(position: Offset, enabled: Boolean = true): LoupeVelocitySample {
    val current = rememberUpdatedState(position)
    var sample by remember { mutableStateOf(LoupeVelocitySample.Zero) }
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        val times = LongArray(VelocitySampleCapacity)
        val positionsX = FloatArray(VelocitySampleCapacity)
        val positionsY = FloatArray(VelocitySampleCapacity)
        var size = 0
        val velocityTimes = LongArray(VelocitySampleCapacity)
        val velocityX = FloatArray(VelocitySampleCapacity)
        val velocityY = FloatArray(VelocitySampleCapacity)
        var velocitySize = 0
        var acceleration = Offset.Zero
        var lastFrame = 0L
        while (isActive) {
            val frameTime = withFrameNanos { it }
            val elapsed = if (lastFrame == 0L) ReferenceFrameSeconds
            else (frameTime - lastFrame) / 1_000_000_000f
            lastFrame = frameTime
            if (size == VelocitySampleCapacity) {
                times.copyInto(times, 0, 1)
                positionsX.copyInto(positionsX, 0, 1)
                positionsY.copyInto(positionsY, 0, 1)
                size--
            }
            val next = current.value
            times[size] = frameTime
            positionsX[size] = next.x
            positionsY[size] = next.y
            size++
            val velocity = loupeWindowedVelocity(times, positionsX, positionsY, size, VelocityWindowNanos)
                ?: continue
            if (velocitySize == velocityTimes.size) {
                velocityTimes.copyInto(velocityTimes, 0, 1)
                velocityX.copyInto(velocityX, 0, 1)
                velocityY.copyInto(velocityY, 0, 1)
                velocitySize--
            }
            velocityTimes[velocitySize] = frameTime
            velocityX[velocitySize] = velocity.x
            velocityY[velocitySize] = velocity.y
            velocitySize++
            val reference = frameTime - AccelerationWindowNanos
            val previousIndex = (velocitySize - 1 downTo 0).firstOrNull { velocityTimes[it] <= reference }
            if (previousIndex != null) {
                val span = (frameTime - velocityTimes[previousIndex]) / 1_000_000_000f
                if (span > 1f / 240f) {
                    val instant = loupeDirectionlessAcceleration(
                        velocity = velocity,
                        previousVelocity = Offset(velocityX[previousIndex], velocityY[previousIndex]),
                        spanSeconds = span,
                    )
                    acceleration = acceleration + (instant - acceleration) *
                        loupeLowPassAlpha(AccelerationTimeAlpha, elapsed)
                    sample = LoupeVelocitySample(velocity, acceleration)
                }
            } else {
                sample = LoupeVelocitySample(velocity, acceleration)
            }
        }
    }
    return sample
}

private val AccelerationTimeAlpha: Float = 1f - exp(-ReferenceFrameSeconds / AccelerationSmoothingSeconds)

internal fun loupeSpringStep(
    position: Offset,
    velocity: Offset,
    target: Offset,
    dampingRatio: Float,
    stiffness: Float,
    elapsedSeconds: Float,
): LoupeFollowFrame {
    val dt = elapsedSeconds.coerceIn(0f, MaxFrameSeconds)
    if (dt <= 0f) return LoupeFollowFrame(position, velocity, target)
    if ((position - target).getDistance() < ParkDistance && velocity.getDistance() < ParkSpeed) {
        return LoupeFollowFrame(target, Offset.Zero, target)
    }
    val damping = 2f * dampingRatio * sqrt(stiffness)
    var integrated = position
    var current = velocity
    var remaining = dt
    while (remaining > 0f) {
        val step = minOf(remaining, MaxSubstepSeconds)
        current = Offset(
            current.x + (stiffness * (target.x - integrated.x) - damping * current.x) * step,
            current.y + (stiffness * (target.y - integrated.y) - damping * current.y) * step,
        )
        integrated += current * step
        remaining -= step
    }
    return LoupeFollowFrame(integrated, current, target)
}

private class LoupeSpringHolder(initial: Offset) {
    var value by mutableStateOf(initial)
    var velocity: Offset = Offset.Zero
}

@Composable
internal fun rememberLoupeSpringOffset(
    target: Offset,
    dampingRatio: Float,
    stiffness: Float,
    initial: Offset = target,
    enabled: Boolean = true,
): Offset {
    val holder = remember { LoupeSpringHolder(initial) }
    val currentTarget = rememberUpdatedState(target)
    val currentDamping = rememberUpdatedState(dampingRatio)
    LaunchedEffect(stiffness, enabled) {
        if (!enabled) return@LaunchedEffect
        var lastFrame = 0L
        while (isActive) {
            val frameTime = withFrameNanos { it }
            val elapsed = if (lastFrame == 0L) ReferenceFrameSeconds
            else (frameTime - lastFrame) / 1_000_000_000f
            lastFrame = frameTime
            val frame = loupeSpringStep(
                position = holder.value,
                velocity = holder.velocity,
                target = currentTarget.value,
                dampingRatio = currentDamping.value,
                stiffness = stiffness,
                elapsedSeconds = elapsed,
            )
            holder.velocity = frame.velocity
            if (frame.position != holder.value) holder.value = frame.position
        }
    }
    return holder.value
}

internal fun loupeLineBreakProgress(distance: Float, lineHeight: Float = LoupeLineBreakDistance): Float {
    if (lineHeight <= 0f) return 0f
    return (distance / lineHeight).coerceIn(0f, 1f)
}

internal fun loupeSnapDistance(width: Float, height: Float): Float = hypot(width, height) * 2f

internal fun isLoupeDismissed(progress: Float, motion: FresnelLoupeMotion): Boolean =
    progress >= motion.dismissalThreshold
