package com.gumlaybeg.nimbletune.recognition

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class HumNote(
    val midi: Int,
    val startMs: Int,
    val durationMs: Int,
    val ioiMs: Int,
)

data class HumMelodyQuery(
    val notes: List<HumNote>,
    val intervals: List<Int>,
    val ioiRatios: List<Float>,
    val parsons: String,
    val noteNames: List<String>,
)

data class MelodyHook(
    val title: String,
    val artist: String,
    val intervals: List<Int>,
    val rhythmWeights: List<Float> = emptyList(),
)

data class HumMatchCandidate(
    val title: String,
    val artist: String,
    val score: Float,
)

/**
 * Pure-Kotlin Query-By-Humming (QBH) melody extractor and key-invariant subsequence DTW matcher.
 */
object HumMelodyRecognizer {

    private const val FRAME_SIZE = 2048
    private const val HOP_SIZE = 512

    fun extractMelody(
        samples: ShortArray,
        sampleRate: Int = 16000,
    ): HumMelodyQuery {
        if (samples.size < FRAME_SIZE) {
            return HumMelodyQuery(emptyList(), emptyList(), emptyList(), "", emptyList())
        }

        val frameMidis = ArrayList<Int?>()
        var pos = 0
        while (pos + FRAME_SIZE <= samples.size) {
            val pitch = PitchDetector.analyze(
                samples = samples,
                offset = pos,
                length = FRAME_SIZE,
                sampleRate = sampleRate,
                minRms = 0.008f,
                minConfidence = 0.60f,
            )
            frameMidis.add(pitch.midiNote)
            pos += HOP_SIZE
        }

        val voicedValues = frameMidis.filterNotNull()
        if (voicedValues.size < 4) {
            return HumMelodyQuery(emptyList(), emptyList(), emptyList(), "", emptyList())
        }

        // Median vocal register used for octave-jump normalization
        val sortedVoiced = voicedValues.sorted()
        val medianRegister = sortedVoiced[sortedVoiced.size / 2]

        val normalizedFrames = frameMidis.map { rawMidi ->
            if (rawMidi == null) null
            else {
                var m = rawMidi
                while (m - medianRegister > 8) m -= 12
                while (medianRegister - m > 8) m += 12
                m
            }
        }

        // 5-frame median filter on voiced neighborhoods to eliminate single-frame octave/glottal glitches
        val smoothedFrames = normalizedFrames.indices.map { idx ->
            val center = normalizedFrames[idx] ?: return@map null
            val neighborhood = ArrayList<Int>(5)
            for (k in max(0, idx - 2)..min(normalizedFrames.lastIndex, idx + 2)) {
                normalizedFrames[k]?.let { neighborhood.add(it) }
            }
            if (neighborhood.size < 2) null
            else {
                neighborhood.sort()
                val med = neighborhood[neighborhood.size / 2]
                if (abs(center - med) <= 1) center else med
            }
        }

        val hopMs = (HOP_SIZE * 1000f / sampleRate)
        val rawSegments = ArrayList<Pair<Int, Int>>() // (midi, frameStart) to durationFrames via separate list
        val segStart = ArrayList<Int>()
        val segFrames = ArrayList<Int>()

        var curMidi: Int? = null
        var curStart = 0
        var curCount = 0
        var unvoicedRun = 0

        for (i in smoothedFrames.indices) {
            val m = smoothedFrames[i]
            if (m == null) {
                unvoicedRun++
                if (curMidi != null && unvoicedRun >= 3) {
                    if (curCount >= 2) {
                        rawSegments.add(curMidi to curStart)
                        segStart.add(curStart)
                        segFrames.add(curCount)
                    }
                    curMidi = null
                    curCount = 0
                }
            } else {
                unvoicedRun = 0
                val prev = curMidi
                if (prev == null) {
                    curMidi = m
                    curStart = i
                    curCount = 1
                } else if (abs(m - prev) <= 1) {
                    // Vibrato / slight bend within same note; keep anchor if dominant
                    curCount++
                } else {
                    // Wait for next frame confirmation if available to avoid transient portamento frame
                    val nextSameOrClose = i + 1 < smoothedFrames.size &&
                        smoothedFrames[i + 1]?.let { abs(it - m) <= 1 } == true
                    if (nextSameOrClose || curCount >= 3) {
                        if (curCount >= 2) {
                            rawSegments.add(prev to curStart)
                            segStart.add(curStart)
                            segFrames.add(curCount)
                        }
                        curMidi = m
                        curStart = i
                        curCount = 1
                    } else {
                        curCount++
                    }
                }
            }
        }
        if (curMidi != null && curCount >= 2) {
            rawSegments.add(curMidi to curStart)
            segStart.add(curStart)
            segFrames.add(curCount)
        }

        if (rawSegments.isEmpty()) {
            return HumMelodyQuery(emptyList(), emptyList(), emptyList(), "", emptyList())
        }

        // Collapse consecutive identical notes separated only by brief breath pauses <= 140ms
        val notes = ArrayList<HumNote>()
        for (i in rawSegments.indices) {
            val midi = rawSegments[i].first
            val startMs = (segStart[i] * hopMs).roundToInt()
            val durMs = (segFrames[i] * hopMs).roundToInt()
            val prev = notes.lastOrNull()
            if (prev != null && prev.midi == midi && (startMs - (prev.startMs + prev.durationMs)) <= 140) {
                val mergedDur = (startMs + durMs) - prev.startMs
                notes[notes.lastIndex] = prev.copy(durationMs = mergedDur)
            } else {
                notes.add(HumNote(midi = midi, startMs = startMs, durationMs = durMs, ioiMs = durMs))
            }
        }

        // Populate inter-onset intervals (IOI)
        val finalizedNotes = notes.mapIndexed { idx, note ->
            val ioi = if (idx < notes.lastIndex) {
                (notes[idx + 1].startMs - note.startMs).coerceAtLeast(note.durationMs)
            } else {
                note.durationMs
            }
            note.copy(ioiMs = ioi)
        }

        val intervals = ArrayList<Int>(max(0, finalizedNotes.size - 1))
        val parsonsBuilder = StringBuilder("*")
        for (i in 0 until finalizedNotes.lastIndex) {
            val delta = (finalizedNotes[i + 1].midi - finalizedNotes[i].midi).coerceIn(-12, 12)
            intervals.add(delta)
            parsonsBuilder.append(
                when {
                    delta > 0 -> 'U'
                    delta < 0 -> 'D'
                    else -> 'R'
                }
            )
        }

        val sortedIoi = finalizedNotes.map { it.ioiMs }.sorted()
        val medianIoi = sortedIoi.getOrElse(sortedIoi.size / 2) { 350 }.coerceAtLeast(120).toFloat()
        val ioiRatios = finalizedNotes.dropLast(1).map { (it.ioiMs / medianIoi).coerceIn(0.35f, 3.0f) }

        return HumMelodyQuery(
            notes = finalizedNotes,
            intervals = intervals,
            ioiRatios = ioiRatios,
            parsons = parsonsBuilder.toString(),
            noteNames = finalizedNotes.map { PitchDetector.noteNameForMidi(it.midi) },
        )
    }

