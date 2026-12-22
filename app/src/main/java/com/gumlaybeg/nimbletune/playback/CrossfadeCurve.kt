package com.gumlaybeg.nimbletune.playback

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Constant-power crossfade gain curves.
 *
 * Every curve maps normalized progress `t in [0, 1]` onto a phase in `[0, PI / 2]`
 * so that `fadeOut(t)^2 + fadeIn(t)^2 == 1.0`, eliminating mid-fade volume dips
 * or spikes across tracks.
 */
enum class CrossfadeCurve(val displayName: String) {
    EQUAL_POWER("Equal Power"),
    EASE_OUT_QUAD("Ease Out Quad"),
    EASE_OUT_CUBIC("Ease Out Cubic"),
    SMOOTHSTEP("Smoothstep");

    fun phaseFor(t: Float): Double {
        val clamped = t.coerceIn(0f, 1f).toDouble()
        val warped = when (this) {
            EQUAL_POWER -> clamped
            EASE_OUT_QUAD -> 1.0 - (1.0 - clamped) * (1.0 - clamped)
            EASE_OUT_CUBIC -> {
                val inv = 1.0 - clamped
                1.0 - inv * inv * inv
            }
            SMOOTHSTEP -> clamped * clamped * (3.0 - 2.0 * clamped)
        }
        return warped * (PI / 2.0)
    }

    fun fadeOut(t: Float): Float = cos(phaseFor(t)).toFloat()

    fun fadeIn(t: Float): Float = sin(phaseFor(t)).toFloat()

    companion object {
        fun fromName(name: String?): CrossfadeCurve =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: EQUAL_POWER
    }
}
