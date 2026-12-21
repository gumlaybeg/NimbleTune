package com.gumlaybeg.nimbletune.ui.screens.settings

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin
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
import com.gumlaybeg.nimbletune.ui.component.ModernSwitch
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButtonSize
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelGroupedSection
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTopBar
import com.gumlaybeg.nimbletune.ui.fresnel.GlassEmphasis
import com.gumlaybeg.nimbletune.ui.fresnel.IosTypography
import com.gumlaybeg.nimbletune.ui.theme.lyricsFontFamily
import com.gumlaybeg.nimbletune.ui.theme.sfProLetterSpacing
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private fun LyricsProviderId.syncTierBadge(): String = when (this) {
    LyricsProviderId.PAXSENIX,
    LyricsProviderId.LRCRED -> "Word"
    LyricsProviderId.YOULYPLUS,
    LyricsProviderId.BETTERLYRICS,
    LyricsProviderId.BETTERLYRICS_PORTATO,
    LyricsProviderId.BINILYRICS -> "Syllable"
    LyricsProviderId.LRCCX,
    LyricsProviderId.UNISON -> "TTML"
    LyricsProviderId.LYRICSIFY,
    LyricsProviderId.LRCLIB,
    LyricsProviderId.KUGOU -> "LRC"
    LyricsProviderId.GENIUS -> "Plain"
}

private fun LyricsAnimationStyle.displayLabel(): String = when (this) {
    LyricsAnimationStyle.METRO_LYRICS -> "MetroLyrics"
    LyricsAnimationStyle.APPLE -> "Apple Music"
    LyricsAnimationStyle.KARAOKE -> "Karaoke"
    LyricsAnimationStyle.GLOW -> "Glow"
    LyricsAnimationStyle.SLIDE -> "Slide"
    LyricsAnimationStyle.FADE -> "Fade"
    LyricsAnimationStyle.NONE -> "None"
}

