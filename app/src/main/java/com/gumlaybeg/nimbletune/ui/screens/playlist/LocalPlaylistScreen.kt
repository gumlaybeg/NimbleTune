package com.gumlaybeg.nimbletune.ui.screens.playlist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.util.fastSumBy
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.LocalDatabase
import com.gumlaybeg.nimbletune.LocalDownloadUtil
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AlbumThumbnailSize
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_HEADER
import com.gumlaybeg.nimbletune.constants.PlaylistEditLockKey
import com.gumlaybeg.nimbletune.constants.PlaylistSongSortDescendingKey
import com.gumlaybeg.nimbletune.constants.PlaylistSongSortType
import com.gumlaybeg.nimbletune.constants.PlaylistSongSortTypeKey
import com.gumlaybeg.nimbletune.constants.ThumbnailCornerRadius
import com.gumlaybeg.nimbletune.db.entities.Playlist
import com.gumlaybeg.nimbletune.db.entities.PlaylistSong
import com.gumlaybeg.nimbletune.db.entities.PlaylistSongMap
import com.gumlaybeg.nimbletune.extensions.move
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.ExoDownloadService
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.ui.component.AsyncImageLocal
import com.gumlaybeg.nimbletune.ui.component.AutoResizeText
import com.gumlaybeg.nimbletune.ui.component.DefaultDialog
import com.gumlaybeg.nimbletune.ui.component.EmptyPlaceholder
import com.gumlaybeg.nimbletune.ui.component.FontSizeRange
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.SelectHeader
import com.gumlaybeg.nimbletune.ui.component.SongListItem
import com.gumlaybeg.nimbletune.ui.component.SortHeader
import com.gumlaybeg.nimbletune.ui.component.TextButton
import com.gumlaybeg.nimbletune.ui.component.TextFieldDialog
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.fresnel.GlassEmphasis
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButtonSize
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelIconButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTopBar
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.ui.utils.getNSongsString
import com.gumlaybeg.nimbletune.ui.utils.imageCache
import com.gumlaybeg.nimbletune.ui.utils.safeNavigateUp
import com.gumlaybeg.nimbletune.ui.utils.safePopBackStack
import com.gumlaybeg.nimbletune.utils.makeTimeString
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import com.gumlaybeg.nimbletune.viewmodels.LocalPlaylistViewModel
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.music.innertube.utils.completed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import androidx.compose.ui.res.painterResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalPlaylistScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: LocalPlaylistViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val playlist by viewModel.playlist.collectAsState()

    val songs by viewModel.playlistSongs.collectAsState()
    val mutableSongs = remember { mutableStateListOf<PlaylistSong>() }

    val (sortType, onSortTypeChange) = rememberEnumPreference(PlaylistSongSortTypeKey, PlaylistSongSortType.CUSTOM)
    val (sortDescending, onSortDescendingChange) = rememberPreference(PlaylistSongSortDescendingKey, true)
    var locked by rememberPreference(PlaylistEditLockKey, defaultValue = false)

    val snackbarHostState = remember { SnackbarHostState() }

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

    val editable: Boolean = playlist?.playlist?.isLocal == true || playlist?.playlist?.isEditable == true

    LaunchedEffect(songs) {
        mutableSongs.apply {
            clear()
            addAll(songs)
        }
    }

    var showEditDialog by remember {
        mutableStateOf(false)
    }

    if (showEditDialog) {
        playlist?.playlist?.let { playlistEntity ->
            TextFieldDialog(
                icon = { Icon(painter = painterResource(R.drawable.solar_edit), contentDescription = null) },
                title = { Text(text = stringResource(R.string.edit_playlist)) },
                onDismiss = { showEditDialog = false },
                initialTextFieldValue = TextFieldValue(playlistEntity.name, TextRange(playlistEntity.name.length)),
                onDone = { name ->
                    database.query {
                        update(playlistEntity.copy(name = name))
                    }

                    viewModel.viewModelScope.launch(Dispatchers.IO) {
                        playlistEntity.browseId?.let { YouTube.renamePlaylist(it, name) }
                    }
                }
            )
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
                    text = stringResource(R.string.remove_download_playlist_confirm, playlist?.playlist!!.name),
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
                        if (!editable) {
                            database.transaction {
                                playlist?.id?.let { clearPlaylist(it) }
                            }
                        }

                        songs.forEach { song ->
                            DownloadService.sendRemoveDownload(
                                context,
                                ExoDownloadService::class.java,
                                song.song.id,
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

    var showDeletePlaylistDialog by remember {
        mutableStateOf(false)
    }

    var isDeletingPlaylist by remember {
        mutableStateOf(false)
    }

    if (showDeletePlaylistDialog) {
        DefaultDialog(
            onDismiss = { showDeletePlaylistDialog = false },
            content = {
                Text(
                    text = stringResource(R.string.delete_playlist_confirm, playlist?.playlist!!.name),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            },
            buttons = {
                TextButton(
                    onClick = {
                        showDeletePlaylistDialog = false
                    }
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }

                TextButton(
                    onClick = {
                        if (isDeletingPlaylist) return@TextButton
                        isDeletingPlaylist = true
                        showDeletePlaylistDialog = false
                        database.query {
                            playlist?.let { delete(it.playlist) }
                        }

                        viewModel.viewModelScope.launch(Dispatchers.IO) {
                            playlist?.playlist?.browseId?.let { YouTube.deletePlaylist(it) }
                        }

                        navController.safePopBackStack()
                    }
                ) {
                    Text(text = stringResource(android.R.string.ok))
                }
            }
        )
    }

    val headerItems = 2
    val lazyListState = rememberLazyListState()
    var dragInfo by remember {
        mutableStateOf<Pair<Int, Int>?>(null)
    }
    val reorderableState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
        scrollThresholdPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues()
    ) { from, to ->
        if (to.index >= headerItems && from.index >= headerItems) {
            val currentDragInfo = dragInfo
            dragInfo = if (currentDragInfo == null) {
                (from.index - headerItems) to (to.index - headerItems)
            } else {
                currentDragInfo.first to (to.index - headerItems)
            }

            mutableSongs.move(from.index - headerItems, to.index - headerItems)
        }
    }

    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging) {
            dragInfo?.let { (from, to) ->
                database.transaction {
                    move(viewModel.playlistId, from, to)
                }
                if (viewModel.playlist.first()?.playlist?.isLocal == false) {
                    viewModel.viewModelScope.launch(Dispatchers.IO) {
                        val from = from
                        val to = to
                        val playlistSongMap = database.songMapsToPlaylist(viewModel.playlistId, 0)

                        var fromIndex = from //- headerItems
                        val toIndex = to //- headerItems

                        var successorIndex = if (fromIndex > toIndex) toIndex else toIndex + 1

                        /*
                        * Because of how YouTube Music handles playlist changes, you necessarily need to
                        * have the SetVideoId of the successor when trying to move a song inside of a
                        * playlist.
                        * For this reason, if we are trying to move a song to the last element of a playlist,
                        * we need to first move it as penultimate and then move the last element before it.
                        */
                        if (successorIndex >= playlistSongMap.size) {
                            playlistSongMap[fromIndex].setVideoId?.let { setVideoId ->
                                playlistSongMap[toIndex].setVideoId?.let { successorSetVideoId ->
                                    viewModel.playlist.first()?.playlist?.browseId?.let { browseId ->
                                        YouTube.moveSongPlaylist(browseId, setVideoId, successorSetVideoId)
                                    }
                                }
                            }

                            successorIndex = fromIndex
                            fromIndex = toIndex
                        }

                        playlistSongMap[fromIndex].setVideoId?.let { setVideoId ->
                            playlistSongMap[successorIndex].setVideoId?.let { successorSetVideoId ->
                                viewModel.playlist.first()?.playlist?.browseId?.let { browseId ->
                                    YouTube.moveSongPlaylist(browseId, setVideoId, successorSetVideoId)
                                }
                            }
                        }
                    }
                }
                dragInfo = null
            }
        }
    }

    val showTopBarTitle by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex > 0
        }
    }

    val fresnelColors = FresnelTheme.colors
    val awareInsets = LocalPlayerAwareWindowInsets.current.union(WindowInsets.ime).asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    val horizontalCutoutStart = awareInsets.calculateLeftPadding(layoutDirection)
    val horizontalCutoutEnd = awareInsets.calculateRightPadding(layoutDirection)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(fresnelColors.groupedBackground)
    ) {
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(
                start = horizontalCutoutStart,
                end = horizontalCutoutEnd,
                bottom = awareInsets.calculateBottomPadding(),
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            playlist?.let { playlist ->
                if (playlist.songCount == 0) {
                    item {
                        EmptyPlaceholder(
                            icon = R.drawable.music_note_2_linear,
                            text = stringResource(R.string.playlist_is_empty),
                            modifier = Modifier
                                .padding(top = awareInsets.calculateTopPadding())
                                .animateItem()
                        )
                    }
                } else {
                    // playlist header
                    item(
                        key = "playlist header",
                        contentType = CONTENT_TYPE_HEADER
                    ) {
                        LocalPlaylistHeader(
                            playlist = playlist,
                            songs = songs,
                            onShowEditDialog = { showEditDialog = true },
                            onShowRemoveDownloadDialog = { showRemoveDownloadDialog = true },
                            snackbarHostState = snackbarHostState,
                            topPadding = awareInsets.calculateTopPadding(),
                            modifier = Modifier // .animateItem()
                        )
                    }

                    item(
                        key = "action header",
                        contentType = CONTENT_TYPE_HEADER
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 16.dp)
                        ) {
                            if (inSelectMode) {
                                SelectHeader(
                                    selectedItems = selection.mapNotNull { id ->
                                        songs.find { it.song.id == id }?.song
                                    }.map { it.toMediaMetadata() },
                                    totalItemCount = songs.map { it.song }.size,
                                    onSelectAll = {
                                        selection.clear()
                                        selection.addAll(songs.map { it.song }.map { it.song.id })
                                    },
                                    onDeselectAll = { selection.clear() },
                                    menuState = menuState,
                                    onDismiss = onExitSelectionMode
                                )
                            } else {
                                SortHeader(
                                    sortType = sortType,
                                    sortDescending = sortDescending,
                                    onSortTypeChange = onSortTypeChange,
                                    onSortDescendingChange = onSortDescendingChange,
                                    sortTypeText = { sortType ->
                                        when (sortType) {
                                            PlaylistSongSortType.CUSTOM -> R.string.sort_by_custom
                                            PlaylistSongSortType.CREATE_DATE -> R.string.sort_by_create_date
                                            PlaylistSongSortType.NAME -> R.string.sort_by_name
                                            PlaylistSongSortType.ARTIST -> R.string.sort_by_artist
                                            PlaylistSongSortType.PLAY_TIME -> R.string.sort_by_play_time
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                if (editable) {
                                    IconButton(
                                        onClick = { locked = !locked },
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(if (locked) R.drawable.solar_lock else R.drawable.solar_unlock),
                                            contentDescription = null
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

                    // songs
            val playableSongs = songs.filterNot { it.song.id.startsWith("ytp_") }
            itemsIndexed(
                items = mutableSongs,
                key = { _, song -> song.map.id }
            ) { index, song ->
                val isLast = index == mutableSongs.lastIndex
                ReorderableItem(
                    state = reorderableState,
                    key = song.map.id
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(fresnelColors.groupedBackground)
                    ) {
                        if (index == 0) {
                            FresnelHairlineDivider(insetStart = 16.dp)
                        }
                        SongListItem(
                            song = song.song,
                            onPlay = {
                                if (playableSongs.isNotEmpty()) {
                                    val startIdx = playableSongs
                                        .indexOfFirst { it.song.id == song.song.id }
                                        .coerceAtLeast(0)
                                    playerConnection.playQueue(
                                        ListQueue(
                                            title = playlist!!.playlist.name,
                                            items = playableSongs.map { it.song.toMediaMetadata() },
                                            startIndex = startIdx,
                                            playlistId = playlist?.playlist?.browseId
                                        )
                                    )
                                }
                            },
                            showDragHandle = sortType == PlaylistSongSortType.CUSTOM && !locked && editable,
                            dragHandleModifier = Modifier.draggableHandle(),
                            onSelectedChange = {
                                inSelectMode = true
                                if (it) {
                                    selection.add(song.song.id)
                                } else {
                                    selection.remove(song.song.id)
                                }
                            },
                            inSelectMode = inSelectMode,
                            isSelected = selection.contains(song.song.id),
                            navController = navController,
                            modifier = Modifier.fillMaxWidth(),
                            playlistSong = song,
                            playlistBrowseId = playlist?.id,
                        )
                        if (!isLast) {
                            FresnelHairlineDivider(insetStart = 68.dp)
                        }
                    }
                }
            }
        }

        FresnelTopBar(
            onBack = { navController.safeNavigateUp() },
            onBackLongClick = navController::backToMain,
            title = playlist?.playlist?.name,
            titleAlpha = if (showTopBarTitle) 1f else 0f,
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


@Composable
fun LocalPlaylistHeader(
    playlist: Playlist,
    songs: List<PlaylistSong>,
    onShowEditDialog: () -> Unit,
    onShowRemoveDownloadDialog: () -> Unit,
    snackbarHostState: SnackbarHostState,
    topPadding: Dp = 0.dp,
    modifier: Modifier,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val context = LocalContext.current
    val database = LocalDatabase.current
    val scope = rememberCoroutineScope()

    val playableSongs = remember(songs) { songs.filterNot { it.song.id.startsWith("ytp_") } }
    val playlistLength = remember(songs) {
        songs.fastSumBy { it.song.song.duration }
    }

    val downloadUtil = LocalDownloadUtil.current
    var downloadState by remember {
        mutableIntStateOf(Download.STATE_STOPPED)
    }

    LaunchedEffect(playableSongs) {
        if (playableSongs.isEmpty()) return@LaunchedEffect
        downloadUtil.downloads.collect { downloads ->
            downloadState =
                if (playableSongs.all { downloads[it.song.id]?.state == Download.STATE_COMPLETED })
                    Download.STATE_COMPLETED
                else if (playableSongs.all {
                        downloads[it.song.id]?.state == Download.STATE_QUEUED
                                || downloads[it.song.id]?.state == Download.STATE_DOWNLOADING
                                || downloads[it.song.id]?.state == Download.STATE_COMPLETED
                    })
                    Download.STATE_DOWNLOADING
                else
                    Download.STATE_STOPPED
        }
    }

    val fresnelColors = FresnelTheme.colors
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp && configuration.screenWidthDp >= 560
    val coverSize = if (isLandscape) {
        if (configuration.screenHeightDp >= 500) 196.dp else 160.dp
    } else {
        232.dp
    }
    val collageTileSize = coverSize / 2

    val heroArt: @Composable () -> Unit = {
        val heroArtModifier = Modifier
            .size(coverSize)
            .shadow(
                elevation = 18.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color.Black.copy(alpha = 0.28f),
                spotColor = Color.Black.copy(alpha = 0.28f),
            )
            .clip(RoundedCornerShape(16.dp))
            .background(fresnelColors.systemGray5)

        if (playlist.thumbnails.size == 1) {
            if (playlist.thumbnails[0].startsWith("/storage")) {
                AsyncImageLocal(
                    image = { imageCache.getLocalThumbnail(playlist.thumbnails[0], true) },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = heroArtModifier
                )
            } else {
                AsyncImage(
                    model = playlist.thumbnails[0],
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = heroArtModifier
                )
            }
        } else if (playlist.thumbnails.size > 1) {
            Box(modifier = heroArtModifier) {
                listOf(
                    Alignment.TopStart,
                    Alignment.TopEnd,
                    Alignment.BottomStart,
                    Alignment.BottomEnd
                ).fastForEachIndexed { index, alignment ->
                    if (playlist.thumbnails.getOrNull(index)?.startsWith("/storage") == true) {
                        AsyncImageLocal(
                            image = { imageCache.getLocalThumbnail(playlist.thumbnails[index], true) },
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .align(alignment)
                                .size(collageTileSize)
                        )
                    } else {
                        AsyncImage(
                            model = playlist.thumbnails.getOrNull(index),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .align(alignment)
                                .size(collageTileSize)
                        )
                    }
                }
            }
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = heroArtModifier
            ) {
                Icon(
                    painter = painterResource(R.drawable.music_note_2_linear),
                    contentDescription = null,
                    tint = fresnelColors.accent,
                    modifier = Modifier.size(if (isLandscape) 64.dp else 84.dp)
                )
            }
        }
    }

    val heroMeta: @Composable (Boolean) -> Unit = { alignStart ->
        Column(
            horizontalAlignment = if (alignStart) Alignment.Start else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            AutoResizeText(
                text = playlist.playlist.name,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (alignStart) TextAlign.Start else TextAlign.Center,
                fontSizeRange = FontSizeRange(20.sp, 26.sp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (playlist.downloadCount > 0) {
                    Icon(
                        painter = painterResource(R.drawable.solar_offline_pin),
                        contentDescription = null,
                        tint = fresnelColors.accent,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Text(
                    text = "${getNSongsString(songs.size, playlist.downloadCount)} · ${makeTimeString(playlistLength * 1000L)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = fresnelColors.secondaryContent,
                    textAlign = if (alignStart) TextAlign.Start else TextAlign.Center,
                )
            }
        }
    }

    val heroPrimaryActions: @Composable () -> Unit = {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        ) {
            FresnelButton(
                enabled = playableSongs.isNotEmpty(),
                onClick = {
                    playerConnection.playQueue(
                        ListQueue(
                            title = playlist.playlist.name,
                            items = playableSongs.map { it.song.toMediaMetadata() }.toList()
                        )
                    )
                },
                emphasis = GlassEmphasis.Prominent,
                size = FresnelButtonSize.Large,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    painter = painterResource(R.drawable.solar_play),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.play),
                    fontWeight = FontWeight.SemiBold
                )
            }

            FresnelButton(
                enabled = playableSongs.isNotEmpty(),
                onClick = {
                    playerConnection.playQueue(
                        ListQueue(
                            title = playlist.playlist.name,
                            items = playableSongs.map { it.song.toMediaMetadata() },
                            startShuffled = true,
                        )
                    )
                },
                emphasis = GlassEmphasis.Regular,
                size = FresnelButtonSize.Large,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    painter = painterResource(R.drawable.solar_shuffle),
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = stringResource(R.string.shuffle),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    val heroSecondaryActions: @Composable () -> Unit = {
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 12.dp else 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 2.dp)
        ) {
            FresnelIconButton(onClick = onShowEditDialog, size = 40.dp) {
                Icon(
                    painter = painterResource(R.drawable.solar_edit),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }

            if (playlist.playlist.browseId != null) {
                FresnelIconButton(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            val playlistPage =
                                YouTube.playlist(playlist.playlist.browseId).completed().getOrNull()
                                    ?: return@launch
                            database.transaction {
                                clearPlaylist(playlist.id)
                                playlistPage.songs
                                    .map(SongItem::toMediaMetadata)
                                    .onEach(::insert)
                                    .mapIndexed { position, song ->
                                        PlaylistSongMap(
                                            songId = song.id,
                                            playlistId = playlist.id,
                                            position = position
                                        )
                                    }
                                    .forEach(::insert)
                            }
                            snackbarHostState.showSnackbar(context.getString(R.string.playlist_synced))
                        }
                    },
                    size = 40.dp,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.solar_sync_alt),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            when (downloadState) {
                Download.STATE_COMPLETED -> {
                    FresnelIconButton(onClick = onShowRemoveDownloadDialog, size = 40.dp) {
                        Icon(
                            painter = painterResource(R.drawable.solar_offline_pin),
                            contentDescription = null,
                            tint = fresnelColors.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Download.STATE_DOWNLOADING -> {
                    FresnelIconButton(
                        onClick = {
                            playableSongs.forEach { song ->
                                DownloadService.sendRemoveDownload(
                                    context,
                                    ExoDownloadService::class.java,
                                    song.song.id,
                                    false
                                )
                            }
                        },
                        size = 40.dp,
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = fresnelColors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                else -> {
                    FresnelIconButton(
                        enabled = playableSongs.isNotEmpty(),
                        onClick = {
                            playableSongs.forEach { song ->
                                val downloadRequest =
                                    DownloadRequest.Builder(song.song.id, song.song.id.toUri())
                                        .setCustomCacheKey(song.song.id)
                                        .setData(song.song.song.title.toByteArray())
                                        .build()
                                DownloadService.sendAddDownload(
                                    context,
                                    ExoDownloadService::class.java,
                                    downloadRequest,
                                    false
                                )
                            }
                        },
                        size = 40.dp,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.solar_download),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            FresnelIconButton(
                enabled = playableSongs.isNotEmpty(),
                onClick = {
                    playerConnection.enqueueEnd(
                        items = playableSongs.map { it.song.toMediaItem() }
                    )
                },
                size = 40.dp,
            ) {
                Icon(
                    painter = painterResource(R.drawable.playlist_2_linear),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        fresnelColors.accent.copy(alpha = 0.18f),
                        fresnelColors.accent.copy(alpha = 0.05f),
                        fresnelColors.groupedBackground,
                    )
                )
            )
    ) {
        if (isLandscape) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = topPadding + 12.dp, bottom = 14.dp)
            ) {
                heroArt()
                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    heroMeta(true)
                    heroPrimaryActions()
                    heroSecondaryActions()
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = topPadding + 12.dp, bottom = 14.dp)
            ) {
                heroArt()
                heroMeta(false)
                heroPrimaryActions()
                heroSecondaryActions()
            }
        }
    }
}
