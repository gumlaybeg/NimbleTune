package com.gumlaybeg.nimbletune.viewmodels

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.speech.SpeechRecognizer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gumlaybeg.nimbletune.recognition.MusicRecognitionService
import com.gumlaybeg.nimbletune.recognition.PitchDetector
import com.gumlaybeg.nimbletune.recognition.RecognizedTrack
import com.gumlaybeg.nimbletune.recognition.ShazamSignatureGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

enum class MusicRecognitionMode {
    SHAZAM,
    SING_OR_HUM,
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
    val mode: MusicRecognitionMode = MusicRecognitionMode.SHAZAM,
    val phase: RecognitionPhase = RecognitionPhase.IDLE,
    val audioLevel: Float = 0f,
    val detectedNote: String? = null,
    val detectedFreqHz: Float? = null,
    val noteHistory: List<String> = emptyList(),
    val heardLyrics: String = "",
    val editableLyricsQuery: String = "",
    val elapsedSeconds: Int = 0,
    val primaryMatch: RecognizedTrack? = null,
    val otherMatches: List<RecognizedTrack> = emptyList(),
    val recentDiscoveries: List<RecognizedTrack> = emptyList(),
    val errorMessage: String? = null,
    val useHumFallbackMonitor: Boolean = false,
)

@HiltViewModel
class MusicRecognitionViewModel @Inject constructor(
    private val recognitionService: MusicRecognitionService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MusicRecognitionUiState())
    val uiState: StateFlow<MusicRecognitionUiState> = _uiState.asStateFlow()

    private var recordingJob: Job? = null
    private var lookupJob: Job? = null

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
                heardLyrics = "",
                elapsedSeconds = 0,
                errorMessage = null,
                useHumFallbackMonitor = false,
            )
        }
    }

    fun onEditableLyricsChange(value: String) {
        _uiState.update { it.copy(editableLyricsQuery = value) }
    }

    @SuppressLint("MissingPermission")
    fun startAudioCaptureForShazam() {
        stopListening()
        _uiState.update {
            it.copy(
                phase = RecognitionPhase.LISTENING,
                audioLevel = 0f,
                detectedNote = null,
                detectedFreqHz = null,
                noteHistory = emptyList(),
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

            val recorder = try {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuffer * 2,
                )
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        phase = RecognitionPhase.ERROR,
                        audioLevel = 0f,
                        errorMessage = e.localizedMessage ?: "Unable to access microphone",
                    )
                }
                return@launch
            }

            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                _uiState.update {
                    it.copy(
                        phase = RecognitionPhase.ERROR,
                        audioLevel = 0f,
                        errorMessage = "Microphone initialization failed",
                    )
                }
                return@launch
            }

            val maxSamples = sampleRate * 12
            val captured = ShortArray(maxSamples)
            val chunk = ShortArray(1024)
            var totalRead = 0
            val checkpoints = intArrayOf(sampleRate * 4, sampleRate * 8, sampleRate * 12)
            var nextCheckpoint = 0

            try {
                recorder.startRecording()
                while (isActive && totalRead < maxSamples) {
                    val read = recorder.read(chunk, 0, min(chunk.size, maxSamples - totalRead))
                    if (read <= 0) continue

                    System.arraycopy(chunk, 0, captured, totalRead, read)
                    totalRead += read

                    val pitch = PitchDetector.analyze(chunk, 0, read, sampleRate)
                    val noteHist = _uiState.value.noteHistory
                    val updatedNotes = if (pitch.noteName != null && noteHist.lastOrNull() != pitch.noteName) {
                        (noteHist + pitch.noteName).takeLast(12)
                    } else {
                        noteHist
                    }

                    _uiState.update {
                        it.copy(
                            audioLevel = pitch.rmsLevel,
                            detectedNote = pitch.noteName ?: it.detectedNote,
                            detectedFreqHz = pitch.frequencyHz ?: it.detectedFreqHz,
                            noteHistory = updatedNotes,
                            elapsedSeconds = totalRead / sampleRate,
                        )
                    }

                    if (nextCheckpoint < checkpoints.size && totalRead >= checkpoints[nextCheckpoint]) {
                        val isFinalAttempt = nextCheckpoint == checkpoints.lastIndex
                        nextCheckpoint++
                        val slice = captured.copyOf(totalRead)
                        val durationMs = (totalRead * 1000L / sampleRate).toInt()

                        if (isFinalAttempt) {
                            _uiState.update { it.copy(phase = RecognitionPhase.IDENTIFYING, audioLevel = 0f) }
                        }

                        val result = recognitionService.recognizeWithShazam(slice, durationMs)
                        val match = result.getOrNull()
                        if (match != null) {
                            recordSuccess(match, emptyList())
                            break
                        } else if (isFinalAttempt) {
                            val err = result.exceptionOrNull()
                            _uiState.update {
                                if (err != null) {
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
                }
            } catch (e: Exception) {
                if (isActive) {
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

    fun startSingSession(useHumMonitor: Boolean) {
        stopListening()
        _uiState.update {
            it.copy(
                phase = RecognitionPhase.LISTENING,
                audioLevel = 0f,
                detectedNote = null,
                detectedFreqHz = null,
                noteHistory = emptyList(),
                heardLyrics = "",
                elapsedSeconds = 0,
                primaryMatch = null,
                otherMatches = emptyList(),
                errorMessage = null,
                useHumFallbackMonitor = useHumMonitor,
            )
        }
        if (useHumMonitor) {
            startAudioCaptureForShazam()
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
            // Switch to hum pitch + Shazam fallback automatically when pure humming produces no speech tokens.
            _uiState.update { it.copy(useHumFallbackMonitor = true) }
            startAudioCaptureForShazam()
        } else {
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.ERROR,
                    audioLevel = 0f,
                    errorMessage = "Voice recognition unavailable right now. Try typing lyrics below or use Match Audio.",
                )
            }
        }
    }

    fun searchManualLyrics(query: String) {
        val cleaned = query.trim()
        if (cleaned.isBlank()) return

        lookupJob?.cancel()
        recordingJob?.cancel()
        _uiState.update {
            it.copy(
                phase = RecognitionPhase.IDENTIFYING,
                audioLevel = 0f,
                heardLyrics = cleaned,
                editableLyricsQuery = cleaned,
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
        recordingJob?.cancel()
        lookupJob?.cancel()
    }
}
