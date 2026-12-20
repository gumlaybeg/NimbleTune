package com.gumlaybeg.nimbletune.ui.screens.settings

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AnimatedAlbumArtworkKey
import com.gumlaybeg.nimbletune.constants.ClassicItemsDesignKey
import com.gumlaybeg.nimbletune.constants.EnableAppleMusicCanvasKey
import com.gumlaybeg.nimbletune.constants.EnableArtistCanvasKey
import com.gumlaybeg.nimbletune.constants.EnableAvidCanvasKey
import com.gumlaybeg.nimbletune.constants.CustomBackgroundColorKey
import com.gumlaybeg.nimbletune.constants.CustomPrimaryColorKey
import com.gumlaybeg.nimbletune.constants.CustomSecondaryColorKey
import com.gumlaybeg.nimbletune.constants.CustomSurfaceColorKey
import com.gumlaybeg.nimbletune.constants.CustomTertiaryColorKey
import com.gumlaybeg.nimbletune.constants.CustomThemeContrastKey
import com.gumlaybeg.nimbletune.constants.CustomThemeSeedColorKey
import com.gumlaybeg.nimbletune.constants.CustomThemeStyle
import com.gumlaybeg.nimbletune.constants.CustomThemeStyleKey
import com.gumlaybeg.nimbletune.constants.CustomUseBackgroundOverrideKey
import com.gumlaybeg.nimbletune.constants.CustomUsePrimaryOverrideKey
import com.gumlaybeg.nimbletune.constants.CustomUseSecondaryOverrideKey
import com.gumlaybeg.nimbletune.constants.CustomUseSurfaceOverrideKey
import com.gumlaybeg.nimbletune.constants.CustomUseSystemDynamicKey
import com.gumlaybeg.nimbletune.constants.CustomUseTertiaryOverrideKey
import com.gumlaybeg.nimbletune.constants.DarkModeKey
import com.gumlaybeg.nimbletune.constants.DefaultOpenTabKey
import com.gumlaybeg.nimbletune.constants.DefaultOpenTabNewKey
import com.gumlaybeg.nimbletune.constants.DynamicThemeKey
import com.gumlaybeg.nimbletune.constants.EnabledTabsKey
import com.gumlaybeg.nimbletune.constants.FlatSubfoldersKey
import com.gumlaybeg.nimbletune.constants.GlassPerformanceKey
import com.gumlaybeg.nimbletune.constants.LiquidGlassKey
import com.gumlaybeg.nimbletune.constants.ListItemHeight
import com.gumlaybeg.nimbletune.constants.NewInterfaceKey
import com.gumlaybeg.nimbletune.constants.PlayerBackgroundStyleKey
import com.gumlaybeg.nimbletune.constants.PureBlackKey
import com.gumlaybeg.nimbletune.constants.ReduceAnimationKey
import com.gumlaybeg.nimbletune.constants.ReduceDynamicBlurKey
import com.gumlaybeg.nimbletune.constants.ShowLikedAndDownloadedPlaylist
import com.gumlaybeg.nimbletune.constants.SlimNavBarKey
import com.gumlaybeg.nimbletune.constants.SwipeToSkip
import com.gumlaybeg.nimbletune.constants.SwipeToQueueKey
import com.gumlaybeg.nimbletune.constants.AppTextSize
import com.gumlaybeg.nimbletune.constants.AppTextSizeKey
import com.gumlaybeg.nimbletune.constants.ThumbnailCornerRadius
import com.gumlaybeg.nimbletune.constants.UseSystemFontKey
import com.gumlaybeg.nimbletune.extensions.move
import com.gumlaybeg.nimbletune.ui.component.ActionPromptDialog
import com.gumlaybeg.nimbletune.ui.component.EnumDialog
import com.gumlaybeg.nimbletune.ui.component.ExpressiveSettingGroup
import com.gumlaybeg.nimbletune.ui.component.InfoLabel
import com.gumlaybeg.nimbletune.ui.component.Material3SettingsItem
import com.gumlaybeg.nimbletune.ui.component.ModernSwitch
import com.gumlaybeg.nimbletune.ui.fresnel.GlassEmphasis
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelAlertDialog
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButtonSize
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelGroupedSection
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelSlider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTopBar
import com.gumlaybeg.nimbletune.ui.theme.DefaultThemeColor
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.utils.decodeTabString
import com.gumlaybeg.nimbletune.utils.encodeTabString
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.math.roundToInt
import androidx.compose.ui.res.painterResource

const val DEFAULT_ENABLED_TABS = "HSABLF"

private enum class ThemeColorTarget {
    SEED, PRIMARY, SECONDARY, TERTIARY, BACKGROUND, SURFACE
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val (dynamicTheme, onDynamicThemeChange) = rememberPreference(DynamicThemeKey, defaultValue = true)
    val (playerBackground, onPlayerBackgroundChange) = rememberEnumPreference(key = PlayerBackgroundStyleKey, defaultValue = PlayerBackgroundStyle.LIVE_MESH)
    val (darkMode, onDarkModeChange) = rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val (pureBlack, onPureBlackChange) = rememberPreference(PureBlackKey, defaultValue = false)
    val (enabledTabs, onEnabledTabsChange) = rememberPreference(EnabledTabsKey, defaultValue = DEFAULT_ENABLED_TABS)
    val (defaultOpenTab, onDefaultOpenTabChange) = rememberEnumPreference(DefaultOpenTabKey, defaultValue = NavigationTab.HOME)
    val (defaultOpenTabNew, onDefaultOpenTabNewChange) = rememberEnumPreference(DefaultOpenTabNewKey, defaultValue = NavigationTabNew.HOME)
    val (newInterfaceStyle, onNewInterfaceStyleChange) = rememberPreference(key = NewInterfaceKey, defaultValue = true)
    val (liquidGlass, onLiquidGlassChange) = rememberPreference(key = LiquidGlassKey, defaultValue = true)
    val (glassPerformance, onGlassPerformanceChange) = rememberPreference(key = GlassPerformanceKey, defaultValue = false)
    val (reduceAnimation, onReduceAnimationChange) = rememberPreference(key = ReduceAnimationKey, defaultValue = false)
    val (reduceDynamicBlur, onReduceDynamicBlurChange) = rememberPreference(key = ReduceDynamicBlurKey, defaultValue = false)
    val (showLikedAndDownloadedPlaylist, onShowLikedAndDownloadedPlaylistChange) = rememberPreference(key = ShowLikedAndDownloadedPlaylist, defaultValue = true)
    val (swipe2Queue, onSwipe2QueueChange) = rememberPreference(SwipeToQueueKey, defaultValue = true)
    val (slimNav, onSlimNavChange) = rememberPreference(SlimNavBarKey, defaultValue = false)
    val (flatSubfolders, onFlatSubfoldersChange) = rememberPreference(FlatSubfoldersKey, defaultValue = true)
    val (classicItemsDesign, onClassicItemsDesignChange) = rememberPreference(ClassicItemsDesignKey, defaultValue = false)
    val (useSystemFont, onUseSystemFontChange) = rememberPreference(UseSystemFontKey, defaultValue = false)
    val (appTextSize, onAppTextSizeChange) = rememberEnumPreference(AppTextSizeKey, defaultValue = AppTextSize.FOLLOW_SYSTEM)

