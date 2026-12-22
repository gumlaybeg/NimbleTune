package com.gumlaybeg.nimbletune.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AudioNormalizationKey
import com.gumlaybeg.nimbletune.constants.AudioOffload
import com.gumlaybeg.nimbletune.constants.AudioQuality
import com.gumlaybeg.nimbletune.constants.AudioQualityKey
import com.gumlaybeg.nimbletune.constants.AutoLoadMoreKey
import com.gumlaybeg.nimbletune.constants.AutoMixKey
import com.gumlaybeg.nimbletune.constants.CrossfadeCurveKey
import com.gumlaybeg.nimbletune.constants.CrossfadeDurationKey
import com.gumlaybeg.nimbletune.constants.CrossfadeDurationMsKey
import com.gumlaybeg.nimbletune.constants.CrossfadeGaplessKey
import com.gumlaybeg.nimbletune.constants.CrossfadeManualSkipKey
import com.gumlaybeg.nimbletune.constants.GaplessPlaybackKey
import com.gumlaybeg.nimbletune.constants.KeepAliveKey
import com.gumlaybeg.nimbletune.constants.PersistentQueueKey
import com.gumlaybeg.nimbletune.constants.SkipOnErrorKey
import com.gumlaybeg.nimbletune.constants.SkipSilenceKey
import com.gumlaybeg.nimbletune.constants.StopMusicOnTaskClearKey
import com.gumlaybeg.nimbletune.constants.VideoQuality
import com.gumlaybeg.nimbletune.constants.VideoQualityKey
import com.gumlaybeg.nimbletune.constants.minPlaybackDurKey
import com.gumlaybeg.nimbletune.playback.CrossfadeCurve
import com.gumlaybeg.nimbletune.playback.MusicVideoEngine
import com.gumlaybeg.nimbletune.playback.AutoMixAnalysisStage
import com.gumlaybeg.nimbletune.playback.AutoMixEngine
import com.gumlaybeg.nimbletune.ui.component.CounterDialog
import com.gumlaybeg.nimbletune.ui.component.CrossfadeCurvePreview
import com.gumlaybeg.nimbletune.ui.component.EnumDialog
import com.gumlaybeg.nimbletune.ui.component.ExpressiveSettingGroup
import com.gumlaybeg.nimbletune.ui.component.Material3SettingsItem
import com.gumlaybeg.nimbletune.ui.component.ModernSwitch
import com.gumlaybeg.nimbletune.ui.fresnel.GlassEmphasis
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButtonSize
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelChip
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelIconButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelSlider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTopBar
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.ui.utils.safeNavigate
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val (audioQuality, onAudioQualityChange) = rememberEnumPreference(key = AudioQualityKey, defaultValue = AudioQuality.AUTO)
    val (videoQuality, onVideoQualityChange) = rememberEnumPreference(key = VideoQualityKey, defaultValue = VideoQuality.AUTO)
    val (persistentQueue, onPersistentQueueChange) = rememberPreference(key = PersistentQueueKey, defaultValue = true)
    val (skipSilence, onSkipSilenceChange) = rememberPreference(key = SkipSilenceKey, defaultValue = false)
    val (skipOnErrorKey, onSkipOnErrorChange) = rememberPreference(key = SkipOnErrorKey, defaultValue = true)
    val (audioNormalization, onAudioNormalizationChange) = rememberPreference(key = AudioNormalizationKey, defaultValue = true)
    val (gaplessPlayback, onGaplessPlaybackChange) = rememberPreference(key = GaplessPlaybackKey, defaultValue = true)
    val (crossfadeDurationSec, onCrossfadeDurationSecChange) = rememberPreference(key = CrossfadeDurationKey, defaultValue = 0)
    val (crossfadeDurationMsPref, onCrossfadeDurationMsChange) = rememberPreference(key = CrossfadeDurationMsKey, defaultValue = -1)
    val (crossfadeCurvePref, onCrossfadeCurveChange) = rememberPreference(key = CrossfadeCurveKey, defaultValue = CrossfadeCurve.EQUAL_POWER.name)
    val (crossfadeGapless, onCrossfadeGaplessChange) = rememberPreference(key = CrossfadeGaplessKey, defaultValue = true)
    val (crossfadeManualSkip, onCrossfadeManualSkipChange) = rememberPreference(key = CrossfadeManualSkipKey, defaultValue = false)
    val (autoMix, onAutoMixChange) = rememberPreference(key = AutoMixKey, defaultValue = false)
    val effectiveCrossfadeMs = if (crossfadeDurationMsPref >= 0) {
        crossfadeDurationMsPref.coerceIn(0, 12_000)
    } else {
        (crossfadeDurationSec * 1000).coerceIn(0, 12_000)
    }
    val (autoLoadMore, onAutoLoadMoreChange) = rememberPreference(AutoLoadMoreKey, defaultValue = true)
    val (stopMusicOnTaskClear, onStopMusicOnTaskClearChange) = rememberPreference(key = StopMusicOnTaskClearKey, defaultValue = false)
    val (minPlaybackDur, onMinPlaybackDurChange) = rememberPreference(minPlaybackDurKey, defaultValue = 30)
    val (audioOffload, onAudioOffloadChange) = rememberPreference(key = AudioOffload, defaultValue = false)
    val (keepAlive, onKeepAliveChange) = rememberPreference(key = KeepAliveKey, defaultValue = false)

    var showAudioQualityDialog by rememberSaveable { mutableStateOf(false) }
    var showVideoQualityDialog by rememberSaveable { mutableStateOf(false) }
    var showMinPlaybackDur by rememberSaveable { mutableStateOf(false) }
    var showCrossfadeSheet by rememberSaveable { mutableStateOf(false) }

    if (showAudioQualityDialog) {
        EnumDialog(
            onDismiss = { showAudioQualityDialog = false },
            onSelect = {
                onAudioQualityChange(it)
                showAudioQualityDialog = false
            },
            title = stringResource(R.string.audio_quality),
            current = audioQuality,
            values = AudioQuality.entries.toList(),
            valueText = {
                when (it) {
                    AudioQuality.AUTO -> stringResource(R.string.audio_quality_auto)
                    AudioQuality.HIGH -> stringResource(R.string.audio_quality_high)
                    AudioQuality.LOW -> stringResource(R.string.audio_quality_low)
                }
            }
        )
    }

    if (showVideoQualityDialog) {
        EnumDialog(
            onDismiss = { showVideoQualityDialog = false },
            onSelect = { selected ->
                onVideoQualityChange(selected)
                MusicVideoEngine.setVideoQuality(selected)
                showVideoQualityDialog = false
            },
            title = stringResource(R.string.video_quality),
            current = videoQuality,
            values = VideoQuality.entries.toList(),
            valueText = { videoQualityLabel(it) },
            modifier = Modifier.testTag("video_quality_dialog"),
        )
    }

    if (showMinPlaybackDur) {
        CounterDialog(
            title = stringResource(R.string.min_playback_duration),
            description = stringResource(R.string.min_playback_duration_description),
            initialValue = minPlaybackDur,
            upperBound = 100,
            lowerBound = 0,
            unitDisplay = "%",
            onDismiss = { showMinPlaybackDur = false },
            onConfirm = {
                showMinPlaybackDur = false
                onMinPlaybackDurChange(it)
            },
            onCancel = { showMinPlaybackDur = false }
        )
    }

    if (showCrossfadeSheet) {
        var sliderTenths by remember(effectiveCrossfadeMs) {
            mutableFloatStateOf(((effectiveCrossfadeMs / 100f).roundToInt().coerceIn(0, 120)) / 10f)
        }
        var selectedCurve by remember(crossfadeCurvePref) {
            mutableStateOf(CrossfadeCurve.fromName(crossfadeCurvePref))
        }
        var selectedGapless by remember(crossfadeGapless) {
            mutableStateOf(crossfadeGapless)
        }
        var selectedManualSkip by remember(crossfadeManualSkip) {
            mutableStateOf(crossfadeManualSkip)
        }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val coroutineScope = rememberCoroutineScope()
        var isDismissing by remember { mutableStateOf(false) }

        val animateDismiss: (() -> Unit) -> Unit = { action ->
            if (!isDismissing) {
                isDismissing = true
                coroutineScope.launch {
                    sheetState.hide()
                }.invokeOnCompletion {
                    showCrossfadeSheet = false
                    action()
                }
            }
        }

        val presetsTenths = remember { listOf(0, 5, 10, 18, 30, 60, 120) }
        val formatCrossfadeTenths: (Int) -> String = { tenths ->
            when {
                tenths <= 0 -> "0s"
                tenths % 10 == 0 -> "${tenths / 10}s"
                else -> String.format(java.util.Locale.US, "%.1fs", tenths / 10f)
            }
        }
        val selectedTenths = (sliderTenths * 10f).roundToInt().coerceIn(0, 120)

        val fresnelColors = FresnelTheme.colors
        FresnelModalBottomSheet(
            onDismissRequest = { showCrossfadeSheet = false },
            containerColor = fresnelColors.elevatedBackground,
            modifier = Modifier.testTag("crossfade_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.crossfade),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = fresnelColors.content
                )
                Text(
                    text = stringResource(R.string.crossfade_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = fresnelColors.secondaryContent
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(fresnelColors.groupedBackground, RoundedCornerShape(16.dp))
                        .border(0.5.dp, fresnelColors.separator, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = if (selectedTenths <= 0) {
                                stringResource(R.string.crossfade_off)
                            } else {
                                stringResource(R.string.crossfade_seconds_precise, formatCrossfadeTenths(selectedTenths).removeSuffix("s"))
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = fresnelColors.accent,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FresnelIconButton(
                                onClick = { sliderTenths = ((selectedTenths - 1).coerceAtLeast(0)) / 10f },
                                enabled = selectedTenths > 0,
                                size = 38.dp,
                            ) {
                                Icon(painter = painterResource(R.drawable.solar_minus), contentDescription = "-0.1s", modifier = Modifier.size(18.dp))
                            }
                            FresnelIconButton(
                                onClick = { sliderTenths = ((selectedTenths + 1).coerceAtMost(120)) / 10f },
                                enabled = selectedTenths < 120,
                                size = 38.dp,
                            ) {
                                Icon(painter = painterResource(R.drawable.solar_add), contentDescription = "+0.1s", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                FresnelSlider(
                    value = sliderTenths,
                    onValueChange = { raw ->
                        sliderTenths = ((raw * 10f).roundToInt().coerceIn(0, 120)) / 10f
                    },
                    valueRange = 0f..12f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crossfade_slider")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presetsTenths.forEach { presetTenths ->
                        FresnelChip(
                            label = if (presetTenths == 0) {
                                stringResource(R.string.crossfade_off)
                            } else {
                                formatCrossfadeTenths(presetTenths)
                            },
                            selected = selectedTenths == presetTenths,
                            onClick = { sliderTenths = presetTenths / 10f },
                            modifier = Modifier.testTag("crossfade_chip_$presetTenths")
                        )
                    }
                }
                if (selectedTenths > 0) {
                    Text(
                        text = stringResource(R.string.crossfade_curve),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = fresnelColors.content
                    )
                    CrossfadeCurvePreview(
                        curve = selectedCurve,
                        durationSeconds = selectedTenths / 10f,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CrossfadeCurve.entries.forEach { curveOption ->
                            FresnelChip(
                                label = curveOption.displayName,
                                selected = selectedCurve == curveOption,
                                onClick = { selectedCurve = curveOption },
                                modifier = Modifier.testTag("crossfade_curve_${curveOption.name.lowercase()}")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.crossfade_gapless_albums),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = fresnelColors.content
                            )
                            Text(
                                text = stringResource(R.string.crossfade_gapless_albums_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = fresnelColors.secondaryContent
                            )
                        }
                        ModernSwitch(
                            checked = selectedGapless,
                            onCheckedChange = { selectedGapless = it }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.crossfade_manual_skip),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = fresnelColors.content
                            )
                            Text(
                                text = stringResource(R.string.crossfade_manual_skip_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = fresnelColors.secondaryContent
                            )
                        }
                        ModernSwitch(
                            checked = selectedManualSkip,
                            onCheckedChange = { selectedManualSkip = it }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FresnelButton(
                        onClick = { animateDismiss {} },
                        modifier = Modifier.testTag("crossfade_cancel_button")
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                    FresnelButton(
                        emphasis = GlassEmphasis.Prominent,
                        onClick = {
                            animateDismiss {
                                val ms = selectedTenths * 100
                                onCrossfadeDurationMsChange(ms)
                                onCrossfadeDurationSecChange((ms / 1000f).roundToInt())
                                onCrossfadeCurveChange(selectedCurve.name)
                                onCrossfadeGaplessChange(selectedGapless)
                                onCrossfadeManualSkipChange(selectedManualSkip)
                            }
                        },
                        modifier = Modifier.testTag("crossfade_apply_button")
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                }
            }
        }
    }

    val fresnelColors = FresnelTheme.colors
    val scrollState = rememberScrollState()
    val collapseThresholdPx = with(LocalDensity.current) { 52.dp.toPx() }
    val titleAlpha = (scrollState.value / collapseThresholdPx).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(fresnelColors.groupedBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        Spacer(modifier = Modifier.height(52.dp))

        Text(
            text = stringResource(R.string.player_and_audio),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = fresnelColors.content,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )

        ExpressiveSettingGroup(
            title = stringResource(R.string.grp_audio),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_equalizer),
                    title = { Text(stringResource(R.string.equalizer)) },
                    description = { Text(stringResource(R.string.equalizer_desc)) },
                    onClick = { navController.safeNavigate("equalizer", skipIfSameRoute = true) },
                    modifier = Modifier.testTag("equalizer_setting")
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.soundwave_linear),
                    title = { Text(stringResource(R.string.audio_quality)) },
                    description = {
                        Text(
                            when (audioQuality) {
                                AudioQuality.AUTO -> stringResource(R.string.audio_quality_auto)
                                AudioQuality.HIGH -> stringResource(R.string.audio_quality_high)
                                AudioQuality.LOW -> stringResource(R.string.audio_quality_low)
                            }
                        )
                    },
                    onClick = { showAudioQualityDialog = true }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_volume_up),
                    title = { Text(stringResource(R.string.audio_normalization)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = audioNormalization,
                            onCheckedChange = onAudioNormalizationChange
                        )
                    },
                    onClick = { onAudioNormalizationChange(!audioNormalization) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.skip_next),
                    title = { Text(stringResource(R.string.skip_silence)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = skipSilence,
                            onCheckedChange = onSkipSilenceChange
                        )
                    },
                    onClick = { onSkipSilenceChange(!skipSilence) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_all_inclusive),
                    title = { Text(stringResource(R.string.gapless_playback)) },
                    description = { Text(stringResource(R.string.gapless_playback_desc)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = gaplessPlayback,
                            onCheckedChange = onGaplessPlaybackChange
                        )
                    },
                    onClick = { onGaplessPlaybackChange(!gaplessPlayback) },
                    modifier = Modifier.testTag("gapless_playback_setting")
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_waves),
                    title = { Text(stringResource(R.string.crossfade)) },
                    description = {
                        val tenths = (effectiveCrossfadeMs / 100f).roundToInt().coerceIn(0, 120)
                        Text(
                            if (tenths <= 0) {
                                stringResource(R.string.crossfade_off)
                            } else {
                                val formatted = if (tenths % 10 == 0) "${tenths / 10}" else String.format(java.util.Locale.US, "%.1f", tenths / 10f)
                                stringResource(R.string.crossfade_seconds_precise, formatted)
                            }
                        )
                    },
                    onClick = { showCrossfadeSheet = true },
                    modifier = Modifier.testTag("crossfade_setting")
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_magic_wand),
                    title = { Text(stringResource(R.string.auto_mix)) },
                    description = { Text(stringResource(R.string.auto_mix_desc)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = autoMix,
                            onCheckedChange = onAutoMixChange
                        )
                    },
                    onClick = { onAutoMixChange(!autoMix) },
                    modifier = Modifier.testTag("auto_mix_setting")
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_fast_forward),
                    title = { Text(stringResource(R.string.auto_skip_next_on_error)) },
                    description = { Text(stringResource(R.string.auto_skip_next_on_error_desc)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = skipOnErrorKey,
                            onCheckedChange = onSkipOnErrorChange
                        )
                    },
                    onClick = { onSkipOnErrorChange(!skipOnErrorKey) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_bolt),
                    title = { Text(stringResource(R.string.audio_offload)) },
                    description = { Text(stringResource(R.string.audio_offload_description)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = audioOffload,
                            onCheckedChange = onAudioOffloadChange
                        )
                    },
                    onClick = { onAudioOffloadChange(!audioOffload) }
                )
            )
        )

        ExpressiveSettingGroup(
            title = stringResource(R.string.grp_video),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_video),
                    title = { Text(stringResource(R.string.video_quality)) },
                    description = { Text(videoQualityLabel(videoQuality)) },
                    onClick = { showVideoQualityDialog = true },
                    modifier = Modifier.testTag("video_quality_setting"),
                )
            )
        )

        val playerConnection = LocalPlayerConnection.current
        val autoMixState by (playerConnection?.autoMixState ?: AutoMixEngine.uiState).collectAsState()
        AnimatedVisibility(
            visible = autoMix,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(fresnelColors.elevatedBackground, RoundedCornerShape(18.dp))
                    .border(0.5.dp, fresnelColors.separator, RoundedCornerShape(18.dp))
                    .padding(16.dp)
                    .testTag("auto_mix_live_proof_card"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.solar_magic_wand),
                            contentDescription = null,
                            tint = fresnelColors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.auto_mix_live_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = fresnelColors.content
                        )
                    }
                    Text(
                        text = when {
                            autoMixState.isTransitionActive -> stringResource(R.string.auto_mix_status_blending)
                            autoMixState.currentStage == AutoMixAnalysisStage.ANALYZING ||
                                autoMixState.nextStage == AutoMixAnalysisStage.ANALYZING -> stringResource(R.string.auto_mix_status_analyzing)
                            autoMixState.plannedTransition != null -> stringResource(R.string.auto_mix_status_synced)
                            else -> stringResource(R.string.auto_mix_status_standby)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = fresnelColors.accent
                    )
                }

                if (effectiveCrossfadeMs <= 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.auto_mix_needs_crossfade),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        FresnelButton(
                            onClick = {
                                onCrossfadeDurationMsChange(3000)
                                onCrossfadeDurationSecChange(3)
                            },
                            emphasis = GlassEmphasis.Prominent,
                            size = FresnelButtonSize.Small,
                        ) {
                            Text(stringResource(R.string.auto_mix_enable_3s))
                        }
                    }
                }

                val analyzingLabel = stringResource(R.string.auto_mix_status_analyzing)
                val unknownLabel = stringResource(R.string.unknown)
                val formatAnalysis: (com.gumlaybeg.nimbletune.playback.TrackAudioAnalysis?, AutoMixAnalysisStage) -> String = { analysis, stage ->
                    when {
                        analysis != null -> buildString {
                            append(analysis.bpm?.let { "${it.roundToInt()} BPM" } ?: "? BPM")
                            append(" · ")
                            append(analysis.keyLabel ?: "?")
                            append(" (${(analysis.confidence * 100).roundToInt()}%)")
                        }
                        stage == AutoMixAnalysisStage.ANALYZING -> analyzingLabel
                        stage == AutoMixAnalysisStage.UNAVAILABLE -> unknownLabel
                        else -> "—"
                    }
                }

                AutoMixTelemetryRow(
                    label = stringResource(R.string.auto_mix_current_track),
                    title = autoMixState.currentTrackTitle,
                    value = formatAnalysis(autoMixState.currentAnalysis, autoMixState.currentStage),
                )
                AutoMixTelemetryRow(
                    label = stringResource(R.string.auto_mix_next_track),
                    title = autoMixState.nextTrackTitle,
                    value = formatAnalysis(autoMixState.nextAnalysis, autoMixState.nextStage),
                )

                val plan = autoMixState.activeAppliedPlan ?: autoMixState.plannedTransition
                if (plan != null) {
                    AutoMixTelemetryRow(
                        label = stringResource(R.string.auto_mix_match_plan),
                        title = null,
                        value = plan.formatCompactSummary(),
                    )
                }

                val lastSummary = autoMixState.lastTransitionSummary
                if (!lastSummary.isNullOrBlank()) {
                    AutoMixTelemetryRow(
                        label = stringResource(R.string.auto_mix_last_blend),
                        title = null,
                        value = lastSummary,
                    )
                } else if (!autoMixState.detailMessage.isNullOrBlank()) {
                    Text(
                        text = autoMixState.detailMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = fresnelColors.secondaryContent
                    )
                }
            }
        }

        ExpressiveSettingGroup(
            title = stringResource(R.string.grp_general),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.playlist_2_linear),
                    title = { Text(stringResource(R.string.persistent_queue)) },
                    description = { Text(stringResource(R.string.persistent_queue_desc_ot)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = persistentQueue,
                            onCheckedChange = onPersistentQueueChange
                        )
                    },
                    onClick = { onPersistentQueueChange(!persistentQueue) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_refresh),
                    title = { Text(stringResource(R.string.auto_load_more)) },
                    description = { Text(stringResource(R.string.auto_load_more_desc)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = autoLoadMore,
                            onCheckedChange = onAutoLoadMoreChange
                        )
                    },
                    onClick = { onAutoLoadMoreChange(!autoLoadMore) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_sync_alt),
                    title = { Text(stringResource(R.string.min_playback_duration)) },
                    description = { Text("$minPlaybackDur%") },
                    onClick = { showMinPlaybackDur = true }
                )
            )
        )

        ExpressiveSettingGroup(
            title = stringResource(R.string.prefs_advanced),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_clear_all),
                    title = { Text(stringResource(R.string.stop_music_on_task_clear)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = stopMusicOnTaskClear,
                            onCheckedChange = onStopMusicOnTaskClearChange
                        )
                    },
                    onClick = { onStopMusicOnTaskClearChange(!stopMusicOnTaskClear) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_cloud_off),
                    title = { Text(stringResource(R.string.keep_alive_title)) },
                    description = { Text(stringResource(R.string.keep_alive_description)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = keepAlive,
                            onCheckedChange = onKeepAliveChange
                        )
                    },
                    onClick = { onKeepAliveChange(!keepAlive) }
                )
            )
        )

        Spacer(modifier = Modifier.height(48.dp))
    }

        FresnelTopBar(
            onBack = { navController.navigateUp() },
            onBackLongClick = { navController.backToMain() },
            title = stringResource(R.string.player_and_audio),
            titleAlpha = titleAlpha,
        )
    }
}

@Composable
private fun AutoMixTelemetryRow(
    label: String,
    title: String?,
    value: String,
) {
    val fresnelColors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fresnelColors.secondaryContent,
            )
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = fresnelColors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
            ),
            color = fresnelColors.content,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun videoQualityLabel(quality: VideoQuality): String = when (quality) {
    VideoQuality.AUTO -> stringResource(R.string.video_quality_auto)
    VideoQuality.HIGHEST -> stringResource(R.string.video_quality_highest)
    VideoQuality.Q2160P -> stringResource(R.string.video_quality_2160p)
    VideoQuality.Q1440P -> stringResource(R.string.video_quality_1440p)
    VideoQuality.Q1080P -> stringResource(R.string.video_quality_1080p)
    VideoQuality.Q720P -> stringResource(R.string.video_quality_720p)
    VideoQuality.Q480P -> stringResource(R.string.video_quality_480p)
    VideoQuality.Q360P -> stringResource(R.string.video_quality_360p)
}