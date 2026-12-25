package com.gumlaybeg.nimbletune

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import java.net.URLDecoder
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.gumlaybeg.nimbletune.ui.component.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.imageLoader
import coil.request.ImageRequest
import com.gumlaybeg.nimbletune.constants.AppBarHeight
import com.gumlaybeg.nimbletune.constants.AutomaticScannerKey
import com.gumlaybeg.nimbletune.constants.ClassicItemsDesignKey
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
import com.gumlaybeg.nimbletune.constants.ExcludedScanPathsKey
import com.gumlaybeg.nimbletune.constants.FirstSetupPassed
import com.gumlaybeg.nimbletune.constants.GlassPerformanceKey
import com.gumlaybeg.nimbletune.constants.LibraryFilter
import com.gumlaybeg.nimbletune.constants.LibraryFilterKey
import com.gumlaybeg.nimbletune.constants.LiquidGlassKey
import com.gumlaybeg.nimbletune.constants.LocalLibraryEnableKey
import com.gumlaybeg.nimbletune.constants.LookupYtmArtistsKey
import com.gumlaybeg.nimbletune.constants.MiniPlayerHeight
import com.gumlaybeg.nimbletune.constants.NavigationBarAnimationSpec
import com.gumlaybeg.nimbletune.constants.NavigationBarHeight
import com.gumlaybeg.nimbletune.constants.NewInterfaceKey
import com.gumlaybeg.nimbletune.constants.PauseSearchHistoryKey
import com.gumlaybeg.nimbletune.constants.PersistentQueueKey
import com.gumlaybeg.nimbletune.constants.PlayerBackgroundStyleKey
import com.gumlaybeg.nimbletune.constants.PureBlackKey
import com.gumlaybeg.nimbletune.constants.ReduceAnimationKey
import com.gumlaybeg.nimbletune.constants.ReduceDynamicBlurKey
import com.gumlaybeg.nimbletune.constants.ScanPathsKey
import com.gumlaybeg.nimbletune.constants.ScannerImpl
import com.gumlaybeg.nimbletune.constants.ScannerImplKey
import com.gumlaybeg.nimbletune.constants.ScannerMatchCriteria
import com.gumlaybeg.nimbletune.constants.ScannerSensitivityKey
import com.gumlaybeg.nimbletune.constants.ScannerStrictExtKey
import com.gumlaybeg.nimbletune.constants.SearchSource
import com.gumlaybeg.nimbletune.constants.SearchSourceKey
import com.gumlaybeg.nimbletune.constants.SlimNavBarKey
import com.gumlaybeg.nimbletune.constants.StopMusicOnTaskClearKey
import com.gumlaybeg.nimbletune.constants.AppTextSize
import com.gumlaybeg.nimbletune.constants.AppTextSizeKey
import com.gumlaybeg.nimbletune.constants.SwipeToSkip
import com.gumlaybeg.nimbletune.constants.UseSystemFontKey
import com.gumlaybeg.nimbletune.db.MusicDatabase
import com.gumlaybeg.nimbletune.db.entities.SearchHistory
import com.gumlaybeg.nimbletune.extensions.toEnum
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.playback.DownloadUtil
import com.gumlaybeg.nimbletune.playback.MusicService
import com.gumlaybeg.nimbletune.playback.MusicService.MusicBinder
import com.gumlaybeg.nimbletune.playback.PlayerConnection
import com.gumlaybeg.nimbletune.ui.component.BottomSheetMenu
import com.gumlaybeg.nimbletune.ui.component.GlassNavBar
import com.gumlaybeg.nimbletune.ui.component.GlassNavTab
import com.gumlaybeg.nimbletune.ui.component.LocalAppBackdrop
import com.gumlaybeg.nimbletune.ui.component.LocalClassicItemsDesign
import com.gumlaybeg.nimbletune.ui.component.LocalGlassPerformance
import com.gumlaybeg.nimbletune.ui.component.LocalLiquidGlassEnabled
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.LocalReduceAnimation
import com.gumlaybeg.nimbletune.ui.component.LocalReduceDynamicBlur
import com.gumlaybeg.nimbletune.ui.component.SearchBar
import com.gumlaybeg.nimbletune.ui.component.floatingtabbar.FloatingTabBarInlineBehavior
import com.gumlaybeg.nimbletune.ui.component.floatingtabbar.rememberFloatingTabBarScrollConnection
import com.gumlaybeg.nimbletune.ui.component.rememberBottomSheetState
import com.gumlaybeg.nimbletune.ui.component.shimmer.ShimmerTheme
import com.gumlaybeg.nimbletune.ui.menu.YouTubeSongMenu
import com.gumlaybeg.nimbletune.ui.player.BottomSheetPlayer
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTextSelectionHost
import com.gumlaybeg.nimbletune.ui.player.FullscreenVideoScreen
import com.gumlaybeg.nimbletune.ui.screens.AccountScreen
import com.gumlaybeg.nimbletune.ui.screens.AlbumScreen
import com.gumlaybeg.nimbletune.ui.screens.BrowseScreen
import com.gumlaybeg.nimbletune.ui.screens.EqualizerScreen
import com.gumlaybeg.nimbletune.ui.screens.HistoryScreen
import com.gumlaybeg.nimbletune.ui.screens.HomeScreen
import com.gumlaybeg.nimbletune.ui.screens.LoginScreen
import com.gumlaybeg.nimbletune.ui.screens.MoodAndGenresScreen
import com.gumlaybeg.nimbletune.ui.screens.MusicRecognitionScreen
import com.gumlaybeg.nimbletune.ui.screens.Screens
import com.gumlaybeg.nimbletune.ui.screens.SetupWizard
import com.gumlaybeg.nimbletune.ui.screens.StatsScreen
import com.gumlaybeg.nimbletune.ui.screens.TrendingScreen
import com.gumlaybeg.nimbletune.ui.screens.YouTubeBrowseScreen
import com.gumlaybeg.nimbletune.ui.screens.artist.ArtistAlbumsScreen
import com.gumlaybeg.nimbletune.ui.screens.artist.ArtistItemsScreen
import com.gumlaybeg.nimbletune.ui.screens.artist.ArtistScreen
import com.gumlaybeg.nimbletune.ui.screens.artist.ArtistSongsScreen
import com.gumlaybeg.nimbletune.ui.screens.library.LibraryAlbumsScreen
import com.gumlaybeg.nimbletune.ui.screens.library.LibraryArtistsScreen
import com.gumlaybeg.nimbletune.ui.screens.library.LibraryFoldersScreen
import com.gumlaybeg.nimbletune.ui.screens.library.LibraryPlaylistsScreen
import com.gumlaybeg.nimbletune.ui.screens.library.LibraryScreen
import com.gumlaybeg.nimbletune.ui.screens.library.LibrarySongsScreen
import com.gumlaybeg.nimbletune.ui.screens.playlist.AutoPlaylistScreen
import com.gumlaybeg.nimbletune.ui.screens.playlist.LocalPlaylistScreen
import com.gumlaybeg.nimbletune.ui.screens.playlist.OnlinePlaylistScreen
import com.gumlaybeg.nimbletune.ui.screens.search.LocalSearchScreen
import com.gumlaybeg.nimbletune.ui.screens.search.OnlineSearchResult
import com.gumlaybeg.nimbletune.ui.screens.search.OnlineSearchScreen
import com.gumlaybeg.nimbletune.ui.screens.settings.AboutScreen
import com.gumlaybeg.nimbletune.ui.screens.settings.AppearanceSettings
import com.gumlaybeg.nimbletune.ui.screens.settings.ChangelogScreen
import com.gumlaybeg.nimbletune.ui.screens.settings.BackupAndRestore
import com.gumlaybeg.nimbletune.ui.screens.settings.ContentSettings
import com.gumlaybeg.nimbletune.ui.screens.settings.DEFAULT_ENABLED_TABS
import com.gumlaybeg.nimbletune.ui.screens.settings.DarkMode
import com.gumlaybeg.nimbletune.ui.screens.settings.DebugLogsScreen
import com.gumlaybeg.nimbletune.ui.screens.settings.ExperimentalSettings
import com.gumlaybeg.nimbletune.ui.screens.settings.LocalPlayerSettings
import com.gumlaybeg.nimbletune.ui.screens.settings.LyricsSettings
import com.gumlaybeg.nimbletune.ui.screens.settings.NavigationTab
import com.gumlaybeg.nimbletune.ui.screens.settings.NavigationTabNew
import com.gumlaybeg.nimbletune.ui.screens.settings.PlayerBackgroundStyle
import com.gumlaybeg.nimbletune.ui.screens.settings.PlayerSettings
import com.gumlaybeg.nimbletune.ui.screens.settings.PrivacySettings
import com.gumlaybeg.nimbletune.ui.screens.settings.SettingsScreen
import com.gumlaybeg.nimbletune.ui.screens.settings.StorageSettings
import com.gumlaybeg.nimbletune.ui.theme.ColorSaver
import com.gumlaybeg.nimbletune.ui.theme.CustomThemeConfig
import com.gumlaybeg.nimbletune.ui.theme.DefaultThemeColor
import com.gumlaybeg.nimbletune.ui.theme.NimbleTuneTheme
import com.gumlaybeg.nimbletune.ui.theme.extractThemeColor
import com.gumlaybeg.nimbletune.ui.utils.DEFAULT_SCAN_PATH
import com.gumlaybeg.nimbletune.ui.utils.MEDIA_PERMISSION_LEVEL
import com.gumlaybeg.nimbletune.ui.utils.appBarScrollBehavior
import com.gumlaybeg.nimbletune.ui.utils.imageCache
import com.gumlaybeg.nimbletune.ui.utils.resetHeightOffset
import com.gumlaybeg.nimbletune.ui.utils.safeNavigate
import com.gumlaybeg.nimbletune.ui.utils.safeNavigateUp
import com.gumlaybeg.nimbletune.ui.utils.safePopBackStack
import com.gumlaybeg.nimbletune.utils.ActivityLauncherHelper
import com.gumlaybeg.nimbletune.utils.CrashLogDialog
import com.gumlaybeg.nimbletune.utils.CrashRecorder
import com.gumlaybeg.nimbletune.utils.LocaleHelper
import com.gumlaybeg.nimbletune.utils.NetworkConnectivityObserver
import com.gumlaybeg.nimbletune.utils.SyncUtils
import com.gumlaybeg.nimbletune.utils.dataStore
import com.gumlaybeg.nimbletune.utils.get
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import com.gumlaybeg.nimbletune.utils.reportException
import com.gumlaybeg.nimbletune.utils.scanners.LocalMediaScanner
import com.gumlaybeg.nimbletune.utils.scanners.LocalMediaScanner.Companion.destroyScanner
import com.gumlaybeg.nimbletune.utils.scanners.LocalMediaScanner.Companion.scannerActive
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.utils.scanners.ScannerAbortException
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.valentinilk.shimmer.LocalShimmerTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapBaseContext(newBase))
    }
    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var downloadUtil: DownloadUtil

    @Inject
    lateinit var syncUtils: SyncUtils

    lateinit var activityLauncher: ActivityLauncherHelper
    lateinit var connectivityObserver: NetworkConnectivityObserver

    private var playerConnection by mutableStateOf<PlayerConnection?>(null)
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service is MusicBinder) {
                playerConnection = PlayerConnection(service, database, lifecycleScope)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            playerConnection?.dispose()
            playerConnection = null
        }
    }

    // storage permission helpers
    val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (!isGranted) {
                Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onStart() {
        super.onStart()
        startService(Intent(this, MusicService::class.java))
        bindService(Intent(this, MusicService::class.java), serviceConnection, BIND_AUTO_CREATE)
    }

    override fun onDestroy() {
        /*
         * While music is playing:
         *      StopMusicOnTaskClearKey true: clearing from recent apps will kill service
         *      StopMusicOnTaskClearKey false: clearing from recent apps will NOT kill service
         * While music is not playing:
         *      Service will never be automatically killed
         *
         * Regardless of what happens, queues and last position are saved
         */
        super.onDestroy()
        unbindService(serviceConnection)

        if (dataStore.get(StopMusicOnTaskClearKey, false) && playerConnection?.isPlaying?.value == true
            && isFinishing
        ) {
            if (dataStore.get(PersistentQueueKey, true)) {
                playerConnection?.service?.onDestroy()
                playerConnection = null
            }
        } else {
            playerConnection?.service?.saveQueueToDisk()
        }
    }

    @SuppressLint(
        "UnusedMaterial3ScaffoldPaddingParameter", "CoroutineCreationDuringComposition",
        "StateFlowValueCalledInComposition", "UnusedBoxWithConstraintsScope"
    )
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        activityLauncher = ActivityLauncherHelper(this)

        setContent {
            val haptic = LocalHapticFeedback.current

            val enableDynamicTheme by rememberPreference(DynamicThemeKey, defaultValue = true)
            val customSeedColorInt by rememberPreference(CustomThemeSeedColorKey, defaultValue = DefaultThemeColor.toArgb())
            val customThemeStyle by rememberEnumPreference(CustomThemeStyleKey, defaultValue = CustomThemeStyle.TONAL_SPOT)
            val customThemeContrast by rememberPreference(CustomThemeContrastKey, defaultValue = 0f)
            val customUseSystemDynamic by rememberPreference(CustomUseSystemDynamicKey, defaultValue = false)
            val customUsePrimaryOverride by rememberPreference(CustomUsePrimaryOverrideKey, defaultValue = false)
            val customPrimaryColorInt by rememberPreference(CustomPrimaryColorKey, defaultValue = DefaultThemeColor.toArgb())
            val customUseSecondaryOverride by rememberPreference(CustomUseSecondaryOverrideKey, defaultValue = false)
            val customSecondaryColorInt by rememberPreference(CustomSecondaryColorKey, defaultValue = DefaultThemeColor.toArgb())
            val customUseTertiaryOverride by rememberPreference(CustomUseTertiaryOverrideKey, defaultValue = false)
            val customTertiaryColorInt by rememberPreference(CustomTertiaryColorKey, defaultValue = DefaultThemeColor.toArgb())
            val customUseBackgroundOverride by rememberPreference(CustomUseBackgroundOverrideKey, defaultValue = false)
            val customBackgroundColorInt by rememberPreference(CustomBackgroundColorKey, defaultValue = 0xFF121212.toInt())
            val customUseSurfaceOverride by rememberPreference(CustomUseSurfaceOverrideKey, defaultValue = false)
            val customSurfaceColorInt by rememberPreference(CustomSurfaceColorKey, defaultValue = 0xFF1E1E1E.toInt())
            val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
            val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
            val newInterfaceStyle by rememberPreference(NewInterfaceKey, defaultValue = true)
            val liquidGlassEnabled by rememberPreference(LiquidGlassKey, defaultValue = true)
            val glassPerformance by rememberPreference(GlassPerformanceKey, defaultValue = false)
            val reduceAnimation by rememberPreference(ReduceAnimationKey, defaultValue = false)
            val reduceDynamicBlur by rememberPreference(ReduceDynamicBlurKey, defaultValue = false)
            val classicItemsDesign by rememberPreference(ClassicItemsDesignKey, defaultValue = false)
            val useSystemFont by rememberPreference(UseSystemFontKey, defaultValue = false)
            val appTextSize by rememberEnumPreference(AppTextSizeKey, defaultValue = AppTextSize.FOLLOW_SYSTEM)
            val swipeToSkipEnabled by rememberPreference(SwipeToSkip, defaultValue = true)

            val isSystemInDarkTheme = isSystemInDarkTheme()
            val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
                if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
            }
            LaunchedEffect(useDarkTheme) {
                setSystemBarAppearance(useDarkTheme)
            }
            var themeColor by rememberSaveable(stateSaver = ColorSaver) {
                mutableStateOf(DefaultThemeColor)
            }

            val playerBackground by rememberEnumPreference(
                key = PlayerBackgroundStyleKey,
                defaultValue = PlayerBackgroundStyle.DEFAULT
            )

            try {
                connectivityObserver.unregister()
            } catch (e: UninitializedPropertyAccessException) {
                // lol
            }
            connectivityObserver = NetworkConnectivityObserver(this@MainActivity)
            val isNetworkConnected by connectivityObserver.networkStatus.collectAsState(true)

            LaunchedEffect(playerConnection, enableDynamicTheme, isSystemInDarkTheme) {
                val playerConnection = playerConnection
                if (!enableDynamicTheme || playerConnection == null) {
                    themeColor = DefaultThemeColor
                    return@LaunchedEffect
                }
                playerConnection.service.currentMediaMetadata.collectLatest { song ->
                    themeColor = if (song != null) {
                        withContext(Dispatchers.IO) {
                            if (!song.isLocal) {
                                val result = imageLoader.execute(
                                    ImageRequest.Builder(this@MainActivity)
                                        .data(song.thumbnailUrl)
                                        .allowHardware(false)
                                        .build()
                                )
                                (result.drawable as? BitmapDrawable)?.bitmap?.extractThemeColor()
                                    ?: DefaultThemeColor
                            } else {
                                imageCache.getLocalThumbnail(song.localPath)?.extractThemeColor()
                                    ?: DefaultThemeColor
                            }
                        }
                    } else DefaultThemeColor
                }
            }

            val (firstSetupPassed) = rememberPreference(FirstSetupPassed, defaultValue = false)
            val (localLibEnable) = rememberPreference(LocalLibraryEnableKey, defaultValue = true)

            // auto scanner
            val (scannerSensitivity) = rememberEnumPreference(
                key = ScannerSensitivityKey,
                defaultValue = ScannerMatchCriteria.LEVEL_2
            )
            val (scannerImpl) = rememberEnumPreference(
                key = ScannerImplKey,
                defaultValue = ScannerImpl.TAGLIB
            )
            val (scanPaths) = rememberPreference(ScanPathsKey, defaultValue = DEFAULT_SCAN_PATH)
            val (excludedScanPaths) = rememberPreference(ExcludedScanPathsKey, defaultValue = "")
            val (strictExtensions) = rememberPreference(ScannerStrictExtKey, defaultValue = false)
            val (lookupYtmArtists) = rememberPreference(LookupYtmArtistsKey, defaultValue = true)
            val (autoScan) = rememberPreference(AutomaticScannerKey, defaultValue = false)
            LaunchedEffect(Unit) {
                downloadUtil.resumeDownloadsOnStart()

                CoroutineScope(Dispatchers.IO).launch {
                    val perms = checkSelfPermission(MEDIA_PERMISSION_LEVEL)
                    if (!scannerActive.value && autoScan && firstSetupPassed && localLibEnable) {
                        if (perms == PackageManager.PERMISSION_GRANTED) {
                            try {
                                withContext(Dispatchers.Main) {
                                    playerConnection?.player?.pause()
                                }
                                val scanner = LocalMediaScanner.getScanner(this@MainActivity, scannerImpl)
                                val directoryStructure = scanner.scanLocal(
                                    database,
                                    scanPaths.split('\n'),
                                    excludedScanPaths.split('\n'),
                                    pathsOnly = true
                                ).value
                                scanner.quickSync(
                                    database, directoryStructure.toList(), scannerSensitivity,
                                    strictExtensions,
                                )

                                if (lookupYtmArtists && !scannerActive.value) {
                                    CoroutineScope(Dispatchers.IO).launch {
                                        try {
                                            scanner.localToRemoteArtist(database)
                                        } catch (e: ScannerAbortException) {
                                            withContext(Dispatchers.Main) {
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    "${this@MainActivity.getString(R.string.scanner_scan_fail)}: ${e.message}",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                }
                            } catch (e: ScannerAbortException) {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(
                                        this@MainActivity,
                                        "${this@MainActivity.getString(R.string.scanner_scan_fail)}: ${e.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            } finally {
                                destroyScanner()
                            }

                            imageCache.purgeCache()
                            playerConnection?.service?.initQueue()
                        } else if (perms == PackageManager.PERMISSION_DENIED) {
                            permissionLauncher.launch(MEDIA_PERMISSION_LEVEL)
                        }
                    }
                }
            }
            val customThemeConfig = remember(
                enableDynamicTheme,
                customSeedColorInt,
                customThemeStyle,
                customThemeContrast,
                customUseSystemDynamic,
                customUsePrimaryOverride,
                customPrimaryColorInt,
                customUseSecondaryOverride,
                customSecondaryColorInt,
                customUseTertiaryOverride,
                customTertiaryColorInt,
                customUseBackgroundOverride,
                customBackgroundColorInt,
                customUseSurfaceOverride,
                customSurfaceColorInt,
            ) {
                if (!enableDynamicTheme) {
                    CustomThemeConfig(
                        seedColor = Color(customSeedColorInt),
                        style = customThemeStyle,
                        contrastLevel = customThemeContrast.toDouble(),
                        useSystemDynamic = customUseSystemDynamic,
                        primaryOverride = if (customUsePrimaryOverride) Color(customPrimaryColorInt) else null,
                        secondaryOverride = if (customUseSecondaryOverride) Color(customSecondaryColorInt) else null,
                        tertiaryOverride = if (customUseTertiaryOverride) Color(customTertiaryColorInt) else null,
                        backgroundOverride = if (customUseBackgroundOverride) Color(customBackgroundColorInt) else null,
                        surfaceOverride = if (customUseSurfaceOverride) Color(customSurfaceColorInt) else null,
                    )
                } else null
            }

            NimbleTuneTheme(
                darkTheme = useDarkTheme,
                pureBlack = pureBlack,
                useSystemFont = useSystemFont,
                appTextSize = appTextSize,
                themeColor = themeColor,
                customThemeConfig = customThemeConfig,
            ) {
                val surfaceColor = MaterialTheme.colorScheme.surface
                val appBackdrop = rememberLayerBackdrop {
                    drawRect(surfaceColor)
                    drawContent()
                }
                val floatingTabBarScrollConnection = rememberFloatingTabBarScrollConnection(
                    initialIsInline = false,
                    scrollThreshold = 50.dp,
                    inlineBehavior = FloatingTabBarInlineBehavior.OnScrollDown,
                )

                com.gumlaybeg.nimbletune.ui.fresnel.ProvideFresnelEnvironment(
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceTransparency = reduceDynamicBlur,
                    reduceMotion = reduceAnimation,
                    performanceMode = glassPerformance,
                    isDark = useDarkTheme,
                ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val focusManager = LocalFocusManager.current
                    val density = LocalDensity.current
                    val windowsInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    val bottomInset = with(density) { windowsInsets.getBottom(density).toDp() }
                    val isCompactLandscape = maxWidth > maxHeight && maxWidth >= 560.dp && maxHeight < 540.dp
                    val effectiveNavBarHeight = if (isCompactLandscape) 64.dp else NavigationBarHeight

                    val navController = rememberNavController()
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val inSelectMode =
                        navBackStackEntry?.savedStateHandle?.getStateFlow("inSelectMode", false)?.collectAsState()
                    val (previousTab, setPreviousTab) = rememberSaveable { mutableStateOf("home") }

                    val (slimNav) = rememberPreference(SlimNavBarKey, defaultValue = false)
                    val (enabledTabs) = rememberPreference(EnabledTabsKey, defaultValue = DEFAULT_ENABLED_TABS)
                    val navigationItems =
                        if (!newInterfaceStyle) Screens.getScreens(enabledTabs) else Screens.MainScreensNew
                    val defaultOpenTab = remember {
                        if (newInterfaceStyle) dataStore[DefaultOpenTabNewKey].toEnum(defaultValue = NavigationTabNew.HOME)
                        else dataStore[DefaultOpenTabKey].toEnum(defaultValue = NavigationTab.HOME)
                    }
                    val tabOpenedFromShortcut = remember {
                        when (intent?.action) {
                            ACTION_SONGS -> if (newInterfaceStyle) NavigationTabNew.LIBRARY else NavigationTab.SONG
                            ACTION_ALBUMS -> if (newInterfaceStyle) NavigationTabNew.LIBRARY else NavigationTab.ALBUM
                            ACTION_PLAYLISTS -> if (newInterfaceStyle) NavigationTabNew.LIBRARY else NavigationTab.PLAYLIST
                            else -> null
                        }
                    }
                    if (tabOpenedFromShortcut != null && newInterfaceStyle) {
                        var filter by rememberEnumPreference(LibraryFilterKey, LibraryFilter.ALL)
                        filter = when (intent?.action) {
                            ACTION_SONGS -> LibraryFilter.SONGS
                            ACTION_ALBUMS -> LibraryFilter.ALBUMS
                            ACTION_PLAYLISTS -> LibraryFilter.PLAYLISTS
                            ACTION_SEARCH -> filter
                            else -> LibraryFilter.ALL
                        }
                    }

                    val coroutineScope = rememberCoroutineScope()
                    var sharedSong: SongItem? by remember {
                        mutableStateOf(null)
                    }

                    /**
                     * Directly navigate to a YouTube page given a YouTube url
                     */
                    fun youtubeNavigator(uri: Uri): Boolean {
                        when (val path = uri.pathSegments.firstOrNull()) {
                            "playlist" -> uri.getQueryParameter("list")?.let { playlistId ->
                                if (playlistId.startsWith("OLAK5uy_")) {
                                    coroutineScope.launch {
                                        YouTube.albumSongs(playlistId).onSuccess { songs ->
                                            songs.firstOrNull()?.album?.id?.let { browseId ->
                                                navController.navigate("album/$browseId")
                                            }
                                        }.onFailure {
                                            reportException(it)
                                        }
                                    }
                                } else {
                                    navController.navigate("online_playlist/$playlistId")
                                }
                            }

                            "channel", "c" -> uri.lastPathSegment?.let { artistId ->
                                navController.navigate("artist/$artistId")
                            }

                            else -> when {
                                path == "watch" -> uri.getQueryParameter("v")
                                uri.host == "youtu.be" -> path
                                else -> return false
                            }?.let { videoId ->
                                coroutineScope.launch {
                                    withContext(Dispatchers.IO) {
                                        YouTube.queue(listOf(videoId))
                                    }.onSuccess {
                                        sharedSong = it.firstOrNull()
                                    }.onFailure {
                                        reportException(it)
                                    }
                                }
                            }
                        }

                        return true
                    }

                    val (query, onQueryChange) = rememberSaveable(stateSaver = TextFieldValue.Saver) {
                        mutableStateOf(TextFieldValue())
                    }
                    var active by rememberSaveable {
                        mutableStateOf(false)
                    }
                    val onActiveChange: (Boolean) -> Unit = { newActive ->
                        active = newActive
                        if (!newActive) {
                            focusManager.clearFocus()
                            if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                                onQueryChange(TextFieldValue())
                            }
                        }
                    }
                    var searchSource by rememberEnumPreference(SearchSourceKey, SearchSource.ONLINE)

                    val searchBarFocusRequester = remember { FocusRequester() }

                    val onSearch: (String) -> Unit = {
                        if (it.isNotEmpty()) {
                            onActiveChange(false)
                            if (youtubeNavigator(it.toUri())) {
                                // don't do anything
                            } else {
                                navController.navigate("search/${Uri.encode(it)}")
                                if (dataStore[PauseSearchHistoryKey] != true) {
                                    database.query {
                                        insert(SearchHistory(query = it))
                                    }
                                }
                            }
                        }
                    }

                    var openSearchImmediately: Boolean by remember {
                        mutableStateOf(intent?.action == ACTION_SEARCH)
                    }

                    val isHomeTopBarVisible = remember(active, navBackStackEntry, inSelectMode?.value) {
                        !active &&
                            navBackStackEntry?.destination?.route == Screens.Home.route &&
                            inSelectMode?.value != true
                    }
                    val shouldShowSearchBar = remember(active, navBackStackEntry, inSelectMode?.value) {
                        (active || (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } &&
                                navBackStackEntry?.destination?.route != Screens.Home.route) ||
                                navBackStackEntry?.destination?.route?.startsWith("search/") == true) &&
                                inSelectMode?.value != true
                    }
                    val shouldShowNavigationBar = remember(navBackStackEntry, active) {
                        navBackStackEntry?.destination?.route == null ||
                                navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } && !active
                    }

                    fun getNavPadding(): Dp {
                        return if (shouldShowNavigationBar) {
                            if (slimNav) 52.dp else 68.dp
                        } else {
                            0.dp
                        }
                    }

                    val navigationBarHeight by animateDpAsState(
                        targetValue = if (shouldShowNavigationBar) effectiveNavBarHeight else 0.dp,
                        animationSpec = NavigationBarAnimationSpec,
                        label = ""
                    )

                    val useGlassNavBar = true

                    val playerBottomSheetState = rememberBottomSheetState(
                        dismissedBound = 0.dp,
                        collapsedBound = if (useGlassNavBar && shouldShowNavigationBar && firstSetupPassed) {
                            1.dp
                        } else {
                            bottomInset + getNavPadding() + MiniPlayerHeight
                        },
                        expandedBound = maxHeight,
                    )

                    var isFullscreenVideo by rememberSaveable { mutableStateOf(false) }
                    val activeConnection = playerConnection
                    val activeFullscreenMeta by remember(activeConnection) {
                        activeConnection?.mediaMetadata ?: flowOf(null)
                    }.collectAsState(initial = null)
                    LaunchedEffect(isFullscreenVideo, activeConnection, activeFullscreenMeta, playerBottomSheetState.isDismissed) {
                        if (isFullscreenVideo && activeConnection != null && (activeFullscreenMeta == null || playerBottomSheetState.isDismissed)) {
                            isFullscreenVideo = false
                        }
                    }

                    val playerAwareWindowInsets =
                        remember(bottomInset, shouldShowNavigationBar, playerBottomSheetState.isDismissed, isCompactLandscape) {
                            var bottom = bottomInset
                            if (shouldShowNavigationBar) bottom += effectiveNavBarHeight
                            if (!playerBottomSheetState.isDismissed && !isCompactLandscape) bottom += MiniPlayerHeight
                            windowsInsets
                                .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                                .add(WindowInsets(top = AppBarHeight, bottom = bottom))
                        }

                    val scrollBehavior = appBarScrollBehavior(
                        canScroll = {
                            navBackStackEntry?.destination?.route?.startsWith("search/") == false &&
                                    (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                        }
                    )

                    val searchBarScrollBehavior = appBarScrollBehavior(
                        state = rememberTopAppBarState(),
                        canScroll = {
                            navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } &&
                                    (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                        }
                    )

                    LaunchedEffect(navBackStackEntry) {
                        floatingTabBarScrollConnection.expand()

                        if (navBackStackEntry?.destination?.route?.startsWith("search/") == true) {
                            val rawQuery = withContext(Dispatchers.IO) {
                                navBackStackEntry?.arguments?.getString("query").orEmpty()
                            }
                            val searchQuery = try {
                                URLDecoder.decode(rawQuery, "UTF-8")
                            } catch (_: Exception) {
                                Uri.decode(rawQuery)
                            }
                            onQueryChange(TextFieldValue(searchQuery, TextRange(searchQuery.length)))
                        } else if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                            onQueryChange(TextFieldValue())
                        }

                        if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route })
                            if (navigationItems.fastAny { it.route == previousTab })
                                searchBarScrollBehavior.state.resetHeightOffset()

                        navController.currentBackStackEntry?.destination?.route?.let {
                            setPreviousTab(it)
                        }

                        if (Screens.MainScreens.fastAny { it.route == navBackStackEntry?.destination?.route } ||
                            Screens.MainScreensNew.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                            if (!navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                                navController.safePopBackStack()
                                navController.safeNavigate(Screens.Home.route, skipIfSameRoute = true)
                            }
                        }
                    }

                    // track the live swapped player or the miniplayer quietly vanishes into the void after crossfade
                    val activePlayer by remember(playerConnection) {
                        playerConnection?.service?.playerFlow ?: flowOf(null)
                    }.collectAsState(initial = playerConnection?.player)

                    LaunchedEffect(playerConnection, activePlayer, activeFullscreenMeta?.id) {
                        val player = (activePlayer ?: playerConnection?.player)?.takeIf { !it.isReleased }
                            ?: return@LaunchedEffect
                        if (player.currentMediaItem == null && activeFullscreenMeta == null) {
                            if (!playerBottomSheetState.isDismissed) {
                                playerBottomSheetState.dismiss()
                            }
                        } else if (player.currentMediaItem != null) {
                            if (playerBottomSheetState.isDismissed) {
                                playerBottomSheetState.collapseSoft()
                            }
                        }
                    }

                    DisposableEffect(playerConnection, activePlayer, playerBottomSheetState) {
                        val player = (activePlayer ?: playerConnection?.player)?.takeIf { !it.isReleased }
                            ?: return@DisposableEffect onDispose { }
                        val listener = object : Player.Listener {
                            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                                if (mediaItem != null && playerBottomSheetState.isDismissed) {
                                    playerBottomSheetState.collapseSoft()
                                }
                            }

                            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                                if (playWhenReady && !player.isReleased && player.currentMediaItem != null && playerBottomSheetState.isDismissed) {
                                    playerBottomSheetState.collapseSoft()
                                }
                            }
                        }
                        player.addListener(listener)
                        onDispose {
                            if (!player.isReleased) {
                                player.removeListener(listener)
                            }
                        }
                    }

                    DisposableEffect(Unit) {
                        val listener = Consumer<Intent> { intent ->
                            val uri =
                                intent.data ?: intent.extras?.getString(Intent.EXTRA_TEXT)?.toUri()
                                ?: return@Consumer
                            youtubeNavigator(uri)
                        }

                        addOnNewIntentListener(listener)
                        onDispose { removeOnNewIntentListener(listener) }
                    }

                    CompositionLocalProvider(
                        LocalDatabase provides database,
                        LocalContentColor provides contentColorFor(MaterialTheme.colorScheme.surface),
                        LocalPlayerConnection provides playerConnection,
                        LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
                        LocalDownloadUtil provides downloadUtil,
                        LocalShimmerTheme provides ShimmerTheme,
                        LocalSyncUtils provides syncUtils,
                        LocalNetworkConnected provides isNetworkConnected,
                        LocalAppBackdrop provides appBackdrop,
                        LocalLiquidGlassEnabled provides (liquidGlassEnabled && !reduceDynamicBlur),
                        LocalGlassPerformance provides glassPerformance,
                        LocalReduceAnimation provides reduceAnimation,
                        LocalReduceDynamicBlur provides reduceDynamicBlur,
                        LocalClassicItemsDesign provides classicItemsDesign,
                    ) {
                        FresnelTextSelectionHost(modifier = Modifier.fillMaxSize()) {
                            Scaffold(
                            topBar = {
                                AnimatedVisibility(
                                    visible = isHomeTopBarVisible,
                                    enter = fadeIn(),
                                    exit = fadeOut()
                                ) {
                                    // home gets a real branded app bar instead of a floating search pill
                                    val homeBarColors = FresnelTheme.colors
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surface)
                                            .statusBarsPadding()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(AppBarHeight)
                                                .padding(start = 16.dp, end = 6.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .background(
                                                        color = homeBarColors.accent.copy(alpha = if (homeBarColors.isDark) 0.22f else 0.12f),
                                                        shape = CircleShape,
                                                    )
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_launcher_foreground),
                                                    contentDescription = null,
                                                    tint = homeBarColors.accent,
                                                    modifier = Modifier.size(32.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = stringResource(R.string.app_name),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontSize = 23.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = (-0.5).sp,
                                                ),
                                                color = homeBarColors.content,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("home_app_title"),
                                            )
                                            IconButton(
                                                onClick = { navController.navigate("trending") },
                                                modifier = Modifier.testTag("trending_nav_button")
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.graph_up_linear),
                                                    contentDescription = stringResource(R.string.trending),
                                                    tint = homeBarColors.content,
                                                )
                                            }
                                            IconButton(
                                                onClick = { navController.navigate("recognize") }
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.soundwave_linear),
                                                    contentDescription = stringResource(R.string.music_recognition),
                                                    tint = homeBarColors.content,
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    onActiveChange(true)
                                                    coroutineScope.launch {
                                                        delay(100)
                                                        searchBarFocusRequester.requestFocus()
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.magnifier_linear),
                                                    contentDescription = stringResource(R.string.search),
                                                    tint = homeBarColors.content,
                                                )
                                            }
                                            IconButton(
                                                onClick = { navController.navigate("settings") }
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.settings_linear),
                                                    contentDescription = stringResource(R.string.settings),
                                                    tint = homeBarColors.content,
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(0.5.dp)
                                                .background(homeBarColors.separator.copy(alpha = 0.45f))
                                        )
                                    }
                                }
                                AnimatedVisibility(
                                    visible = shouldShowSearchBar,
                                    enter = fadeIn(),
                                    exit = fadeOut()
                                ) {
                                    SearchBar(
                                        query = query,
                                        onQueryChange = onQueryChange,
                                        onSearch = onSearch,
                                        active = active,
                                        onActiveChange = onActiveChange,
                                        scrollBehavior = searchBarScrollBehavior,
                                        placeholder = {
                                            Text(
                                                text = stringResource(
                                                    if (!active) R.string.search
                                                    else when (searchSource) {
                                                        SearchSource.LOCAL -> R.string.search_library
                                                        SearchSource.ONLINE -> R.string.search_yt_music
                                                    }
                                                )
                                            )
                                        },
                                        leadingIcon = {
                                            IconButton(
                                                onClick = {
                                                    when {
                                                        active -> onActiveChange(false)

                                                        !active && navBackStackEntry?.destination?.route?.startsWith(
                                                            "search"
                                                        ) == true -> {
                                                            navController.safeNavigateUp()
                                                        }

                                                        else -> onActiveChange(true)
                                                    }
                                                },
                                            ) {
                                                if (active || navBackStackEntry?.destination?.route?.startsWith(
                                                        "search"
                                                    ) == true
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.solar_arrow_left),
                                                        contentDescription = null
                                                    )
                                                } else {
                                                    Icon(
                                                        painter = painterResource(R.drawable.magnifier_linear),
                                                        contentDescription = null
                                                    )
                                                }
                                            }
                                        },
                                        trailingIcon = {
                                            if (active) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (query.text.isNotEmpty()) {
                                                        IconButton(
                                                            onClick = { onQueryChange(TextFieldValue("")) }
                                                        ) {
                                                            Icon(
                                                                painter = painterResource(R.drawable.solar_close),
                                                                contentDescription = null
                                                            )
                                                        }
                                                    } else {
                                                        IconButton(
                                                            onClick = {
                                                                onActiveChange(false)
                                                                navController.navigate("recognize")
                                                            }
                                                        ) {
                                                            Icon(
                                                                painter = painterResource(R.drawable.soundwave_linear),
                                                                contentDescription = stringResource(R.string.music_recognition)
                                                            )
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            searchSource =
                                                                if (searchSource == SearchSource.ONLINE) SearchSource.LOCAL else SearchSource.ONLINE
                                                        }
                                                    ) {
                                                        if (searchSource == SearchSource.LOCAL) {
                                                            Icon(
                                                                painter = painterResource(R.drawable.music_library_2_bold_duotone),
                                                                contentDescription = null
                                                            )
                                                        } else {
                                                            Icon(
                                                                painter = painterResource(R.drawable.solar_globe),
                                                                contentDescription = null
                                                            )
                                                        }
                                                    }
                                                }
                                            } else if (navBackStackEntry?.destination?.route in listOf(
                                                    Screens.Home.route,
                                                    Screens.Songs.route,
                                                    Screens.Folders.route,
                                                    Screens.Artists.route,
                                                    Screens.Albums.route,
                                                    Screens.Playlists.route,
                                                    Screens.Library.route
                                                )
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = {
                                                            navController.navigate("trending")
                                                        },
                                                        modifier = Modifier.testTag("trending_nav_button")
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(R.drawable.graph_up_linear),
                                                            contentDescription = stringResource(R.string.trending)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            navController.navigate("recognize")
                                                        }
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(R.drawable.soundwave_linear),
                                                            contentDescription = stringResource(R.string.music_recognition)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            navController.navigate("settings")
                                                        }
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(R.drawable.settings_linear),
                                                            contentDescription = null
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        focusRequester = searchBarFocusRequester,
                                        modifier = Modifier.align(Alignment.TopCenter),
                                    ) {
                                        Crossfade(
                                            targetState = searchSource,
                                            label = "",
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(bottom = if (!playerBottomSheetState.isDismissed) MiniPlayerHeight else 0.dp)
                                                .navigationBarsPadding()
                                        ) { searchSource ->
                                            when (searchSource) {
                                                SearchSource.LOCAL -> LocalSearchScreen(
                                                    query = query.text,
                                                    navController = navController,
                                                    onDismiss = { onActiveChange(false) }
                                                )

                                                SearchSource.ONLINE -> OnlineSearchScreen(
                                                    query = query.text,
                                                    onQueryChange = onQueryChange,
                                                    navController = navController,
                                                    onSearch = {
                                                        if (youtubeNavigator(it.toUri())) {
                                                            return@OnlineSearchScreen
                                                        } else {
                                                            navController.navigate("search/${Uri.encode(it)}")
                                                            if (dataStore[PauseSearchHistoryKey] != true) {
                                                                database.query {
                                                                    insert(SearchHistory(query = it))
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onDismiss = { onActiveChange(false) }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (BuildConfig.DEBUG) {
                                    val debugColour = Color.Red
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .offset(y = 100.dp)
                                    ) {
                                        Text(
                                            text = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) | ${BuildConfig.FLAVOR}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = debugColour
                                        )
                                        Text(
                                            text = "${BuildConfig.APPLICATION_ID} | ${BuildConfig.BUILD_TYPE}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = debugColour
                                        )
                                        Text(
                                            text = "${Build.BRAND} ${Build.DEVICE} (${Build.MODEL})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = debugColour
                                        )
                                        Text(
                                            text = "${Build.VERSION.SDK_INT} (${Build.ID})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = debugColour
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .layerBackdrop(appBackdrop)
                                .nestedScroll(floatingTabBarScrollConnection)
                                .nestedScroll(searchBarScrollBehavior.nestedScrollConnection)
                                .background(surfaceColor)
                        ) {
                            val topLevelScreens = remember(navigationItems) {
                                navigationItems.map { it.route } + "settings"
                            }

                            NavHost(
                                navController = navController,
                                startDestination = when (tabOpenedFromShortcut ?: defaultOpenTab) {
                                    NavigationTab.HOME -> Screens.Home
                                    NavigationTab.SONG -> Screens.Songs
                                    NavigationTab.FOLDERS -> Screens.Folders
                                    NavigationTab.ARTIST -> Screens.Artists
                                    NavigationTab.ALBUM -> Screens.Albums
                                    NavigationTab.PLAYLIST -> Screens.Playlists
                                    NavigationTabNew.HOME -> Screens.Home
                                    NavigationTabNew.LIBRARY -> Screens.Library
                                    else -> Screens.Home
                                }.route,
                                enterTransition = {
                                    if (initialState.destination.route in topLevelScreens && targetState.destination.route in topLevelScreens) {
                                        fadeIn(animationSpec = tween(300, easing = FastOutSlowInEasing))
                                    } else {
                                        slideInHorizontally(
                                            initialOffsetX = { it },
                                            animationSpec = tween(350, easing = FastOutSlowInEasing)
                                        ) + fadeIn(animationSpec = tween(300, easing = LinearEasing))
                                    }
                                },
                                exitTransition = {
                                    if (initialState.destination.route in topLevelScreens && targetState.destination.route in topLevelScreens) {
                                        fadeOut(animationSpec = tween(300, easing = FastOutSlowInEasing))
                                    } else {
                                        slideOutHorizontally(
                                            targetOffsetX = { -it / 4 },
                                            animationSpec = tween(350, easing = FastOutSlowInEasing)
                                        ) + fadeOut(animationSpec = tween(300, easing = LinearEasing))
                                    }
                                },
                                popEnterTransition = {
                                    if ((initialState.destination.route in topLevelScreens || initialState.destination.route?.startsWith("search/") == true) && targetState.destination.route in topLevelScreens) {
                                        fadeIn(animationSpec = tween(300, easing = FastOutSlowInEasing))
                                    } else {
                                        slideInHorizontally(
                                            initialOffsetX = { -it / 4 },
                                            animationSpec = tween(350, easing = FastOutSlowInEasing)
                                        ) + fadeIn(animationSpec = tween(300, easing = LinearEasing))
                                    }
                                },
                                popExitTransition = {
                                    if ((initialState.destination.route in topLevelScreens || initialState.destination.route?.startsWith("search/") == true) && targetState.destination.route in topLevelScreens) {
                                        fadeOut(animationSpec = tween(300, easing = FastOutSlowInEasing))
                                    } else {
                                        slideOutHorizontally(
                                            targetOffsetX = { it },
                                            animationSpec = tween(350, easing = FastOutSlowInEasing)
                                        ) + fadeOut(animationSpec = tween(200, easing = LinearEasing))
                                    }
                                },
                                modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                            ) {
                                composable(Screens.Home.route) {
                                    HomeScreen(navController)
                                }
                                composable(Screens.Songs.route) {
                                    LibrarySongsScreen(navController)
                                }
                                composable(Screens.Folders.route) {
                                    LibraryFoldersScreen(navController)
                                }
                                composable(Screens.Artists.route) {
                                    LibraryArtistsScreen(navController)
                                }
                                composable(Screens.Albums.route) {
                                    LibraryAlbumsScreen(navController)
                                }
                                composable(Screens.Playlists.route) {
                                    LibraryPlaylistsScreen(navController)
                                }
                                composable(Screens.Library.route) {
                                    LibraryScreen(navController)
                                }
                                composable("history") {
                                    HistoryScreen(navController)
                                }
                                composable("stats") {
                                    StatsScreen(navController)
                                }
                                composable("mood_and_genres") {
                                    MoodAndGenresScreen(navController, scrollBehavior)
                                }
                                composable("account") {
                                    AccountScreen(navController, scrollBehavior)
                                }

                                composable(
                                    route = "browse/{browseId}",
                                    arguments = listOf(
                                        navArgument("browseId") {
                                            type = NavType.StringType
                                        }
                                    )
                                ) {
                                    BrowseScreen(
                                        navController,
                                        scrollBehavior,
                                        it.arguments?.getString("browseId")
                                    )
                                }
                                composable(
                                    route = "search/{query}",
                                    arguments = listOf(
                                        navArgument("query") {
                                            type = NavType.StringType
                                        }
                                    )
                                ) {
                                    OnlineSearchResult(navController)
                                }
                                composable(
                                    route = "album/{albumId}",
                                    arguments = listOf(
                                        navArgument("albumId") {
                                            type = NavType.StringType
                                        },
                                    )
                                ) {
                                    AlbumScreen(navController, scrollBehavior)
                                }
                                composable(
                                    route = "artist/{artistId}",
                                    arguments = listOf(
                                        navArgument("artistId") {
                                            type = NavType.StringType
                                        }
                                    )
                                ) {
                                    ArtistScreen(navController, scrollBehavior)
                                }
                                composable(
                                    route = "artist/{artistId}/songs",
                                    arguments = listOf(
                                        navArgument("artistId") {
                                            type = NavType.StringType
                                        }
                                    )
                                ) {
                                    ArtistSongsScreen(navController, scrollBehavior)
                                }
                                composable(
                                    route = "artist/{artistId}/albums",
                                    arguments = listOf(
                                        navArgument("artistId") {
                                            type = NavType.StringType
                                        }
                                    )
                                ) {
                                    ArtistAlbumsScreen(navController, scrollBehavior)
                                }
                                composable(
                                    route = "artist/{artistId}/items?browseId={browseId}?params={params}",
                                    arguments = listOf(
                                        navArgument("artistId") {
                                            type = NavType.StringType
                                        },
                                        navArgument("browseId") {
                                            type = NavType.StringType
                                            nullable = true
                                        },
                                        navArgument("params") {
                                            type = NavType.StringType
                                            nullable = true
                                        }
                                    )
                                ) {
                                    ArtistItemsScreen(navController, scrollBehavior)
                                }
                                composable(
                                    route = "online_playlist/{playlistId}",
                                    arguments = listOf(
                                        navArgument("playlistId") {
                                            type = NavType.StringType
                                        }
                                    )
                                ) {
                                    OnlinePlaylistScreen(navController, scrollBehavior)
                                }
                                composable(
                                    route = "local_playlist/{playlistId}",
                                    arguments = listOf(
                                        navArgument("playlistId") {
                                            type = NavType.StringType
                                        }
                                    )
                                ) {
                                    LocalPlaylistScreen(navController, scrollBehavior)
                                }
                                composable(
                                    route = "auto_playlist/{playlistId}",
                                    arguments = listOf(
                                        navArgument("playlistId") {
                                            type = NavType.StringType
                                        }
                                    )
                                ) {
                                    AutoPlaylistScreen(navController, scrollBehavior)
                                }
                                composable(
                                    route = "youtube_browse/{browseId}?params={params}",
                                    arguments = listOf(
                                        navArgument("browseId") {
                                            type = NavType.StringType
                                            nullable = true
                                        },
                                        navArgument("params") {
                                            type = NavType.StringType
                                            nullable = true
                                        }
                                    )
                                ) {
                                    YouTubeBrowseScreen(navController, scrollBehavior)
                                }
                                composable("settings") {
                                    SettingsScreen(navController, scrollBehavior)
                                }
                                composable("settings/appearance") {
                                    AppearanceSettings(navController, scrollBehavior)
                                }
                                composable("settings/content") {
                                    ContentSettings(navController, scrollBehavior)
                                }
                                composable("settings/player") {
                                    PlayerSettings(navController, scrollBehavior)
                                }
                                composable("settings/lyrics") {
                                    LyricsSettings(navController, scrollBehavior)
                                }
                                composable("settings/storage") {
                                    StorageSettings(navController, scrollBehavior)
                                }
                                composable("settings/privacy") {
                                    PrivacySettings(navController, scrollBehavior)
                                }
                                composable("settings/backup_restore") {
                                    BackupAndRestore(navController, scrollBehavior)
                                }
                                composable("settings/local") {
                                    LocalPlayerSettings(navController, scrollBehavior)
                                }
                                composable("settings/experimental") {
                                    ExperimentalSettings(navController, scrollBehavior)
                                }
                                composable("settings/debug_logs") {
                                    DebugLogsScreen(navController, scrollBehavior)
                                }
                                composable("settings/about") {
                                    AboutScreen(navController, scrollBehavior)
                                }
                                composable("settings/changelog") {
                                    ChangelogScreen(
                                        onDismiss = { navController.safeNavigateUp() }
                                    )
                                }
                                composable("login") {
                                    LoginScreen(navController)
                                }

                                composable("setup_wizard") {
                                    SetupWizard(navController)
                                }
                                composable("recognize") {
                                    MusicRecognitionScreen(navController)
                                }
                                composable("trending") {
                                    TrendingScreen(navController, scrollBehavior)
                                }
                                composable("equalizer") {
                                    EqualizerScreen(navController, scrollBehavior)
                                }
                            }
                        }

                        LaunchedEffect(playerBottomSheetState.isExpanded, playerBackground, useDarkTheme, isFullscreenVideo) {
                            setSystemBarAppearance(
                                isFullscreenVideo ||
                                    (playerBottomSheetState.isExpanded
                                        && playerBackground != PlayerBackgroundStyle.DEFAULT) || useDarkTheme
                            )
                        }

                        if (useGlassNavBar) {
                            if (firstSetupPassed && (shouldShowNavigationBar || navigationBarHeight > 0.dp)) {
                                val searchLabel = stringResource(R.string.search)
                                val glassTabs = remember(navigationItems, searchLabel) {
                                    navigationItems.map { screen ->
                                        GlassNavTab(
                                            route = screen.route,
                                            label = getString(screen.titleId),
                                            iconRes = screen.iconLinearRes,
                                            selectedIconRes = screen.iconSelectedRes,
                                        )
                                    } + GlassNavTab(
                                        route = "search",
                                        label = searchLabel,
                                        iconRes = R.drawable.magnifier_linear,
                                        selectedIconRes = R.drawable.magnifier_bold_duotone,
                                    )
                                }

                                val selectedTabIndex = remember(navBackStackEntry, navigationItems, active) {
                                    if (active || navBackStackEntry?.destination?.route?.startsWith("search/") == true) {
                                        glassTabs.lastIndex
                                    } else {
                                        val idx = navigationItems.indexOfFirst { screen ->
                                            navBackStackEntry?.destination?.hierarchy?.any { it.route == screen.route } == true
                                        }
                                        if (idx >= 0) idx else 0
                                    }
                                }

                                val currentConnection = playerConnection
                                val playerMetadata by remember(currentConnection) {
                                    currentConnection?.mediaMetadata ?: flowOf(null)
                                }.collectAsState(initial = null)
                                val isPlaying by remember(currentConnection) {
                                    currentConnection?.isPlaying ?: flowOf(false)
                                }.collectAsState(initial = false)
                                val playbackState by remember(currentConnection) {
                                    currentConnection?.playbackState ?: flowOf(Player.STATE_IDLE)
                                }.collectAsState(initial = Player.STATE_IDLE)
                                val canSkipNext by remember(currentConnection) {
                                    currentConnection?.canSkipNext ?: flowOf(false)
                                }.collectAsState(initial = false)
                                val canSkipPrevious by remember(currentConnection) {
                                    currentConnection?.canSkipPrevious ?: flowOf(false)
                                }.collectAsState(initial = false)

                                GlassNavBar(
                                    tabs = glassTabs,
                                    selectedIndex = selectedTabIndex,
                                    onTabSelected = { index ->
                                        if (index == glassTabs.lastIndex) {
                                            onActiveChange(true)
                                            coroutineScope.launch {
                                                delay(100)
                                                searchBarFocusRequester.requestFocus()
                                            }
                                        } else {
                                            val screen = navigationItems[index]
                                            if (navBackStackEntry?.destination?.hierarchy?.any { it.route == screen.route } == true) {
                                                navBackStackEntry?.savedStateHandle?.set("scrollToTop", true)
                                                coroutineScope.launch {
                                                    searchBarScrollBehavior.state.resetHeightOffset()
                                                }
                                            } else {
                                                floatingTabBarScrollConnection.expand()
                                                navController.safeNavigate(screen.route) {
                                                    popUpTo(navController.graph.startDestinationId) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                        }
                                    },
                                    scrollConnection = floatingTabBarScrollConnection,
                                    mediaMetadata = if (
                                        !playerBottomSheetState.isDismissed ||
                                        (activePlayer ?: playerConnection?.player)?.takeIf { !it.isReleased }?.currentMediaItem != null
                                    ) {
                                        playerMetadata
                                    } else {
                                        null
                                    },
                                    isPlaying = isPlaying,
                                    isLoading = playbackState == Player.STATE_BUFFERING,
                                    canSkipNext = canSkipNext,
                                    canSkipPrevious = canSkipPrevious,
                                    swipeToSkipEnabled = swipeToSkipEnabled,
                                    onPlayPause = {
                                        val player = playerConnection?.player ?: return@GlassNavBar
                                        if (playbackState == Player.STATE_ENDED) {
                                            player.seekTo(0, 0)
                                            player.playWhenReady = true
                                        } else {
                                            player.togglePlayPause()
                                        }
                                    },
                                    onNext = { playerConnection?.seekToNext() },
                                    onPrevious = { playerConnection?.seekToPrevious() },
                                    onExpand = { playerBottomSheetState.expandSoft() },
                                    onDismiss = {
                                        playerConnection?.let { conn ->
                                            conn.player.stop()
                                            conn.player.clearMediaItems()
                                            conn.service.deInitQueue()
                                        }
                                        playerBottomSheetState.dismiss()
                                    },
                                    onPullDelta = { dy -> playerBottomSheetState.dispatchRawDelta(dy) },
                                    onPullEnd = { velocity -> playerBottomSheetState.performFling(velocity, null) },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .offset {
                                            val totalTravel = bottomInset + effectiveNavBarHeight +
                                                (if (isCompactLandscape) 24.dp else MiniPlayerHeight + 32.dp)
                                            if (navigationBarHeight == 0.dp) {
                                                IntOffset(
                                                    x = 0,
                                                    y = totalTravel.roundToPx()
                                                )
                                            } else {
                                                val slideOffset =
                                                    totalTravel * playerBottomSheetState.progress.coerceIn(0f, 1f)
                                                val hideOffset =
                                                    totalTravel *
                                                        (1f - (navigationBarHeight / effectiveNavBarHeight).coerceIn(0f, 1f))
                                                IntOffset(
                                                    x = 0,
                                                    y = (slideOffset + hideOffset).roundToPx()
                                                )
                                            }
                                        },
                                )
                            }

                            if (firstSetupPassed) {
                                BottomSheetPlayer(
                                    state = playerBottomSheetState,
                                    navController = navController,
                                    showCollapsedContent = !shouldShowNavigationBar,
                                    isFullscreenVideo = isFullscreenVideo,
                                    onEnterFullscreenVideo = { isFullscreenVideo = true },
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                )
                            }
                        } else {
                            if (firstSetupPassed) {
                                BottomSheetPlayer(
                                    state = playerBottomSheetState,
                                    navController = navController,
                                    isFullscreenVideo = isFullscreenVideo,
                                    onEnterFullscreenVideo = { isFullscreenVideo = true },
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                )
                            }

                            NavigationBar(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .height(bottomInset + getNavPadding())
                                    .offset {
                                        if (navigationBarHeight == 0.dp) {
                                            IntOffset(
                                                x = 0,
                                                y = (bottomInset + NavigationBarHeight).roundToPx()
                                            )
                                        } else {
                                            val slideOffset =
                                                (bottomInset + NavigationBarHeight) * playerBottomSheetState.progress.coerceIn(
                                                    0f,
                                                    1f
                                                )
                                            val hideOffset =
                                                (bottomInset + NavigationBarHeight) * (1 - navigationBarHeight / NavigationBarHeight)
                                            IntOffset(
                                                x = 0,
                                                y = (slideOffset + hideOffset).roundToPx()
                                            )
                                        }
                                    }
                                    .background(MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp))
                            ) {
                                navigationItems.fastForEach { screen ->
                                    val selected = navBackStackEntry?.destination?.hierarchy?.any { it.route == screen.route } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        icon = {
                                            Icon(
                                                painter = painterResource(
                                                    if (selected) screen.iconSelectedRes else screen.iconLinearRes
                                                ),
                                                contentDescription = null
                                            )
                                        },
                                        label = {
                                            if (!slimNav) {
                                                Text(
                                                    text = stringResource(screen.titleId),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        },
                                        onClick = {
                                            if (navBackStackEntry?.destination?.hierarchy?.any { it.route == screen.route } == true) {
                                                navBackStackEntry?.savedStateHandle?.set(
                                                    "scrollToTop",
                                                    true
                                                )
                                                coroutineScope.launch {
                                                    searchBarScrollBehavior.state.resetHeightOffset()
                                                }
                                            } else {
                                                navController.safeNavigate(screen.route) {
                                                    popUpTo(navController.graph.startDestinationId) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }

                                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                        }
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isFullscreenVideo && playerConnection != null,
                            enter = fadeIn(tween(200)),
                            exit = fadeOut(tween(200)),
                        ) {
                            playerConnection?.let { conn ->
                                FullscreenVideoScreen(
                                    playerConnection = conn,
                                    navController = navController,
                                    playerBottomSheetState = playerBottomSheetState,
                                    onExit = { isFullscreenVideo = false },
                                    isFullscreenActive = isFullscreenVideo,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        BottomSheetMenu(
                            state = LocalMenuState.current,
                        )

                        // Setup wizard
                        LaunchedEffect(Unit) {
                            if (!firstSetupPassed) {
                                navController.navigate("setup_wizard")
                            }
                        }

                        sharedSong?.let { song ->
                            playerConnection?.let {
                                com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet(
                                    onDismissRequest = { sharedSong = null },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                ) {
                                    YouTubeSongMenu(
                                        song = song,
                                        navController = navController,
                                        onDismiss = { sharedSong = null }
                                    )
                                }
                            }
                        }
                    }

                    LaunchedEffect(shouldShowSearchBar, openSearchImmediately) {
                        if (shouldShowSearchBar && openSearchImmediately) {
                            onActiveChange(true)
                            searchBarFocusRequester.requestFocus()
                            openSearchImmediately = false
                        }
                    }

                    var pendingCrashLog by remember {
                        mutableStateOf(CrashRecorder.getCrashLog(this@MainActivity))
                    }

                    pendingCrashLog?.let { crashLog ->
                        CrashLogDialog(
                            crashLog = crashLog,
                            onDismiss = {
                                CrashRecorder.dismissCrashPopup(this@MainActivity)
                                pendingCrashLog = null
                            },
                            onClear = {
                                CrashRecorder.clearCrashLog(this@MainActivity)
                                pendingCrashLog = null
                            }
                        )
                    }
                }
                }
            }
            }
        }
    }

    private fun setSystemBarAppearance(isDark: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView.rootView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
    }

    companion object {
        const val ACTION_SEARCH = "com.gumlaybeg.nimbletune.action.SEARCH"
        const val ACTION_SONGS = "com.gumlaybeg.nimbletune.action.SONGS"
        const val ACTION_ALBUMS = "com.gumlaybeg.nimbletune.action.ALBUMS"
        const val ACTION_PLAYLISTS = "com.gumlaybeg.nimbletune.action.PLAYLISTS"
    }
}

val LocalDatabase = staticCompositionLocalOf<MusicDatabase> { error("No database provided") }
val LocalPlayerConnection = staticCompositionLocalOf<PlayerConnection?> { error("No PlayerConnection provided") }
val LocalPlayerAwareWindowInsets = compositionLocalOf<WindowInsets> { error("No WindowInsets provided") }
val LocalDownloadUtil = staticCompositionLocalOf<DownloadUtil> { error("No DownloadUtil provided") }
val LocalSyncUtils = staticCompositionLocalOf<SyncUtils> { error("No SyncUtils provided") }
val LocalNetworkConnected = staticCompositionLocalOf<Boolean> { error("No Network Status provided") }