    val defaultSeedArgb = remember { DefaultThemeColor.toArgb() }
    val (customUseSystemDynamic, onCustomUseSystemDynamicChange) = rememberPreference(CustomUseSystemDynamicKey, defaultValue = false)
    val (customSeedColor, onCustomSeedColorChange) = rememberPreference(CustomThemeSeedColorKey, defaultValue = defaultSeedArgb)
    val (customThemeStyle, onCustomThemeStyleChange) = rememberEnumPreference(CustomThemeStyleKey, defaultValue = CustomThemeStyle.TONAL_SPOT)
    val (customThemeContrast, onCustomThemeContrastChange) = rememberPreference(CustomThemeContrastKey, defaultValue = 0f)
    val (usePrimaryOverride, onUsePrimaryOverrideChange) = rememberPreference(CustomUsePrimaryOverrideKey, defaultValue = false)
    val (customPrimaryColor, onCustomPrimaryColorChange) = rememberPreference(CustomPrimaryColorKey, defaultValue = defaultSeedArgb)
    val (useSecondaryOverride, onUseSecondaryOverrideChange) = rememberPreference(CustomUseSecondaryOverrideKey, defaultValue = false)
    val (customSecondaryColor, onCustomSecondaryColorChange) = rememberPreference(CustomSecondaryColorKey, defaultValue = defaultSeedArgb)
    val (useTertiaryOverride, onUseTertiaryOverrideChange) = rememberPreference(CustomUseTertiaryOverrideKey, defaultValue = false)
    val (customTertiaryColor, onCustomTertiaryColorChange) = rememberPreference(CustomTertiaryColorKey, defaultValue = 0xFF7D5260.toInt())
    val (useBackgroundOverride, onUseBackgroundOverrideChange) = rememberPreference(CustomUseBackgroundOverrideKey, defaultValue = false)
    val (customBackgroundColor, onCustomBackgroundColorChange) = rememberPreference(CustomBackgroundColorKey, defaultValue = 0xFF141218.toInt())
    val (useSurfaceOverride, onUseSurfaceOverrideChange) = rememberPreference(CustomUseSurfaceOverrideKey, defaultValue = false)
    val (customSurfaceColor, onCustomSurfaceColorChange) = rememberPreference(CustomSurfaceColorKey, defaultValue = 0xFF1D1B20.toInt())

    val availableBackgroundStyles = PlayerBackgroundStyle.entries.filter {
        it != PlayerBackgroundStyle.BLUR || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }

    var showDarkModeDialog by rememberSaveable { mutableStateOf(false) }
    var showPlayerBackgroundDialog by rememberSaveable { mutableStateOf(false) }
    var showDefaultOpenTabDialog by rememberSaveable { mutableStateOf(false) }
    var showTabArrangement by rememberSaveable { mutableStateOf(false) }
    var showThemeStyleDialog by rememberSaveable { mutableStateOf(false) }
    var showContrastDialog by rememberSaveable { mutableStateOf(false) }
    var showAppTextSizeDialog by rememberSaveable { mutableStateOf(false) }
    var activeColorTarget by remember { mutableStateOf<ThemeColorTarget?>(null) }

    val mutableTabs = remember { mutableStateListOf<NavigationTab>() }
    val lazySongsListState = rememberLazyListState()
    var dragInfo by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val reorderableState = rememberReorderableLazyListState(
        lazyListState = lazySongsListState,
        scrollThresholdPadding = WindowInsets.systemBars.add(
            WindowInsets(top = ListItemHeight, bottom = ListItemHeight)
        ).asPaddingValues()
    ) { from, to ->
        val currentDragInfo = dragInfo
        dragInfo = if (currentDragInfo == null) from.index to to.index else currentDragInfo.first to to.index
        mutableTabs.move(from.index, to.index)
    }

    fun updateTabs() {
        mutableTabs.apply {
            clear()
            val enabled = decodeTabString(enabledTabs)
            addAll(enabled)
            add(NavigationTab.NULL)
            addAll(NavigationTab.entries.filter { item -> enabled.none { it == item || item == NavigationTab.NULL } })
        }
    }

    LaunchedEffect(showTabArrangement) {
        updateTabs()
    }

    if (showDarkModeDialog) {
        EnumDialog(
            onDismiss = { showDarkModeDialog = false },
            onSelect = {
                onDarkModeChange(it)
                showDarkModeDialog = false
            },
            title = stringResource(R.string.dark_theme),
            current = darkMode,
            values = DarkMode.entries.toList(),
            valueText = {
                when (it) {
                    DarkMode.ON -> stringResource(R.string.dark_theme_on)
                    DarkMode.OFF -> stringResource(R.string.dark_theme_off)
                    DarkMode.AUTO -> stringResource(R.string.dark_theme_follow_system)
                }
            }
        )
    }