private fun LyricsAnimationStyle.dialogLabel(): String = when (this) {
    LyricsAnimationStyle.METRO_LYRICS -> "MetroLyrics (Word-by-Word)"
    LyricsAnimationStyle.APPLE -> "Apple Music"
    LyricsAnimationStyle.KARAOKE -> "Karaoke"
    LyricsAnimationStyle.GLOW -> "Glow"
    LyricsAnimationStyle.SLIDE -> "Slide"
    LyricsAnimationStyle.FADE -> "Fade"
    LyricsAnimationStyle.NONE -> "None"
}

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
        defaultValue = LyricsAnimationStyle.METRO_LYRICS,
    )
    val (multilineLrc, onMultilineLrcChange) = rememberPreference(MultilineLrcKey, defaultValue = true)
    val (lyricTrim, onLyricTrimChange) = rememberPreference(LyricTrimKey, defaultValue = false)
    val (lyricFontSize, onLyricFontSizeChange) = rememberPreference(LyricFontSizeKey, defaultValue = 24)
    val (lyricsFont, onLyricsFontChange) = rememberEnumPreference(LyricsFontKey, defaultValue = LyricsFont.INTER)
    val (preferLocalLyric, onPreferLocalLyric) = rememberPreference(LyricSourcePrefKey, defaultValue = true)
    val (priorityRaw, onPriorityRawChange) = rememberPreference(
        LyricsProviderPriorityKey,
        defaultValue = encodeLyricsProviderPriority(DEFAULT_LYRICS_PROVIDER_PRIORITY),
    )

    val currentPriority = remember(priorityRaw) { decodeLyricsProviderPriority(priorityRaw) }

    fun isProviderEnabled(provider: LyricsProviderId): Boolean = when (provider) {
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

    fun setProviderEnabled(provider: LyricsProviderId, enabled: Boolean) {
        when (provider) {
            LyricsProviderId.PAXSENIX -> onEnablePaxsenixChange(enabled)
            LyricsProviderId.YOULYPLUS -> onEnableYouLyPlusChange(enabled)
            LyricsProviderId.BETTERLYRICS -> onEnableBetterLyricsChange(enabled)
            LyricsProviderId.BETTERLYRICS_PORTATO -> onEnableBetterLyricsPortatoChange(enabled)
            LyricsProviderId.BINILYRICS -> onEnableBiniLyricsChange(enabled)
            LyricsProviderId.LRCRED -> onEnableLrcRedChange(enabled)
            LyricsProviderId.LRCCX -> onEnableLrcCxChange(enabled)
            LyricsProviderId.UNISON -> onEnableUnisonChange(enabled)
            LyricsProviderId.LYRICSIFY -> onEnableLyricsifyChange(enabled)
            LyricsProviderId.LRCLIB -> onEnableLrcLibChange(enabled)
            LyricsProviderId.KUGOU -> onEnableKugouChange(enabled)
            LyricsProviderId.GENIUS -> onEnableGeniusChange(enabled)
        }
    }

    val enabledProvidersInOrder = currentPriority.filter(::isProviderEnabled)

    var showFontSizeDialog by rememberSaveable { mutableStateOf(false) }
    var showLyricsFontDialog by rememberSaveable { mutableStateOf(false) }
    var showAnimationStyleDialog by rememberSaveable { mutableStateOf(false) }
    var showPrioritySheet by rememberSaveable { mutableStateOf(false) }

    val mutablePriority = remember { mutableStateListOf<LyricsProviderId>() }
    val mutableEnabled = remember { mutableStateMapOf<LyricsProviderId, Boolean>() }
    val priorityListState = rememberLazyListState()
    val priorityReorderState = rememberReorderableLazyListState(
        lazyListState = priorityListState,
        scrollThresholdPadding = WindowInsets.systemBars.add(
            WindowInsets(top = ListItemHeight, bottom = ListItemHeight),
        ).asPaddingValues(),
    ) { from, to ->
        mutablePriority.move(from.index, to.index)
    }

    LaunchedEffect(showPrioritySheet) {
        if (showPrioritySheet) {
            mutablePriority.clear()
            mutablePriority.addAll(currentPriority)
            mutableEnabled.clear()
            currentPriority.forEach { provider ->
                mutableEnabled[provider] = isProviderEnabled(provider)
            }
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
            onCancel = { showFontSizeDialog = false },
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
            },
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
            valueText = { it.dialogLabel() },
        )
    }

    if (showPrioritySheet) {
        val sheetColors = FresnelTheme.colors
        val sheetEnabledCount = mutablePriority.count { mutableEnabled[it] == true }

        FresnelModalBottomSheet(
            onDismissRequest = { showPrioritySheet = false },
            containerColor = sheetColors.elevatedBackground,
            modifier = Modifier.testTag("lyrics_priority_sheet"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(sheetColors.accent.copy(alpha = 0.14f)),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.solar_sort),
                            contentDescription = null,
                            tint = sheetColors.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Providers & Priority",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = sheetColors.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Toggle sources and drag to set lookup order",
                            style = MaterialTheme.typography.bodySmall,
                            color = sheetColors.secondaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = sheetColors.systemGray5,
                    ) {
                        Text(
                            text = "$sheetEnabledCount/${mutablePriority.size}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = sheetColors.content,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                LazyColumn(
                    state = priorityListState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 420.dp),
                ) {
                    itemsIndexed(items = mutablePriority, key = { _, item -> item.id }) { index, provider ->
                        val isEnabled = mutableEnabled[provider] ?: true
                        ReorderableItem(state = priorityReorderState, key = provider.id) { isDragging ->
                            val rowBg = when {
                                isDragging -> sheetColors.systemGray5
                                index == 0 && isEnabled -> sheetColors.accent.copy(alpha = if (sheetColors.isDark) 0.16f else 0.10f)
                                else -> sheetColors.groupedBackground
                            }
                            val rowShape = RoundedCornerShape(14.dp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (isEnabled) 1f else 0.56f)
                                    .clip(rowShape)
                                    .background(rowBg, rowShape)
                                    .border(
                                        0.5.dp,
                                        if (index == 0 && isEnabled) {
                                            sheetColors.accent.copy(alpha = 0.4f)
                                        } else {
                                            sheetColors.separator.copy(alpha = 0.6f)
                                        },
                                        rowShape,
                                    )
                                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .draggableHandle(),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.solar_drag_handle),
                                        contentDescription = stringResource(R.string.reorder),
                                        tint = sheetColors.tertiaryContent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }

                                Spacer(Modifier.width(4.dp))

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (index == 0 && isEnabled) sheetColors.accent else sheetColors.systemGray5,
                                        ),
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (index == 0 && isEnabled) Color.White else sheetColors.content,
                                    )
                                }

                                Spacer(Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = provider.displayName,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.sp,
                                            ),
                                            color = sheetColors.content,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = sheetColors.systemGray5.copy(alpha = 0.85f),
                                        ) {
                                            Text(
                                                text = provider.syncTierBadge(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = sheetColors.secondaryContent,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = provider.description,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                        color = sheetColors.secondaryContent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Spacer(Modifier.width(6.dp))

                                ModernSwitch(
                                    checked = isEnabled,
                                    onCheckedChange = { checked ->
                                        mutableEnabled[provider] = checked
                                    },
                                )

                                Spacer(Modifier.width(2.dp))

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .alpha(if (index > 0) 1f else 0.28f)
                                            .clickable(enabled = index > 0) {
                                                mutablePriority.move(index, index - 1)
                                            },
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.solar_arrow_up),
                                            contentDescription = stringResource(R.string.move_up),
                                            tint = sheetColors.secondaryContent,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .alpha(if (index < mutablePriority.lastIndex) 1f else 0.28f)
                                            .clickable(enabled = index < mutablePriority.lastIndex) {
                                                mutablePriority.move(index, index + 1)
                                            },
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.solar_arrow_down),
                                            contentDescription = stringResource(R.string.move_down),
                                            tint = sheetColors.secondaryContent,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FresnelButton(
                        size = FresnelButtonSize.Small,
                        onClick = {
                            mutablePriority.clear()
                            mutablePriority.addAll(DEFAULT_LYRICS_PROVIDER_PRIORITY)
                            DEFAULT_LYRICS_PROVIDER_PRIORITY.forEach { provider ->
                                mutableEnabled[provider] = provider != LyricsProviderId.LYRICSIFY
                            }
                        },
                        modifier = Modifier.testTag("lyrics_priority_reset_button"),
                    ) {
                        Text(stringResource(R.string.reset))
                    }
                    Spacer(Modifier.weight(1f))
                    FresnelButton(
                        size = FresnelButtonSize.Small,
                        onClick = { showPrioritySheet = false },
                        modifier = Modifier.testTag("lyrics_priority_cancel_button"),
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                    FresnelButton(
                        emphasis = GlassEmphasis.Prominent,
                        size = FresnelButtonSize.Small,
                        onClick = {
                            onPriorityRawChange(encodeLyricsProviderPriority(mutablePriority))
                            mutableEnabled.forEach { (provider, enabled) ->
                                setProviderEnabled(provider, enabled)
                            }
                            showPrioritySheet = false
                        },
                        modifier = Modifier.testTag("lyrics_priority_confirm_button"),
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
            .background(fresnelColors.groupedBackground),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Spacer(modifier = Modifier.height(52.dp))

            Text(
                text = stringResource(R.string.lyrics_settings_title),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = fresnelColors.content,
                modifier = Modifier.padding(start = 4.dp),
            )

            // Section 1: Compact Lyric Sources card (replaces the repetitive 14-row list).
            FresnelGroupedSection(
                title = stringResource(R.string.grp_lyrics_source),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPrioritySheet = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("lyrics_provider_priority_setting"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SettingsBadgeIcon(
                            iconRes = R.drawable.solar_sort,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Providers & priority",
                                style = IosTypography.body.copy(fontWeight = FontWeight.Medium),
                                color = fresnelColors.content,
                            )
                            Text(
                                text = if (enabledProvidersInOrder.isEmpty()) {
                                    "No providers enabled"
                                } else {
                                    "${enabledProvidersInOrder.size} of ${currentPriority.size} enabled · Tap to manage"
                                },
                                style = IosTypography.caption1,
                                color = fresnelColors.secondaryContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            painter = painterResource(R.drawable.solar_chevron_right),
                            contentDescription = null,
                            tint = fresnelColors.tertiaryContent,
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    if (enabledProvidersInOrder.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        val orderSummary = buildString {
                            append(enabledProvidersInOrder.take(3).joinToString(" · ") { it.displayName })
                            val remaining = enabledProvidersInOrder.size - 3
                            if (remaining > 0) append(" +$remaining")
                        }
                        Text(
                            text = orderSummary,
                            style = IosTypography.caption1,
                            color = fresnelColors.tertiaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                FresnelHairlineDivider(insetStart = 58.dp)

                SettingsToggleRow(
                    iconRes = R.drawable.solar_folder,
                    title = stringResource(R.string.lyrics_prefer_local),
                    subtitle = stringResource(R.string.lyrics_prefer_local_description),
                    checked = preferLocalLyric,
                    onCheckedChange = onPreferLocalLyric,
                )
            }

            // Section 2: Appearance with live animated preview card + inline alignment control.
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Appearance",
                    style = IosTypography.subheadline.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                    ),
                    color = fresnelColors.secondaryContent,
                    modifier = Modifier.padding(start = 16.dp),
                )

                LyricsLivePreviewCard(
                    lyricsFont = lyricsFont,
                    fontSizeSp = lyricFontSize,
                    position = lyricsPosition,
                    animationStyle = lyricsAnimationStyle,
                    multiline = multilineLrc,
                    trimWhitespace = lyricTrim,
                )

                FresnelGroupedSection {
                    SettingsValueRow(
                        iconRes = R.drawable.solar_magic_wand,
                        title = "Animation style",
                        value = lyricsAnimationStyle.displayLabel(),
                        onClick = { showAnimationStyleDialog = true },
                    )

                    FresnelHairlineDivider(insetStart = 58.dp)

                    SettingsValueRow(
                        iconRes = R.drawable.solar_font,
                        title = stringResource(R.string.lyrics_font),
                        value = when (lyricsFont) {
                            LyricsFont.SYSTEM -> stringResource(R.string.lyrics_font_system)
                            LyricsFont.ROBOTO -> stringResource(R.string.lyrics_font_roboto)
                            LyricsFont.INTER -> stringResource(R.string.lyrics_font_inter)
                        },
                        onClick = { showLyricsFontDialog = true },
                        modifier = Modifier.testTag("lyrics_font_setting"),
                    )

                    FresnelHairlineDivider(insetStart = 58.dp)

                    SettingsValueRow(
                        iconRes = R.drawable.solar_text,
                        title = stringResource(R.string.lyrics_font_Size),
                        value = "$lyricFontSize sp",
                        onClick = { showFontSizeDialog = true },
                    )

                    FresnelHairlineDivider(insetStart = 58.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SettingsBadgeIcon(
                                iconRes = R.drawable.solar_align_left,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.lyrics_text_position),
                                style = IosTypography.body.copy(fontWeight = FontWeight.Medium),
                                color = fresnelColors.content,
                            )
                        }

                        LyricsAlignmentSegmentedControl(
                            selected = lyricsPosition,
                            onSelect = onLyricsPositionChange,
                        )
                    }
                }
            }

            // Section 3: Formatting.
            FresnelGroupedSection(
                title = "Formatting",
            ) {
                SettingsToggleRow(
                    iconRes = R.drawable.solar_list,
                    title = stringResource(R.string.lyrics_multiline_title),
                    subtitle = stringResource(R.string.lyrics_multiline_description),
                    checked = multilineLrc,
                    onCheckedChange = onMultilineLrcChange,
                )

                FresnelHairlineDivider(insetStart = 58.dp)

                SettingsToggleRow(
                    iconRes = R.drawable.solar_cut,
                    title = stringResource(R.string.lyrics_trim_title),
                    subtitle = null,
                    checked = lyricTrim,
                    onCheckedChange = onLyricTrimChange,
                )
            }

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

private data class PreviewLyricLine(
    val text: String,
    val startMs: Long,
    val endMs: Long,
)

private val PREVIEW_LYRIC_LINES = listOf(
    PreviewLyricLine("Never gonna give you up", 0L, 2100L),
    PreviewLyricLine("Never gonna let you down", 2100L, 4200L),
    PreviewLyricLine("Never gonna run around and desert you", 4200L, 6700L),
    PreviewLyricLine("Never gonna make you cry", 6700L, 8800L),
)
private const val PREVIEW_LOOP_DURATION_MS = 8800L

@Composable
private fun LyricsLivePreviewCard(
    lyricsFont: LyricsFont,
    fontSizeSp: Int,
    position: LyricsPosition,
    animationStyle: LyricsAnimationStyle,
    multiline: Boolean,
    trimWhitespace: Boolean,
) {
    val fontFamily = remember(lyricsFont) { lyricsFontFamily(lyricsFont) }
    val previewSize = fontSizeSp.coerceIn(14, 22).toFloat()
    val letterSpacing = remember(lyricsFont, previewSize) {
        if (lyricsFont == LyricsFont.INTER) sfProLetterSpacing(previewSize) else TextUnit.Unspecified
    }
    val textAlign = when (position) {
        LyricsPosition.LEFT -> TextAlign.Start
        LyricsPosition.CENTER -> TextAlign.Center
        LyricsPosition.RIGHT -> TextAlign.End
    }
    val transformOrigin = when (position) {
        LyricsPosition.LEFT -> TransformOrigin(0f, 0.5f)
        LyricsPosition.CENTER -> TransformOrigin(0.5f, 0.5f)
        LyricsPosition.RIGHT -> TransformOrigin(1f, 0.5f)
    }

    var playbackPosMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(animationStyle) {
        val startNs = System.nanoTime()
        while (true) {
            withFrameNanos { frameNs ->
                playbackPosMs = ((frameNs - startNs) / 1_000_000L) % PREVIEW_LOOP_DURATION_MS
            }
        }
    }

    val activeIndex = remember(playbackPosMs) {
        PREVIEW_LYRIC_LINES.indexOfFirst { playbackPosMs in it.startMs until it.endMs }
            .takeIf { it >= 0 } ?: 0
    }

    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF161618))
            .border(0.5.dp, Color.White.copy(alpha = 0.10f), shape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (trimWhitespace) 4.dp else 7.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "PREVIEW",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                    ),
                    color = Color.White.copy(alpha = 0.50f),
                )
                Text(
                    text = "${animationStyle.displayLabel()} · $fontSizeSp sp",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = Color.White.copy(alpha = 0.58f),
                )
            }

            Spacer(Modifier.height(2.dp))

            PREVIEW_LYRIC_LINES.forEachIndexed { index, line ->
                val isActive = index == activeIndex
                val distance = kotlin.math.abs(index - activeIndex)
                val targetAlpha = when {
                    isActive -> 1f
                    animationStyle == LyricsAnimationStyle.NONE -> 0.36f
                    animationStyle == LyricsAnimationStyle.FADE -> when (distance) {
                        1 -> 0.32f
                        else -> 0.15f
                    }
                    animationStyle == LyricsAnimationStyle.GLOW -> when (distance) {
                        1 -> 0.24f
                        else -> 0.13f
                    }
                    else -> when (distance) {
                        1 -> 0.34f
                        else -> 0.18f
                    }
                }
                val lineAlpha by animateFloatAsState(
                    targetValue = targetAlpha,
                    animationSpec = when (animationStyle) {
                        LyricsAnimationStyle.NONE -> snap()
                        LyricsAnimationStyle.FADE -> tween(durationMillis = 620, easing = FastOutSlowInEasing)
                        LyricsAnimationStyle.GLOW -> tween(durationMillis = 460, easing = FastOutSlowInEasing)
                        LyricsAnimationStyle.SLIDE -> tween(durationMillis = 340, easing = FastOutSlowInEasing)
                        else -> tween(durationMillis = 280)
                    },
                    label = "previewLineAlpha_$index",
                )
                val lineScale by animateFloatAsState(
                    targetValue = when {
                        animationStyle == LyricsAnimationStyle.NONE -> 1f
                        animationStyle == LyricsAnimationStyle.APPLE && isActive -> 1.045f
                        animationStyle == LyricsAnimationStyle.GLOW && isActive -> 1.04f
                        animationStyle == LyricsAnimationStyle.SLIDE && isActive -> 1.03f
                        animationStyle == LyricsAnimationStyle.KARAOKE && isActive -> 1.02f
                        animationStyle == LyricsAnimationStyle.FADE && !isActive -> 0.96f
                        else -> 1f
                    },
                    animationSpec = when (animationStyle) {
                        LyricsAnimationStyle.NONE -> snap()
                        LyricsAnimationStyle.FADE -> tween(durationMillis = 620, easing = FastOutSlowInEasing)
                        LyricsAnimationStyle.SLIDE -> spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                        else -> spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                    },
                    label = "previewLineScale_$index",
                )
                val slideX by animateFloatAsState(
                    targetValue = when {
                        animationStyle != LyricsAnimationStyle.SLIDE || isActive -> 0f
                        position == LyricsPosition.RIGHT -> 26f
                        position == LyricsPosition.CENTER -> 0f
                        else -> -26f
                    },
                    animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
                    label = "previewSlideX_$index",
                )
                val slideY by animateFloatAsState(
                    targetValue = when {
                        isActive -> 0f
                        animationStyle == LyricsAnimationStyle.SLIDE -> 8f
                        animationStyle == LyricsAnimationStyle.FADE -> 6f
                        else -> 0f
                    },
                    animationSpec = when (animationStyle) {
                        LyricsAnimationStyle.FADE -> tween(durationMillis = 620, easing = FastOutSlowInEasing)
                        LyricsAnimationStyle.SLIDE -> spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                        else -> snap()
                    },
                    label = "previewSlideY_$index",
                )

                val lineProgress = if (isActive) {
                    ((playbackPosMs - line.startMs).toFloat() / (line.endMs - line.startMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
                } else 0f

                val glowAlpha = if (animationStyle == LyricsAnimationStyle.GLOW && isActive) {
                    0.55f + 0.35f * sin(lineProgress * PI.toFloat() * 2f)
                } else 0f

                val baseStyle = TextStyle(
                    fontFamily = fontFamily,
                    fontSize = previewSize.sp,
                    lineHeight = (previewSize * (if (trimWhitespace) 1.15f else 1.24f)).sp,
                    letterSpacing = letterSpacing,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                    textAlign = textAlign,
                    shadow = when {
                        animationStyle == LyricsAnimationStyle.GLOW && isActive -> Shadow(
                            color = Color.White.copy(alpha = glowAlpha),
                            offset = Offset.Zero,
                            blurRadius = 24f,
                        )
                        animationStyle == LyricsAnimationStyle.SLIDE && isActive -> Shadow(
                            color = Color.White.copy(alpha = 0.22f),
                            offset = Offset(0f, 2f),
                            blurRadius = 8f,
                        )
                        else -> null
                    },
                )

                val usesWordSweep = isActive && (
                    animationStyle == LyricsAnimationStyle.METRO_LYRICS ||
                        animationStyle == LyricsAnimationStyle.APPLE ||
                        animationStyle == LyricsAnimationStyle.KARAOKE ||
                        animationStyle == LyricsAnimationStyle.GLOW
                    )

                val renderedText = remember(line.text, lineProgress, animationStyle, isActive, lineAlpha, previewSize) {
                    if (!usesWordSweep) {
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = Color.White.copy(alpha = lineAlpha))) {
                                append(line.text)
                            }
                        }
                    } else {
                        val words = line.text.split(' ')
                        val wordCount = words.size.coerceAtLeast(1)
                        buildAnnotatedString {
                            words.forEachIndexed { wIdx, word ->
                                if (wIdx > 0) append(" ")
                                val wStart = wIdx.toFloat() / wordCount
                                val wEnd = (wIdx + 1).toFloat() / wordCount
                                val wProg = ((lineProgress - wStart) / (wEnd - wStart).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                                val isCurrentWord = wProg > 0f && wProg < 1f

                                if (animationStyle == LyricsAnimationStyle.METRO_LYRICS && isCurrentWord) {
                                    // Per-character sweep within the active word for crisp MetroLyrics feedback
                                    val chars = word.length.coerceAtLeast(1)
                                    word.forEachIndexed { cIdx, ch ->
                                        val cProg = ((wProg * chars) - cIdx).coerceIn(0f, 1f)
                                        val chAlpha = 0.42f + 0.58f * cProg
                                        val popScale = (1f + 0.06f * sin(cProg * PI.toFloat()))
                                        withStyle(
                                            SpanStyle(
                                                color = Color.White.copy(alpha = chAlpha),
                                                fontSize = (previewSize * popScale).sp,
                                            )
                                        ) {
                                            append(ch)
                                        }
                                    }
                                } else if (animationStyle == LyricsAnimationStyle.KARAOKE) {
                                    val wordAlpha = if (wProg >= 1f) 1f else if (wProg > 0f) 0.55f + 0.45f * wProg else 0.40f
                                    withStyle(
                                        SpanStyle(
                                            color = Color.White.copy(alpha = wordAlpha),
                                            background = if (isCurrentWord) Color.White.copy(alpha = 0.16f) else Color.Transparent,
                                        )
                                    ) {
                                        append(word)
                                    }
                                } else {
                                    val wordAlpha = 0.40f + 0.60f * wProg
                                    withStyle(
                                        SpanStyle(color = Color.White.copy(alpha = wordAlpha))
                                    ) {
                                        append(word)
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = renderedText,
                    style = baseStyle,
                    maxLines = if (multiline) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            this.transformOrigin = transformOrigin
                            scaleX = lineScale
                            scaleY = lineScale
                            translationX = slideX
                            translationY = slideY
                        },
                )
            }
        }
    }
}

@Composable
private fun LyricsAlignmentSegmentedControl(
    selected: LyricsPosition,
    onSelect: (LyricsPosition) -> Unit,
) {
    val colors = FresnelTheme.colors
    val containerShape = RoundedCornerShape(10.dp)
    val thumbShape = RoundedCornerShape(8.dp)

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(colors.systemGray5)
            .padding(3.dp),
    ) {
        LyricsPosition.entries.forEach { option ->
            val isSelected = option == selected
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) {
                    if (colors.isDark) Color(0xFF3A3A3C) else Color.White
                } else {
                    Color.Transparent
                },
                animationSpec = tween(durationMillis = 180),
                label = "align_segment_bg",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.content else colors.secondaryContent,
                animationSpec = tween(durationMillis = 180),
                label = "align_segment_text",
            )
            val label = when (option) {
                LyricsPosition.LEFT -> stringResource(R.string.left)
                LyricsPosition.CENTER -> stringResource(R.string.center)
                LyricsPosition.RIGHT -> stringResource(R.string.right)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(thumbShape)
                    .background(bgColor, thumbShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(option) },
                    )
                    .padding(vertical = 7.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = textColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SettingsBadgeIcon(
    @DrawableRes iconRes: Int,
) {
    val colors = FresnelTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.systemGray5),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.content.copy(alpha = 0.84f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SettingsValueRow(
    @DrawableRes iconRes: Int,
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        SettingsBadgeIcon(iconRes = iconRes)
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = IosTypography.body.copy(fontWeight = FontWeight.Medium),
            color = colors.content,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = IosTypography.body.copy(fontSize = 15.sp),
            color = colors.secondaryContent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            painter = painterResource(R.drawable.solar_chevron_right),
            contentDescription = null,
            tint = colors.tertiaryContent,
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
private fun SettingsToggleRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        SettingsBadgeIcon(iconRes = iconRes)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = IosTypography.body.copy(fontWeight = FontWeight.Medium),
                color = colors.content,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = IosTypography.caption1,
                    color = colors.secondaryContent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        ModernSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}