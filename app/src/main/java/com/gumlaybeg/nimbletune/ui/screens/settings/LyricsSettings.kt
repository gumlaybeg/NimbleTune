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
import com.gumlaybeg.nimbletune.constants.EnableBetterLyricsKey
import com.gumlaybeg.nimbletune.constants.EnableBetterLyricsPortatoKey
import com.gumlaybeg.nimbletune.constants.EnableBiniLyricsKey
import com.gumlaybeg.nimbletune.constants.EnableGeniusLyricsKey
import com.gumlaybeg.nimbletune.constants.EnableKugouKey
import com.gumlaybeg.nimbletune.constants.EnableLrcCxKey
import com.gumlaybeg.nimbletune.constants.EnableLrcLibKey
import com.gumlaybeg.nimbletune.constants.EnableLrcRedKey
import com.gumlaybeg.nimbletune.constants.EnableLyricsifyKey
import com.gumlaybeg.nimbletune.constants.EnablePaxsenixKey
import com.gumlaybeg.nimbletune.constants.EnableUnisonKey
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
import com.gumlaybeg.nimbletune.ui.fresnel.GlassEmphasis
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButtonSize
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelIconButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTopBar
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import androidx.compose.ui.res.painterResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val (enablePaxsenix, onEnablePaxsenixChange) = rememberPreference(key = EnablePaxsenixKey, defaultValue = true)
    val (enableYouLyPlus, onEnableYouLyPlusChange) = rememberPreference(key = EnableYouLyPlusKey, defaultValue = true)
    val (enableBetterLyrics, onEnableBetterLyricsChange) = rememberPreference(key = EnableBetterLyricsKey, defaultValue = true)
    val (enableBetterLyricsPortato, onEnableBetterLyricsPortatoChange) = rememberPreference(key = EnableBetterLyricsPortatoKey, defaultValue = true)
    val (enableBiniLyrics, onEnableBiniLyricsChange) = rememberPreference(key = EnableBiniLyricsKey, defaultValue = true)
    val (enableLrcRed, onEnableLrcRedChange) = rememberPreference(key = EnableLrcRedKey, defaultValue = true)
    val (enableLrcCx, onEnableLrcCxChange) = rememberPreference(key = EnableLrcCxKey, defaultValue = true)
    val (enableUnison, onEnableUnisonChange) = rememberPreference(key = EnableUnisonKey, defaultValue = true)
    val (enableLyricsify, onEnableLyricsifyChange) = rememberPreference(key = EnableLyricsifyKey, defaultValue = false)
    val (enableKugou, onEnableKugouChange) = rememberPreference(key = EnableKugouKey, defaultValue = true)
    val (enableLrcLib, onEnableLrcLibChange) = rememberPreference(key = EnableLrcLibKey, defaultValue = true)
    val (enableGenius, onEnableGeniusChange) = rememberPreference(key = EnableGeniusLyricsKey, defaultValue = true)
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
                    LyricsAnimationStyle.APPLE -> "Apple Music"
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

        val sheetColors = FresnelTheme.colors
        FresnelModalBottomSheet(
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
                            painter = painterResource(R.drawable.solar_sort),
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
                            LyricsProviderId.BETTERLYRICS -> enableBetterLyrics
                            LyricsProviderId.BETTERLYRICS_PORTATO -> enableBetterLyricsPortato
                            LyricsProviderId.BINILYRICS -> enableBiniLyrics
                            LyricsProviderId.LRCRED -> enableLrcRed
                            LyricsProviderId.LRCCX -> enableLrcCx
                            LyricsProviderId.UNISON -> enableUnison
                            LyricsProviderId.LYRICSIFY -> enableLyricsify
                            LyricsProviderId.LRCLIB -> enableLrcLib
                            LyricsProviderId.KUGOU -> enableKugou
                            LyricsProviderId.GENIUS -> enableGenius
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
                                    FresnelIconButton(
                                        onClick = {
                                            if (index > 0) mutablePriority.move(index, index - 1)
                                        },
                                        enabled = index > 0,
                                        size = 36.dp,
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.solar_arrow_up),
                                            contentDescription = stringResource(R.string.move_up),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    FresnelIconButton(
                                        onClick = {
                                            if (index < mutablePriority.lastIndex) mutablePriority.move(index, index + 1)
                                        },
                                        enabled = index < mutablePriority.lastIndex,
                                        size = 36.dp,
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.solar_arrow_down),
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
                                            painter = painterResource(R.drawable.solar_drag_handle),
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
                    FresnelButton(
                        size = FresnelButtonSize.Small,
                        onClick = {
                            mutablePriority.clear()
                            mutablePriority.addAll(DEFAULT_LYRICS_PROVIDER_PRIORITY)
                        },
                        modifier = Modifier.testTag("lyrics_priority_reset_button")
                    ) {
                        Text(stringResource(R.string.reset))
                    }
                    Spacer(Modifier.weight(1f))
                    FresnelButton(
                        size = FresnelButtonSize.Small,
                        onClick = { animateDismiss {} },
                        modifier = Modifier.testTag("lyrics_priority_cancel_button")
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                    FresnelButton(
                        emphasis = GlassEmphasis.Prominent,
                        size = FresnelButtonSize.Small,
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
            text = stringResource(R.string.lyrics_settings_title),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = fresnelColors.content,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )

        ExpressiveSettingGroup(
            title = stringResource(R.string.grp_lyrics_source),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_sort),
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
                    icon = painterResource(R.drawable.solar_lyrics),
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
                    icon = painterResource(R.drawable.solar_lyrics),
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
                    icon = painterResource(R.drawable.solar_lyrics),
                    title = { Text("Enable BetterLyrics") },
                    description = { Text("Apple Music TTML syllable-synced lyrics") },
                    trailingContent = {
                        ModernSwitch(
                            checked = enableBetterLyrics,
                            onCheckedChange = onEnableBetterLyricsChange
                        )
                    },
                    onClick = { onEnableBetterLyricsChange(!enableBetterLyrics) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_lyrics),
                    title = { Text("Enable BetterLyrics Portato") },
                    description = { Text("QQ Music syllable-synced TTML lyrics") },
                    trailingContent = {
                        ModernSwitch(
                            checked = enableBetterLyricsPortato,
                            onCheckedChange = onEnableBetterLyricsPortatoChange
                        )
                    },
                    onClick = { onEnableBetterLyricsPortatoChange(!enableBetterLyricsPortato) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_lyrics),
                    title = { Text("Enable Bini Lyrics") },
                    description = { Text("Binimum TTML syllable-synced lyrics") },
                    trailingContent = {
                        ModernSwitch(
                            checked = enableBiniLyrics,
                            onCheckedChange = onEnableBiniLyricsChange
                        )
                    },
                    onClick = { onEnableBiniLyricsChange(!enableBiniLyrics) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_lyrics),
                    title = { Text("Enable LrcRed") },
                    description = { Text("ISRC-matched TTML word-synced lyrics") },
                    trailingContent = {
                        ModernSwitch(
                            checked = enableLrcRed,
                            onCheckedChange = onEnableLrcRedChange
                        )
                    },
                    onClick = { onEnableLrcRedChange(!enableLrcRed) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_lyrics),
                    title = { Text("Enable LrcCx") },
                    description = { Text("Multi-source TTML & LRC lyrics") },
                    trailingContent = {
                        ModernSwitch(
                            checked = enableLrcCx,
                            onCheckedChange = onEnableLrcCxChange
                        )
                    },
                    onClick = { onEnableLrcCxChange(!enableLrcCx) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_lyrics),
                    title = { Text("Enable Unison") },
                    description = { Text("Crowdsourced TTML & LRC lyrics") },
                    trailingContent = {
                        ModernSwitch(
                            checked = enableUnison,
                            onCheckedChange = onEnableUnisonChange
                        )
                    },
                    onClick = { onEnableUnisonChange(!enableUnison) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_lyrics),
                    title = { Text("Enable Lyricsify") },
                    description = { Text("Enhanced & line-synced LRC (may require Cloudflare)") },
                    trailingContent = {
                        ModernSwitch(
                            checked = enableLyricsify,
                            onCheckedChange = onEnableLyricsifyChange
                        )
                    },
                    onClick = { onEnableLyricsifyChange(!enableLyricsify) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_lyrics),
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
                    icon = painterResource(R.drawable.solar_lyrics),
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
                    icon = painterResource(R.drawable.solar_lyrics),
                    title = { Text("Enable Genius") },
                    description = { Text("Plain-text lyrics fallback") },
                    trailingContent = {
                        ModernSwitch(
                            checked = enableGenius,
                            onCheckedChange = onEnableGeniusChange
                        )
                    },
                    onClick = { onEnableGeniusChange(!enableGenius) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_cut),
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
                    icon = painterResource(R.drawable.solar_magic_wand),
                    title = { Text("Lyrics Animation Style") },
                    description = {
                        Text(
                            when (lyricsAnimationStyle) {
                                LyricsAnimationStyle.METRO_LYRICS -> "MetroLyrics (Word-by-Word)"
                                LyricsAnimationStyle.APPLE -> "Apple Music"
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
                    icon = painterResource(R.drawable.solar_sort),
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
                    icon = painterResource(R.drawable.solar_cut),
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
                    icon = painterResource(R.drawable.solar_align_left),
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
                    icon = painterResource(R.drawable.solar_text),
                    title = { Text(stringResource(R.string.lyrics_font_Size)) },
                    description = { Text("$lyricFontSize sp") },
                    onClick = { showFontSizeDialog = true }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_font),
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

        FresnelTopBar(
            onBack = { navController.navigateUp() },
            onBackLongClick = { navController.backToMain() },
            title = stringResource(R.string.lyrics_settings_title),
            titleAlpha = titleAlpha,
        )
    }
}