    if (showAppTextSizeDialog) {
        EnumDialog(
            onDismiss = { showAppTextSizeDialog = false },
            onSelect = {
                onAppTextSizeChange(it)
                showAppTextSizeDialog = false
            },
            title = stringResource(R.string.app_text_size),
            current = appTextSize,
            values = AppTextSize.entries.toList(),
            valueText = {
                when (it) {
                    AppTextSize.SMALL -> stringResource(R.string.app_text_size_small)
                    AppTextSize.MEDIUM -> stringResource(R.string.app_text_size_medium)
                    AppTextSize.FOLLOW_SYSTEM -> stringResource(R.string.app_text_size_follow_system)
                    AppTextSize.LARGE -> stringResource(R.string.app_text_size_large)
                    AppTextSize.EXTRA_LARGE -> stringResource(R.string.app_text_size_extra_large)
                }
            }
        )
    }

    if (showThemeStyleDialog) {
        EnumDialog(
            onDismiss = { showThemeStyleDialog = false },
            onSelect = {
                onCustomThemeStyleChange(it)
                showThemeStyleDialog = false
            },
            title = stringResource(R.string.custom_theme_style),
            current = customThemeStyle,
            values = CustomThemeStyle.entries.toList(),
            valueText = {
                when (it) {
                    CustomThemeStyle.TONAL_SPOT -> "Tonal Spot (Material 3)"
                    CustomThemeStyle.VIBRANT -> "Vibrant"
                    CustomThemeStyle.EXPRESSIVE -> "Expressive"
                    CustomThemeStyle.FIDELITY -> "Fidelity"
                    CustomThemeStyle.CONTENT -> "Content"
                    CustomThemeStyle.RAINBOW -> "Rainbow"
                    CustomThemeStyle.FRUIT_SALAD -> "Fruit Salad"
                    CustomThemeStyle.NEUTRAL -> "Neutral"
                    CustomThemeStyle.MONOCHROME -> "Monochrome"
                }
            }
        )
    }

