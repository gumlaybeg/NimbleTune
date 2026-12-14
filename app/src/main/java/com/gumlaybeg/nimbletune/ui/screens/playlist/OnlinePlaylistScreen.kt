package com.gumlaybeg.nimbletune.ui.screens.playlist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.LocalDatabase
import com.gumlaybeg.nimbletune.LocalDownloadUtil
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.LocalSyncUtils
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AlbumThumbnailSize
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_HEADER
import com.gumlaybeg.nimbletune.constants.ThumbnailCornerRadius
import com.gumlaybeg.nimbletune.db.entities.PlaylistEntity
import com.gumlaybeg.nimbletune.db.entities.PlaylistSongMap
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.ExoDownloadService
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.ui.component.DefaultDialog
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.SelectHeader
import com.gumlaybeg.nimbletune.ui.component.SwipeToQueueBox
import com.gumlaybeg.nimbletune.ui.component.TextButton
import com.gumlaybeg.nimbletune.ui.component.YouTubeListItem
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.glasmio.GlassEmphasis
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioButton
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioButtonSize
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioHairlineDivider
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioIconButton
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTheme
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTopBar
import com.gumlaybeg.nimbletune.ui.menu.YouTubePlaylistMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeSongMenu
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.viewmodels.OnlinePlaylistViewModel
import com.music.innertube.models.SongItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
)
@Composable
fun OnlinePlaylistScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: OnlinePlaylistViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val playlist by viewModel.playlist.collectAsState()
    val songs by viewModel.playlistSongs.collectAsState()
    val mutableSongs = remember { mutableStateListOf<SongItem>() }

    // multiselect
    var inSelectMode by rememberSaveable { mutableStateOf(false) }
    val selection = rememberSaveable(
        saver = listSaver<MutableList<Int>, Int>(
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

    val dbPlaylist by viewModel.dbPlaylist.collectAsState()

    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val showTopBarTitle by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex > 0
        }
    }

    val downloadUtil = LocalDownloadUtil.current
    var downloadState by remember {
        mutableStateOf(Download.STATE_STOPPED)
    }

    val syncUtils = LocalSyncUtils.current

    LaunchedEffect(songs) {
        mutableSongs.apply {
            clear()
            addAll(songs)
        }
        val playable = songs.filterNot { it.isPremiumLocked }
        if (playable.isEmpty()) return@LaunchedEffect
        downloadUtil.downloads.collect { downloads ->
            downloadState =
                if (playable.all { downloads[it.id]?.state == Download.STATE_COMPLETED })
                    Download.STATE_COMPLETED
                else if (playable.all {
                        downloads[it.id]?.state == Download.STATE_QUEUED
                                || downloads[it.id]?.state == Download.STATE_DOWNLOADING
                                || downloads[it.id]?.state == Download.STATE_COMPLETED
                    })
                    Download.STATE_DOWNLOADING
                else
                    Download.STATE_STOPPED
        }
    }

    var showRemoveDownloadDialog by remember {
        mutableStateOf(false)
    }

    if (showRemoveDownloadDialog) {
        DefaultDialog(
            onDismiss = { showRemoveDownloadDialog = false },
            content = {
                Text(
                    text = stringResource(R.string.remove_download_playlist_confirm, playlist?.title!!),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            },
            buttons = {
                TextButton(
                    onClick = { showRemoveDownloadDialog = false }
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }

                TextButton(
                    onClick = {
                        showRemoveDownloadDialog = false
                        database.transaction {
                            dbPlaylist?.id?.let { clearPlaylist(it) }
                        }

                        songs.forEach { song ->
                            DownloadService.sendRemoveDownload(
                                context,
                                ExoDownloadService::class.java,
                                song.id,
                                false
                            )
                        }
                    }
                ) {
                    Text(text = stringResource(android.R.string.ok))
                }
            }
        )
    }

    val glasmioColors = GlasmioTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glasmioColors.groupedBackground)
    ) {
        LazyColumn(
            state = lazyListState,
            contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
            modifier = Modifier.fillMaxSize()
        ) {
            playlist.let { playlist ->
                if (playlist != null) {
                    val playableSongs = songs.filterNot { it.isPremiumLocked }
                    item(key = "online_playlist_hero") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = glasmioColors.elevatedBackground,
                            border = BorderStroke(0.5.dp, glasmioColors.separator.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                glasmioColors.accent.copy(alpha = 0.14f),
                                                Color.Transparent,
                                            )
                                        )
                                    )
                            ) {
                                AsyncImage(
                                    model = playlist.thumbnail,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .matchParentSize()
                                        .alpha(0.12f)
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        AsyncImage(
                                            model = playlist.thumbnail,
                                            contentDescription = playlist.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(116.dp)
                                                .clip(RoundedCornerShape(24.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                        )

                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = playlist.title,
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )

                                            playlist.author?.let { artist ->
                                                val annotatedString = buildAnnotatedString {
                                                    withStyle(
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        ).toSpanStyle()
                                                    ) {
                                                        if (artist.id != null) {
                                                            withLink(
                                                                LinkAnnotation.Clickable(artist.id!!) {
                                                                    navController.navigate("artist/${artist.id}")
                                                                }
                                                            ) { append(artist.name) }
                                                        } else append(artist.name)
                                                    }
                                                }
                                                Text(annotatedString)
                                            }

                                            playlist.songCountText?.let { songCountText ->
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                                                ) {
                                                    Text(
                                                        text = songCountText,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (playlist.id != "LM") {
                                            GlasmioIconButton(
                                                onClick = {
                                                    if (dbPlaylist?.playlist == null) {
                                                        database.transaction {
                                                            val playlistEntity = PlaylistEntity(
                                                                name = playlist.title,
                                                                browseId = playlist.id,
                                                                isEditable = playlist.isEditable,
                                                                playEndpointParams = playlist.playEndpoint?.params,
                                                                shuffleEndpointParams = playlist.shuffleEndpoint?.params,
                                                                radioEndpointParams = playlist.radioEndpoint?.params
                                                            ).toggleLike()

                                                            insert(playlistEntity)
                                                            playableSongs.map(SongItem::toMediaMetadata)
                                                                .onEach(::insert)
                                                                .mapIndexed { index, song ->
                                                                    PlaylistSongMap(
                                                                        songId = song.id,
                                                                        playlistId = playlistEntity.id,
                                                                        position = index
                                                                    )
                                                                }
                                                                .forEach(::insert)
                                                        }
                                                    } else {
                                                        database.transaction {
                                                            update(dbPlaylist!!.playlist.toggleLike())
                                                        }
                                                    }
                                                },
                                                size = 40.dp,
                                            ) {
                                                Icon(
                                                    painter = painterResource(
                                                        if (dbPlaylist?.playlist?.bookmarkedAt != null) R.drawable.favorite else R.drawable.favorite_border
                                                    ),
                                                    contentDescription = null,
                                                    tint = if (dbPlaylist?.playlist?.bookmarkedAt != null) glasmioColors.accent else LocalContentColor.current,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }

                                        if (dbPlaylist != null) {
                                            when (downloadState) {
                                                Download.STATE_COMPLETED -> {
                                                    GlasmioIconButton(
                                                        onClick = { showRemoveDownloadDialog = true },
                                                        size = 40.dp,
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.OfflinePin,
                                                            contentDescription = null,
                                                            tint = glasmioColors.accent,
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                    }
                                                }

                                                Download.STATE_DOWNLOADING -> {
                                                    GlasmioIconButton(
                                                        onClick = {
                                                            playableSongs.forEach { song ->
                                                                DownloadService.sendRemoveDownload(
                                                                    context,
                                                                    ExoDownloadService::class.java,
                                                                    song.id,
                                                                    false
                                                                )
                                                            }
                                                        },
                                                        size = 40.dp,
                                                    ) {
                                                        CircularProgressIndicator(
                                                            strokeWidth = 2.dp,
                                                            color = glasmioColors.accent,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }

                                                else -> {
                                                    GlasmioIconButton(
                                                        onClick = {
                                                            viewModel.viewModelScope.launch(Dispatchers.IO) {
                                                                syncUtils.syncPlaylist(playlist.id, dbPlaylist!!.id)
                                                            }
                                                            val _songs = playableSongs.map { it.toMediaMetadata() }
                                                            if (_songs.isNotEmpty()) {
                                                                downloadUtil.download(_songs)
                                                            }
                                                        },
                                                        size = 40.dp,
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.Download,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        GlasmioIconButton(
                                            enabled = playableSongs.isNotEmpty(),
                                            onClick = {
                                                playerConnection.enqueueEnd(
                                                    items = playableSongs.map { it.toMediaItem() }
                                                )
                                            },
                                            size = 40.dp,
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.queue_music),
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }

                                        GlasmioIconButton(
                                            onClick = {
                                                menuState.show {
                                                    YouTubePlaylistMenu(
                                                        playlist = playlist,
                                                        songs = playableSongs,
                                                        coroutineScope = coroutineScope,
                                                        onDismiss = menuState::dismiss
                                                    )
                                                }
                                            },
                                            size = 40.dp,
                                        ) {
                                            Icon(
                                                Icons.Rounded.MoreVert,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        playlist.playEndpoint?.let { playEndpoint ->
                                            GlasmioButton(
                                                enabled = playableSongs.isNotEmpty(),
                                                onClick = {
                                                    playerConnection.playQueue(
                                                        ListQueue(
                                                            playlistId = playEndpoint.playlistId,
                                                            title = playlist.title,
                                                            items = playableSongs.map { it.toMediaMetadata() },
                                                        )
                                                    )
                                                },
                                                emphasis = GlassEmphasis.Prominent,
                                                size = GlasmioButtonSize.Large,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(
                                                    Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.play),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        playlist.shuffleEndpoint?.let {
                                            GlasmioButton(
                                                enabled = playableSongs.isNotEmpty(),
                                                onClick = {
                                                    playerConnection.playQueue(
                                                        ListQueue(
                                                            playlistId = playlist.playEndpoint?.playlistId,
                                                            title = playlist.title,
                                                            items = playableSongs.map { it.toMediaMetadata() },
                                                            startShuffled = true,
                                                        )
                                                    )
                                                },
                                                emphasis = GlassEmphasis.Regular,
                                                size = GlasmioButtonSize.Large,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Shuffle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.shuffle),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(
                        key = "header",
                        contentType = CONTENT_TYPE_HEADER
                    ) {
                        if (inSelectMode) {
                            val playableIndices = songs.indices.filter { !songs[it].isPremiumLocked }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                SelectHeader(
                                    selectedItems = selection.mapNotNull { idx ->
                                        songs.getOrNull(idx)?.takeUnless { it.isPremiumLocked }
                                    }.map { it.toMediaMetadata() },
                                    totalItemCount = playableIndices.size,
                                    onSelectAll = {
                                        selection.clear()
                                        selection.addAll(playableIndices)
                                    },
                                    onDeselectAll = { selection.clear() },
                                    menuState = menuState,
                                    onDismiss = onExitSelectionMode
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        items = songs,
                        key = { idx, song -> "${idx}_${song.id}" }
                    ) { index, song ->
                        val isPremium = song.isPremiumLocked
                        val isLast = index == songs.lastIndex
                        val onCheckedChange: (Boolean) -> Unit = {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            if (it) {
                                selection.add(index)
                            } else {
                                selection.remove(index)
                            }
                        }
                        val itemShape = listItemShape(
                            index = index,
                            total = songs.size,
                            cornerRadius = 18.dp,
                            innerRadius = 0.dp
                        )

                        SwipeToQueueBox(
                            item = song.toMediaItem(),
                            enabled = !isPremium,
                            modifier = Modifier.animateItem(),
                            content = {
                                Surface(
                                    shape = itemShape,
                                    color = glasmioColors.elevatedBackground,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                ) {
                                    Column {
                                        YouTubeListItem(
                                            item = song,
                                            isActive = mediaMetadata?.id == song.id,
                                            isPlaying = isPlaying,
                                            trailingContent = {
                                                if (!isPremium) {
                                                    if (inSelectMode) {
                                                        Checkbox(
                                                            checked = index in selection,
                                                            onCheckedChange = onCheckedChange
                                                        )
                                                    } else {
                                                        IconButton(
                                                            onClick = {
                                                                menuState.show {
                                                                    YouTubeSongMenu(
                                                                        song = song,
                                                                        navController = navController,
                                                                        onDismiss = menuState::dismiss
                                                                    )
                                                                }
                                                            }
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.MoreVert,
                                                                contentDescription = null
                                                            )
                                                        }
                                                    }
                                                }
                                            },
                                            isSelected = inSelectMode && index in selection,
                                            modifier = Modifier
                                                .combinedClickable(
                                                    enabled = !isPremium,
                                                    onClick = {
                                                        if (inSelectMode) {
                                                            onCheckedChange(index !in selection)
                                                        } else if (song.id == mediaMetadata?.id) {
                                                            playerConnection.player.togglePlayPause()
                                                        } else if (playableSongs.isNotEmpty()) {
                                                            val startIdx = playableSongs
                                                                .indexOfFirst { it.id == song.id }
                                                                .coerceAtLeast(0)
                                                            playerConnection.playQueue(
                                                                ListQueue(
                                                                    playlistId = playlist.id,
                                                                    title = playlist.title,
                                                                    items = playableSongs.map { it.toMediaMetadata() },
                                                                    startIndex = startIdx
                                                                )
                                                            )
                                                        }
                                                    },
                                                    onLongClick = {
                                                        if (!inSelectMode) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            inSelectMode = true
                                                            onCheckedChange(true)
                                                        }
                                                    }
                                                )
                                        )
                                        if (!isLast) {
                                            GlasmioHairlineDivider(insetStart = 68.dp)
                                        }
                                    }
                                }
                            },
                            snackbarHostState = snackbarHostState
                        )
                    }
                } else {
                    item(key = "online_playlist_loading") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = glasmioColors.elevatedBackground,
                            border = BorderStroke(0.5.dp, glasmioColors.separator.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 72.dp, horizontal = 24.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.5.dp,
                                    color = glasmioColors.accent,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = stringResource(R.string.please_wait),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = glasmioColors.secondaryContent
                                )
                            }
                        }
                    }
                }
            }
        }

        GlasmioTopBar(
            onBack = navController::navigateUp,
            onBackLongClick = navController::backToMain,
            title = playlist?.title,
            titleAlpha = if (showTopBarTitle && playlist != null) 1f else 0f,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .align(Alignment.BottomCenter)
        )
    }
}
