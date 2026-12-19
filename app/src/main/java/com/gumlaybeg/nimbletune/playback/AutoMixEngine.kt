package com.gumlaybeg.nimbletune.playback

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class TrackAudioAnalysis(
    val bpm: Float?,
    val keyIndex: Int?,
    val isMajor: Boolean?,
    val confidence: Float,
) {
    val keyLabel: String?
        get() = keyIndex?.let { idx ->
            val note = KEY_NAMES.getOrNull(idx.mod(12)) ?: return@let null
            if (isMajor == false) "${note}m" else note
        }

    companion object {
        val KEY_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    }
}

data class AutoMixPlan(
    val speedMultiplier: Float = 1f,
    val pitchMultiplier: Float = 1f,
    val pitchSemitones: Float = 0f,
    val sourceBpm: Float? = null,
    val targetBpm: Float? = null,
    val keyShiftLabel: String? = null,
) {
    val hasAdjustment: Boolean
        get() = abs(speedMultiplier - 1f) > 0.005f || abs(pitchSemitones) > 0.05f
}

/**
 * Lightweight on-device BPM & musical key analyzer using Android MediaExtractor + MediaCodec.
 * Zero extra native/third-party dependencies; safely falls back when audio isn't accessible.
 */
object AutoMixEngine {
    private const val TAG = "AutoMixEngine"
    private const val MAX_DECODE_SECONDS = 22.0
    private const val MAX_SAMPLES = 48_000 * 22
    private const val ENVELOPE_HOP = 1024

    // Krumhansl-Schmuckler tonal hierarchy templates (C major / C minor)
    private val MAJOR_PROFILE = doubleArrayOf(
        6.35, 2.23, 3.48, 2.33, 4.38, 4.09, 2.52, 5.19, 2.39, 3.66, 2.29, 2.88
    )
    private val MINOR_PROFILE = doubleArrayOf(
        6.33, 2.68, 3.52, 5.38, 2.60, 3.53, 2.54, 4.75, 3.98, 2.69, 3.34, 3.17
    )

    private val analysisCache = ConcurrentHashMap<String, TrackAudioAnalysis>()
    private val failedIds = ConcurrentHashMap.newKeySet<String>()

    fun getCached(mediaId: String): TrackAudioAnalysis? = analysisCache[mediaId]

    fun clearCache() {
        analysisCache.clear()
        failedIds.clear()
    }

    fun analyzeIfNeeded(
        context: Context,
        mediaId: String,
        localPath: String? = null,
        streamUrl: String? = null,
    ): TrackAudioAnalysis? {
        analysisCache[mediaId]?.let { return it }
        if (mediaId in failedIds) return null

        val result = try {
            when {
                !localPath.isNullOrBlank() -> analyzeDataSource { extractor ->
                    if (localPath.startsWith("content://") || localPath.startsWith("file://")) {
                        extractor.setDataSource(context, Uri.parse(localPath), null)
                    } else {
                        extractor.setDataSource(localPath)
                    }
                }
                !streamUrl.isNullOrBlank() && streamUrl.startsWith("http") -> analyzeDataSource { extractor ->
                    extractor.setDataSource(streamUrl, emptyMap())
                }
                else -> null
            }
        } catch (t: Throwable) {
            Log.d(TAG, "[$mediaId] Auto-Mix analysis skipped: ${t.message}")
            null
        }

        return if (result != null && (result.bpm != null || result.keyIndex != null)) {
            analysisCache[mediaId] = result
            result
        } else {
            failedIds.add(mediaId)
            null
        }
    }