    if (showContrastDialog) {
        var tempContrast by remember(customThemeContrast) { mutableFloatStateOf(customThemeContrast) }
        FresnelAlertDialog(
            onDismissRequest = { showContrastDialog = false },
            title = { Text(stringResource(R.string.custom_theme_contrast)) },
            buttons = {
                FresnelButton(
                    size = FresnelButtonSize.Small,
                    onClick = { showContrastDialog = false }
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
                FresnelButton(
                    emphasis = GlassEmphasis.Prominent,
                    size = FresnelButtonSize.Small,
                    onClick = {
                        onCustomThemeContrastChange(tempContrast)
                        showContrastDialog = false
                    }
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = when {
                        tempContrast < -0.2f -> "Reduced (${String.format("%.2f", tempContrast)})"
                        tempContrast > 0.7f -> "High (${String.format("%.2f", tempContrast)})"
                        tempContrast > 0.2f -> "Medium (${String.format("%.2f", tempContrast)})"
                        else -> "Standard (${String.format("%.2f", tempContrast)})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FresnelSlider(
                    value = tempContrast,
                    onValueChange = { tempContrast = it },
                    valueRange = -1f..1f
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("Standard" to 0f, "Medium" to 0.5f, "High" to 1f).forEach { (label, preset) ->
                        FresnelButton(
                            onClick = { tempContrast = preset },
                            size = FresnelButtonSize.Small,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(label)
                        }
                    }
                }
            }
        }
    }

    activeColorTarget?.let { target ->
        val initialArgb = when (target) {
            ThemeColorTarget.SEED -> customSeedColor
            ThemeColorTarget.PRIMARY -> if (usePrimaryOverride) customPrimaryColor else MaterialTheme.colorScheme.primary.toArgb()
            ThemeColorTarget.SECONDARY -> if (useSecondaryOverride) customSecondaryColor else MaterialTheme.colorScheme.secondary.toArgb()
            ThemeColorTarget.TERTIARY -> if (useTertiaryOverride) customTertiaryColor else MaterialTheme.colorScheme.tertiary.toArgb()
            ThemeColorTarget.BACKGROUND -> if (useBackgroundOverride) customBackgroundColor else MaterialTheme.colorScheme.background.toArgb()
            ThemeColorTarget.SURFACE -> if (useSurfaceOverride) customSurfaceColor else MaterialTheme.colorScheme.surface.toArgb()
        }
        val titleText = when (target) {
            ThemeColorTarget.SEED -> stringResource(R.string.custom_theme_seed)
            ThemeColorTarget.PRIMARY -> stringResource(R.string.custom_theme_primary)
            ThemeColorTarget.SECONDARY -> stringResource(R.string.custom_theme_secondary)
            ThemeColorTarget.TERTIARY -> stringResource(R.string.custom_theme_tertiary)
            ThemeColorTarget.BACKGROUND -> stringResource(R.string.custom_theme_background)
            ThemeColorTarget.SURFACE -> stringResource(R.string.custom_theme_surface)
        }
        CustomColorPickerDialog(
            title = titleText,
            initialColor = Color(initialArgb),
            canResetToAuto = target != ThemeColorTarget.SEED,
            onDismiss = { activeColorTarget = null },
            onResetToAuto = {
                when (target) {
                    ThemeColorTarget.PRIMARY -> onUsePrimaryOverrideChange(false)
                    ThemeColorTarget.SECONDARY -> onUseSecondaryOverrideChange(false)
                    ThemeColorTarget.TERTIARY -> onUseTertiaryOverrideChange(false)
                    ThemeColorTarget.BACKGROUND -> onUseBackgroundOverrideChange(false)
                    ThemeColorTarget.SURFACE -> onUseSurfaceOverrideChange(false)
                    ThemeColorTarget.SEED -> onCustomSeedColorChange(defaultSeedArgb)
                }
                activeColorTarget = null
            },
            onConfirm = { chosen ->
                val argb = chosen.toArgb()
                when (target) {
                    ThemeColorTarget.SEED -> {
                        onCustomUseSystemDynamicChange(false)
                        onCustomSeedColorChange(argb)
                    }
                    ThemeColorTarget.PRIMARY -> {
                        onCustomPrimaryColorChange(argb)
                        onUsePrimaryOverrideChange(true)
                    }
                    ThemeColorTarget.SECONDARY -> {
                        onCustomSecondaryColorChange(argb)
                        onUseSecondaryOverrideChange(true)
                    }
                    ThemeColorTarget.TERTIARY -> {
                        onCustomTertiaryColorChange(argb)
                        onUseTertiaryOverrideChange(true)
                    }
                    ThemeColorTarget.BACKGROUND -> {
                        onCustomBackgroundColorChange(argb)
                        onUseBackgroundOverrideChange(true)
                    }
                    ThemeColorTarget.SURFACE -> {
                        onCustomSurfaceColorChange(argb)
                        onUseSurfaceOverrideChange(true)
                    }
                }
                activeColorTarget = null
            }
        )
    }

    if (showPlayerBackgroundDialog) {
        EnumDialog(
            onDismiss = { showPlayerBackgroundDialog = false },
            onSelect = {
                onPlayerBackgroundChange(it)
                showPlayerBackgroundDialog = false
            },
            title = stringResource(R.string.player_background_style),
            current = playerBackground,
            values = availableBackgroundStyles,
            valueText = {
                when (it) {
                    PlayerBackgroundStyle.DEFAULT -> stringResource(R.string.player_background_default)
                    PlayerBackgroundStyle.GRADIENT -> stringResource(R.string.player_background_gradient)
                    PlayerBackgroundStyle.BLUR -> stringResource(R.string.player_background_blur)
                    PlayerBackgroundStyle.GLOW_ANIMATED -> "Glow Animated"
                    PlayerBackgroundStyle.LIVE_MESH -> "Live Mesh"
                    PlayerBackgroundStyle.IMMERSIVE_ARTWORK -> "Immersive Artwork"
                }
            }
        )
    }

    if (showDefaultOpenTabDialog) {
        if (newInterfaceStyle) {
            EnumDialog(
                onDismiss = { showDefaultOpenTabDialog = false },
                onSelect = {
                    onDefaultOpenTabNewChange(it)
                    showDefaultOpenTabDialog = false
                },
                title = stringResource(R.string.default_open_tab),
                current = defaultOpenTabNew,
                values = NavigationTabNew.entries.toList(),
                valueText = {
                    when (it) {
                        NavigationTabNew.HOME -> stringResource(R.string.home)
                        NavigationTabNew.LIBRARY -> stringResource(R.string.library)
                    }
                }
            )
        } else {
            EnumDialog(
                onDismiss = { showDefaultOpenTabDialog = false },
                onSelect = {
                    onDefaultOpenTabChange(it)
                    showDefaultOpenTabDialog = false
                },
                title = stringResource(R.string.default_open_tab),
                current = defaultOpenTab,
                values = NavigationTab.entries.filter { it != NavigationTab.NULL },
                valueText = {
                    when (it) {
                        NavigationTab.HOME -> stringResource(R.string.home)
                        NavigationTab.SONG -> stringResource(R.string.songs)
                        NavigationTab.FOLDERS -> stringResource(R.string.folders)
                        NavigationTab.ARTIST -> stringResource(R.string.artists)
                        NavigationTab.ALBUM -> stringResource(R.string.albums)
                        NavigationTab.PLAYLIST -> stringResource(R.string.playlists)
                        else -> ""
                    }
                }
            )
        }
    }

    if (showTabArrangement) {
        ActionPromptDialog(
            title = stringResource(R.string.tab_arrangement),
            onDismiss = { showTabArrangement = false },
            onConfirm = {
                var encoded = encodeTabString(mutableTabs)
                if (!mutableTabs.contains(defaultOpenTab)) {
                    onDefaultOpenTabChange(NavigationTab.HOME)
                }
                if (!encoded.contains('H')) {
                    encoded += "H"
                }
                onEnabledTabsChange(encoded)
                showTabArrangement = false
            },
            onReset = {
                onEnabledTabsChange(DEFAULT_ENABLED_TABS)
                updateTabs()
            },
            onCancel = { showTabArrangement = false },
            scrollableContent = false,
        ) {
            LazyColumn(
                state = lazySongsListState,
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .padding(vertical = 12.dp)
                    .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(ThumbnailCornerRadius))
            ) {
                itemsIndexed(items = mutableTabs, key = { _, item -> item.hashCode() }) { _, tab ->
                    ReorderableItem(state = reorderableState, key = tab.hashCode()) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(horizontal = 24.dp, vertical = 8.dp)
                                .fillMaxWidth()
                        ) {
                            Text(
                                text = when (tab) {
                                    NavigationTab.HOME -> stringResource(R.string.home)
                                    NavigationTab.SONG -> stringResource(R.string.songs)
                                    NavigationTab.FOLDERS -> stringResource(R.string.folders)
                                    NavigationTab.ARTIST -> stringResource(R.string.artists)
                                    NavigationTab.ALBUM -> stringResource(R.string.albums)
                                    NavigationTab.PLAYLIST -> stringResource(R.string.playlists)
                                    else -> stringResource(R.string.tab_arrangement_disable_tip)
                                }
                            )
                            Icon(
                                painter = painterResource(R.drawable.solar_drag_handle),
                                contentDescription = null,
                                modifier = Modifier.draggableHandle()
                            )
                        }
                    }
                }
            }
            InfoLabel(stringResource(R.string.tab_arrangement_home_required))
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
            text = stringResource(R.string.appearance),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = fresnelColors.content,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )

        val isSystemDark = isSystemInDarkTheme()
        val isDarkThemeActive = darkMode == DarkMode.ON || (darkMode == DarkMode.AUTO && isSystemDark)

