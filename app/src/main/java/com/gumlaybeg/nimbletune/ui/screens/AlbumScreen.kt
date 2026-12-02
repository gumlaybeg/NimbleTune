package com.gumlaybeg.nimbletune.ui.screens

import android.graphics.drawable.BitmapDrawable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ButtonDefaults
import com.gumlaybeg.nimbletune.ui.component.Button
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.rememberMorphingShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.gumlaybeg.nimbletune.LocalDatabase
import com.gumlaybeg.nimbletune.LocalDownloadUtil
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_HEADER
import com.gumlaybeg.nimbletune.db.entities.Album
import com.gumlaybeg.nimbletune.db.entities.Song
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.ExoDownloadService
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.NavigationTitle
import com.gumlaybeg.nimbletune.ui.component.PlayingIndicator
import com.gumlaybeg.nimbletune.ui.component.SelectHeader
import com.gumlaybeg.nimbletune.ui.component.SwipeToQueueBox
import com.gumlaybeg.nimbletune.ui.component.YouTubeGridItem
import com.gumlaybeg.nimbletune.ui.component.shimmer.ButtonPlaceholder
import com.gumlaybeg.nimbletune.ui.component.shimmer.ListItemPlaceHolder
import com.gumlaybeg.nimbletune.ui.component.shimmer.ShimmerHost
import com.gumlaybeg.nimbletune.ui.component.shimmer.TextPlaceholder
import com.gumlaybeg.nimbletune.ui.menu.AlbumMenu
import com.gumlaybeg.nimbletune.ui.menu.SongMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeAlbumMenu
import com.gumlaybeg.nimbletune.ui.theme.extractGradientColors
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.ui.utils.getNSongsString
import com.gumlaybeg.nimbletune.utils.makeTimeString
import com.gumlaybeg.nimbletune.viewmodels.AlbumViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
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
    val listState = rememberLazyListState()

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
        val songIds = albumWithSongs?.songs?.map { it.id }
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

    // Extract atmospheric Apple-Music-style gradient colors from album artwork
    val fallbackPrimary = MaterialTheme.colorScheme.primary
    val fallbackSurface = MaterialTheme.colorScheme.surfaceContainerHigh
    var gradientColors by remember { mutableStateOf(listOf(fallbackPrimary, fallbackSurface)) }
    val thumbnailModel = albumWithSongs?.album?.thumbnailUrl

    LaunchedEffect(thumbnailModel) {
        if (thumbnailModel.isNullOrBlank()) return@LaunchedEffect
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val req = ImageRequest.Builder(context)
                    .data(thumbnailModel)
                    .allowHardware(false)
                    .size(256)
                    .build()
                val res = context.imageLoader.execute(req)
                val bmp = (res.drawable as? BitmapDrawable)?.bitmap
                bmp?.extractGradientColors()
            }.getOrNull()
        }
        if (!extracted.isNullOrEmpty()) {
            gradientColors = extracted
        }
    }

    val heroTintPrimary by animateColorAsState(
        targetValue = gradientColors.firstOrNull() ?: MaterialTheme.colorScheme.primary,
        animationSpec = tween(450),
        label = "albumHeroTint1"
    )
    val heroTintSecondary by animateColorAsState(
        targetValue = gradientColors.getOrElse(1) { heroTintPrimary },
        animationSpec = tween(450),
        label = "albumHeroTint2"
    )

    val showTopBarTitle by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 520
        }
    }
    val topBarContainerColor by animateColorAsState(
        targetValue = if (showTopBarTitle) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(220),
        label = "albumTopBarBg"
    )

    val playerAwareBottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    val statusBarTop = WindowInsets.systemBars.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = playerAwareBottom + 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            val albumData = albumWithSongs
            if (albumData != null && albumData.songs.isNotEmpty()) {
                val albumArtistIds = albumData.artists.map { it.id }.toSet()

                item(key = "apple_music_hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to heroTintPrimary.copy(alpha = 0.42f),
                                    0.55f to heroTintSecondary.copy(alpha = 0.16f),
                                    1.0f to Color.Transparent,
                                )
                            )
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .align(Alignment.Center)
                                .padding(
                                    top = statusBarTop + 68.dp,
                                    start = 24.dp,
                                    end = 24.dp,
                                    bottom = 20.dp
                                )
                        ) {
                            AsyncImage(
                                model = albumData.album.thumbnailUrl,
                                contentDescription = albumData.album.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(244.dp)
                                    .shadow(
                                        elevation = 24.dp,
                                        shape = RoundedCornerShape(14.dp),
                                        ambientColor = heroTintPrimary.copy(alpha = 0.55f),
                                        spotColor = heroTintPrimary.copy(alpha = 0.55f),
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            )

                            Spacer(Modifier.height(22.dp))

                            Text(
                                text = albumData.album.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            if (albumData.artists.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                val artistLinkColor = MaterialTheme.colorScheme.primary
                                val annotatedArtists = remember(albumData.artists, artistLinkColor) {
                                    buildAnnotatedString {
                                        withStyle(
                                            style = SpanStyle(
                                                fontSize = 19.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = artistLinkColor,
                                            )
                                        ) {
                                            albumData.artists.fastForEachIndexed { idx, artist ->
                                                withLink(
                                                    LinkAnnotation.Clickable(artist.id) {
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

                            Spacer(Modifier.height(6.dp))

                            val metadataLine = remember(albumData.album.year) {
                                buildString {
                                    append("ALBUM")
                                    albumData.album.year?.let {
                                        append(" · ")
                                        append(it)
                                    }
                                }
                            }
                            Text(
                                text = metadataLine,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(20.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val playInteractionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                Button(
                                    onClick = {
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = albumData.album.title,
                                                items = albumData.songs.map { it.toMediaMetadata() },
                                                playlistId = albumData.album.playlistId
                                            )
                                        )
                                    },
                                    interactionSource = playInteractionSource,
                                    shape = rememberMorphingShape(playInteractionSource, defaultCorner = 14.dp, pressedCorner = 24.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    contentPadding = PaddingValues(vertical = 13.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("album_play_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.play),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                val shuffleInteractionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                Button(
                                    onClick = {
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = albumData.album.title,
                                                items = albumData.songs.map { it.toMediaMetadata() }.shuffled(),
                                                playlistId = albumData.album.playlistId
                                            )
                                        )
                                    },
                                    interactionSource = shuffleInteractionSource,
                                    shape = rememberMorphingShape(shuffleInteractionSource, defaultCorner = 14.dp, pressedCorner = 24.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    contentPadding = PaddingValues(vertical = 13.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("album_shuffle_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shuffle,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.shuffle),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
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
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                SelectHeader(
                                    selectedItems = selection.mapNotNull { id ->
                                        albumData.songs.find { it.song.id == id }
                                    }.map { it.toMediaMetadata() },
                                    totalItemCount = albumData.songs.size,
                                    onSelectAll = {
                                        selection.clear()
                                        selection.addAll(albumData.songs.map { it.id })
                                    },
                                    onDeselectAll = { selection.clear() },
                                    menuState = menuState,
                                    onDismiss = onExitSelectionMode
                                )
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = albumData.songs,
                    key = { _, song -> song.id }
                ) { index, song ->
                    val isActiveTrack = mediaMetadata?.id == song.id
                    val isSelected = selection.contains(song.id)
                    val trackDownloadState = downloadsMap[song.id]?.state

                    AppleMusicTrackRow(
                        trackNumber = index + 1,
                        song = song,
                        albumArtistIds = albumArtistIds,
                        isActive = isActiveTrack,
                        isPlaying = isPlaying,
                        inSelectMode = inSelectMode,
                        isSelected = isSelected,
                        downloadState = trackDownloadState,
                        snackbarHostState = snackbarHostState,
                        onPlay = {
                            if (inSelectMode) {
                                if (isSelected) selection.remove(song.id) else selection.add(song.id)
                            } else if (isActiveTrack) {
                                playerConnection.player.togglePlayPause()
                            } else {
                                playerConnection.playQueue(
                                    ListQueue(
                                        title = albumData.album.title,
                                        items = albumData.songs.map { it.toMediaMetadata() },
                                        startIndex = index,
                                        playlistId = albumData.album.playlistId
                                    )
                                )
                            }
                        },
                        onLongClick = {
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
                            inSelectMode = true
                            if (checked) {
                                if (!selection.contains(song.id)) selection.add(song.id)
                            } else {
                                selection.remove(song.id)
                            }
                        },
                        onOpenMenu = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            menuState.show {
                                SongMenu(
                                    originalSong = song,
                                    navController = navController,
                                    onDismiss = menuState::dismiss
                                )
                            }
                        },
                        showBottomDivider = index < albumData.songs.lastIndex,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    )
                }

                item(key = "album_footer_metadata") {
                    val totalDurationMs = remember(albumData.songs, albumData.album.duration) {
                        val summed = albumData.songs.sumOf { it.song.duration.coerceAtLeast(0) }
                        (if (summed > 0) summed else albumData.album.duration.coerceAtLeast(0)) * 1000L
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        val songsLabel = getNSongsString(albumData.album.songCount, albumData.downloadCount)
                        val durationText = if (totalDurationMs > 0L) " · ${makeTimeString(totalDurationMs)}" else ""
                        Text(
                            text = songsLabel + durationText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        albumData.album.year?.let { year ->
                            Text(
                                text = stringResource(R.string.album_released, year.toString()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (otherVersions.isNotEmpty()) {
                    item(key = "other_versions_title") {
                        NavigationTitle(
                            title = stringResource(R.string.other_versions),
                        )
                    }
                    item(key = "other_versions_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            items(
                                items = otherVersions,
                                key = { it.id },
                            ) { item ->
                                YouTubeGridItem(
                                    item = item,
                                    isActive = mediaMetadata?.album?.id == item.id,
                                    isPlaying = isPlaying,
                                    coroutineScope = scope,
                                    modifier = Modifier
                                        .combinedClickable(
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
                item(key = "album_loading_shimmer") {
                    ShimmerHost {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    top = statusBarTop + 68.dp,
                                    start = 24.dp,
                                    end = 24.dp,
                                    bottom = 20.dp
                                )
                        ) {
                            Spacer(
                                modifier = Modifier
                                    .size(244.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.onSurface)
                            )
                            Spacer(Modifier.height(22.dp))
                            TextPlaceholder()
                            Spacer(Modifier.height(6.dp))
                            TextPlaceholder()
                            Spacer(Modifier.height(20.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ButtonPlaceholder(Modifier.weight(1f))
                                ButtonPlaceholder(Modifier.weight(1f))
                            }
                        }
                        repeat(7) {
                            ListItemPlaceHolder()
                        }
                    }
                }
            }
        }

        TopAppBar(
            title = {
                AnimatedVisibility(
                    visible = showTopBarTitle && albumWithSongs != null,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(150))
                ) {
                    Text(
                        text = albumWithSongs?.album?.title.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            },
            navigationIcon = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(start = 6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (showTopBarTitle) {
                            Color.Transparent
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = { navController.navigateUp() },
                                onLongClick = { navController.backToMain() }
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back)
                            )
                        }
                    }
                }
            },
            actions = {
                val albumData = albumWithSongs
                if (albumData != null && albumData.songs.isNotEmpty()) {
                    val pillColor = if (showTopBarTitle) {
                        Color.Transparent
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        AppleMusicTopPillButton(
                            backgroundColor = pillColor,
                            contentDescription = stringResource(R.string.album_favorite),
                            onClick = {
                                database.query {
                                    update(albumData.album.toggleLike())
                                }
                            },
                            testTag = "album_favorite_button"
                        ) {
                            Icon(
                                imageVector = if (albumData.album.bookmarkedAt != null) {
                                    Icons.Rounded.Favorite
                                } else {
                                    Icons.Rounded.FavoriteBorder
                                },
                                contentDescription = null,
                                tint = if (albumData.album.bookmarkedAt != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        AppleMusicTopPillButton(
                            backgroundColor = pillColor,
                            contentDescription = stringResource(
                                if (downloadState == Download.STATE_COMPLETED) R.string.album_remove_download
                                else R.string.album_download
                            ),
                            onClick = {
                                if (downloadState == Download.STATE_COMPLETED ||
                                    downloadState == Download.STATE_DOWNLOADING
                                ) {
                                    albumData.songs.forEach { song ->
                                        DownloadService.sendRemoveDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            song.id,
                                            false
                                        )
                                    }
                                } else {
                                    downloadUtil.download(albumData.songs.map { it.toMediaMetadata() })
                                }
                            },
                            testTag = "album_download_button"
                        ) {
                            when (downloadState) {
                                Download.STATE_COMPLETED -> Icon(
                                    imageVector = Icons.Rounded.OfflinePin,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Download.STATE_DOWNLOADING -> CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                else -> Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        AppleMusicTopPillButton(
                            backgroundColor = pillColor,
                            contentDescription = stringResource(R.string.album_more_options),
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
                            },
                            testTag = "album_more_button"
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = topBarContainerColor,
                scrolledContainerColor = topBarContainerColor
            ),
            scrollBehavior = scrollBehavior
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun AppleMusicTopPillButton(
    backgroundColor: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shape = rememberMorphingShape(interactionSource, defaultCorner = 20.dp, pressedCorner = 8.dp)
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = backgroundColor,
        modifier = Modifier
            .size(40.dp)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            icon()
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
    inSelectMode: Boolean,
    isSelected: Boolean,
    downloadState: Int?,
    snackbarHostState: SnackbarHostState,
    onPlay: () -> Unit,
    onLongClick: () -> Unit,
    onSelectedChange: (Boolean) -> Unit,
    onOpenMenu: () -> Unit,
    showBottomDivider: Boolean,
    modifier: Modifier = Modifier,
) {
    val rowBackground = when {
        inSelectMode && isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        isActive -> MaterialTheme.colorScheme.surfaceContainerLow
        else -> Color.Transparent
    }

    val showArtistSubtitle = remember(song.artists, albumArtistIds) {
        song.artists.isNotEmpty() && song.artists.map { it.id }.toSet() != albumArtistIds
    }

    SwipeToQueueBox(
        item = song.toMediaItem(),
        snackbarHostState = snackbarHostState,
        modifier = modifier,
        content = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBackground)
                .combinedClickable(
                    onClick = onPlay,
                    onLongClick = onLongClick
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 11.dp, bottom = 11.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.width(34.dp)
                ) {
                    if (inSelectMode) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = onSelectedChange
                        )
                    } else if (isActive) {
                        PlayingIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            bars = 3,
                            barWidth = 3.dp,
                            isPlaying = isPlaying,
                            modifier = Modifier.height(16.dp)
                        )
                    } else {
                        Text(
                            text = trackNumber.toString(),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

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
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (song.song.id.startsWith("ytp_")) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.premium_only),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    if (showArtistSubtitle) {
                        Text(
                            text = song.artists.joinToString(", ") { it.name },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (song.song.liked) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (downloadState == Download.STATE_COMPLETED) {
                        Icon(
                            imageVector = Icons.Rounded.OfflinePin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    } else if (downloadState == Download.STATE_DOWNLOADING || downloadState == Download.STATE_QUEUED) {
                        CircularProgressIndicator(
                            strokeWidth = 1.5.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (song.song.duration > 0) {
                        Text(
                            text = makeTimeString(song.song.duration * 1000L),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier.testTag("track_more_button_$trackNumber")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = stringResource(R.string.track_more_options),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (showBottomDivider) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(start = 58.dp, end = 16.dp)
                )
            }
        }
    })
}