    fun computeTransitionPlan(outgoingId: String, incomingId: String): AutoMixPlan {
        val outgoing = analysisCache[outgoingId] ?: return AutoMixPlan()
        val incoming = analysisCache[incomingId] ?: return AutoMixPlan()

        var speedMultiplier = 1f
        val outBpm = outgoing.bpm
        val inBpm = incoming.bpm
        if (outBpm != null && inBpm != null && outBpm in 55f..210f && inBpm in 55f..210f) {
            val candidates = listOf(
                outBpm / inBpm,
                outBpm / (inBpm * 2f),
                outBpm / (inBpm * 0.5f),
            )
            val bestRatio = candidates.minByOrNull { abs(it - 1f) } ?: 1f
            // Match smoothly within DJ range (+/- 8%) when BPMs are reasonably close.
            if (bestRatio in 0.85f..1.18f) {
                speedMultiplier = bestRatio.coerceIn(0.92f, 1.08f)
            }
        }

        var pitchSemitones = 0f
        var keyShiftLabel: String? = null
        val outKey = outgoing.keyIndex
        val inKey = incoming.keyIndex
        if (outKey != null && inKey != null) {
            val targetKey = if (outgoing.isMajor == incoming.isMajor) {
                outKey
            } else if (outgoing.isMajor == true) {
                // Incoming is minor, outgoing is major -> relative minor is +9 semitones (-3)
                (outKey + 9).mod(12)
            } else {
                // Incoming is major, outgoing is minor -> relative major is +3 semitones
                (outKey + 3).mod(12)
            }
            var delta = (targetKey - inKey).mod(12)
            if (delta > 6) delta -= 12
            // Clamp key adjustment to [-2, +2] semitones so vocals remain natural.
            if (delta in -2..2 && delta != 0) {
                pitchSemitones = delta.toFloat()
                keyShiftLabel = "${if (delta > 0) "+" else ""}$delta st (${incoming.keyLabel ?: "?"} -> ${outgoing.keyLabel ?: "?"})"
            }
        }

        val pitchMultiplier = 2f.pow(pitchSemitones / 12f)
        return AutoMixPlan(
            speedMultiplier = speedMultiplier,
            pitchMultiplier = pitchMultiplier,
            pitchSemitones = pitchSemitones,
            sourceBpm = outBpm,
            targetBpm = inBpm,
            keyShiftLabel = keyShiftLabel,
        )
    }

    private fun analyzeDataSource(configure: (MediaExtractor) -> Unit): TrackAudioAnalysis? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            configure(extractor)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return null

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44_100
            var channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else 2
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else 0L

