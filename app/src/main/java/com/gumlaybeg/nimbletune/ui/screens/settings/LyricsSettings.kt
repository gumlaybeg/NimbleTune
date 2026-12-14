package com.gumlaybeg.nimbletune.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.LowPriority
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.DEFAULT_LYRICS_PROVIDER_PRIORITY
import com.gumlaybeg.nimbletune.constants.EnableKugouKey
import com.gumlaybeg.nimbletune.constants.EnableLrcLibKey
import com.gumlaybeg.nimbletune.constants.EnablePaxsenixKey
import com.gumlaybeg.nimbletune.constants.EnableYouLyPlusKey
import com.gumlaybeg.nimbletune.constants.ListItemHeight
import com.gumlaybeg.nimbletune.constants.LyricFontSizeKey
import com.gumlaybeg.nimbletune.constants.LyricSourcePrefKey
import com.gumlaybeg.nimbletune.constants.LyricTrimKey
import com.gumlaybeg.nimbletune.constants.LyricsAnimationStyle
import com.gumlaybeg.nimbletune.constants.LyricsAnimationStyleKey
import com.gumlaybeg.nimbletune.constants.LyricsFont
import com.gumlaybeg.nimbletune.constants.LyricsFontKey
import com.gumlaybeg.nimbletune.constants.LyricsProviderId
import com.gumlaybeg.nimbletune.constants.LyricsProviderPriorityKey
import com.gumlaybeg.nimbletune.constants.LyricsTextPositionKey
import com.gumlaybeg.nimbletune.constants.MultilineLrcKey
import com.gumlaybeg.nimbletune.constants.decodeLyricsProviderPriority
import com.gumlaybeg.nimbletune.constants.encodeLyricsProviderPriority
import com.gumlaybeg.nimbletune.extensions.move
import com.gumlaybeg.nimbletune.ui.component.CounterDialog
import com.gumlaybeg.nimbletune.ui.component.EnumDialog
import com.gumlaybeg.nimbletune.ui.component.ExpressiveSettingGroup
import com.gumlaybeg.nimbletune.ui.component.Material3SettingsItem
import com.gumlaybeg.nimbletune.ui.component.ModernSwitch
import com.gumlaybeg.nimbletune.ui.glasmio.GlassEmphasis
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioButton
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioButtonSize
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioIconButton
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioModalBottomSheet
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTheme
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTopBar
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val (enablePaxsenix, onEnablePaxsenixChange) = rememberPreference(key = EnablePaxsenixKey, defaultValue = true)
    val (enableYouLyPlus, onEnableYouLyPlusChange) = rememberPreference(key = EnableYouLyPlusKey, defaultValue = true)
    val (enableKugou, onEnableKugouChange) = rememberPreference(key = EnableKugouKey, defaultValue = true)
    val (enableLrcLib, onEnableLrcLibChange) = rememberPreference(key = EnableLrcLibKey, defaultValue = true)
    val (lyricsPosition, onLyricsPositionChange) = rememberEnumPreference(LyricsTextPositionKey, defaultValue = LyricsPosition.LEFT)
    val (lyricsAnimationStyle, onLyricsAnimationStyleChange) = rememberEnumPreference(
        LyricsAnimationStyleKey,
        defaultValue = LyricsAnimationStyle.METRO_LYRICS
    )
    val (multilineLrc, onMultilineLrcChange) = rememberPreference(MultilineLrcKey, defaultValue = true)
    val (lyricTrim, onLyricTrimChange) = rememberPreference(LyricTrimKey, defaultValue = false)
    val (lyricFontSize, onLyricFontSizeChange) = rememberPreference(LyricFontSizeKey, defaultValue = 24)
    val (lyricsFont, onLyricsFontChange) = rememberEnumPreference(LyricsFontKey, defaultValue = LyricsFont.INTER)
    val (preferLocalLyric, onPreferLocalLyric) = rememberPreference(LyricSourcePrefKey, defaultValue = true)
    val (priorityRaw, onPriorityRawChange) = rememberPreference(
        LyricsProviderPriorityKey,
        defaultValue = encodeLyricsProviderPriority(DEFAULT_LYRICS_PROVIDER_PRIORITY)
    )
    val currentPriority = remember(priorityRaw) { decodeLyricsProviderPriority(priorityRaw) }

    var showFontSizeDialog by rememberSaveable { mutableStateOf(false) }
    var showLyricsFontDialog by rememberSaveable { mutableStateOf(false) }
    var showPositionDialog by rememberSaveable { mutableStateOf(false) }
    var showAnimationStyleDialog by rememberSaveable { mutableStateOf(false) }
    var showPriorityDialog by rememberSaveable { mutableStateOf(false) }

    val mutablePriority = remember { mutableStateListOf<LyricsProviderId>() }
    val priorityListState = rememberLazyListState()
    val priorityReorderState = rememberReorderableLazyListState(
        lazyListState = priorityListState,
        scrollThresholdPadding = WindowInsets.systemBars.add(
            WindowInsets(top = ListItemHeight, bottom = ListItemHeight)
        ).asPaddingValues()
    ) { from, to ->
        mutablePriority.move(from.index, to.index)
    }

    LaunchedEffect(showPriorityDialog, currentPriority) {
        if (showPriorityDialog) {
            mutablePriority.clear()
            mutablePriority.addAll(currentPriority)
        }
    }

    if (showFontSizeDialog) {
        CounterDialog(
            title = stringResource(R.string.lyrics_font_Size),
            initialValue = lyricFontSize,
            upperBound = 40,
            lowerBound = 12,
            unitDisplay = " sp",
            onDismiss = { showFontSizeDialog = false },
            onConfirm = {
                onLyricFontSizeChange(it)
                showFontSizeDialog = false
            },
            onReset = { onLyricFontSizeChange(24) },
            onCancel = { showFontSizeDialog = false }
        )
    }

    if (showLyricsFontDialog) {
        EnumDialog(
            onDismiss = { showLyricsFontDialog = false },
            onSelect = {
                onLyricsFontChange(it)
                showLyricsFontDialog = false
            },
            title = stringResource(R.string.lyrics_font),
            current = lyricsFont,
            values = LyricsFont.entries.toList(),
            valueText = {
                when (it) {
                    LyricsFont.SYSTEM -> stringResource(R.string.lyrics_font_system)
                    LyricsFont.ROBOTO -> stringResource(R.string.lyrics_font_roboto)
                    LyricsFont.INTER -> stringResource(R.string.lyrics_font_inter)
                }
            }
        )
    }

    if (showPositionDialog) {
        EnumDialog(
            onDismiss = { showPositionDialog = false },
            onSelect = {
                onLyricsPositionChange(it)
                showPositionDialog = false
            },
            title = stringResource(R.string.lyrics_text_position),
            current = lyricsPosition,
            values = LyricsPosition.entries.toList(),
            valueText = {
                when (it) {
                    LyricsPosition.LEFT -> stringResource(R.string.left)
                    LyricsPosition.CENTER -> stringResource(R.string.center)
                    LyricsPosition.RIGHT -> stringResource(R.string.right)
                }
            }
        )
    }

    if (showAnimationStyleDialog) {
        EnumDialog(
            onDismiss = { showAnimationStyleDialog = false },
            onSelect = {
                onLyricsAnimationStyleChange(it)
                showAnimationStyleDialog = false
            },
            title = "Lyrics Animation Style",
            current = lyricsAnimationStyle,
            values = LyricsAnimationStyle.entries.toList(),
            valueText = {
                when (it) {
                    LyricsAnimationStyle.METRO_LYRICS -> "MetroLyrics (Word-by-Word)"
                    LyricsAnimationStyle.APPLE -> "Apple"
                    LyricsAnimationStyle.KARAOKE -> "Karaoke"
                    LyricsAnimationStyle.GLOW -> "Glow"
                    LyricsAnimationStyle.SLIDE -> "Slide"
                    LyricsAnimationStyle.FADE -> "Fade"
                    LyricsAnimationStyle.NONE -> "None"
                }
            }
        )
    }

    if (showPriorityDialog) {
        val prioritySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val coroutineScope = rememberCoroutineScope()
        var isDismissing by remember { mutableStateOf(false) }

        val animateDismiss: (() -> Unit) -> Unit = { action ->
            if (!isDismissing) {
                isDismissing = true
                coroutineScope.launch {
                    prioritySheetState.hide()
                }.invokeOnCompletion {
                    showPriorityDialog = false
                    action()
                }
            }
        }

        val sheetColors = GlasmioTheme.colors
        GlasmioModalBottomSheet(
            onDismissRequest = { showPriorityDialog = false },
            containerColor = sheetColors.elevatedBackground,
            modifier = Modifier.testTag("lyrics_priority_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(sheetColors.accent.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LowPriority,
                            contentDescription = null,
                            tint = sheetColors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.lyrics_provider_priority),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = sheetColors.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.lyrics_provider_priority_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = sheetColors.secondaryContent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                LazyColumn(
                    state = priorityListState,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 380.dp)
                ) {
                    itemsIndexed(items = mutablePriority, key = { _, item -> item.id }) { index, provider ->
                        val isEnabled = when (provider) {
                            LyricsProviderId.PAXSENIX -> enablePaxsenix
                            LyricsProviderId.YOULYPLUS -> enableYouLyPlus
                            LyricsProviderId.LRCLIB -> enableLrcLib
                            LyricsProviderId.KUGOU -> enableKugou
                        }
                        ReorderableItem(state = priorityReorderState, key = provider.id) { isDragging ->
                            val rowBg = when {
                                isDragging -> sheetColors.systemGray5
                                index == 0 -> sheetColors.accent.copy(alpha = if (sheetColors.isDark) 0.18f else 0.11f)
                                else -> sheetColors.groupedBackground
                            }
                            val rowShape = RoundedCornerShape(16.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (isEnabled) 1f else 0.55f)
                                    .clip(rowShape)
                                    .background(rowBg, rowShape)
                                    .border(
                                        0.5.dp,
                                        if (index == 0) sheetColors.accent.copy(alpha = 0.45f) else sheetColors.separator,
                                        rowShape
                                    )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (index == 0) sheetColors.accent else sheetColors.systemGray5,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${index + 1}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (index == 0) Color.White else sheetColors.content
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = provider.displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = sheetColors.content,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (!isEnabled) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = sheetColors.systemGray5
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.disabled),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = sheetColors.secondaryContent,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = provider.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = sheetColors.secondaryContent,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    GlasmioIconButton(
                                        onClick = {
                                            if (index > 0) mutablePriority.move(index, index - 1)
                                        },
                                        enabled = index > 0,
                                        size = 36.dp,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = stringResource(R.string.move_up),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    GlasmioIconButton(
                                        onClick = {
                                            if (index < mutablePriority.lastIndex) mutablePriority.move(index, index + 1)
                                        },
                                        enabled = index < mutablePriority.lastIndex,
                                        size = 36.dp,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = stringResource(R.string.move_down),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .draggableHandle()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DragHandle,
                                            contentDescription = stringResource(R.string.reorder),
                                            tint = sheetColors.secondaryContent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GlasmioButton(
                        size = GlasmioButtonSize.Small,
                        onClick = {
                            mutablePriority.clear()
                            mutablePriority.addAll(DEFAULT_LYRICS_PROVIDER_PRIORITY)
                        },
                        modifier = Modifier.testTag("lyrics_priority_reset_button")
                    ) {
                        Text(stringResource(R.string.reset))
                    }
                    Spacer(Modifier.weight(1f))
                    GlasmioButton(
                        size = GlasmioButtonSize.Small,
                        onClick = { animateDismiss {} },
                        modifier = Modifier.testTag("lyrics_priority_cancel_button")
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                    GlasmioButton(
                        emphasis = GlassEmphasis.Prominent,
                        size = GlasmioButtonSize.Small,
                        onClick = {
                            animateDismiss {
                                onPriorityRawChange(encodeLyricsProviderPriority(mutablePriority))
                            }
                        },
                        modifier = Modifier.testTag("lyrics_priority_confirm_button")
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                }
            }
        }
    }

    val glasmioColors = GlasmioTheme.colors
    val scrollState = rememberScrollState()
    val collapseThresholdPx = with(LocalDensity.current) { 52.dp.toPx() }
    val titleAlpha = (scrollState.value / collapseThresholdPx).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glasmioColors.groupedBackground)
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
            text = stringResource(R.string.lyrics_settings_title),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = glasmioColors.content,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )

        ExpressiveSettingGroup(
            title = stringResource(R.string.grp_lyrics_source),
            items = listOf(
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.LowPriority),
                    title = { Text(stringResource(R.string.lyrics_provider_priority)) },
                    description = {
                        Text(
                            currentPriority.mapIndexed { idx, provider ->
                                "${idx + 1}. ${provider.displayName}"
                            }.joinToString(" → ")
                        )
                    },
                    onClick = { showPriorityDialog = true },
                    modifier = Modifier.testTag("lyrics_provider_priority_setting")
                ),
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.Lyrics),
                    title = { Text("Enable Paxsenix") },
                    description = { Text("Apple Music word-synced lyrics") },
                    trailingContent = {
                        ModernSwitch(
                            checked = enablePaxsenix,
                            onCheckedChange = onEnablePaxsenixChange
                        )
                    },
                    onClick = { onEnablePaxsenixChange(!enablePaxsenix) }
                ),
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.Lyrics),
                    title = { Text("Enable YouLyPlus") },
                    description = { Text("Multi-server syllable-synced lyrics") },
                    trailingContent = {
                        ModernSwitch(
                            checked = enableYouLyPlus,
                            onCheckedChange = onEnableYouLyPlusChange
                        )
                    },
                    onClick = { onEnableYouLyPlusChange(!enableYouLyPlus) }
                ),
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.Lyrics),
                    title = { Text(stringResource(R.string.enable_lrclib)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = enableLrcLib,
                            onCheckedChange = onEnableLrcLibChange
                        )
                    },
                    onClick = { onEnableLrcLibChange(!enableLrcLib) }
                ),
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.Lyrics),
                    title = { Text(stringResource(R.string.enable_kugou)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = enableKugou,
                            onCheckedChange = onEnableKugouChange
                        )
                    },
                    onClick = { onEnableKugouChange(!enableKugou) }
                ),
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.ContentCut),
                    title = { Text(stringResource(R.string.lyrics_prefer_local)) },
                    description = { Text(stringResource(R.string.lyrics_prefer_local_description)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = preferLocalLyric,
                            onCheckedChange = onPreferLocalLyric
                        )
                    },
                    onClick = { onPreferLocalLyric(!preferLocalLyric) }
                )
            )
        )

        ExpressiveSettingGroup(
            title = stringResource(R.string.grp_lyrics_parser),
            items = listOf(
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.Animation),
                    title = { Text("Lyrics Animation Style") },
                    description = {
                        Text(
                            when (lyricsAnimationStyle) {
                                LyricsAnimationStyle.METRO_LYRICS -> "MetroLyrics (Word-by-Word)"
                                LyricsAnimationStyle.APPLE -> "Apple"
                                LyricsAnimationStyle.KARAOKE -> "Karaoke"
                                LyricsAnimationStyle.GLOW -> "Glow"
                                LyricsAnimationStyle.SLIDE -> "Slide"
                                LyricsAnimationStyle.FADE -> "Fade"
                                LyricsAnimationStyle.NONE -> "None"
                            }
                        )
                    },
                    onClick = { showAnimationStyleDialog = true }
                ),
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.AutoMirrored.Rounded.Sort),
                    title = { Text(stringResource(R.string.lyrics_multiline_title)) },
                    description = { Text(stringResource(R.string.lyrics_multiline_description)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = multilineLrc,
                            onCheckedChange = onMultilineLrcChange
                        )
                    },
                    onClick = { onMultilineLrcChange(!multilineLrc) }
                ),
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.ContentCut),
                    title = { Text(stringResource(R.string.lyrics_trim_title)) },
                    trailingContent = {
                        ModernSwitch(
                            checked = lyricTrim,
                            onCheckedChange = onLyricTrimChange
                        )
                    },
                    onClick = { onLyricTrimChange(!lyricTrim) }
                ),
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.FormatAlignLeft),
                    title = { Text(stringResource(R.string.lyrics_text_position)) },
                    description = {
                        Text(
                            when (lyricsPosition) {
                                LyricsPosition.LEFT -> stringResource(R.string.left)
                                LyricsPosition.CENTER -> stringResource(R.string.center)
                                LyricsPosition.RIGHT -> stringResource(R.string.right)
                            }
                        )
                    },
                    onClick = { showPositionDialog = true }
                ),
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.TextFields),
                    title = { Text(stringResource(R.string.lyrics_font_Size)) },
                    description = { Text("$lyricFontSize sp") },
                    onClick = { showFontSizeDialog = true }
                ),
                Material3SettingsItem(
                    icon = rememberVectorPainter(Icons.Rounded.FontDownload),
                    title = { Text(stringResource(R.string.lyrics_font)) },
                    description = {
                        Text(
                            when (lyricsFont) {
                                LyricsFont.SYSTEM -> stringResource(R.string.lyrics_font_system)
                                LyricsFont.ROBOTO -> stringResource(R.string.lyrics_font_roboto)
                                LyricsFont.INTER -> stringResource(R.string.lyrics_font_inter)
                            }
                        )
                    },
                    onClick = { showLyricsFontDialog = true },
                    modifier = Modifier.testTag("lyrics_font_setting")
                )
            )
        )

        Spacer(modifier = Modifier.height(48.dp))
    }

        GlasmioTopBar(
            onBack = { navController.navigateUp() },
            onBackLongClick = { navController.backToMain() },
            title = stringResource(R.string.lyrics_settings_title),
            titleAlpha = titleAlpha,
        )
    }
}