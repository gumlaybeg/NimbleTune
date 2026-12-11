package com.gumlaybeg.nimbletune.recognition

import com.gumlaybeg.nimbletune.utils.DebugLogManager
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.CRC32
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin Shazam acoustic fingerprint (.sig) generator.
 * Converts 16 kHz mono 16-bit PCM audio into Shazam's frequency-band peak constellation binary format.
 */
object ShazamSignatureGenerator {
    const val SAMPLE_RATE = 16000
    private const val FFT_SIZE = 2048
    private const val HOP_SIZE = 128
    private const val HALF_FFT = FFT_SIZE / 2 + 1 // 1025 bins
    private const val HISTORY_LENGTH = 256
    private const val PEAK_LAG = 45
    private const val REFERENCE_LAG = 48
    private const val FIRST_PEAK_BIN = 10
    private const val LAST_PEAK_BIN = 1014
    private const val MIN_PEAK_POWER = 1.0 / 64.0
    private const val REFINED_BIN_HZ_NUMERATOR = 125
    private const val REFINED_BIN_HZ_DENOMINATOR = 1024

    private val SPREAD_BACK_LAGS = intArrayOf(1, 3, 6)
    private val FREQUENCY_NEIGHBOUR_DISTANCES = intArrayOf(2, 3, 6, 9)
    private val TIME_NEIGHBOUR_DISTANCES = intArrayOf(4, 7, 14, 21, 28, 35, 42)
    private val ALL_TIME_LAGS = IntArray(TIME_NEIGHBOUR_DISTANCES.size * 2).also { lags ->
        TIME_NEIGHBOUR_DISTANCES.forEachIndexed { idx, distance ->
            lags[idx * 2] = REFERENCE_LAG - distance
            lags[idx * 2 + 1] = REFERENCE_LAG + distance
        }
    }

    // numpy.hanning(FRAME_LENGTH + 2)[1:-1]
    private val hanningWindow = DoubleArray(FFT_SIZE) { i ->
        val s = sin(PI * (i + 1).toDouble() / (FFT_SIZE + 1).toDouble())
        s * s
    }

    private val bitRev = IntArray(FFT_SIZE).also { table ->
        val bits = 11 // log2(2048)
        for (i in 0 until FFT_SIZE) {
            var rev = 0
            var x = i
            for (b in 0 until bits) {
                rev = (rev shl 1) or (x and 1)
                x = x ushr 1
            }
            table[i] = rev
        }
    }

    private val cosTable = DoubleArray(FFT_SIZE / 2) { i -> cos(-2.0 * PI * i / FFT_SIZE) }
    private val sinTable = DoubleArray(FFT_SIZE / 2) { i -> sin(-2.0 * PI * i / FFT_SIZE) }

    private data class FrequencyPeak(
        val frame: Int,
        val magnitude: Int,
        val refinedBin: Int,
    )

    private const val BAND_MARKER_BASE = 0x60030040
    private const val BAND_250_520 = 0
    private const val BAND_520_1450 = 1
    private const val BAND_1450_3500 = 2
    private const val BAND_3500_5500 = 3

    fun generateSignatureUri(samples: ShortArray): String? {
        val signatureBytes = generateSignatureBytes(samples) ?: return null
        val encoded = Base64.getEncoder().encodeToString(signatureBytes)
        return "data:audio/vnd.shazam.sig;base64,$encoded"
    }

