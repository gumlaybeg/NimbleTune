package com.gumlaybeg.nimbletune.viewmodels

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.speech.SpeechRecognizer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gumlaybeg.nimbletune.recognition.MusicRecognitionService
import com.gumlaybeg.nimbletune.recognition.PitchDetector
import com.gumlaybeg.nimbletune.recognition.RecognizedTrack
import com.gumlaybeg.nimbletune.recognition.ShazamSignatureGenerator
import com.gumlaybeg.nimbletune.utils.DebugLogManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class MusicRecognitionMode {
    MATCH_AUDIO,
    SING,
    HUM,
}

enum class RecognitionPhase {
    IDLE,
    LISTENING,
    IDENTIFYING,
    SUCCESS,
    NO_MATCH,
    ERROR,
}

data class MusicRecognitionUiState(
    val mode: MusicRecognitionMode = MusicRecognitionMode.MATCH_AUDIO,
    val phase: RecognitionPhase = RecognitionPhase.IDLE,
    val audioLevel: Float = 0f,
    val detectedNote: String? = null,
    val detectedFreqHz: Float? = null,
    val noteHistory: List<String> = emptyList(),
    val humContour: String = "",
    val heardLyrics: String = "",
    val editableLyricsQuery: String = "",
    val humHintQuery: String = "",
    val elapsedSeconds: Int = 0,
    val primaryMatch: RecognizedTrack? = null,
    val otherMatches: List<RecognizedTrack> = emptyList(),
    val recentDiscoveries: List<RecognizedTrack> = emptyList(),
    val errorMessage: String? = null,
)