        FresnelGroupedSection(
            title = stringResource(R.string.theme),
            cornerRadius = 18.dp,
        ) {
            // Dynamic theme
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = fresnelColors.content.copy(alpha = 0.08f)),
                        onClick = { onDynamicThemeChange(!dynamicTheme) },
                    )
                    .padding(horizontal = 16.dp, vertical = 13.dp),
            ) {
                Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.solar_palette),
                        contentDescription = null,
                        tint = fresnelColors.accent,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.enable_dynamic_theme),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = fresnelColors.content,
                        fontWeight = FontWeight.Normal,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                ModernSwitch(
                    checked = dynamicTheme,
                    onCheckedChange = onDynamicThemeChange,
                )
            }

            FresnelHairlineDivider(insetStart = 54.dp)

            // Dark theme
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = fresnelColors.content.copy(alpha = 0.08f)),
                        onClick = { showDarkModeDialog = true },
                    )
                    .padding(horizontal = 16.dp, vertical = 13.dp),
            ) {
                Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.solar_moon),
                        contentDescription = null,
                        tint = fresnelColors.accent,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(R.string.dark_theme),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = fresnelColors.content,
                            fontWeight = FontWeight.Normal,
                        ),
                    )
                    Text(
                        text = when (darkMode) {
                            DarkMode.ON -> stringResource(R.string.dark_theme_on)
                            DarkMode.OFF -> stringResource(R.string.dark_theme_off)
                            DarkMode.AUTO -> stringResource(R.string.dark_theme_follow_system)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = fresnelColors.secondaryContent,
                        ),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    painter = painterResource(R.drawable.solar_chevron_right),
                    contentDescription = null,
                    tint = fresnelColors.tertiaryContent,
                    modifier = Modifier.size(20.dp),
                )
            }

            // Pure black — hidden when dark theme is off, revealed with iOS spring animation
            AnimatedVisibility(
                visible = isDarkThemeActive,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
                    expandFrom = Alignment.Top,
                ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                exit = shrinkVertically(
                    animationSpec = spring(dampingRatio = 0.94f, stiffness = 420f),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(animationSpec = tween(durationMillis = 150)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    FresnelHairlineDivider(insetStart = 54.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = fresnelColors.content.copy(alpha = 0.08f)),
                                onClick = { onPureBlackChange(!pureBlack) },
                            )
                            .padding(horizontal = 16.dp, vertical = 13.dp)
                            .testTag("pure_black_setting_row"),
                    ) {
                        Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.solar_contrast),
                                contentDescription = null,
                                tint = fresnelColors.accent,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.pure_black),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = fresnelColors.content,
                                fontWeight = FontWeight.Normal,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(12.dp))
                        ModernSwitch(
                            checked = pureBlack,
                            onCheckedChange = onPureBlackChange,
                        )
                    }
                }
            }

            FresnelHairlineDivider(insetStart = 54.dp)

            // Animated album artwork
            val (animatedAlbumArtwork, onAnimatedAlbumArtworkChange) = rememberPreference(
                key = AnimatedAlbumArtworkKey,
                defaultValue = true
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = fresnelColors.content.copy(alpha = 0.08f)),
                        onClick = { onAnimatedAlbumArtworkChange(!animatedAlbumArtwork) },
                    )
                    .padding(horizontal = 16.dp, vertical = 13.dp)
                    .testTag("animated_album_artwork_setting_row"),
            ) {
                Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.solar_video),
                        contentDescription = null,
                        tint = fresnelColors.accent,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "Animated album artwork",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = fresnelColors.content,
                            fontWeight = FontWeight.Normal,
                        ),
                    )
                    Text(
                        text = "Play Apple Music motion covers on album pages when available",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = fresnelColors.secondaryContent,
                        ),
                    )
                }
                Spacer(Modifier.width(12.dp))
                ModernSwitch(
                    checked = animatedAlbumArtwork,
                    onCheckedChange = onAnimatedAlbumArtworkChange,
                )
            }

            FresnelHairlineDivider(insetStart = 54.dp)

            // Artist canvas
            val (enableArtistCanvas, onEnableArtistCanvasChange) = rememberPreference(
                key = EnableArtistCanvasKey,
                defaultValue = true
            )
            val (enableAppleMusicCanvas, onEnableAppleMusicCanvasChange) = rememberPreference(
                key = EnableAppleMusicCanvasKey,
                defaultValue = true
            )
            val (enableAvidCanvas, onEnableAvidCanvasChange) = rememberPreference(
                key = EnableAvidCanvasKey,
                defaultValue = true
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = fresnelColors.content.copy(alpha = 0.08f)),
                        onClick = { onEnableArtistCanvasChange(!enableArtistCanvas) },
                    )
                    .padding(horizontal = 16.dp, vertical = 13.dp)
                    .testTag("artist_canvas_setting_row"),
            ) {
                Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.user_rounded_linear),
                        contentDescription = null,
                        tint = fresnelColors.accent,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(R.string.artist_canvas_title),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = fresnelColors.content,
                            fontWeight = FontWeight.Normal,
                        ),
                    )
                    Text(
                        text = stringResource(R.string.artist_canvas_desc),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = fresnelColors.secondaryContent,
                        ),
                    )
                }
                Spacer(Modifier.width(12.dp))
                ModernSwitch(
                    checked = enableArtistCanvas,
                    onCheckedChange = onEnableArtistCanvasChange,
                )
            }

            AnimatedVisibility(visible = enableArtistCanvas) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    FresnelHairlineDivider(insetStart = 54.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = fresnelColors.content.copy(alpha = 0.08f)),
                                onClick = { onEnableAppleMusicCanvasChange(!enableAppleMusicCanvas) },
                            )
                            .padding(start = 54.dp, end = 16.dp, top = 11.dp, bottom = 11.dp)
                            .testTag("artist_canvas_apple_row"),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(R.string.artist_canvas_apple_title),
                                style = MaterialTheme.typography.bodyMedium.copy(color = fresnelColors.content),
                            )
                            Text(
                                text = stringResource(R.string.artist_canvas_apple_desc),
                                style = MaterialTheme.typography.bodySmall.copy(color = fresnelColors.secondaryContent),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        ModernSwitch(
                            checked = enableAppleMusicCanvas,
                            onCheckedChange = onEnableAppleMusicCanvasChange,
                        )
                    }
                    FresnelHairlineDivider(insetStart = 54.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = fresnelColors.content.copy(alpha = 0.08f)),
                                onClick = { onEnableAvidCanvasChange(!enableAvidCanvas) },
                            )
                            .padding(start = 54.dp, end = 16.dp, top = 11.dp, bottom = 11.dp)
                            .testTag("artist_canvas_avid_row"),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(R.string.artist_canvas_avid_title),
                                style = MaterialTheme.typography.bodyMedium.copy(color = fresnelColors.content),
                            )
                            Text(
                                text = stringResource(R.string.artist_canvas_avid_desc),
                                style = MaterialTheme.typography.bodySmall.copy(color = fresnelColors.secondaryContent),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        ModernSwitch(
                            checked = enableAvidCanvas,
                            onCheckedChange = onEnableAvidCanvasChange,
                        )
                    }
                }
            }

            FresnelHairlineDivider(insetStart = 54.dp)

            // Player background style
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = fresnelColors.content.copy(alpha = 0.08f)),
                        onClick = { showPlayerBackgroundDialog = true },
                    )
                    .padding(horizontal = 16.dp, vertical = 13.dp),
            ) {
                Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.solar_blur),
                        contentDescription = null,
                        tint = fresnelColors.accent,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(R.string.player_background_style),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = fresnelColors.content,
                            fontWeight = FontWeight.Normal,
                        ),
                    )
                    Text(
                        text = when (playerBackground) {
                            PlayerBackgroundStyle.DEFAULT -> stringResource(R.string.player_background_default)
                            PlayerBackgroundStyle.GRADIENT -> stringResource(R.string.player_background_gradient)
                            PlayerBackgroundStyle.BLUR -> stringResource(R.string.player_background_blur)
                            PlayerBackgroundStyle.GLOW_ANIMATED -> "Glow Animated"
                            PlayerBackgroundStyle.LIVE_MESH -> "Live Mesh"
                            PlayerBackgroundStyle.IMMERSIVE_ARTWORK -> "Immersive Artwork"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = fresnelColors.secondaryContent,
                        ),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    painter = painterResource(R.drawable.solar_chevron_right),
                    contentDescription = null,
                    tint = fresnelColors.tertiaryContent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = !dynamicTheme,
            enter = expandVertically(
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
                expandFrom = Alignment.Top,
            ) + fadeIn(animationSpec = tween(durationMillis = 240)),
            exit = shrinkVertically(
                animationSpec = spring(dampingRatio = 0.94f, stiffness = 420f),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(animationSpec = tween(durationMillis = 160)),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(fresnelColors.elevatedBackground, RoundedCornerShape(18.dp))
                    .border(0.5.dp, fresnelColors.separator.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .testTag("custom_theme_preview_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.custom_theme),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.custom_theme_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "Preview",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(
                            "Primary" to MaterialTheme.colorScheme.primary,
                            "Secondary" to MaterialTheme.colorScheme.secondary,
                            "Tertiary" to MaterialTheme.colorScheme.tertiary,
                            "Surface" to MaterialTheme.colorScheme.surface,
                            "Bg" to MaterialTheme.colorScheme.background,
                        ).forEach { (label, swatch) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            ExpressiveSettingGroup(
                title = stringResource(R.string.custom_theme),
                items = buildList {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        add(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.solar_wallpaper),
                                title = { Text(stringResource(R.string.custom_theme_follow_system)) },
                                description = { Text(stringResource(R.string.custom_theme_follow_system_desc)) },
                                trailingContent = {
                                    ModernSwitch(
                                        checked = customUseSystemDynamic,
                                        onCheckedChange = onCustomUseSystemDynamicChange
                                    )
                                },
                                onClick = { onCustomUseSystemDynamicChange(!customUseSystemDynamic) }
                            )
                        )
                    }
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.solar_palette),
                            title = { Text(stringResource(R.string.custom_theme_seed)) },
                            description = { Text(String.format("#%06X", 0xFFFFFF and customSeedColor)) },
                            trailingContent = { ColorSwatchDot(Color(customSeedColor)) },
                            onClick = { activeColorTarget = ThemeColorTarget.SEED },
                            modifier = Modifier.testTag("custom_theme_seed_setting")
                        )
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.solar_layers),
                            title = { Text(stringResource(R.string.custom_theme_style)) },
                            description = { Text(customThemeStyle.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }) },
                            onClick = { showThemeStyleDialog = true },
                            modifier = Modifier.testTag("custom_theme_style_setting")
                        )
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.solar_tuning),
                            title = { Text(stringResource(R.string.custom_theme_contrast)) },
                            description = { Text(String.format("%.2f", customThemeContrast)) },
                            onClick = { showContrastDialog = true }
                        )
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.solar_palette),
                            title = { Text(stringResource(R.string.custom_theme_primary)) },
                            description = {
                                Text(
                                    if (usePrimaryOverride) String.format("#%06X", 0xFFFFFF and customPrimaryColor)
                                    else stringResource(R.string.custom_theme_auto_from_seed)
                                )
                            },
                            trailingContent = {
                                ColorSwatchDot(if (usePrimaryOverride) Color(customPrimaryColor) else MaterialTheme.colorScheme.primary)
                            },
                            onClick = { activeColorTarget = ThemeColorTarget.PRIMARY }
                        )
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.solar_palette),
                            title = { Text(stringResource(R.string.custom_theme_secondary)) },
                            description = {
                                Text(
                                    if (useSecondaryOverride) String.format("#%06X", 0xFFFFFF and customSecondaryColor)
                                    else stringResource(R.string.custom_theme_auto_from_seed)
                                )
                            },
                            trailingContent = {
                                ColorSwatchDot(if (useSecondaryOverride) Color(customSecondaryColor) else MaterialTheme.colorScheme.secondary)
                            },
                            onClick = { activeColorTarget = ThemeColorTarget.SECONDARY }
                        )
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.solar_palette),
                            title = { Text(stringResource(R.string.custom_theme_tertiary)) },
                            description = {
                                Text(
                                    if (useTertiaryOverride) String.format("#%06X", 0xFFFFFF and customTertiaryColor)
                                    else stringResource(R.string.custom_theme_auto_from_seed)
                                )
                            },
                            trailingContent = {
                                ColorSwatchDot(if (useTertiaryOverride) Color(customTertiaryColor) else MaterialTheme.colorScheme.tertiary)
                            },
                            onClick = { activeColorTarget = ThemeColorTarget.TERTIARY }
                        )
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.solar_palette),
                            title = { Text(stringResource(R.string.custom_theme_background)) },
                            description = {
                                Text(
                                    if (useBackgroundOverride) String.format("#%06X", 0xFFFFFF and customBackgroundColor)
                                    else stringResource(R.string.custom_theme_auto_from_seed)
                                )
                            },
                            trailingContent = {
                                ColorSwatchDot(if (useBackgroundOverride) Color(customBackgroundColor) else MaterialTheme.colorScheme.background)
                            },
                            onClick = { activeColorTarget = ThemeColorTarget.BACKGROUND }
                        )
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.solar_palette),
                            title = { Text(stringResource(R.string.custom_theme_surface)) },
                            description = {
                                Text(
                                    if (useSurfaceOverride) String.format("#%06X", 0xFFFFFF and customSurfaceColor)
                                    else stringResource(R.string.custom_theme_auto_from_seed)
                                )
                            },
                            trailingContent = {
                                ColorSwatchDot(if (useSurfaceOverride) Color(customSurfaceColor) else MaterialTheme.colorScheme.surface)
                            },
                            onClick = { activeColorTarget = ThemeColorTarget.SURFACE }
                        )
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.solar_refresh),
                            title = { Text(stringResource(R.string.custom_theme_reset_all)) },
                            onClick = {
                                onCustomUseSystemDynamicChange(false)
                                onCustomSeedColorChange(defaultSeedArgb)
                                onCustomThemeStyleChange(CustomThemeStyle.TONAL_SPOT)
                                onCustomThemeContrastChange(0f)
                                onUsePrimaryOverrideChange(false)
                                onUseSecondaryOverrideChange(false)
                                onUseTertiaryOverrideChange(false)
                                onUseBackgroundOverrideChange(false)
                                onUseSurfaceOverrideChange(false)
                            }
                        )
                    )
                }
            )
            }
        }

        ExpressiveSettingGroup(
            title = stringResource(R.string.grp_interface),
            items = buildList {
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_palette),
                        title = { Text(stringResource(R.string.new_interface)) },
                        trailingContent = {
                            ModernSwitch(
                                checked = newInterfaceStyle,
                                onCheckedChange = onNewInterfaceStyleChange
                            )
                        },
                        onClick = { onNewInterfaceStyleChange(!newInterfaceStyle) }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_view_agenda),
                        title = { Text(stringResource(R.string.classic_items_design)) },
                        description = { Text(stringResource(R.string.classic_items_design_desc)) },
                        trailingContent = {
                            ModernSwitch(
                                checked = classicItemsDesign,
                                onCheckedChange = onClassicItemsDesignChange
                            )
                        },
                        onClick = { onClassicItemsDesignChange(!classicItemsDesign) }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_font),
                        title = { Text(stringResource(R.string.use_system_font)) },
                        description = { Text(stringResource(R.string.use_system_font_desc)) },
                        trailingContent = {
                            ModernSwitch(
                                checked = useSystemFont,
                                onCheckedChange = onUseSystemFontChange
                            )
                        },
                        onClick = { onUseSystemFontChange(!useSystemFont) }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_text),
                        title = { Text(stringResource(R.string.app_text_size)) },
                        description = {
                            Text(
                                when (appTextSize) {
                                    AppTextSize.SMALL -> stringResource(R.string.app_text_size_small)
                                    AppTextSize.MEDIUM -> stringResource(R.string.app_text_size_medium)
                                    AppTextSize.FOLLOW_SYSTEM -> stringResource(R.string.app_text_size_follow_system)
                                    AppTextSize.LARGE -> stringResource(R.string.app_text_size_large)
                                    AppTextSize.EXTRA_LARGE -> stringResource(R.string.app_text_size_extra_large)
                                }
                            )
                        },
                        onClick = { showAppTextSizeDialog = true }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_blur),
                        title = { Text("Liquid Glass") },
                        description = { Text("Floating glass surfaces, morphing scroll bar, interactive lift and squash physics across screens") },
                        trailingContent = {
                            ModernSwitch(
                                checked = liquidGlass,
                                onCheckedChange = onLiquidGlassChange
                            )
                        },
                        onClick = { onLiquidGlassChange(!liquidGlass) }
                    )
                )
                if (liquidGlass) {
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.solar_speed),
                            title = { Text("Glass Performance Mode") },
                            description = { Text("Uses frosted blur without the lens refraction shader") },
                            trailingContent = {
                                ModernSwitch(
                                    checked = glassPerformance,
                                    onCheckedChange = onGlassPerformanceChange
                                )
                            },
                            onClick = { onGlassPerformanceChange(!glassPerformance) }
                        )
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.solar_magic_wand),
                            title = { Text("Reduce Glass Lift & Squash") },
                            description = { Text("Snap interactive controls without lift or squash") },
                            trailingContent = {
                                ModernSwitch(
                                    checked = reduceAnimation,
                                    onCheckedChange = onReduceAnimationChange
                                )
                            },
                            onClick = { onReduceAnimationChange(!reduceAnimation) }
                        )
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.solar_blur_off),
                            title = { Text("Reduce Dynamic Blur") },
                            description = { Text("Use a solid surface fill instead of live backdrop blur") },
                            trailingContent = {
                                ModernSwitch(
                                    checked = reduceDynamicBlur,
                                    onCheckedChange = onReduceDynamicBlurChange
                                )
                            },
                            onClick = { onReduceDynamicBlurChange(!reduceDynamicBlur) }
                        )
                    )
                }
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_playlist_play),
                        title = { Text(stringResource(R.string.show_liked_and_downloaded_playlist)) },
                        trailingContent = {
                            ModernSwitch(
                                checked = showLikedAndDownloadedPlaylist,
                                onCheckedChange = onShowLikedAndDownloadedPlaylistChange
                            )
                        },
                        onClick = { onShowLikedAndDownloadedPlaylistChange(!showLikedAndDownloadedPlaylist) }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_playlist_add),
                        title = { Text(stringResource(R.string.swipe2Queue)) },
                        description = { Text(stringResource(R.string.swipe2Queue_description)) },
                        trailingContent = {
                            ModernSwitch(
                                checked = swipe2Queue,
                                onCheckedChange = onSwipe2QueueChange
                            )
                        },
                        onClick = { onSwipe2QueueChange(!swipe2Queue) }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_more_horiz),
                        title = { Text(stringResource(R.string.slim_navbar_title)) },
                        description = { Text(stringResource(R.string.slim_navbar_description)) },
                        enabled = !liquidGlass,
                        trailingContent = {
                            ModernSwitch(
                                checked = slimNav,
                                onCheckedChange = onSlimNavChange,
                                enabled = !liquidGlass
                            )
                        },
                        onClick = { if (!liquidGlass) onSlimNavChange(!slimNav) }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_folder_copy),
                        title = { Text(stringResource(R.string.flat_subfolders_title)) },
                        description = { Text(stringResource(R.string.flat_subfolders_description)) },
                        trailingContent = {
                            ModernSwitch(
                                checked = flatSubfolders,
                                onCheckedChange = onFlatSubfoldersChange
                            )
                        },
                        onClick = { onFlatSubfoldersChange(!flatSubfolders) }
                    )
                )
            }
        )

        ExpressiveSettingGroup(
            title = stringResource(R.string.tab_arrangement),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_sidebar),
                    title = { Text(stringResource(R.string.default_open_tab)) },
                    description = {
                        Text(
                            if (newInterfaceStyle) {
                                when (defaultOpenTabNew) {
                                    NavigationTabNew.HOME -> stringResource(R.string.home)
                                    NavigationTabNew.LIBRARY -> stringResource(R.string.library)
                                }
                            } else {
                                when (defaultOpenTab) {
                                    NavigationTab.HOME -> stringResource(R.string.home)
                                    NavigationTab.SONG -> stringResource(R.string.songs)
                                    NavigationTab.FOLDERS -> stringResource(R.string.folders)
                                    NavigationTab.ARTIST -> stringResource(R.string.artists)
                                    NavigationTab.ALBUM -> stringResource(R.string.albums)
                                    NavigationTab.PLAYLIST -> stringResource(R.string.playlists)
                                    else -> ""
                                }
                            }
                        )
                    },
                    onClick = { showDefaultOpenTabDialog = true }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.solar_drag_handle),
                    title = { Text(stringResource(R.string.tab_arrangement)) },
                    onClick = { showTabArrangement = true }
                )
            )
        )

        Spacer(modifier = Modifier.height(48.dp))
    }

        FresnelTopBar(
            onBack = { navController.navigateUp() },
            onBackLongClick = { navController.backToMain() },
            title = stringResource(R.string.appearance),
            titleAlpha = titleAlpha,
        )
    }
}