    fun generateSignatureBytes(samples: ShortArray): ByteArray? {
        if (samples.size < FFT_SIZE + HOP_SIZE * 16) return null

        // Remove DC offset and gently boost quiet ambient microphone captures into Shazam's
        // log-magnitude peak range while leaving studio-level signals (rms >= 4200) untouched.
        var sum = 0.0
        for (s in samples) {
            sum += s.toDouble()
        }
        val mean = sum / samples.size

        var sumSq = 0.0
        var maxAbs = 1.0
        for (s in samples) {
            val centered = s.toDouble() - mean
            sumSq += centered * centered
            val absVal = abs(centered)
            if (absVal > maxAbs) maxAbs = absVal
        }
        val rms = sqrt(sumSq / samples.size)
        if (rms < 2.0) {
            DebugLogManager.logWarn("ShazamSig", "Captured audio too quiet (rms=${"%.1f".format(rms)}, samples=${samples.size})")
            return null
        }

        val targetRms = 4200.0
        val desiredGain = if (rms < targetRms) (targetRms / rms).coerceIn(1.0, 48.0) else 1.0
        val gain = min(desiredGain, 32000.0 / maxAbs)
        val normalized = DoubleArray(samples.size) { idx ->
            ((samples[idx].toDouble() - mean) * gain).coerceIn(-32767.0, 32767.0)
        }

        val ringSamples = DoubleArray(FFT_SIZE)
        val re = DoubleArray(FFT_SIZE)
        val im = DoubleArray(FFT_SIZE)
        val powerHistory = Array(HISTORY_LENGTH) { DoubleArray(HALF_FFT) }
        val spreadHistory = Array(HISTORY_LENGTH) { DoubleArray(HALF_FFT) }
        var historyCount = 0

        val bands = Array(4) { ArrayList<FrequencyPeak>(256) }
        val totalHops = normalized.size / HOP_SIZE

        for (hopIdx in 0 until totalHops) {
            val hopOffset = hopIdx * HOP_SIZE
            System.arraycopy(ringSamples, HOP_SIZE, ringSamples, 0, FFT_SIZE - HOP_SIZE)
            System.arraycopy(normalized, hopOffset, ringSamples, FFT_SIZE - HOP_SIZE, HOP_SIZE)

            for (i in 0 until FFT_SIZE) {
                re[i] = ringSamples[i] * hanningWindow[i]
                im[i] = 0.0
            }

            fft2048(re, im)

            val slot0 = historyCount % HISTORY_LENGTH
            val power = powerHistory[slot0]
            val spread = spreadHistory[slot0]
            for (k in 0 until HALF_FFT) {
                val pwr = (re[k] * re[k] + im[k] * im[k]) / 131072.0
                power[k] = max(pwr, 1e-10)
            }

            for (b in 0 until HALF_FFT - 2) {
                spread[b] = max(power[b], max(power[b + 1], power[b + 2]))
            }
            spread[HALF_FFT - 2] = power[HALF_FFT - 2]
            spread[HALF_FFT - 1] = power[HALF_FFT - 1]

            historyCount++

            for (lag in SPREAD_BACK_LAGS) {
                val slot = (historyCount + HISTORY_LENGTH - 1 - lag) % HISTORY_LENGTH
                val earlier = spreadHistory[slot]
                for (b in 0 until HALF_FFT) {
                    if (spread[b] > earlier[b]) {
                        earlier[b] = spread[b]
                    }
                }
            }

            if (historyCount > PEAK_LAG) {
                val frameIndex = historyCount - 1 - PEAK_LAG
                val candidate = powerHistory[(historyCount + HISTORY_LENGTH - 1 - PEAK_LAG) % HISTORY_LENGTH]
                val reference = spreadHistory[(historyCount + HISTORY_LENGTH - 1 - REFERENCE_LAG) % HISTORY_LENGTH]

                for (bin in FIRST_PEAK_BIN..LAST_PEAK_BIN) {
                    val p = candidate[bin]
                    val below = bin - 1
                    if (p < MIN_PEAK_POWER || p < reference[below]) continue

                    var beatsFreq = true
                    for (distance in FREQUENCY_NEIGHBOUR_DISTANCES) {
                        if (p <= reference[below - distance] || p <= reference[below + distance]) {
                            beatsFreq = false
                            break
                        }
                    }
                    if (!beatsFreq) continue

                    var beatsTime = true
                    for (lag in ALL_TIME_LAGS) {
                        val timeSlot = (historyCount + HISTORY_LENGTH - 1 - lag) % HISTORY_LENGTH
                        if (p <= spreadHistory[timeSlot][below]) {
                            beatsTime = false
                            break
                        }
                    }
                    if (!beatsTime) continue

                    val mag = logMagnitude(p)
                    val magBefore = logMagnitude(candidate[bin - 1])
                    val magAfter = logMagnitude(candidate[bin + 1])
                    val curvature = mag * 2.0 - magBefore - magAfter
                    if (curvature <= 0.0) continue

                    val vertexOffset = ((magAfter - magBefore) * 32.0 / curvature).toInt()
                    val refinedBin = (bin * 64 + vertexOffset) and 0xFFFF
                    val freqHz = (refinedBin * REFINED_BIN_HZ_NUMERATOR) / REFINED_BIN_HZ_DENOMINATOR

                    val bandIndex = when (freqHz) {
                        in 250..519 -> BAND_250_520
                        in 520..1449 -> BAND_520_1450
                        in 1450..3499 -> BAND_1450_3500
                        in 3500..5500 -> BAND_3500_5500
                        else -> continue
                    }

                    bands[bandIndex].add(
                        FrequencyPeak(
                            frame = frameIndex,
                            magnitude = mag.toInt() and 0xFFFF,
                            refinedBin = refinedBin,
                        )
                    )
                }
            }
        }

        val totalPeaks = bands.sumOf { it.size }
        DebugLogManager.logInfo(
            "ShazamSig",
            "Generated sig: samples=${samples.size}, rms=${"%.1f".format(rms)}, gain=${"%.2f".format(gain)}x, peaks=$totalPeaks"
        )
        if (totalPeaks < 8) return null

        val contentsStream = ByteArrayOutputStream(2048)
        for (bandIndex in bands.indices) {
            val peaks = bands[bandIndex]
            if (peaks.isEmpty()) continue
            val bandBuf = ByteArrayOutputStream(peaks.size * 6)
            var previousFrame = 0
            for (peak in peaks) {
                var delta = peak.frame - previousFrame
                if (delta < 0) continue
                if (delta >= 255) {
                    bandBuf.write(0xFF)
                    writeIntLE(bandBuf, peak.frame)
                    delta = 0
                }
                bandBuf.write(delta and 0xFF)
                writeShortLE(bandBuf, peak.magnitude)
                writeShortLE(bandBuf, peak.refinedBin)
                previousFrame = peak.frame
            }
            val rawBandBytes = bandBuf.toByteArray()
            writeIntLE(contentsStream, BAND_MARKER_BASE + bandIndex)
            writeIntLE(contentsStream, rawBandBytes.size)
            contentsStream.write(rawBandBytes)
            val pad = (4 - (rawBandBytes.size % 4)) % 4
            repeat(pad) { contentsStream.write(0) }
        }

        val bodyBytes = contentsStream.toByteArray()
        val bodyLength = bodyBytes.size + 8
        val totalSize = 48 + bodyLength
        val result = ByteArray(totalSize)

        // 48-byte RawSignatureHeader (Little-Endian)
        putIntLE(result, 0, 0xCAFE2580.toInt())
        // bytes 4..7 filled with CRC32 after writing payload
        putIntLE(result, 8, bodyLength)
        putIntLE(result, 12, 0x94119C00.toInt())
        // void1[3] at 16, 20, 24 stay 0
        putIntLE(result, 28, 3 shl 27) // 16000 Hz sample rate ID
        // void2[2] at 32, 36 stay 0
        putIntLE(result, 40, samples.size + SAMPLE_RATE * 24 / 100)
        putIntLE(result, 44, (15 shl 19) + 0x40000)

        // Chunk container header
        putIntLE(result, 48, 0x40000000)
        putIntLE(result, 52, bodyLength)
        System.arraycopy(bodyBytes, 0, result, 56, bodyBytes.size)

        val crc = CRC32()
        crc.update(result, 8, result.size - 8)
        putIntLE(result, 4, crc.value.toInt())

        return result
    }