@HiltViewModel
class MusicRecognitionViewModel @Inject constructor(
    private val recognitionService: MusicRecognitionService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MusicRecognitionUiState())
    val uiState: StateFlow<MusicRecognitionUiState> = _uiState.asStateFlow()

    private var recordingJob: Job? = null
    private var lookupJob: Job? = null
    private var inFlightAttemptJob: Job? = null

    fun selectMode(mode: MusicRecognitionMode) {
        if (_uiState.value.mode == mode) return
        stopListening()
        _uiState.update {
            it.copy(
                mode = mode,
                phase = RecognitionPhase.IDLE,
                audioLevel = 0f,
                detectedNote = null,
                detectedFreqHz = null,
                noteHistory = emptyList(),
                humContour = "",
                heardLyrics = "",
                elapsedSeconds = 0,
                primaryMatch = null,
                otherMatches = emptyList(),
                errorMessage = null,
            )
        }
    }

    fun onEditableLyricsChange(value: String) {
        _uiState.update { it.copy(editableLyricsQuery = value) }
    }

    fun onHumHintChange(value: String) {
        _uiState.update { it.copy(humHintQuery = value) }
    }

    @SuppressLint("MissingPermission")
    private fun openBestAudioRecorder(sampleRate: Int, bufferBytes: Int): Pair<AudioRecord, Int>? {
        val sources = buildList {
            // Prefer AGC/speech-tuned or standard microphone first; UNPROCESSED is raw unamplified ADC on many devices.
            add(MediaRecorder.AudioSource.VOICE_RECOGNITION)
            add(MediaRecorder.AudioSource.MIC)
            add(MediaRecorder.AudioSource.DEFAULT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                add(MediaRecorder.AudioSource.UNPROCESSED)
            }
        }
        for (source in sources) {
            try {
                val rec = AudioRecord(
                    source,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes,
                )
                if (rec.state == AudioRecord.STATE_INITIALIZED) {
                    DebugLogManager.logInfo("MusicRecognition", "Opened AudioRecord with source=$source (buf=$bufferBytes)")
                    return rec to source
                }
                rec.release()
            } catch (e: Exception) {
                DebugLogManager.logWarn("MusicRecognition", "AudioSource $source failed: ${e.message}")
            }
        }
        return null
    }

    fun startAudioCaptureForShazam() {
        startCapturePipeline(isHumMode = false)
    }

    fun startHumSession() {
        startCapturePipeline(isHumMode = true)
    }

    @SuppressLint("MissingPermission")
    private fun startCapturePipeline(isHumMode: Boolean) {
        stopListening()
        _uiState.update {
            it.copy(
                phase = RecognitionPhase.LISTENING,
                audioLevel = 0f,
                detectedNote = null,
                detectedFreqHz = null,
                noteHistory = emptyList(),
                humContour = "",
                heardLyrics = "",
                elapsedSeconds = 0,
                primaryMatch = null,
                otherMatches = emptyList(),
                errorMessage = null,
            )
        }

        recordingJob = viewModelScope.launch(Dispatchers.IO) {
            val sampleRate = ShazamSignatureGenerator.SAMPLE_RATE
            val minBuffer = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)

            val recorderPair = openBestAudioRecorder(sampleRate, minBuffer * 4)
            if (recorderPair == null) {
                val msg = "Microphone initialization failed"
                DebugLogManager.logError("MusicRecognition", msg)
                _uiState.update {
                    it.copy(
                        phase = RecognitionPhase.ERROR,
                        audioLevel = 0f,
                        errorMessage = msg,
                    )
                }
                return@launch
            }
            val (recorder, _) = recorderPair

            val maxSamples = sampleRate * 12
            val captured = ShortArray(maxSamples)
            val chunk = ShortArray(1024)
            var totalRead = 0
            val checkpoints = if (isHumMode) {
                intArrayOf(sampleRate * 4, sampleRate * 8)
            } else {
                intArrayOf(sampleRate * 3, sampleRate * 6, sampleRate * 9)
            }
            var nextCheckpoint = 0
            val matchFound = AtomicBoolean(false)
            val lastAttemptError = AtomicReference<Throwable?>(null)
            var lastStableMidi: Int? = null
            val contourBuilder = StringBuilder()

            try {
                recorder.startRecording()
                while (isActive && totalRead < maxSamples && !matchFound.get()) {
                    val read = recorder.read(chunk, 0, min(chunk.size, maxSamples - totalRead))
                    if (read <= 0) continue

                    System.arraycopy(chunk, 0, captured, totalRead, read)
                    totalRead += read

                    val audioLevel: Float
                    var detectedNoteName: String? = null
                    var detectedFreq: Float? = null
                    var updatedNotes = _uiState.value.noteHistory

                    if (isHumMode) {
                        val pitch = PitchDetector.analyze(chunk, 0, read, sampleRate)
                        audioLevel = pitch.rmsLevel
                        detectedNoteName = pitch.noteName
                        detectedFreq = pitch.frequencyHz
                        if (pitch.noteName != null && updatedNotes.lastOrNull() != pitch.noteName) {
                            updatedNotes = (updatedNotes + pitch.noteName).takeLast(14)
                        }
                        if (pitch.frequencyHz != null) {
                            val midi = (69.0 + 12.0 * (ln(pitch.frequencyHz / 440.0) / ln(2.0))).roundToInt()
                            val prevMidi = lastStableMidi
                            if (prevMidi == null) {
                                contourBuilder.append('*')
                                lastStableMidi = midi
                            } else if (midi != prevMidi) {
                                val step = when {
                                    midi > prevMidi -> 'U'
                                    midi < prevMidi -> 'D'
                                    else -> 'R'
                                }
                                if (contourBuilder.length < 24) {
                                    contourBuilder.append(step)
                                }
                                lastStableMidi = midi
                            }
                        }
                    } else {
                        var sumSq = 0.0
                        for (i in 0 until read) {
                            val v = chunk[i].toDouble() / 32768.0
                            sumSq += v * v
                        }
                        val rms = sqrt(sumSq / read).toFloat()
                        audioLevel = (rms * 5.0f).coerceIn(0f, 1f)
                    }

                    _uiState.update {
                        it.copy(
                            audioLevel = audioLevel,
                            detectedNote = detectedNoteName ?: it.detectedNote,
                            detectedFreqHz = detectedFreq ?: it.detectedFreqHz,
                            noteHistory = updatedNotes,
                            humContour = if (isHumMode) contourBuilder.toString() else "",
                            elapsedSeconds = totalRead / sampleRate,
                        )
                    }

                    // Launch Shazam recognition asynchronously on an immutable snapshot so AudioRecord.read()
                    // NEVER stalls or drops samples while waiting on HTTPS!
                    if (nextCheckpoint < checkpoints.size && totalRead >= checkpoints[nextCheckpoint]) {
                        nextCheckpoint++
                        if (inFlightAttemptJob?.isActive != true) {
                            val slice = captured.copyOf(totalRead)
                            val durationMs = (totalRead * 1000L / sampleRate).toInt()
                            inFlightAttemptJob = viewModelScope.launch(Dispatchers.IO) {
                                val result = recognitionService.recognizeWithShazam(slice, durationMs)
                                val match = result.getOrNull()
                                if (match != null && matchFound.compareAndSet(false, true)) {
                                    recordSuccess(match, emptyList())
                                } else {
                                    result.exceptionOrNull()?.let { lastAttemptError.compareAndSet(null, it) }
                                }
                            }
                        }
                    }
                }

                // Wait for any in-flight check before final 12s pass
                inFlightAttemptJob?.join()

                if (!matchFound.get() && isActive && totalRead >= sampleRate * 2) {
                    _uiState.update { it.copy(phase = RecognitionPhase.IDENTIFYING, audioLevel = 0f) }
                    val finalSlice = captured.copyOf(totalRead)
                    val durationMs = (totalRead * 1000L / sampleRate).toInt()
                    val finalResult = recognitionService.recognizeWithShazam(finalSlice, durationMs)
                    val match = finalResult.getOrNull()
                    if (match != null && matchFound.compareAndSet(false, true)) {
                        recordSuccess(match, emptyList())
                    } else {
                        val err = finalResult.exceptionOrNull() ?: lastAttemptError.get()
                        _uiState.update {
                            if (err != null) {
                                DebugLogManager.logError("MusicRecognition", "Final Shazam identification error: ${err.message}", err)
                                it.copy(
                                    phase = RecognitionPhase.ERROR,
                                    audioLevel = 0f,
                                    errorMessage = err.localizedMessage ?: "Recognition request failed",
                                )
                            } else {
                                it.copy(
                                    phase = RecognitionPhase.NO_MATCH,
                                    audioLevel = 0f,
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                if (isActive && !matchFound.get()) {
                    DebugLogManager.logError("MusicRecognition", "Capture pipeline error: ${e.message}", e)
                    _uiState.update {
                        it.copy(
                            phase = RecognitionPhase.ERROR,
                            audioLevel = 0f,
                            errorMessage = e.localizedMessage ?: "Audio capture error",
                        )
                    }
                }
            } finally {
                try {
                    if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        recorder.stop()
                    }
                } catch (_: Exception) {
                }
                recorder.release()
            }
        }
    }

    fun startSingSession() {
        stopListening()
        _uiState.update {
            it.copy(
                phase = RecognitionPhase.LISTENING,
                audioLevel = 0f,
                detectedNote = null,
                detectedFreqHz = null,
                noteHistory = emptyList(),
                humContour = "",
                heardLyrics = "",
                elapsedSeconds = 0,
                primaryMatch = null,
                otherMatches = emptyList(),
                errorMessage = null,
            )
        }
    }

    fun reportSingUnavailable() {
        _uiState.update {
            it.copy(
                phase = RecognitionPhase.ERROR,
                audioLevel = 0f,
                errorMessage = "Voice recognition is unavailable on this device. Type a remembered lyric phrase below, or switch to Hum mode.",
            )
        }
    }

    fun onSpeechRmsChanged(rmsdB: Float) {
        val level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
        _uiState.update { it.copy(audioLevel = level) }
    }

    fun onSpeechPartial(text: String) {
        if (text.isBlank()) return
        _uiState.update {
            it.copy(
                heardLyrics = text.trim(),
                editableLyricsQuery = text.trim(),
            )
        }
    }

    fun onSpeechFinal(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) {
            _uiState.update { it.copy(phase = RecognitionPhase.NO_MATCH, audioLevel = 0f) }
            return
        }
        _uiState.update {
            it.copy(
                heardLyrics = clean,
                editableLyricsQuery = clean,
            )
        }
        searchManualLyrics(clean)
    }

    fun onSpeechError(errorCode: Int) {
        val fallbackText = _uiState.value.heardLyrics.ifBlank { _uiState.value.editableLyricsQuery }
        if (fallbackText.isNotBlank()) {
            searchManualLyrics(fallbackText)
            return
        }
        if (errorCode == SpeechRecognizer.ERROR_NO_MATCH || errorCode == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.NO_MATCH,
                    audioLevel = 0f,
                    errorMessage = null,
                )
            }
        } else {
            DebugLogManager.logWarn("MusicRecognition", "SpeechRecognizer error code=$errorCode")
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.ERROR,
                    audioLevel = 0f,
                    errorMessage = "Voice recognition error ($errorCode). Type lyrics below or switch to Hum / Match Audio.",
                )
            }
        }
    }

    fun searchManualLyrics(query: String) {
        val cleaned = query.trim()
        if (cleaned.isBlank()) return

        lookupJob?.cancel()
        recordingJob?.cancel()
        inFlightAttemptJob?.cancel()
        _uiState.update {
            it.copy(
                phase = RecognitionPhase.IDENTIFYING,
                audioLevel = 0f,
                heardLyrics = if (it.mode == MusicRecognitionMode.SING) cleaned else it.heardLyrics,
                editableLyricsQuery = if (it.mode == MusicRecognitionMode.SING) cleaned else it.editableLyricsQuery,
                humHintQuery = if (it.mode == MusicRecognitionMode.HUM) cleaned else it.humHintQuery,
                errorMessage = null,
            )
        }

        lookupJob = viewModelScope.launch {
            recognitionService.searchBySungLyrics(cleaned)
                .onSuccess { matches ->
                    if (matches.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                phase = RecognitionPhase.NO_MATCH,
                                primaryMatch = null,
                                otherMatches = emptyList(),
                            )
                        }
                    } else {
                        recordSuccess(matches.first(), matches.drop(1))
                    }
                }
                .onFailure { err ->
                    DebugLogManager.logError("MusicRecognition", "Lyric/YTM search failed: ${err.message}", err)
                    _uiState.update {
                        it.copy(
                            phase = RecognitionPhase.ERROR,
                            errorMessage = err.localizedMessage ?: "Search failed",
                        )
                    }
                }
        }
    }

    fun stopListening() {
        inFlightAttemptJob?.cancel()
        inFlightAttemptJob = null
        recordingJob?.cancel()
        recordingJob = null
        lookupJob?.cancel()
        lookupJob = null
        _uiState.update {
            val nextPhase = if (it.phase == RecognitionPhase.LISTENING || it.phase == RecognitionPhase.IDENTIFYING) {
                RecognitionPhase.IDLE
            } else {
                it.phase
            }
            it.copy(phase = nextPhase, audioLevel = 0f)
        }
    }

    private fun recordSuccess(primary: RecognizedTrack, others: List<RecognizedTrack>) {
        _uiState.update { state ->
            val updatedRecent = (listOf(primary) + state.recentDiscoveries)
                .distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}" }
                .take(8)
            state.copy(
                phase = RecognitionPhase.SUCCESS,
                audioLevel = 0f,
                primaryMatch = primary,
                otherMatches = others,
                recentDiscoveries = updatedRecent,
                errorMessage = null,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        inFlightAttemptJob?.cancel()
        recordingJob?.cancel()
        lookupJob?.cancel()
    }
}
