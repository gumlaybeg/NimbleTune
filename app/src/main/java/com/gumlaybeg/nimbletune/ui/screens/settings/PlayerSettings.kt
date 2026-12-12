package com.gumlaybeg.nimbletune.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NoCell
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AudioNormalizationKey
import com.gumlaybeg.nimbletune.constants.AudioOffload
import com.gumlaybeg.nimbletune.constants.AudioQuality
import com.gumlaybeg.nimbletune.constants.AudioQualityKey
import com.gumlaybeg.nimbletune.constants.AutoLoadMoreKey
import com.gumlaybeg.nimbletune.constants.CrossfadeDurationKey
import com.gumlaybeg.nimbletune.constants.GaplessPlaybackKey
import com.gumlaybeg.nimbletune.constants.KeepAliveKey
import com.gumlaybeg.nimbletune.constants.PersistentQueueKey
import com.gumlaybeg.nimbletune.constants.PlaybackClient
import com.gumlaybeg.nimbletune.constants.PlaybackClientKey
import com.gumlaybeg.nimbletune.constants.SkipOnErrorKey
import com.gumlaybeg.nimbletune.constants.SkipSilenceKey
import com.gumlaybeg.nimbletune.constants.StopMusicOnTaskClearKey
import com.gumlaybeg.nimbletune.constants.StudioPlayerDesignKey
import com.gumlaybeg.nimbletune.constants.minPlaybackDurKey
import com.gumlaybeg.nimbletune.ui.component.CounterDialog
import com.gumlaybeg.nimbletune.ui.component.EnumDialog
import com.gumlaybeg.nimbletune.ui.component.ExpressiveSettingGroup
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.Material3SettingsItem
import com.gumlaybeg.nimbletune.ui.component.ModernSwitch
import com.gumlaybeg.nimbletune.ui.component.MorphingButton
import com.gumlaybeg.nimbletune.ui.component.MorphingTextButton
import com.gumlaybeg.nimbletune.ui.component.glassContainerColor
import com.gumlaybeg.nimbletune.ui.component.glassTopAppBarColors
import com.gumlaybeg.nimbletune.ui.component.glassTopBarSurface
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.pointerGlassLiftSquash
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.utils.YTPlayerUtils.displayName
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val (audioQuality, onAudioQualityChange) = rememberEnumPreference(key = AudioQualityKey, defaultValue = AudioQuality.AUTO)
    val (playbackClient, onPlaybackClientChange) = rememberEnumPreference(key = PlaybackClientKey, defaultValue = PlaybackClient.AUTO)
    val (persistentQueue, onPersistentQueueChange) = rememberPreference(key = PersistentQueueKey, defaultValue = true)
    val (skipSilence, onSkipSilenceChange) = rememberPreference(key = SkipSilenceKey, defaultValue = false)
    val (skipOnErrorKey, onSkipOnErrorChange) = rememberPreference(key = SkipOnErrorKey, defaultValue = true)
    val (audioNormalization, onAudioNormalizationChange) = rememberPreference(key = AudioNormalizationKey, defaultValue = true)
    val (gaplessPlayback, onGaplessPlaybackChange) = rememberPreference(key = GaplessPlaybackKey, defaultValue = true)
    val (crossfadeDuration, onCrossfadeDurationChange) = rememberPreference(key = CrossfadeDurationKey, defaultValue = 0)
    val (autoLoadMore, onAutoLoadMoreChange) = rememberPreference(AutoLoadMoreKey, defaultValue = true)
    val (stopMusicOnTaskClear, onStopMusicOnTaskClearChange) = rememberPreference(key = StopMusicOnTaskClearKey, defaultValue = false)
    val (minPlaybackDur, onMinPlaybackDurChange) = rememberPreference(minPlaybackDurKey, defaultValue = 30)
    val (audioOffload, onAudioOffloadChange) = rememberPreference(key = AudioOffload, defaultValue = false)
    val (keepAlive, onKeepAliveChange) = rememberPreference(key = KeepAliveKey, defaultValue = false)
    val (studioPlayerDesign, onStudioPlayerDesignChange) = rememberPreference(key = StudioPlayerDesignKey, defaultValue = false)

    var showAudioQualityDialog by rememberSaveable { mutableStateOf(false) }
    var showPlaybackClientDialog by rememberSaveable { mutableStateOf(false) }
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

    if (showPlaybackClientDialog) {
        EnumDialog(
            onDismiss = { showPlaybackClientDialog = false },
            onSelect = {
                onPlaybackClientChange(it)
                showPlaybackClientDialog = false
            },
            title = stringResource(R.string.playback_client),
            current = playbackClient,
            values = PlaybackClient.entries.toList(),
            valueText = { it.displayName() }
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
        var sliderValue by remember(crossfadeDuration) { mutableFloatStateOf(crossfadeDuration.toFloat()) }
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

        val presets = remember { listOf(0, 2, 4, 6, 8, 12) }
        ModalBottomSheet(
            onDismissRequest = { animateDismiss {} },
            sheetState = sheetState,
            contentWindowInsets = { BottomSheetDefaults.windowInsets },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.testTag("crossfade_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.crossfade),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.crossfade_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = glassContainerColor(MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerGlassLiftSquash()
                        .interactiveGlassSurface(shape = MaterialTheme.shapes.large)
                ) {
                    val selectedSeconds = sliderValue.roundToInt()
                    Text(
                        text = if (selectedSeconds <= 0) {
                            stringResource(R.string.crossfade_off)
                        } else {
                            stringResource(R.string.crossfade_seconds, selectedSeconds)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                    )
                }
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it.roundToInt().toFloat() },
                    valueRange = 0f..12f,
                    steps = 11,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crossfade_slider")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = sliderValue.roundToInt() == preset,
                            onClick = { sliderValue = preset.toFloat() },
                            label = {
                                Text(
                                    text = if (preset == 0) {
                                        stringResource(R.string.crossfade_off)
                                    } else {
                                        "${preset}s"
                                    }
                                )
                            },
                            modifier = Modifier
                                .pointerGlassLiftSquash(selected = sliderValue.roundToInt() == preset)
                                .testTag("crossfade_chip_$preset")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MorphingTextButton(
                        onClick = { animateDismiss {} },
                        modifier = Modifier.testTag("crossfade_cancel_button")
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                    MorphingButton(
                        onClick = {
                            animateDismiss {
                                onCrossfadeDurationChange(sliderValue.roundToInt())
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

    val screenBackdrop = rememberLayerBackdrop()

    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .layerBackdrop(screenBackdrop),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        Text(
            text = stringResource(R.string.player_and_audio),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 4.dp)
        )

        ExpressiveSettingGroup(
            title = stringResource(R.string.grp_interface),
            items = listOf(
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.AutoAwesome),
                    title = { Text(stringResource(R.string.studio_player_design)) },
                    description = { Text(stringResource(R.string.studio_player_design_desc)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = studioPlayerDesign,
                            onCheckedChange = onStudioPlayerDesignChange
                        )
                    },
                    onClick = { onStudioPlayerDesignChange(!studioPlayerDesign) },
                    modifier = Modifier.testTag("studio_player_design_setting")
                )
            )
        )

        ExpressiveSettingGroup(
            title = stringResource(R.string.grp_audio),
            items = listOf(
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.Equalizer),
                    title = { Text(stringResource(R.string.equalizer)) },
                    description = { Text(stringResource(R.string.equalizer_desc)) },
                    onClick = { navController.navigate("equalizer") },
                    modifier = Modifier.testTag("equalizer_setting")
                ),
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.GraphicEq),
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
                    icon = rememberVectorPainter(Icons.Rounded.Dns),
                    title = { Text(stringResource(R.string.playback_client)) },
                    description = { Text(playbackClient.displayName()) },
                    onClick = { showPlaybackClientDialog = true },
                    modifier = Modifier.testTag("playback_client_setting")
                ),
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.AutoMirrored.Rounded.VolumeUp),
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
                    icon = rememberVectorPainter(Icons.Rounded.AllInclusive),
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
                    icon = rememberVectorPainter(Icons.Rounded.Waves),
                    title = { Text(stringResource(R.string.crossfade)) },
                    description = {
                        Text(
                            if (crossfadeDuration <= 0) {
                                stringResource(R.string.crossfade_off)
                            } else {
                                stringResource(R.string.crossfade_seconds, crossfadeDuration)
                            }
                        )
                    },
                    onClick = { showCrossfadeSheet = true },
                    modifier = Modifier.testTag("crossfade_setting")
                ),
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.FastForward),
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
                    icon = rememberVectorPainter(Icons.Rounded.Bolt),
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
            title = stringResource(R.string.grp_general),
            items = listOf(
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.AutoMirrored.Rounded.QueueMusic),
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
                    icon = rememberVectorPainter(Icons.Rounded.Autorenew),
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
                    icon = rememberVectorPainter(Icons.Rounded.Sync),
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
                    icon = rememberVectorPainter(Icons.Rounded.ClearAll),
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
                    icon = rememberVectorPainter(Icons.Rounded.NoCell),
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

        TopAppBar(
            title = { },
            navigationIcon = {
                IconButton(
                    onClick = navController::navigateUp,
                    onLongClick = navController::backToMain
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null
                    )
                }
            },
            colors = glassTopAppBarColors(),
            modifier = Modifier.glassTopBarSurface(screenBackdrop),
            scrollBehavior = scrollBehavior
        )
    }
}