    /**
     * Builds a synthetic [HumMelodyQuery] directly from note MIDI numbers (useful for testing & direct contour matching).
     */
    fun queryFromMidiSequence(
        midiNotes: List<Int>,
        durationsMs: List<Int> = List(midiNotes.size) { 350 },
    ): HumMelodyQuery {
        if (midiNotes.isEmpty()) return HumMelodyQuery(emptyList(), emptyList(), emptyList(), "", emptyList())
        var timeMs = 0
        val notes = midiNotes.mapIndexed { idx, m ->
            val dur = durationsMs.getOrElse(idx) { 350 }.coerceAtLeast(80)
            val note = HumNote(midi = m, startMs = timeMs, durationMs = dur, ioiMs = dur)
            timeMs += dur
            note
        }
        val intervals = (0 until notes.lastIndex).map { (notes[it + 1].midi - notes[it].midi).coerceIn(-12, 12) }
        val parsons = buildString {
            append('*')
            intervals.forEach { d -> append(when { d > 0 -> 'U'; d < 0 -> 'D'; else -> 'R' }) }
        }
        val medianIoi = durationsMs.sorted().getOrElse(durationsMs.size / 2) { 350 }.coerceAtLeast(120).toFloat()
        val ratios = notes.dropLast(1).map { (it.ioiMs / medianIoi).coerceIn(0.35f, 3.0f) }
        return HumMelodyQuery(notes, intervals, ratios, parsons, notes.map { PitchDetector.noteNameForMidi(it.midi) })
    }