    private fun logMagnitude(power: Double): Double =
        max(ln(power), 1.0 / 64.0) * 1477.3 + 6144.0

    private fun fft2048(re: DoubleArray, im: DoubleArray) {
        for (i in 0 until FFT_SIZE) {
            val j = bitRev[i]
            if (i < j) {
                val tr = re[i]
                val ti = im[i]
                re[i] = re[j]
                im[i] = im[j]
                re[j] = tr
                im[j] = ti
            }
        }

        var len = 2
        while (len <= FFT_SIZE) {
            val halfLen = len ushr 1
            val tableStep = FFT_SIZE / len
            var i = 0
            while (i < FFT_SIZE) {
                var k = 0
                var tableIdx = 0
                while (k < halfLen) {
                    val wr = cosTable[tableIdx]
                    val wi = sinTable[tableIdx]
                    val evenIdx = i + k
                    val oddIdx = evenIdx + halfLen
                    val tRe = wr * re[oddIdx] - wi * im[oddIdx]
                    val tIm = wr * im[oddIdx] + wi * re[oddIdx]
                    re[oddIdx] = re[evenIdx] - tRe
                    im[oddIdx] = im[evenIdx] - tIm
                    re[evenIdx] += tRe
                    im[evenIdx] += tIm
                    k++
                    tableIdx += tableStep
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun writeIntLE(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 24) and 0xFF)
    }

    private fun writeShortLE(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }

    private fun putIntLE(dst: ByteArray, offset: Int, value: Int) {
        dst[offset] = (value and 0xFF).toByte()
        dst[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        dst[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        dst[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }
}
