package com.gumlaybeg.nimbletune.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.core.graphics.ColorUtils
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.gumlaybeg.nimbletune.LocalDatabase
import com.gumlaybeg.nimbletune.LocalDownloadUtil
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AnimatedAlbumArtworkKey
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_HEADER
import com.gumlaybeg.nimbletune.db.entities.Album
import com.gumlaybeg.nimbletune.db.entities.Song
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.ExoDownloadService
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.ui.component.AmbientGlassBackdrop
import com.gumlaybeg.nimbletune.ui.component.AnimatedAlbumArtwork
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.PlayingIndicator
import com.gumlaybeg.nimbletune.ui.component.SelectHeader
import com.gumlaybeg.nimbletune.ui.component.SwipeToQueueBox
import com.gumlaybeg.nimbletune.ui.component.YouTubeGridItem
import com.gumlaybeg.nimbletune.ui.component.glassLiftSquash
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.fresnelInteractiveSurface
import com.gumlaybeg.nimbletune.ui.menu.AlbumMenu
import com.gumlaybeg.nimbletune.ui.menu.SongMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeAlbumMenu
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.ui.utils.getNSongsString
import com.gumlaybeg.nimbletune.ui.utils.resize
import com.gumlaybeg.nimbletune.utils.makeTimeString
import com.gumlaybeg.nimbletune.utils.rememberPreference
import com.gumlaybeg.nimbletune.viewmodels.AlbumViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
private data class AlbumAdaptivePalette(
    val backdrop: Color,
    val backdropMid: Color,
    val isLight: Boolean,
    val onBackdrop: Color,
    val onBackdropSecondary: Color,
    val divider: Color,
    val playPillBg: Color,
    val playPillFg: Color,
    val glassCircleBg: Color,
    val glassCircleBorder: Color,
)

private fun defaultAlbumPalette(isDark: Boolean): AlbumAdaptivePalette =
    if (isDark) {
        AlbumAdaptivePalette(
            backdrop = Color(0xFF121216),
            backdropMid = Color(0xFF1C1C22),
            isLight = false,
            onBackdrop = Color.White,
            onBackdropSecondary = Color.White.copy(alpha = 0.70f),
            divider = Color.White.copy(alpha = 0.13f),
            playPillBg = Color.White,
            playPillFg = Color(0xFF111114),
            glassCircleBg = Color.White.copy(alpha = 0.14f),
            glassCircleBorder = Color.White.copy(alpha = 0.22f),
        )
    } else {
        AlbumAdaptivePalette(
            backdrop = Color(0xFFF7F7F9),
            backdropMid = Color(0xFFECECF0),
            isLight = true,
            onBackdrop = Color(0xFF111114),
            onBackdropSecondary = Color(0xFF111114).copy(alpha = 0.60f),
            divider = Color(0xFF111114).copy(alpha = 0.11f),
            playPillBg = Color(0xFF111114),
            playPillFg = Color.White,
            glassCircleBg = Color(0xFF111114).copy(alpha = 0.08f),
            glassCircleBorder = Color(0xFF111114).copy(alpha = 0.10f),
        )
    }

