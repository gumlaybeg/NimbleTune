package com.gumlaybeg.nimbletune.playback

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import androidx.datastore.preferences.core.edit
import androidx.media3.common.C
import com.gumlaybeg.nimbletune.constants.EqBandLevelsKey
import com.gumlaybeg.nimbletune.constants.EqBassBoostKey
import com.gumlaybeg.nimbletune.constants.EqEnabledKey
import com.gumlaybeg.nimbletune.constants.EqPresetKey
import com.gumlaybeg.nimbletune.constants.EqVirtualizerKey
import com.gumlaybeg.nimbletune.utils.dataStore
import com.gumlaybeg.nimbletune.utils.get
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

data class EqBand(
    val index: Short,
    val centerFreqHz: Int,
    val currentLevelMb: Short,
    val minLevelMb: Short,
    val maxLevelMb: Short,
)

data class EqualizerState(
    val isSupported: Boolean = true,
    val isSessionAttached: Boolean = false,
    val enabled: Boolean = false,
    val bands: List<EqBand> = emptyList(),
    val presets: List<String> = emptyList(),
    val currentPresetIndex: Int = -1,
    val bassBoostSupported: Boolean = true,
    val bassBoostStrength: Int = 0,
    val virtualizerSupported: Boolean = true,
    val virtualizerStrength: Int = 0,
    val minLevelMb: Short = -1500,
    val maxLevelMb: Short = 1500,
)

