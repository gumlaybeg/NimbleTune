package com.gumlaybeg.nimbletune.recognition

import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class PitchSample(
    val rmsLevel: Float,
    val frequencyHz: Float?,
    val noteName: String?,
    val confidence: Float,
    val midiNote: Int? = null,
    val fractionalMidi: Float? = null,
)

/**
 * YIN fundamental-frequency detector for real-time humming/singing feedback
 * and offline Query-By-Humming contour extraction.
 */
object PitchDetector {
    private val NOTE_NAMES = arrayOf(
        "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"
    )

    fun analyze(
        samples: ShortArray,
        offset: Int = 0,
        length: Int = samples.size - offset,
        sampleRate: Int = 16000,
        minRms: Float = 0.008f,
        minConfidence: Float = 0.62f,
    ): PitchSample {
        if (length < 512 || offset < 0 || offset + length > samples.size) {
            return PitchSample(0f, null, null, 0f)
        }

        // Remove DC offset so mic bias never skews YIN difference energy
        var mean = 0.0
        for (i in 0 until length) {
            mean += samples[offset + i].toDouble()
        }
        mean /= length

        val centered = DoubleArray(length)
        var sumSq = 0.0
        for (i in 0 until length) {
            val norm = (samples[offset + i].toDouble() - mean) / 32768.0
            centered[i] = norm
            sumSq += norm * norm
        }

        val rms = sqrt(sumSq / length).toFloat()
        val rmsLevel = (rms * 7.0f).coerceIn(0f, 1f)
        if (rms < minRms) {
            return PitchSample(rmsLevel = rmsLevel, frequencyHz = null, noteName = null, confidence = 0f)
        }

        // YIN lag search for ~75 Hz to ~900 Hz singing/humming fundamentals
        val minLag = (sampleRate / 900).coerceAtLeast(12)
        val maxLag = (sampleRate / 75).coerceAtMost(length / 2 - 1)
        if (maxLag <= minLag) {
            return PitchSample(rmsLevel = rmsLevel, frequencyHz = null, noteName = null, confidence = 0f)
        }

        val halfLen = length / 2
        val diff = DoubleArray(maxLag + 1)
        for (tau in 1..maxLag) {
            var acc = 0.0
            for (i in 0 until halfLen) {
                val delta = centered[i] - centered[i + tau]
                acc += delta * delta
            }
            diff[tau] = acc
        }

        val cmnd = DoubleArray(maxLag + 1)
        cmnd[0] = 1.0
        var runningSum = 0.0
        for (tau in 1..maxLag) {
            runningSum += diff[tau]
            cmnd[tau] = if (runningSum > 0.0) diff[tau] * tau / runningSum else 1.0
        }

        var bestTau = -1
        val threshold = 0.22
        var tau = minLag
        while (tau <= maxLag) {
            if (cmnd[tau] < threshold) {
                while (tau + 1 <= maxLag && cmnd[tau + 1] < cmnd[tau]) {
                    tau++
                }
                bestTau = tau
                break
            }
            tau++
        }

        if (bestTau == -1) {
            var minVal = Double.MAX_VALUE
            for (t in minLag..maxLag) {
                if (cmnd[t] < minVal) {
                    minVal = cmnd[t]
                    bestTau = t
                }
            }
        }

        if (bestTau <= 0) {
            return PitchSample(rmsLevel = rmsLevel, frequencyHz = null, noteName = null, confidence = 0f)
        }

        val confidence = (1.0 - cmnd[bestTau]).toFloat().coerceIn(0f, 1f)
        if (confidence < minConfidence) {
            return PitchSample(rmsLevel = rmsLevel, frequencyHz = null, noteName = null, confidence = confidence)
        }

        // Parabolic interpolation for smoother sub-sample pitch accuracy
        val refinedTau = if (bestTau in (minLag + 1) until maxLag) {
            val s0 = cmnd[bestTau - 1]
            val s1 = cmnd[bestTau]
            val s2 = cmnd[bestTau + 1]
            val denom = 2.0 * (2.0 * s1 - s2 - s0)
            if (denom != 0.0) (bestTau + (s2 - s0) / denom).coerceIn(minLag.toDouble(), maxLag.toDouble())
            else bestTau.toDouble()
        } else {
            bestTau.toDouble()
        }

        val freq = (sampleRate / refinedTau).toFloat()
        if (freq !in 70f..1050f) {
            return PitchSample(rmsLevel = rmsLevel, frequencyHz = null, noteName = null, confidence = 0f)
        }

        val fracMidi = (69.0 + 12.0 * (ln(freq / 440.0) / ln(2.0))).toFloat()
        val midi = fracMidi.roundToInt()
        val noteName = NOTE_NAMES[((midi % 12) + 12) % 12] + (midi / 12 - 1)
        return PitchSample(
            rmsLevel = rmsLevel,
            frequencyHz = freq,
            noteName = noteName,
            confidence = confidence,
            midiNote = midi,
            fractionalMidi = fracMidi,
        )
    }

    fun noteNameForMidi(midi: Int): String {
        return NOTE_NAMES[((midi % 12) + 12) % 12] + (midi / 12 - 1)
    }
}