            extractor.selectTrack(audioTrackIndex)
            // Skip quiet intros by starting ~15% into the track when duration is long enough.
            if (durationUs > 45_000_000L) {
                extractor.seekTo((durationUs * 15L) / 100L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            val monoSamples = FloatArray(MAX_SAMPLES.coerceAtMost((sampleRate * MAX_DECODE_SECONDS).toInt().coerceAtLeast(sampleRate * 8)))
            var sampleCount = 0
            var inputDone = false
            var outputDone = false
            var stallIterations = 0

            while (!outputDone && sampleCount < monoSamples.size && stallIterations < 120) {
                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(10_000L)
                    if (inIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inIndex)
                        if (inputBuffer != null) {
                            val size = extractor.readSampleData(inputBuffer, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIndex >= 0 -> {
                        stallIterations = 0
                        val outBuf = codec.getOutputBuffer(outIndex)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val frameCount = shortBuf.remaining() / channelCount
                            var f = 0
                            while (f < frameCount && sampleCount < monoSamples.size) {
                                var sum = 0f
                                for (ch in 0 until channelCount) {
                                    sum += shortBuf.get(f * channelCount + ch) / 32768f
                                }
                                monoSamples[sampleCount++] = sum / channelCount
                                f++
                            }
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = codec.outputFormat
                        if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                    }
                    else -> {
                        stallIterations++
                    }
                }
            }

            if (sampleCount < sampleRate * 4) return null

            val bpm = estimateBpm(monoSamples, sampleCount, sampleRate)
            val (keyIndex, isMajor, confidence) = estimateKey(monoSamples, sampleCount, sampleRate)
            return TrackAudioAnalysis(
                bpm = bpm,
                keyIndex = keyIndex,
                isMajor = isMajor,
                confidence = confidence,
            )
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun estimateBpm(samples: FloatArray, count: Int, sampleRate: Int): Float? {
        val frameCount = count / ENVELOPE_HOP
        if (frameCount < 32) return null

        val energy = FloatArray(frameCount)
        for (i in 0 until frameCount) {
            var sumSq = 0f
            val base = i * ENVELOPE_HOP
            for (j in 0 until ENVELOPE_HOP) {
                val s = samples[base + j]
                sumSq += s * s
            }
            energy[i] = sqrt(sumSq / ENVELOPE_HOP)
        }

        // Positive half-wave rectified onset flux envelope.
        val flux = FloatArray(frameCount)
        var mean = 0f
        for (i in 1 until frameCount) {
            val diff = (energy[i] - energy[i - 1]).coerceAtLeast(0f)
            flux[i] = diff
            mean += diff
        }
        mean /= frameCount.coerceAtLeast(1)
        for (i in flux.indices) {
            flux[i] = (flux[i] - mean).coerceAtLeast(0f)
        }

        val envRate = sampleRate.toDouble() / ENVELOPE_HOP.toDouble()
        val minLag = (envRate * 60.0 / 190.0).roundToInt().coerceAtLeast(2)
        val maxLag = (envRate * 60.0 / 65.0).roundToInt().coerceAtMost(frameCount / 2)
        if (minLag >= maxLag) return null

        var bestLag = minLag
        var bestScore = -1.0
        val scores = DoubleArray(maxLag + 1)

        for (lag in minLag..maxLag) {
            var corr = 0.0
            val n = frameCount - lag
            for (i in 0 until n) {
                corr += flux[i] * flux[i + lag]
            }
            val normalized = if (n > 0) corr / n else 0.0
            // Slight perceptual weighting toward 105-130 BPM reduces octave/half-time misreads.
            val bpmForLag = (envRate * 60.0) / lag
            val weight = 1.0 - 0.12 * abs(log2(bpmForLag / 118.0))
            val weighted = normalized * weight.coerceAtLeast(0.75)
            scores[lag] = weighted
            if (weighted > bestScore) {
                bestScore = weighted
                bestLag = lag
            }
        }

        if (bestScore <= 1e-8) return null

        // Parabolic peak interpolation for sub-hop BPM accuracy.
        val refinedLag = if (bestLag in (minLag + 1) until maxLag) {
            val s0 = scores[bestLag - 1]
            val s1 = scores[bestLag]
            val s2 = scores[bestLag + 1]
            val denom = s0 - 2.0 * s1 + s2
            if (abs(denom) > 1e-12) bestLag + 0.5 * (s0 - s2) / denom else bestLag.toDouble()
        } else {
            bestLag.toDouble()
        }

        val bpm = (envRate * 60.0 / refinedLag).toFloat()
        return bpm.takeIf { it in 60f..200f }
    }

    private fun estimateKey(samples: FloatArray, count: Int, sampleRate: Int): Triple<Int?, Boolean?, Float> {
        // Compute 12-bin chroma using Goertzel across octaves 2..5 (MIDI 36..83, ~65Hz..988Hz)
        val chroma = DoubleArray(12)
        val windowLen = minOf(count, sampleRate * 10)
        val step = (windowLen / 4096).coerceAtLeast(1)
        val effectiveRate = sampleRate.toDouble() / step.toDouble()
        val effectiveN = windowLen / step
        if (effectiveN < 256) return Triple(null, null, 0f)

        val startOffset = ((count - windowLen) / 2).coerceAtLeast(0)

        for (pitchClass in 0 until 12) {
            var binEnergy = 0.0
            for (octave in 2..5) {
                val midi = (octave + 1) * 12 + pitchClass
                val freq = 440.0 * 2.0.pow((midi - 69) / 12.0)
                if (freq >= effectiveRate * 0.45) continue

                val omega = 2.0 * PI * freq / effectiveRate
                val coeff = 2.0 * cos(omega)
                var sPrev = 0.0
                var sPrev2 = 0.0
                var i = 0
                while (i < effectiveN) {
                    val sample = samples[startOffset + i * step].toDouble()
                    val s = sample + coeff * sPrev - sPrev2
                    sPrev2 = sPrev
                    sPrev = s
                    i++
                }
                val power = sPrev2 * sPrev2 + sPrev * sPrev - coeff * sPrev * sPrev2
                binEnergy += power.coerceAtLeast(0.0)
            }
            chroma[pitchClass] = binEnergy
        }

        val maxChroma = chroma.maxOrNull() ?: 0.0
        if (maxChroma <= 1e-6) return Triple(null, null, 0f)
        for (i in chroma.indices) chroma[i] /= maxChroma

        var bestKey = 0
        var bestIsMajor = true
        var bestCorr = -2.0

        for (shift in 0 until 12) {
            val majorCorr = pearsonCorrelation(chroma, MAJOR_PROFILE, shift)
            if (majorCorr > bestCorr) {
                bestCorr = majorCorr
                bestKey = shift
                bestIsMajor = true
            }
            val minorCorr = pearsonCorrelation(chroma, MINOR_PROFILE, shift)
            if (minorCorr > bestCorr) {
                bestCorr = minorCorr
                bestKey = shift
                bestIsMajor = false
            }
        }

        val confidence = ((bestCorr + 1.0) / 2.0).toFloat().coerceIn(0f, 1f)
        return if (bestCorr > 0.20) {
            Triple(bestKey, bestIsMajor, confidence)
        } else {
            Triple(null, null, confidence)
        }
    }

    private fun pearsonCorrelation(chroma: DoubleArray, profile: DoubleArray, shift: Int): Double {
        var meanC = 0.0
        var meanP = 0.0
        for (i in 0 until 12) {
            meanC += chroma[(i + shift).mod(12)]
            meanP += profile[i]
        }
        meanC /= 12.0
        meanP /= 12.0

        var num = 0.0
        var denC = 0.0
        var denP = 0.0
        for (i in 0 until 12) {
            val dc = chroma[(i + shift).mod(12)] - meanC
            val dp = profile[i] - meanP
            num += dc * dp
            denC += dc * dc
            denP += dp * dp
        }
        val denom = sqrt(denC * denP)
        return if (denom > 1e-12) num / denom else 0.0
    }
}