    fun matchMelody(
        query: HumMelodyQuery,
        maxResults: Int = 6,
    ): List<HumMatchCandidate> {
        val qIntervals = query.intervals
        // Require at least 4 intervals and >= 2 pitch changes so flat noise/breath never false-matches
        if (qIntervals.size < 4 || qIntervals.count { it != 0 } < 2) {
            return emptyList()
        }

        val candidates = CURATED_MELODY_HOOKS.mapNotNull { hook ->
            val score = scoreIntervalAlignment(
                queryIntervals = qIntervals,
                queryRhythm = query.ioiRatios,
                refIntervals = hook.intervals,
                refRhythm = hook.rhythmWeights,
            )
            if (score >= 0.44f) {
                HumMatchCandidate(title = hook.title, artist = hook.artist, score = score)
            } else {
                null
            }
        }

        return candidates
            .sortedByDescending { it.score }
            .distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}" }
            .take(maxResults)
    }

    /**
     * Subsequence Dynamic Time Warping (DTW) comparing hummed semitone intervals against a reference hook.
     * Supports starting anywhere inside the reference hook and tolerates +/- 1 semitone singing variance
     * plus slight insertions/merges (tempo variations).
     */
    internal fun scoreIntervalAlignment(
        queryIntervals: List<Int>,
        queryRhythm: List<Float>,
        refIntervals: List<Int>,
        refRhythm: List<Float>,
    ): Float {
        val m = queryIntervals.size
        val n = refIntervals.size
        if (m < 4 || n < 4) return 0f

        val bestScoreForward = runSubsequenceDtw(queryIntervals, queryRhythm, refIntervals, refRhythm)
        // Also check when reference is longer/shorter and query captures an excerpt of >= 60% of the hook
        val scoreReverse = if (m > n + 2) {
            runSubsequenceDtw(refIntervals, refRhythm, queryIntervals, queryRhythm)
        } else {
            0f
        }
        return max(bestScoreForward, scoreReverse)
    }

    private fun runSubsequenceDtw(
        pattern: List<Int>,
        patternRhythm: List<Float>,
        reference: List<Int>,
        referenceRhythm: List<Float>,
    ): Float {
        val m = pattern.size
        val n = reference.size
        val inf = 1e6f

        // Normalize reference rhythm weights relative to their median
        val refMed = if (referenceRhythm.isNotEmpty()) {
            referenceRhythm.sorted()[referenceRhythm.size / 2].coerceAtLeast(0.5f)
        } else 1f

        val dp = Array(m + 1) { FloatArray(n + 1) { inf } }
        // Subsequence start: free starting position along reference (row 0 = 0 cost)
        for (j in 0..n) {
            dp[0][j] = 0f
        }

        for (i in 1..m) {
            val qInt = pattern[i - 1]
            val qR = patternRhythm.getOrElse(i - 1) { 1f }.coerceIn(0.35f, 3.0f)
            for (j in 1..n) {
                val rInt = reference[j - 1]
                val diff = abs(qInt - rInt)

                val pitchCost = when {
                    diff == 0 -> 0.0f
                    diff == 1 -> 0.45f
                    diff == 2 -> 1.45f
                    // Same contour sign bonus helps forgiving slightly off-pitch intervals
                    (qInt > 0 && rInt > 0) || (qInt < 0 && rInt < 0) -> 1.2f + (diff - 2) * 0.6f
                    else -> 2.1f + diff * 0.7f
                }

                val rhythmCost = if (referenceRhythm.size == reference.size && patternRhythm.size == pattern.size) {
                    val rR = (referenceRhythm[j - 1] / refMed).coerceIn(0.35f, 3.0f)
                    abs(ln((qR / rR).toDouble())).toFloat() * 0.45f
                } else 0f

                val stepCost = pitchCost + rhythmCost

                val diag = dp[i - 1][j - 1] + stepCost
                // Insertion in hum (breath / vibrato split note) or deletion in hum (merged repeated note)
                val insertCost = dp[i - 1][j] + if (qInt == 0) 0.55f else 1.45f
                val deleteCost = dp[i][j - 1] + if (rInt == 0) 0.55f else 1.45f

                dp[i][j] = min(diag, min(insertCost, deleteCost))
            }
        }

        var minTotalCost = inf
        for (j in 1..n) {
            if (dp[m][j] < minTotalCost) {
                minTotalCost = dp[m][j]
            }
        }

        val avgCost = minTotalCost / m.toFloat()
        // Coverage bonus: longer clean matches score slightly higher than short 4-note coincidences
        val lengthConfidence = (min(m, 10) / 10f) * 0.08f
        val rawSimilarity = (1f - (avgCost / 2.25f)).coerceIn(0f, 1f)
        return (rawSimilarity * 0.92f + lengthConfidence * rawSimilarity).coerceIn(0f, 1f)
    }

    /**
     * Curated iconic song hook intervals (in semitones) + relative beat weights.
     * Key-invariant: works regardless of what pitch/octave the user hums in.
     */
    internal val CURATED_MELODY_HOOKS: List<MelodyHook> = listOf(
        // Michael Jackson
        MelodyHook(
            "Billie Jean",
            "Michael Jackson",
            // Bass/vocal hook: F#-C#-E-F#-E-C#-B-C# ("Billie Jean is not my lover...")
            listOf(0, -1, -2, 2, -2, -2, -1, 0, -2, 2, 1, -1, -2, 0),
        ),
        MelodyHook(
            "Beat It",
            "Michael Jackson",
            listOf(3, 4, 5, -2, -2, -2, 0, -1, -2, 3, 4, 5, -2, -2, -2),
        ),
        MelodyHook(
            "Smooth Criminal",
            "Michael Jackson",
            listOf(0, 0, -2, 2, 0, 2, 1, -1, -2, 0, -2, 2, 0, -3),
        ),

        // Queen / Classic Rock
        MelodyHook(
            "Bohemian Rhapsody",
            "Queen",
            // "Is this the real life, is this just fantasy..."
            listOf(0, 0, -2, 2, 0, 0, 0, -2, 2, 0, -5, 5, -2, -2),
        ),
        MelodyHook(
            "We Will Rock You",
            "Queen",
            listOf(-2, -2, -2, 3, 2, 0, 0, -2, 2, 0, 3, -3, -2),
        ),
        MelodyHook(
            "Another One Bites the Dust",
            "Queen",
            listOf(0, 0, 0, 0, 0, 3, -3, 2, 0, 0, 0, 0, 3, -3, 2),
        ),
        MelodyHook(
            "Seven Nation Army",
            "The White Stripes",
            // Iconic riff: E-E-G-E-D-C-B
            listOf(0, 3, -3, -2, -2, -1, 0, 3, -3, -2, -2, 2, -2, -1),
        ),
        MelodyHook(
            "Smells Like Teen Spirit",
            "Nirvana",
            // "With the lights out, it's less dangerous..."
            listOf(0, 0, 5, -5, 0, 3, 2, -2, -3, 0, 5, -5),
        ),
        MelodyHook(
            "Sweet Child O' Mine",
            "Guns N' Roses",
            listOf(12, -5, -2, -1, 12, -1, -1, -2, -5, 12, -5, -2),
        ),
        MelodyHook(
            "Mr. Brightside",
            "The Killers",
            listOf(0, 2, 2, -4, 0, 2, 2, -4, 0, -1, -2, -2, 2, 2),
        ),
        MelodyHook(
            "Smoke on the Water",
            "Deep Purple",
            listOf(3, 2, -5, 3, 3, -1, -5, 3, 2, -2, -3),
        ),
        MelodyHook(
            "Hotel California",
            "Eagles",
            listOf(0, 2, 1, -1, -2, -2, 0, 2, 1, -1, -2, 0, -3),
        ),
        MelodyHook(
            "Eye of the Tiger",
            "Survivor",
            listOf(0, 0, -2, 2, 0, -2, 2, 0, -4, 0, 0, -2, 2),
        ),
        MelodyHook(
            "Africa",
            "Toto",
            listOf(0, 0, -2, -1, 3, -2, 2, 0, -2, -2, 0, 4, -2),
        ),
        MelodyHook(
            "Take On Me",
            "a-ha",
            // A-A-F#-D-D-E-E-E-G#-G#-A-B-A-A-A-E-D-F#
            listOf(0, -3, -4, 0, 2, 0, 0, 4, 0, 1, 2, -2, 0, 0, -7, -2, 4),
        ),
        MelodyHook(
            "Never Gonna Give You Up",
            "Rick Astley",
            // "Never gonna give you up..."
            listOf(2, 3, -3, 7, 0, -2, -5, 2, 3, -3, 5, 0, -2, -1, -2),
        ),

        // Pop / Modern Hits
        MelodyHook(
            "Shape of You",
            "Ed Sheeran",
            // Marimba riff: C#-E-C#-C#-E-C#-C#-E-C#-D#-C#-B
            listOf(3, -3, 0, 3, -3, 0, 3, -3, 2, -2, -2, 2, 3, -3),
        ),
        MelodyHook(
            "Blinding Lights",
            "The Weeknd",
            // Synth hook: F-F-Eb-F-G-C-Eb-F-F-Eb-F-G-C-Eb
            listOf(0, -2, 2, 2, -7, 3, 2, 0, -2, 2, 2, -7, 3),
        ),
        MelodyHook(
            "Starboy",
            "The Weeknd",
            listOf(0, 0, -2, 2, 0, -2, -2, 0, 0, 2, 2, 0, -4),
        ),
        MelodyHook(
            "Save Your Tears",
            "The Weeknd",
            listOf(0, 0, 4, 3, -2, -2, -1, -2, 0, 4, 3, -2, -3),
        ),
        MelodyHook(
            "As It Was",
            "Harry Styles",
            listOf(0, 2, 2, -2, 0, -2, -3, 0, 2, 2, -2, 0, 3),
        ),
        MelodyHook(
            "Bad Guy",
            "Billie Eilish",
            // Bassline: G-G-Bb-G-C-G-Bb-F#-F#-A-F#-B-F#-A
            listOf(0, 3, -3, 5, -5, 3, -4, 0, 3, -3, 5, -5, 3),
        ),
        MelodyHook(
            "Birds of a Feather",
            "Billie Eilish",
            listOf(2, 2, 1, -3, 0, 2, 2, 1, -5, 0, 2, 3, -2),
        ),
        MelodyHook(
            "Espresso",
            "Sabrina Carpenter",
            listOf(0, 0, -2, 2, 0, 3, -3, -2, 2, 0, 0, -3, 3),
        ),
        MelodyHook(
            "APT.",
            "ROSÉ & Bruno Mars",
            listOf(0, 0, 0, -3, 3, 0, 0, -3, 3, 0, 2, -2, -3),
        ),
        MelodyHook(
            "Die With A Smile",
            "Lady Gaga & Bruno Mars",
            listOf(4, 3, -2, -2, -1, 0, -2, 2, 2, -4, 4, 3, -2),
        ),
        MelodyHook(
            "Levitating",
            "Dua Lipa",
            listOf(0, 0, 3, -3, -2, 0, 0, 3, 2, -2, -3, 0, 3),
        ),
        MelodyHook(
            "Don't Start Now",
            "Dua Lipa",
            listOf(0, 3, -3, 0, 5, -2, -3, 0, -2, 2, 3, -5),
        ),
        MelodyHook(
            "Uptown Funk",
            "Mark Ronson ft. Bruno Mars",
            listOf(0, 0, 3, -3, 5, -2, -3, 0, 0, 3, -3, 5),
        ),
        MelodyHook(
            "Happy",
            "Pharrell Williams",
            listOf(0, 3, -3, 5, -5, 3, 2, -2, -3, 0, 3, -3),
        ),
        MelodyHook(
            "Despacito",
            "Luis Fonsi",
            // D-C#-B-F#-F#-F#-F#-B-B-B-B-A-G
            listOf(-1, -2, -5, 0, 0, 0, 5, 0, 0, 0, -2, -2, -2, 0, 2),
        ),
        MelodyHook(
            "Havana",
            "Camila Cabello",
            listOf(0, 1, 2, 1, -1, -2, -1, 0, 1, 2, 1, -1, -3),
        ),
        MelodyHook(
            "Flowers",
            "Miley Cyrus",
            listOf(2, 2, -2, -2, 2, 2, 3, -2, -3, -2, 0, 2, 2),
        ),
        MelodyHook(
            "Cruel Summer",
            "Taylor Swift",
            listOf(0, 2, 2, -2, 0, 4, -2, -2, 0, -2, 2, 2, -4),
        ),
        MelodyHook(
            "Shake It Off",
            "Taylor Swift",
            listOf(2, 2, 0, -2, -2, 2, 2, 0, 3, -3, -2, 2, 0),
        ),
        MelodyHook(
            "Anti-Hero",
            "Taylor Swift",
            listOf(0, 0, -2, 2, 3, -3, -2, 0, 0, -2, 2, 3),
        ),
        MelodyHook(
            "Rolling in the Deep",
            "Adele",
            listOf(0, 3, -3, 0, 3, -3, -2, 2, 0, -3, 3, -3, -2),
        ),
        MelodyHook(
            "Someone Like You",
            "Adele",
            listOf(4, 3, -3, -4, 4, 3, -3, -4, 4, 5, -5, -4),
        ),
        MelodyHook(
            "Believer",
            "Imagine Dragons",
            listOf(0, 0, 3, -3, -1, 1, 0, 0, 3, -3, 5, -2),
        ),
        MelodyHook(
            "Counting Stars",
            "OneRepublic",
            listOf(0, 3, 2, -2, -3, 0, 3, 2, 2, -2, -2, -3),
        ),
        MelodyHook(
            "Viva La Vida",
            "Coldplay",
            listOf(0, 0, -2, 2, 0, 0, -2, -3, 0, 0, 3, -3, -2),
        ),
        MelodyHook(
            "Clocks",
            "Coldplay",
            // Eb-Bb-G repeating arpeggio
            listOf(-5, -3, 8, -5, -3, 8, -5, -4, 9, -5, -4),
        ),
        MelodyHook(
            "Numb",
            "Linkin Park",
            listOf(3, 5, -2, -6, 3, 5, 2, -4, -3, 3, 5, -2),
        ),
        MelodyHook(
            "In the End",
            "Linkin Park",
            // Piano riff: D#-A#-A#-F#-F-F-F-F#
            listOf(7, 0, -4, -1, 0, 0, 0, 1, -1, -7, 7, 0, -4, -1),
        ),
        MelodyHook(
            "Faded",
            "Alan Walker",
            listOf(0, 0, 4, 5, 0, 0, -2, -3, 0, 0, -2, -3, 0, -2),
        ),
        MelodyHook(
            "Closer",
            "The Chainsmokers ft. Halsey",
            listOf(0, 2, 2, 0, -2, -2, 0, 2, 2, 0, -2, -3),
        ),
        MelodyHook(
            "Wake Me Up",
            "Avicii",
            listOf(3, 2, -2, -3, 0, 3, 2, -2, -3, -2, 2, 3),
        ),
        MelodyHook(
            "Get Lucky",
            "Daft Punk",
            listOf(0, 3, 2, -2, -3, 2, 0, 3, -3, -2, 2, 0),
        ),
        MelodyHook(
            "Around the World",
            "Daft Punk",
            listOf(2, 1, -1, -2, 5, -2, -3, 2, 1, -1, -2),
        ),
        MelodyHook(
            "Poker Face",
            "Lady Gaga",
            listOf(0, 0, -2, 2, 0, 0, -5, 0, 0, -2, 2, 0, -5),
        ),
        MelodyHook(
            "Bad Romance",
            "Lady Gaga",
            // "Rah rah ah-ah-ah, roma roma-ma..."
            listOf(0, 1, -1, 0, 3, -3, 0, 1, -1, -2, 2, 0, 1),
        ),
        MelodyHook(
            "Call Me Maybe",
            "Carly Rae Jepsen",
            listOf(0, 0, 2, -2, 0, 5, -5, 0, 0, 2, -2, 4, -2),
        ),
        MelodyHook(
            "Perfect",
            "Ed Sheeran",
            listOf(0, 2, 2, 3, 0, -2, -1, -2, 0, -2, 2, 2, 3),
        ),
        MelodyHook(
            "All of Me",
            "John Legend",
            listOf(0, 3, -3, 0, -2, 2, 3, -3, -2, 2, 3, -5),
        ),
        MelodyHook(
            "Stay With Me",
            "Sam Smith",
            listOf(-3, -2, 0, 2, 3, -3, -2, 0, 2, 3, -5),
        ),
        MelodyHook(
            "Dance Monkey",
            "Tones and I",
            listOf(0, 3, -3, 0, 3, -3, -2, 0, 2, 3, -3, 0),
        ),
        MelodyHook(
            "Heat Waves",
            "Glass Animals",
            listOf(0, 3, -3, -2, 2, 0, 3, -3, -2, 0, -3, 5),
        ),
        MelodyHook(
            "Stay",
            "The Kid LAROI & Justin Bieber",
            listOf(0, 2, -2, -2, 2, 3, -3, -2, 0, 2, 2, -4),
        ),
        MelodyHook(
            "Peaches",
            "Justin Bieber",
            listOf(2, 2, 1, -1, -2, 0, -2, 2, 2, 1, -3, -2),
        ),

        // Hip-Hop / R&B
        MelodyHook(
            "Lose Yourself",
            "Eminem",
            listOf(0, 1, -1, 0, 1, -1, 0, 3, -3, 0, 1, -1),
        ),
        MelodyHook(
            "Still D.R.E.",
            "Dr. Dre ft. Snoop Dogg",
            listOf(0, 0, -1, 1, 0, 0, -1, 1, -4, 4, -1, 1),
        ),
        MelodyHook(
            "God's Plan",
            "Drake",
            listOf(0, -2, 2, 3, -3, -2, 0, -2, 2, 3, -5),
        ),
        MelodyHook(
            "HUMBLE.",
            "Kendrick Lamar",
            listOf(0, 1, -1, 0, 1, -1, 0, -5, 5, 1, -1, 0),
        ),
        MelodyHook(
            "Not Like Us",
            "Kendrick Lamar",
            listOf(0, 3, -3, 0, 1, -1, 0, 3, -3, -2, 2, 0),
        ),
        MelodyHook(
            "Kill Bill",
            "SZA",
            listOf(2, 2, -2, -2, 4, 3, -3, -2, -2, 2, 2),
        ),

        // K-Pop & J-Pop / Anime
        MelodyHook(
            "Gangnam Style",
            "PSY",
            listOf(0, 0, 0, 0, 3, -3, 0, 0, 3, -3, 0, 5, -5),
        ),
        MelodyHook(
            "Dynamite",
            "BTS",
            listOf(0, 3, -3, 5, -2, -3, 0, 3, -3, 5, -5),
        ),
        MelodyHook(
            "How You Like That",
            "BLACKPINK",
            listOf(0, 1, -1, 0, 3, -3, 1, -1, 0, 4, -4),
        ),
        MelodyHook(
            "Idol",
            "YOASOBI",
            listOf(0, 3, 2, 2, -2, -2, 4, -2, -2, -3, 5, -2),
        ),
        MelodyHook(
            "Bling-Bang-Bang-Born",
            "Creepy Nuts",
            listOf(0, 3, 2, -2, -3, 0, 3, 2, -2, 4, -4, -3),
        ),
        MelodyHook(
            "Gurenge",
            "LiSA",
            listOf(2, 3, 2, -2, -3, 0, 2, 3, -5, 2, 3, 2),
        ),
        MelodyHook(
            "A Cruel Angel's Thesis",
            "Yoko Takahashi",
            // C-Eb-F-Eb-F-F-F-Bb-Ab-G-F-G-G-Bb-C-F-Eb-D-D-C-D-G
            listOf(3, 2, -2, 2, 0, 0, 5, -2, -1, -2, 2, 0, 3, 2, -7, -2, -1, 0, -2, 2, 5),
        ),

        // Timeless Classics & Iconic Riffs/Themes
        MelodyHook(
            "Hey Jude",
            "The Beatles",
            listOf(-3, 0, 3, 2, -7, 2, 2, 1, -1, -2, -2, 0, -2, -1, -2),
        ),
        MelodyHook(
            "Yesterday",
            "The Beatles",
            listOf(-2, 0, 4, 2, 2, 1, 2, 2, -2, -2, 0, -2, -2, 2),
        ),
        MelodyHook(
            "Let It Be",
            "The Beatles",
            listOf(0, 0, 2, -5, 3, 2, 2, 0, 2, -2, -2, 2, -2),
        ),
        MelodyHook(
            "Für Elise",
            "Ludwig van Beethoven",
            // E-D#-E-D#-E-B-D-C-A
            listOf(-1, 1, -1, 1, -5, 3, -2, -3, -9, 4, 3, 4, -1, -11),
        ),
        MelodyHook(
            "Megalovania",
            "Toby Fox",
            // D-D-D5-A-Ab-G-F-D-F-G
            listOf(0, 12, -5, -1, -1, -2, -3, 3, 2, -2, 2, -2, -2),
        ),
        MelodyHook(
            "Happy Birthday to You",
            "Traditional",
            // C-C-D-C-F-E, C-C-D-C-G-F
            listOf(0, 2, -2, 5, -1, -4, 0, 2, -2, 7, -2, -5, 0, 12, -3, -4, -1, -2),
        ),
        MelodyHook(
            "Twinkle Twinkle Little Star",
            "Traditional",
            // C-C-G-G-A-A-G, F-F-E-E-D-D-C
            listOf(0, 7, 0, 2, 0, -2, -2, 0, -1, 0, -2, 0, -2),
        ),
    )
}