private fun Bitmap.extractAppleMusicPalette(): AlbumAdaptivePalette {
    val palette = Palette.from(this)
        .maximumColorCount(16)
        .generate()

    val dominant = palette.dominantSwatch
    val primarySwatch = palette.darkMutedSwatch
        ?: palette.vibrantSwatch
        ?: palette.mutedSwatch
        ?: dominant

    val rawDomColor = Color(dominant?.rgb ?: primarySwatch?.rgb ?: 0xFF1C1C22.toInt())
    val domHsl = FloatArray(3)
    ColorUtils.colorToHSL(rawDomColor.toArgb(), domHsl)

    // True bright/white album covers (like Lust for Life) use an Apple Music iOS 26.4 light canvas
    val useLightCanvas = rawDomColor.luminance() > 0.64f && domHsl[1] < 0.30f

    if (useLightCanvas) {
        val softCanvas = lerp(rawDomColor, Color(0xFFFAFAFC), 0.72f)
        val softMid = lerp(rawDomColor, Color.White, 0.50f)
        return AlbumAdaptivePalette(
            backdrop = softCanvas,
            backdropMid = softMid,
            isLight = true,
            onBackdrop = Color(0xFF111114),
            onBackdropSecondary = Color(0xFF111114).copy(alpha = 0.60f),
            divider = Color(0xFF111114).copy(alpha = 0.11f),
            playPillBg = Color(0xFF111114),
            playPillFg = Color.White,
            glassCircleBg = Color(0xFF111114).copy(alpha = 0.08f),
            glassCircleBorder = Color(0xFF111114).copy(alpha = 0.12f),
        )
    }

    // Rich tonal backdrop matching the album cover (e.g. ocean blue, purple, burnt orange, obsidian)
    val baseColor = Color(primarySwatch?.rgb ?: rawDomColor.toArgb())
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(baseColor.toArgb(), hsl)
    // Preserve hue & tasteful saturation while clamping lightness for crisp white typography
    val midLightness = hsl[2].coerceIn(0.14f, 0.34f)
    val deepLightness = (midLightness * 0.58f).coerceIn(0.06f, 0.19f)
    val sat = if (hsl[1] < 0.10f) hsl[1] else hsl[1].coerceIn(0.28f, 0.72f)

    val midColor = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], sat, midLightness)))
    val deepColor = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], (sat * 0.90f).coerceIn(0f, 1f), deepLightness)))

    return AlbumAdaptivePalette(
        backdrop = deepColor,
        backdropMid = midColor,
        isLight = false,
        onBackdrop = Color.White,
        onBackdropSecondary = Color.White.copy(alpha = 0.72f),
        divider = Color.White.copy(alpha = 0.13f),
        playPillBg = Color.White,
        playPillFg = Color(0xFF111114),
        glassCircleBg = Color.White.copy(alpha = 0.14f),
        glassCircleBorder = Color.White.copy(alpha = 0.22f),
    )
}

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun AlbumScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: AlbumViewModel = hiltViewModel(),
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val scope = rememberCoroutineScope()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val albumWithSongs by viewModel.albumWithSongs.collectAsState()
    val otherVersions by viewModel.otherVersions.collectAsState()
    val description by viewModel.description.collectAsState()
    val explicitSongIds by viewModel.explicitSongIds.collectAsState()
    val releaseType by viewModel.releaseType.collectAsState()
    val listState = rememberLazyListState()

    var descriptionExpanded by rememberSaveable { mutableStateOf(false) }

    // Multiselect state
    var inSelectMode by rememberSaveable { mutableStateOf(false) }
    val selection = rememberSaveable(
        saver = listSaver<MutableList<String>, String>(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { mutableStateListOf() }
    val onExitSelectionMode = {
        inSelectMode = false
        selection.clear()
    }
    if (inSelectMode) {
        BackHandler(onBack = onExitSelectionMode)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val downloadUtil = LocalDownloadUtil.current
    var downloadState by remember { mutableIntStateOf(Download.STATE_STOPPED) }

    val downloadsMap by downloadUtil.downloads.collectAsState(initial = emptyMap())

    LaunchedEffect(albumWithSongs, downloadsMap) {
        val songIds = albumWithSongs?.songs?.filterNot { it.song.id.startsWith("ytp_") }?.map { it.id }
        if (songIds.isNullOrEmpty()) return@LaunchedEffect
        downloadState = when {
            songIds.all { downloadsMap[it]?.state == Download.STATE_COMPLETED } -> Download.STATE_COMPLETED
            songIds.any {
                downloadsMap[it]?.state == Download.STATE_QUEUED ||
                    downloadsMap[it]?.state == Download.STATE_DOWNLOADING
            } -> Download.STATE_DOWNLOADING
            else -> Download.STATE_STOPPED
        }
    }

    val fresnelColors = FresnelTheme.colors
    var albumPalette by remember { mutableStateOf(defaultAlbumPalette(fresnelColors.isDark)) }
    val thumbnailModel = albumWithSongs?.album?.thumbnailUrl

    LaunchedEffect(thumbnailModel) {
        if (thumbnailModel.isNullOrBlank()) return@LaunchedEffect
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val req = ImageRequest.Builder(context)
                    .data(thumbnailModel.resize(544, 544))
                    .allowHardware(false)
                    .size(256)
                    .build()
                val res = context.imageLoader.execute(req)
                val bmp = (res.drawable as? BitmapDrawable)?.bitmap
                bmp?.extractAppleMusicPalette()
            }.getOrNull()
        }
        if (extracted != null) {
            albumPalette = extracted
        }
    }

    val glassOwnerToken = remember { Any() }
    DisposableEffect(albumPalette.isLight) {
        AmbientGlassBackdrop.setDark(glassOwnerToken, !albumPalette.isLight)
        onDispose {
            AmbientGlassBackdrop.clear(glassOwnerToken)
        }
    }

    val backdropColor by animateColorAsState(
        targetValue = albumPalette.backdrop,
        animationSpec = tween(500),
        label = "albumBackdrop"
    )
    val backdropMidColor by animateColorAsState(
        targetValue = albumPalette.backdropMid,
        animationSpec = tween(500),
        label = "albumBackdropMid"
    )
    val onBackdrop by animateColorAsState(
        targetValue = albumPalette.onBackdrop,
        animationSpec = tween(400),
        label = "albumOnBackdrop"
    )
    val onBackdropSecondary by animateColorAsState(
        targetValue = albumPalette.onBackdropSecondary,
        animationSpec = tween(400),
        label = "albumOnBackdropSecondary"
    )
    val dividerColor by animateColorAsState(
        targetValue = albumPalette.divider,
        animationSpec = tween(400),
        label = "albumDivider"
    )
    val playPillBg by animateColorAsState(
        targetValue = albumPalette.playPillBg,
        animationSpec = tween(400),
        label = "albumPlayBg"
    )
    val playPillFg by animateColorAsState(
        targetValue = albumPalette.playPillFg,
        animationSpec = tween(400),
        label = "albumPlayFg"
    )

    val animatedAlbumArtworkEnabled by rememberPreference(AnimatedAlbumArtworkKey, defaultValue = true)

    val showTopBarTitle by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 520
        }
    }
    val topBarBackdropAlpha by animateFloatAsState(
        targetValue = if (showTopBarTitle) 1f else 0f,
        animationSpec = tween(220),
        label = "albumTopBarBackdropAlpha"
    )
    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    val playerAwareBottom = awareInsets.calculateBottomPadding()
    val horizontalCutoutStart = awareInsets.calculateLeftPadding(layoutDirection)
    val horizontalCutoutEnd = awareInsets.calculateRightPadding(layoutDirection)
    val statusBarTop = WindowInsets.systemBars.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp && configuration.screenWidthDp >= 560

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropColor)
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = horizontalCutoutStart,
                end = horizontalCutoutEnd,
                bottom = playerAwareBottom + 28.dp,
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            val albumData = albumWithSongs
            if (albumData != null && albumData.songs.isNotEmpty()) {
                val albumArtistIds = albumData.artists.map { it.id }.toSet()
                val playableSongs = albumData.songs.filterNot { it.song.id.startsWith("ytp_") }

                item(key = "ios264_album_hero") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(backdropColor)
                    ) {
                        if (isLandscape) {
                            // aspectRatio(0.84f) in landscape makes the cover taller than the whole phone, split it like apple music
                            val heroCoverSize = if (configuration.screenHeightDp >= 500) 224.dp else 184.dp
                            val resolvedReleaseType = remember(releaseType, albumData.album.songCount, albumData.songs.size) {
                                val apiType = releaseType?.trim()
                                val count = albumData.album.songCount.takeIf { it > 0 } ?: albumData.songs.size
                                when {
                                    apiType.equals("Single", ignoreCase = true) -> "Single"
                                    apiType.equals("EP", ignoreCase = true) -> "EP"
                                    apiType.equals("Album", ignoreCase = true) -> when {
                                        count in 1..2 -> "Single"
                                        count in 3..6 -> "EP"
                                        else -> "Album"
                                    }
                                    !apiType.isNullOrBlank() -> apiType
                                    count in 1..2 -> "Single"
                                    count in 3..6 -> "EP"
                                    else -> "Album"
                                }
                            }
                            val metadataLine = remember(resolvedReleaseType, albumData.album.year, albumData.album.songCount) {
                                buildList {
                                    add(resolvedReleaseType)
                                    albumData.album.year?.let { add(it.toString()) }
                                    if (albumData.album.songCount > 0) {
                                        val label = if (albumData.album.songCount == 1) "1 song" else "${albumData.album.songCount} songs"
                                        add(label)
                                    }
                                }.joinToString(" \u00B7 ")
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to backdropMidColor,
                                            0.82f to backdropColor,
                                            1.0f to backdropColor,
                                        )
                                    )
                                    .padding(
                                        top = statusBarTop + 56.dp,
                                        bottom = 18.dp,
                                        start = 24.dp,
                                        end = 24.dp,
                                    )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(heroCoverSize)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(backdropMidColor)
                                    ) {
                                        AsyncImage(
                                            model = albumData.album.thumbnailUrl?.resize(1080, 1080),
                                            contentDescription = albumData.album.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        AnimatedAlbumArtwork(
                                            albumTitle = albumData.album.title,
                                            artistName = albumData.artists.firstOrNull()?.name,
                                            enabled = animatedAlbumArtworkEnabled,
                                            isVisible = !showTopBarTitle,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.Start,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = albumData.album.title,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontSize = 26.sp,
                                                lineHeight = 31.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = (-0.3).sp,
                                            ),
                                            color = onBackdrop,
                                            textAlign = TextAlign.Start,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        if (albumData.artists.isNotEmpty()) {
                                            Spacer(Modifier.height(4.dp))
                                            val annotatedArtists = remember(albumData.artists, onBackdrop) {
                                                buildAnnotatedString {
                                                    withStyle(
                                                        style = SpanStyle(
                                                            fontSize = 18.sp,
                                                            fontWeight = FontWeight.Normal,
                                                            color = onBackdrop.copy(alpha = 0.92f),
                                                        )
                                                    ) {
                                                        val artistLinkColor = onBackdrop.copy(alpha = 0.92f)
                                                        val artistLinkStyles = TextLinkStyles(
                                                            style = SpanStyle(color = artistLinkColor, textDecoration = TextDecoration.None),
                                                            focusedStyle = SpanStyle(color = artistLinkColor, textDecoration = TextDecoration.None),
                                                            hoveredStyle = SpanStyle(color = artistLinkColor, textDecoration = TextDecoration.None),
                                                            pressedStyle = SpanStyle(color = artistLinkColor.copy(alpha = 0.65f), textDecoration = TextDecoration.None),
                                                        )
                                                        albumData.artists.fastForEachIndexed { idx, artist ->
                                                            withLink(
                                                                LinkAnnotation.Clickable(
                                                                    tag = artist.id,
                                                                    styles = artistLinkStyles,
                                                                ) {
                                                                    navController.navigate("artist/${artist.id}")
                                                                }
                                                            ) {
                                                                append(artist.name)
                                                            }
                                                            if (idx != albumData.artists.lastIndex) append(", ")
                                                        }
                                                    }
                                                }
                                            }
                                            Text(
                                                text = annotatedArtists,
                                                textAlign = TextAlign.Start,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }

                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = metadataLine,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = onBackdropSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        Spacer(Modifier.height(16.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.widthIn(max = 320.dp)
                                        ) {
                                            AlbumSolidPlayPill(
                                                label = stringResource(R.string.play),
                                                enabled = playableSongs.isNotEmpty(),
                                                background = playPillBg,
                                                foreground = playPillFg,
                                                onClick = {
                                                    if (playableSongs.isEmpty()) return@AlbumSolidPlayPill
                                                    playerConnection.playQueue(
                                                        ListQueue(
                                                            title = albumData.album.title,
                                                            items = playableSongs.map { it.toMediaMetadata() },
                                                            playlistId = albumData.album.playlistId
                                                        )
                                                    )
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("album_play_button")
                                            )

                                            AlbumGlassCircleButton(
                                                icon = R.drawable.solar_shuffle,
                                                contentDescription = stringResource(R.string.shuffle),
                                                enabled = playableSongs.isNotEmpty(),
                                                tint = onBackdrop,
                                                background = albumPalette.glassCircleBg,
                                                borderColor = albumPalette.glassCircleBorder,
                                                onClick = {
                                                    if (playableSongs.isEmpty()) return@AlbumGlassCircleButton
                                                    playerConnection.playQueue(
                                                        ListQueue(
                                                            title = albumData.album.title,
                                                            items = playableSongs.map { it.toMediaMetadata() }.shuffled(),
                                                            playlistId = albumData.album.playlistId
                                                        )
                                                    )
                                                },
                                                modifier = Modifier.testTag("album_shuffle_button")
                                            )

                                            val isBookmarked = albumData.album.bookmarkedAt != null
                                            AlbumGlassCircleButton(
                                                icon = if (isBookmarked) R.drawable.solar_check else R.drawable.solar_add,
                                                contentDescription = stringResource(R.string.album_favorite),
                                                enabled = true,
                                                tint = if (isBookmarked && !albumPalette.isLight) fresnelColors.accent else onBackdrop,
                                                background = albumPalette.glassCircleBg,
                                                borderColor = albumPalette.glassCircleBorder,
                                                onClick = {
                                                    database.query {
                                                        update(albumData.album.toggleLike())
                                                    }
                                                },
                                                modifier = Modifier
                                                    .semantics {
                                                        contentDescription = context.getString(R.string.album_favorite)
                                                    }
                                                    .testTag("album_favorite_button")
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clipToBounds()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to backdropMidColor,
                                        1.0f to backdropColor,
                                    )
                                )
                        ) {
                            // Full-bleed edge-to-edge artwork strictly clipped inside its bounds
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.84f)
                                    .align(Alignment.TopCenter)
                                    .clipToBounds()
                            ) {
                                AsyncImage(
                                    model = albumData.album.thumbnailUrl?.resize(1080, 1080),
                                    contentDescription = albumData.album.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                AnimatedAlbumArtwork(
                                    albumTitle = albumData.album.title,
                                    artistName = albumData.artists.firstOrNull()?.name,
                                    enabled = animatedAlbumArtworkEnabled,
                                    isVisible = !showTopBarTitle,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Gentle top scrim so glass navigation controls stay legible on any cover
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(statusBarTop + 82.dp)
                                        .align(Alignment.TopCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to Color.Black.copy(alpha = if (albumPalette.isLight) 0.14f else 0.34f),
                                                1.0f to Color.Transparent,
                                            )
                                        )
                                )

                                // Seamless iOS 26.4 gradient melt reaching 100% opaque backdropColor before bottom edge
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to Color.Transparent,
                                                0.44f to Color.Transparent,
                                                0.64f to backdropMidColor.copy(alpha = 0.72f),
                                                0.78f to backdropMidColor.copy(alpha = 0.94f),
                                                0.90f to backdropColor,
                                                1.0f to backdropColor,
                                            )
                                        )
                                )
                            }

                            // Centered title, artist, metadata, and action row over faded bottom of artwork
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 340.dp, bottom = 14.dp)
                                    .padding(horizontal = 20.dp)
                                    .align(Alignment.BottomCenter)
                            ) {
                            Text(
                                text = albumData.album.title,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 24.sp,
                                    lineHeight = 29.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                ),
                                color = onBackdrop,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            if (albumData.artists.isNotEmpty()) {
                                Spacer(Modifier.height(2.dp))
                                val annotatedArtists = remember(albumData.artists, onBackdrop) {
                                    buildAnnotatedString {
                                        withStyle(
                                            style = SpanStyle(
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = onBackdrop.copy(alpha = 0.92f),
                                            )
                                        ) {
                                            val artistLinkColor = onBackdrop.copy(alpha = 0.92f)
                                            val artistLinkStyles = TextLinkStyles(
                                                style = SpanStyle(
                                                    color = artistLinkColor,
                                                    textDecoration = TextDecoration.None,
                                                ),
                                                focusedStyle = SpanStyle(
                                                    color = artistLinkColor,
                                                    textDecoration = TextDecoration.None,
                                                ),
                                                hoveredStyle = SpanStyle(
                                                    color = artistLinkColor,
                                                    textDecoration = TextDecoration.None,
                                                ),
                                                pressedStyle = SpanStyle(
                                                    color = artistLinkColor.copy(alpha = 0.65f),
                                                    textDecoration = TextDecoration.None,
                                                ),
                                            )
                                            albumData.artists.fastForEachIndexed { idx, artist ->
                                                withLink(
                                                    LinkAnnotation.Clickable(
                                                        tag = artist.id,
                                                        styles = artistLinkStyles,
                                                    ) {
                                                        navController.navigate("artist/${artist.id}")
                                                    }
                                                ) {
                                                    append(artist.name)
                                                }
                                                if (idx != albumData.artists.lastIndex) {
                                                    append(", ")
                                                }
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = annotatedArtists,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(Modifier.height(5.dp))

                            val resolvedReleaseType = remember(releaseType, albumData.album.songCount, albumData.songs.size) {
                                val apiType = releaseType?.trim()
                                val count = albumData.album.songCount.takeIf { it > 0 } ?: albumData.songs.size
                                when {
                                    apiType.equals("Single", ignoreCase = true) -> "Single"
                                    apiType.equals("EP", ignoreCase = true) -> "EP"
                                    apiType.equals("Album", ignoreCase = true) -> when {
                                        count in 1..2 -> "Single"
                                        count in 3..6 -> "EP"
                                        else -> "Album"
                                    }
                                    !apiType.isNullOrBlank() -> apiType
                                    count in 1..2 -> "Single"
                                    count in 3..6 -> "EP"
                                    else -> "Album"
                                }
                            }
                            val metadataLine = remember(resolvedReleaseType, albumData.album.year, albumData.album.songCount) {
                                buildList {
                                    add(resolvedReleaseType)
                                    albumData.album.year?.let { add(it.toString()) }
                                    if (albumData.album.songCount > 0) {
                                        val label = if (albumData.album.songCount == 1) "1 song" else "${albumData.album.songCount} songs"
                                        add(label)
                                    }
                                }.joinToString(" \u00B7 ")
                            }
                            Text(
                                text = metadataLine,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.1.sp,
                                ),
                                color = onBackdropSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            Spacer(Modifier.height(18.dp))

                            // iOS 26.4 centered action row: [Shuffle]  [ ▶ Play ]  [+ / ✓]
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 312.dp)
                            ) {
                                AlbumGlassCircleButton(
                                    icon = R.drawable.solar_shuffle,
                                    contentDescription = stringResource(R.string.shuffle),
                                    enabled = playableSongs.isNotEmpty(),
                                    tint = onBackdrop,
                                    background = albumPalette.glassCircleBg,
                                    borderColor = albumPalette.glassCircleBorder,
                                    onClick = {
                                        if (playableSongs.isEmpty()) return@AlbumGlassCircleButton
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = albumData.album.title,
                                                items = playableSongs.map { it.toMediaMetadata() }.shuffled(),
                                                playlistId = albumData.album.playlistId
                                            )
                                        )
                                    },
                                    modifier = Modifier.testTag("album_shuffle_button")
                                )

                                AlbumSolidPlayPill(
                                    label = stringResource(R.string.play),
                                    enabled = playableSongs.isNotEmpty(),
                                    background = playPillBg,
                                    foreground = playPillFg,
                                    onClick = {
                                        if (playableSongs.isEmpty()) return@AlbumSolidPlayPill
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = albumData.album.title,
                                                items = playableSongs.map { it.toMediaMetadata() },
                                                playlistId = albumData.album.playlistId
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("album_play_button")
                                )

                                val isBookmarked = albumData.album.bookmarkedAt != null
                                AlbumGlassCircleButton(
                                    icon = if (isBookmarked) R.drawable.solar_check else R.drawable.solar_add,
                                    contentDescription = stringResource(R.string.album_favorite),
                                    enabled = true,
                                    tint = if (isBookmarked && !albumPalette.isLight) {
                                        fresnelColors.accent
                                    } else {
                                        onBackdrop
                                    },
                                    background = albumPalette.glassCircleBg,
                                    borderColor = albumPalette.glassCircleBorder,
                                    onClick = {
                                        database.query {
                                            update(albumData.album.toggleLike())
                                        }
                                    },
                                    modifier = Modifier
                                        .semantics {
                                            contentDescription = context.getString(R.string.album_favorite)
                                        }
                                        .testTag("album_favorite_button")
                                )
                            }

                            }
                        }
                        }

                        // Editorial preview strictly below the artwork on solid opaque backdropColor
                        if (!description.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(backdropColor)
                                    .padding(horizontal = 20.dp)
                                    .padding(top = 4.dp, bottom = 12.dp)
                            ) {
                                AlbumDescriptionPreview(
                                    text = description.orEmpty(),
                                    expanded = descriptionExpanded,
                                    onToggle = { descriptionExpanded = !descriptionExpanded },
                                    primaryColor = onBackdrop,
                                    secondaryColor = onBackdropSecondary,
                                )
                            }
                        }
                    }
                }

                if (inSelectMode) {
                    stickyHeader(
                        key = "select_header",
                        contentType = CONTENT_TYPE_HEADER
                    ) {
                        Surface(
                            color = backdropColor,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                SelectHeader(
                                    selectedItems = selection.mapNotNull { id ->
                                        playableSongs.find { it.song.id == id }
                                    }.map { it.toMediaMetadata() },
                                    totalItemCount = playableSongs.size,
                                    onSelectAll = {
                                        selection.clear()
                                        selection.addAll(playableSongs.map { it.id })
                                    },
                                    onDeselectAll = { selection.clear() },
                                    menuState = menuState,
                                    onDismiss = onExitSelectionMode
                                )
                            }
                        }
                    }
                } else {
                    item(key = "tracklist_top_divider") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(backdropColor)
                        ) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = dividerColor,
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp)
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = albumData.songs,
                    key = { _, song -> song.id }
                ) { index, song ->
                    val isPremiumTrack = song.song.id.startsWith("ytp_")
                    val isActiveTrack = mediaMetadata?.id == song.id
                    val isSelected = selection.contains(song.id)
                    val trackDownloadState = downloadsMap[song.id]?.state

                    AppleMusicTrackRow(
                        trackNumber = index + 1,
                        song = song,
                        albumArtistIds = albumArtistIds,
                        isActive = isActiveTrack,
                        isPlaying = isPlaying,
                        isExplicit = song.id in explicitSongIds,
                        isPremiumTrack = isPremiumTrack,
                        inSelectMode = inSelectMode,
                        isSelected = isSelected,
                        downloadState = trackDownloadState,
                        onBackdrop = onBackdrop,
                        onBackdropSecondary = onBackdropSecondary,
                        dividerColor = dividerColor,
                        swipeBackgroundColor = backdropColor,
                        accentTint = if (albumPalette.isLight) fresnelColors.accent else Color.White,
                        snackbarHostState = snackbarHostState,
                        onPlay = {
                            if (isPremiumTrack) return@AppleMusicTrackRow
                            if (inSelectMode) {
                                if (isSelected) selection.remove(song.id) else selection.add(song.id)
                            } else if (isActiveTrack) {
                                playerConnection.player.togglePlayPause()
                            } else {
                                val startIdx = playableSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                playerConnection.playQueue(
                                    ListQueue(
                                        title = albumData.album.title,
                                        items = playableSongs.map { it.toMediaMetadata() },
                                        startIndex = startIdx,
                                        playlistId = albumData.album.playlistId
                                    )
                                )
                            }
                        },
                        onLongClick = {
                            if (isPremiumTrack) return@AppleMusicTrackRow
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!inSelectMode) {
                                inSelectMode = true
                                selection.add(song.id)
                            } else if (isSelected) {
                                selection.remove(song.id)
                            } else {
                                selection.add(song.id)
                            }
                        },
                        onSelectedChange = { checked ->
                            if (isPremiumTrack) return@AppleMusicTrackRow
                            inSelectMode = true
                            if (checked) {
                                if (!selection.contains(song.id)) selection.add(song.id)
                            } else {
                                selection.remove(song.id)
                            }
                        },
                        onOpenMenu = {
                            if (isPremiumTrack) return@AppleMusicTrackRow
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            menuState.show {
                                SongMenu(
                                    originalSong = song,
                                    navController = navController,
                                    onDismiss = menuState::dismiss
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    )
                }

                // Editorial footer metadata + discreet download toggle
                item(key = "album_footer_metadata") {
                    val totalDurationMs = remember(albumData.songs, albumData.album.duration) {
                        val summed = albumData.songs.sumOf { it.song.duration.coerceAtLeast(0) }
                        (if (summed > 0) summed else albumData.album.duration.coerceAtLeast(0)) * 1000L
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            albumData.album.year?.let { year ->
                                Text(
                                    text = stringResource(R.string.album_released, year.toString()),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = onBackdropSecondary
                                )
                            }
                            val songsLabel = getNSongsString(albumData.album.songCount, albumData.downloadCount)
                            val durationText = if (totalDurationMs > 0L) ", ${makeTimeString(totalDurationMs)}" else ""
                            Text(
                                text = songsLabel + durationText,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = onBackdropSecondary
                            )
                        }

                        // Compact glass download action button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(albumPalette.glassCircleBg, CircleShape)
                                .border(0.5.dp, albumPalette.glassCircleBorder, CircleShape)
                                .clickable {
                                    val playable = albumData.songs.filterNot { it.song.id.startsWith("ytp_") }
                                    if (downloadState == Download.STATE_COMPLETED ||
                                        downloadState == Download.STATE_DOWNLOADING
                                    ) {
                                        playable.forEach { song ->
                                            DownloadService.sendRemoveDownload(
                                                context,
                                                ExoDownloadService::class.java,
                                                song.id,
                                                false
                                            )
                                        }
                                    } else if (playable.isNotEmpty()) {
                                        downloadUtil.download(playable.map { it.toMediaMetadata() })
                                    }
                                }
                                .testTag("album_download_button")
                        ) {
                            when (downloadState) {
                                Download.STATE_COMPLETED -> Icon(
                                    painter = painterResource(R.drawable.check_circle_bold_duotone),
                                    contentDescription = stringResource(R.string.album_remove_download),
                                    tint = onBackdrop,
                                    modifier = Modifier.size(19.dp)
                                )
                                Download.STATE_DOWNLOADING -> CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = onBackdrop,
                                    modifier = Modifier.size(17.dp)
                                )
                                else -> Icon(
                                    painter = painterResource(R.drawable.solar_arrow_down),
                                    contentDescription = stringResource(R.string.album_download),
                                    tint = onBackdrop,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (otherVersions.isNotEmpty()) {
                    item(key = "other_versions_title") {
                        Text(
                            text = stringResource(R.string.other_versions),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = onBackdrop,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 10.dp)
                        )
                    }
                    item(key = "other_versions_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                )
                            ),
                        ) {
                            items(
                                items = otherVersions,
                                key = { it.id },
                            ) { item ->
                                val isPremiumItem = item.isPremiumLocked
                                YouTubeGridItem(
                                    item = item,
                                    isActive = mediaMetadata?.album?.id == item.id,
                                    isPlaying = isPlaying,
                                    coroutineScope = scope,
                                    titleColor = onBackdrop,
                                    subtitleColor = onBackdropSecondary,
                                    modifier = Modifier
                                        .combinedClickable(
                                            enabled = !isPremiumItem,
                                            onClick = { navController.navigate("album/${item.id}") },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    YouTubeAlbumMenu(
                                                        albumItem = item,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        )
                                        .animateItem(),
                                )
                            }
                        }
                    }
                }
            } else {
                item(key = "album_loading_state") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = statusBarTop + 160.dp,
                                start = 24.dp,
                                end = 24.dp,
                                bottom = 48.dp,
                            )
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.5.dp,
                            color = onBackdrop,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = stringResource(R.string.please_wait),
                            style = MaterialTheme.typography.bodyMedium,
                            color = onBackdropSecondary
                        )
                    }
                }
            }
        }

        // Solid frosted tonal top-bar backdrop when scrolled so hero buttons & tracks never collide with the bar
        if (topBarBackdropAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(statusBarTop + 62.dp)
                    .align(Alignment.TopCenter)
                    .background(backdropColor.copy(alpha = topBarBackdropAlpha))
            ) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = dividerColor.copy(alpha = topBarBackdropAlpha),
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        // iOS 26.4 floating Liquid Glass top bar: circular < left, unified [Share | ...] capsule right
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(
                    WindowInsets.systemBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            val topIconTint = if (albumPalette.isLight) Color(0xFF111114) else Color.White
            val topGlassFill = if (albumPalette.isLight) {
                Color.White.copy(alpha = 0.72f)
            } else {
                Color.Black.copy(alpha = 0.34f)
            }
            val topGlassStroke = if (albumPalette.isLight) {
                Color.Black.copy(alpha = 0.08f)
            } else {
                Color.White.copy(alpha = 0.24f)
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .fresnelInteractiveSurface(
                        shape = CircleShape,
                        enabled = false,
                        fallbackColor = topGlassFill,
                    )
                    .border(0.5.dp, topGlassStroke, CircleShape)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = { navController.navigateUp() },
                        onLongClick = { navController.backToMain() }
                    )
            ) {
                Icon(
                    painter = painterResource(R.drawable.solar_chevron_left),
                    contentDescription = null,
                    tint = topIconTint,
                    modifier = Modifier.size(22.dp),
                )
            }

            val currentAlbumTitle = albumWithSongs?.album?.title
            if (!currentAlbumTitle.isNullOrBlank() && showTopBarTitle) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 12.dp)
                        .graphicsLayer { alpha = 1f }
                        .fresnelInteractiveSurface(
                            shape = CircleShape,
                            enabled = false,
                            fallbackColor = topGlassFill,
                        )
                        .border(0.5.dp, topGlassStroke, CircleShape)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = currentAlbumTitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                        ),
                        color = topIconTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Spacer(Modifier.weight(1f))
            }

            val albumData = albumWithSongs
            if (albumData != null && albumData.songs.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(42.dp)
                        .fresnelInteractiveSurface(
                            shape = CircleShape,
                            enabled = false,
                            fallbackColor = topGlassFill,
                        )
                        .border(0.5.dp, topGlassStroke, CircleShape)
                        .clip(CircleShape)
                        .padding(horizontal = 4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/browse/${albumData.album.id}")
                                    }
                                    context.startActivity(Intent.createChooser(intent, null))
                                }
                            )
                            .testTag("album_share_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.solar_share),
                            contentDescription = stringResource(R.string.share),
                            tint = topIconTint,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    menuState.show {
                                        AlbumMenu(
                                            originalAlbum = Album(
                                                albumData.album,
                                                albumData.downloadCount,
                                                albumData.artists
                                            ),
                                            navController = navController,
                                            onDismiss = menuState::dismiss,
                                        )
                                    }
                                }
                            )
                            .testTag("album_more_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.solar_more_horiz),
                            contentDescription = stringResource(R.string.album_more_options),
                            tint = topIconTint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                Spacer(Modifier.size(42.dp))
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun AlbumGlassCircleButton(
    @androidx.annotation.DrawableRes icon: Int,
    contentDescription: String,
    enabled: Boolean,
    tint: Color,
    background: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .glassLiftSquash(
                interactionSource = interactionSource,
                enabled = enabled,
                liftScale = 1.04f,
                pressScale = 0.94f,
                squashStrength = 0.03f,
            )
            .clip(CircleShape)
            .background(background, CircleShape)
            .border(0.5.dp, borderColor, CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.42f),
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun AlbumSolidPlayPill(
    label: String,
    enabled: Boolean,
    background: Color,
    foreground: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .glassLiftSquash(
                interactionSource = interactionSource,
                enabled = enabled,
                liftScale = 1.02f,
                pressScale = 0.96f,
                squashStrength = 0.026f,
            )
            .clip(CircleShape)
            .background(if (enabled) background else background.copy(alpha = 0.55f), CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 24.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.solar_play),
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AlbumDescriptionPreview(
    text: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle,
            )
    ) {
        if (expanded) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                ),
                color = secondaryColor,
            )
        } else {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                    ),
                    color = secondaryColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "MORE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                    ),
                    color = primaryColor,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppleMusicTrackRow(
    trackNumber: Int,
    song: Song,
    albumArtistIds: Set<String>,
    isActive: Boolean,
    isPlaying: Boolean,
    isExplicit: Boolean,
    isPremiumTrack: Boolean,
    inSelectMode: Boolean,
    isSelected: Boolean,
    downloadState: Int?,
    onBackdrop: Color,
    onBackdropSecondary: Color,
    dividerColor: Color,
    swipeBackgroundColor: Color,
    accentTint: Color,
    snackbarHostState: SnackbarHostState,
    onPlay: () -> Unit,
    onLongClick: () -> Unit,
    onSelectedChange: (Boolean) -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowBackground = when {
        inSelectMode && isSelected -> onBackdrop.copy(alpha = 0.14f)
        isActive -> onBackdrop.copy(alpha = 0.08f)
        else -> Color.Transparent
    }

    val showArtistSubtitle = remember(song.artists, albumArtistIds) {
        song.artists.isNotEmpty() && song.artists.map { it.id }.toSet() != albumArtistIds
    }

    SwipeToQueueBox(
        item = song.toMediaItem(),
        snackbarHostState = snackbarHostState,
        enabled = !isPremiumTrack,
        containerColor = Color.Transparent,
        swipeBackgroundColor = swipeBackgroundColor,
        modifier = modifier,
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(rowBackground)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .alpha(if (isPremiumTrack) 0.42f else 1f)
                        .combinedClickable(
                            enabled = !isPremiumTrack,
                            onClick = onPlay,
                            onLongClick = onLongClick
                        )
                        .padding(start = 10.dp, end = 6.dp, top = 9.dp, bottom = 9.dp)
                ) {
                    // Left column: subtle dot indicator (iOS 26.4) + tabular track number
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.width(38.dp)
                    ) {
                        if (inSelectMode && !isPremiumTrack) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = onSelectedChange,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = onBackdrop,
                                    uncheckedColor = onBackdropSecondary,
                                    checkmarkColor = if (onBackdrop == Color.White) Color(0xFF111114) else Color.White,
                                )
                            )
                        } else if (isActive && isPlaying) {
                            PlayingIndicator(
                                color = accentTint,
                                bars = 3,
                                barWidth = 2.5.dp,
                                isPlaying = true,
                                modifier = Modifier.height(14.dp)
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(accentTint)
                                    )
                                }
                                Text(
                                    text = trackNumber.toString(),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 15.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isActive) onBackdrop else onBackdropSecondary,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = song.song.title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isActive) onBackdrop else onBackdrop.copy(alpha = 0.94f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isExplicit) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(onBackdropSecondary.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "E",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (onBackdrop == Color.White) Color(0xFF111114) else Color.White,
                                    )
                                }
                            }
                            if (isPremiumTrack) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.premium_only),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (showArtistSubtitle) {
                            Text(
                                text = song.artists.joinToString(", ") { it.name },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = onBackdropSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (downloadState == Download.STATE_COMPLETED) {
                            Icon(
                                painter = painterResource(R.drawable.check_circle_bold_duotone),
                                contentDescription = null,
                                tint = onBackdropSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        } else if (downloadState == Download.STATE_DOWNLOADING || downloadState == Download.STATE_QUEUED) {
                            CircularProgressIndicator(
                                strokeWidth = 1.5.dp,
                                color = onBackdropSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        if (!isPremiumTrack) {
                            IconButton(
                                onClick = onOpenMenu,
                                modifier = Modifier.testTag("track_more_button_$trackNumber")
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.solar_more_horiz),
                                    contentDescription = stringResource(R.string.track_more_options),
                                    tint = onBackdropSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            Spacer(Modifier.width(10.dp))
                        }
                    }
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = dividerColor,
                    modifier = Modifier.padding(start = 52.dp, end = 20.dp)
                )
            }
        }
    )
}