enum class DarkMode {
    ON, OFF, AUTO
}

enum class PlayerBackgroundStyle {
    DEFAULT, GRADIENT, BLUR, GLOW_ANIMATED, LIVE_MESH, IMMERSIVE_ARTWORK
}

enum class NavigationTab {
    HOME, SONG, FOLDERS, ARTIST, ALBUM, PLAYLIST, NULL
}

enum class NavigationTabNew {
    HOME, LIBRARY
}

enum class LyricsPosition {
    LEFT, CENTER, RIGHT
}

@Composable
private fun ColorSwatchDot(color: Color) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomColorPickerDialog(
    title: String,
    initialColor: Color,
    canResetToAuto: Boolean,
    onDismiss: () -> Unit,
    onResetToAuto: () -> Unit,
    onConfirm: (Color) -> Unit,
) {
    val hsv = remember(initialColor) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialColor.toArgb(), it) }
    }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var sat by remember { mutableFloatStateOf(hsv[1]) }
    var value by remember { mutableFloatStateOf(hsv[2]) }
    val selectedColor = remember(hue, sat, value) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    }
    var hexInput by remember(selectedColor) {
        mutableStateOf(String.format("#%06X", 0xFFFFFF and selectedColor.toArgb()))
    }
    var hexError by remember { mutableStateOf(false) }

    val presets = remember {
        listOf(
            Color(0xFFED5564), Color(0xFFE53935), Color(0xFFFF6D00), Color(0xFFFFB300),
            Color(0xFF43A047), Color(0xFF00897B), Color(0xFF039BE5), Color(0xFF3949AB),
            Color(0xFF8E24AA), Color(0xFFD81B60), Color(0xFF141218), Color(0xFFF6F4F9),
        )
    }

    FresnelAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        buttons = {
            if (canResetToAuto) {
                FresnelButton(
                    size = FresnelButtonSize.Small,
                    onClick = onResetToAuto,
                ) {
                    Text(stringResource(R.string.custom_theme_auto_from_seed))
                }
            }
            FresnelButton(
                size = FresnelButtonSize.Small,
                onClick = onDismiss,
            ) {
                Text(stringResource(android.R.string.cancel))
            }
            FresnelButton(
                emphasis = GlassEmphasis.Prominent,
                size = FresnelButtonSize.Small,
                onClick = { onConfirm(selectedColor) },
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(selectedColor)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                )
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        hexInput = raw
                        val cleaned = raw.trim().removePrefix("#")
                        if (cleaned.length == 6) {
                            val parsed = cleaned.toLongOrNull(16)
                            if (parsed != null) {
                                hexError = false
                                val newHsv = FloatArray(3)
                                android.graphics.Color.colorToHSV((0xFF000000L or parsed).toInt(), newHsv)
                                hue = newHsv[0]
                                sat = newHsv[1]
                                value = newHsv[2]
                            } else {
                                hexError = true
                            }
                        } else {
                            hexError = raw.isNotEmpty()
                        }
                    },
                    label = { Text("Hex (#RRGGBB)") },
                    singleLine = true,
                    isError = hexError,
                    modifier = Modifier.weight(1f)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                presets.forEach { preset ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(preset)
                            .border(
                                width = if (preset.toArgb() == selectedColor.toArgb()) 2.5.dp else 1.dp,
                                color = if (preset.toArgb() == selectedColor.toArgb()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .clickable {
                                val newHsv = FloatArray(3)
                                android.graphics.Color.colorToHSV(preset.toArgb(), newHsv)
                                hue = newHsv[0]
                                sat = newHsv[1]
                                value = newHsv[2]
                            }
                    )
                }
            }

            Column {
                Text("Hue (${hue.roundToInt()}°)", style = MaterialTheme.typography.labelMedium)
                FresnelSlider(value = hue, onValueChange = { hue = it }, valueRange = 0f..360f)
            }
            Column {
                Text("Saturation (${(sat * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
                FresnelSlider(value = sat, onValueChange = { sat = it }, valueRange = 0f..1f)
            }
            Column {
                Text("Brightness (${(value * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
                FresnelSlider(value = value, onValueChange = { value = it }, valueRange = 0f..1f)
            }
        }
    }
}