class EqualizerManager(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var attachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET

    private val defaultFrequenciesHz = listOf(60, 230, 910, 3600, 14000)

    private val fallbackPresets: List<Pair<String, List<Int>>> = listOf(
        "Normal" to listOf(300, 0, 0, 0, 300),
        "Classical" to listOf(500, 300, -200, 400, 400),
        "Dance" to listOf(600, 0, 200, 400, 100),
        "Flat" to listOf(0, 0, 0, 0, 0),
        "Folk" to listOf(300, 0, 0, 200, -100),
        "Heavy Metal" to listOf(400, 100, 900, 300, 0),
        "Hip Hop" to listOf(500, 300, 0, 100, 300),
        "Jazz" to listOf(400, 200, -200, 200, 500),
        "Pop" to listOf(-100, 200, 500, 100, -200),
        "Rock" to listOf(500, 300, -100, 300, 500),
    )

    private val _state = MutableStateFlow(loadFallbackState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    private fun loadFallbackState(): EqualizerState {
        val enabled = context.dataStore.get(EqEnabledKey, false)
        val preset = context.dataStore.get(EqPresetKey, -1)
        val savedBands = parseBandLevels(context.dataStore.get(EqBandLevelsKey, ""))
        val bass = context.dataStore.get(EqBassBoostKey, 0).coerceIn(0, 1000)
        val virt = context.dataStore.get(EqVirtualizerKey, 0).coerceIn(0, 1000)
        val effectivePreset = if (preset in fallbackPresets.indices) preset else -1
        val presetLevels = fallbackPresets.getOrNull(effectivePreset)?.second
        val bands = defaultFrequenciesHz.mapIndexed { idx, freq ->
            val level = presetLevels?.getOrNull(idx) ?: savedBands.getOrElse(idx) { 0 }
            EqBand(
                index = idx.toShort(),
                centerFreqHz = freq,
                currentLevelMb = level.coerceIn(-1500, 1500).toShort(),
                minLevelMb = -1500,
                maxLevelMb = 1500,
            )
        }
        return EqualizerState(
            isSupported = true,
            isSessionAttached = false,
            enabled = enabled,
            bands = bands,
            presets = fallbackPresets.map { it.first },
            currentPresetIndex = effectivePreset,
            bassBoostSupported = true,
            bassBoostStrength = bass,
            virtualizerSupported = true,
            virtualizerStrength = virt,
            minLevelMb = -1500,
            maxLevelMb = 1500,
        )
    }

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return
        if (audioSessionId == attachedSessionId && equalizer != null) return

        releaseEffects()
        attachedSessionId = audioSessionId

        val enabled = context.dataStore.get(EqEnabledKey, _state.value.enabled)
        val savedPreset = context.dataStore.get(EqPresetKey, _state.value.currentPresetIndex)
        val savedBands = parseBandLevels(context.dataStore.get(EqBandLevelsKey, ""))
        val savedBass = context.dataStore.get(EqBassBoostKey, _state.value.bassBoostStrength).coerceIn(0, 1000)
        val savedVirt = context.dataStore.get(EqVirtualizerKey, _state.value.virtualizerStrength).coerceIn(0, 1000)

        var eqSupported = false
        var minMb: Short = -1500
        var maxMb: Short = 1500
        val bandsList = mutableListOf<EqBand>()
        val presetsList = mutableListOf<String>()
        var resolvedPreset = savedPreset

        try {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            eqSupported = true

            val range = eq.bandLevelRange
            minMb = range.getOrElse(0) { -1500 }
            maxMb = range.getOrElse(1) { 1500 }

            val numPresets = eq.numberOfPresets.toInt().coerceAtLeast(0)
            for (i in 0 until numPresets) {
                presetsList += eq.getPresetName(i.toShort()).orEmpty().ifBlank { "Preset ${i + 1}" }
            }

            val numBands = eq.numberOfBands.toInt().coerceAtLeast(0)
            if (resolvedPreset in 0 until numPresets && savedBands.isEmpty()) {
                runCatching { eq.usePreset(resolvedPreset.toShort()) }
            } else if (resolvedPreset in 0 until numPresets) {
                val targetName = fallbackPresets.getOrNull(resolvedPreset)?.first
                val matchingIndex = if (targetName != null) {
                    presetsList.indexOfFirst { it.equals(targetName, ignoreCase = true) }
                } else {
                    resolvedPreset
                }
                if (matchingIndex in 0 until numPresets) {
                    resolvedPreset = matchingIndex
                    runCatching { eq.usePreset(matchingIndex.toShort()) }
                } else {
                    resolvedPreset = -1
                    for (i in 0 until numBands) {
                        val level = savedBands.getOrElse(i) { 0 }.coerceIn(minMb.toInt(), maxMb.toInt()).toShort()
                        runCatching { eq.setBandLevel(i.toShort(), level) }
                    }
                }
            } else {
                resolvedPreset = -1
                for (i in 0 until numBands) {
                    val level = savedBands.getOrElse(i) { 0 }.coerceIn(minMb.toInt(), maxMb.toInt()).toShort()
                    runCatching { eq.setBandLevel(i.toShort(), level) }
                }
            }

            for (i in 0 until numBands) {
                val idx = i.toShort()
                val freqHz = (eq.getCenterFreq(idx) / 1000).coerceAtLeast(1)
                val level = runCatching { eq.getBandLevel(idx) }.getOrDefault(0)
                bandsList += EqBand(
                    index = idx,
                    centerFreqHz = freqHz,
                    currentLevelMb = level,
                    minLevelMb = minMb,
                    maxLevelMb = maxMb,
                )
            }
            eq.enabled = enabled
        } catch (e: Exception) {
            Timber.tag("EqualizerManager").w("Equalizer unavailable for session $audioSessionId: ${e.message}")
            equalizer = null
        }

        var bassSupported = false
        try {
            val bb = BassBoost(0, audioSessionId)
            bassBoost = bb
            bassSupported = bb.strengthSupported
            if (bassSupported) {
                bb.setStrength(savedBass.toShort())
                bb.enabled = enabled && savedBass > 0
            } else {
                bb.enabled = false
            }
        } catch (e: Exception) {
            Timber.tag("EqualizerManager").d("BassBoost unsupported for session $audioSessionId: ${e.message}")
            bassBoost = null
        }

        var virtSupported = false
        try {
            val vz = Virtualizer(0, audioSessionId)
            virtualizer = vz
            virtSupported = vz.strengthSupported
            if (virtSupported) {
                vz.setStrength(savedVirt.toShort())
                vz.enabled = enabled && savedVirt > 0
            } else {
                vz.enabled = false
            }
        } catch (e: Exception) {
            Timber.tag("EqualizerManager").d("Virtualizer unsupported for session $audioSessionId: ${e.message}")
            virtualizer = null
        }

        _state.value = if (eqSupported) {
            EqualizerState(
                isSupported = true,
                isSessionAttached = true,
                enabled = enabled,
                bands = bandsList,
                presets = presetsList,
                currentPresetIndex = resolvedPreset,
                bassBoostSupported = bassSupported,
                bassBoostStrength = savedBass,
                virtualizerSupported = virtSupported,
                virtualizerStrength = savedVirt,
                minLevelMb = minMb,
                maxLevelMb = maxMb,
            )
        } else {
            _state.value.copy(
                isSupported = false,
                isSessionAttached = false,
                bassBoostSupported = bassSupported,
                virtualizerSupported = virtSupported,
            )
        }
    }

    fun setEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled && _state.value.bassBoostStrength > 0 }
        runCatching { virtualizer?.enabled = enabled && _state.value.virtualizerStrength > 0 }
        _state.value = _state.value.copy(enabled = enabled)
        scope.launch {
            context.dataStore.edit { it[EqEnabledKey] = enabled }
        }
    }

    fun selectPreset(presetIndex: Int) {
        val current = _state.value
        if (presetIndex !in current.presets.indices) return
        val eq = equalizer
        val updatedBands = if (eq != null) {
            runCatching { eq.usePreset(presetIndex.toShort()) }
            current.bands.map { band ->
                val newLevel = runCatching { eq.getBandLevel(band.index) }.getOrDefault(band.currentLevelMb)
                band.copy(currentLevelMb = newLevel)
            }
        } else {
            val presetCurve = fallbackPresets.getOrNull(presetIndex)?.second ?: return
            current.bands.mapIndexed { idx, band ->
                val level = presetCurve.getOrElse(idx) { 0 }
                    .coerceIn(band.minLevelMb.toInt(), band.maxLevelMb.toInt())
                    .toShort()
                band.copy(currentLevelMb = level)
            }
        }
        _state.value = current.copy(
            bands = updatedBands,
            currentPresetIndex = presetIndex,
        )
        persistBandsAndPreset(updatedBands, presetIndex)
    }

    fun setBandLevel(bandIndex: Int, levelMb: Short) {
        val current = _state.value
        val band = current.bands.getOrNull(bandIndex) ?: return
        val clamped = levelMb.toInt().coerceIn(band.minLevelMb.toInt(), band.maxLevelMb.toInt()).toShort()
        runCatching { equalizer?.setBandLevel(band.index, clamped) }
        val updatedBands = current.bands.mapIndexed { idx, item ->
            if (idx == bandIndex) item.copy(currentLevelMb = clamped) else item
        }
        _state.value = current.copy(
            bands = updatedBands,
            currentPresetIndex = -1,
        )
        persistBandsAndPreset(updatedBands, -1)
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            bassBoost?.let {
                it.setStrength(clamped.toShort())
                it.enabled = _state.value.enabled && clamped > 0
            }
        }
        _state.value = _state.value.copy(bassBoostStrength = clamped)
        scope.launch {
            context.dataStore.edit { it[EqBassBoostKey] = clamped }
        }
    }

    fun setVirtualizer(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            virtualizer?.let {
                it.setStrength(clamped.toShort())
                it.enabled = _state.value.enabled && clamped > 0
            }
        }
        _state.value = _state.value.copy(virtualizerStrength = clamped)
        scope.launch {
            context.dataStore.edit { it[EqVirtualizerKey] = clamped }
        }
    }

    fun reset() {
        val current = _state.value
        val resetBands = current.bands.map { band ->
            runCatching { equalizer?.setBandLevel(band.index, 0) }
            band.copy(currentLevelMb = 0)
        }
        runCatching {
            bassBoost?.let {
                it.setStrength(0)
                it.enabled = false
            }
        }
        runCatching {
            virtualizer?.let {
                it.setStrength(0)
                it.enabled = false
            }
        }
        _state.value = current.copy(
            bands = resetBands,
            currentPresetIndex = -1,
            bassBoostStrength = 0,
            virtualizerStrength = 0,
        )
        scope.launch {
            context.dataStore.edit { prefs ->
                prefs[EqPresetKey] = -1
                prefs[EqBandLevelsKey] = resetBands.joinToString(",") { it.currentLevelMb.toString() }
                prefs[EqBassBoostKey] = 0
                prefs[EqVirtualizerKey] = 0
            }
        }
    }

    fun release() {
        releaseEffects()
        attachedSessionId = C.AUDIO_SESSION_ID_UNSET
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
    }

    private fun persistBandsAndPreset(bands: List<EqBand>, presetIndex: Int) {
        val serialized = bands.joinToString(",") { it.currentLevelMb.toString() }
        scope.launch {
            context.dataStore.edit { prefs ->
                prefs[EqPresetKey] = presetIndex
                prefs[EqBandLevelsKey] = serialized
            }
        }
    }

    private fun parseBandLevels(raw: String): List<Int> {
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.trim().toIntOrNull() }
    }
}
