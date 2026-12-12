package com.gumlaybeg.nimbletune.ui.screens.artist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_HEADER
import com.gumlaybeg.nimbletune.constants.GridThumbnailHeight
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.SelectHeader
import com.gumlaybeg.nimbletune.ui.component.SwipeToQueueBox
import com.gumlaybeg.nimbletune.ui.component.YouTubeGridItem
import com.gumlaybeg.nimbletune.ui.component.YouTubeListItem
import com.gumlaybeg.nimbletune.ui.component.glassContainerColor
import com.gumlaybeg.nimbletune.ui.component.glassTopAppBarColors
import com.gumlaybeg.nimbletune.ui.component.glassTopBarSurface
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.menu.YouTubeAlbumMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeArtistMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubePlaylistMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeSongMenu
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.viewmodels.ArtistItemsViewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun ArtistItemsScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: ArtistItemsViewModel = hiltViewModel(),
) {
    val haptic = LocalHapticFeedback.current
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val lazyListState = rememberLazyListState()
    val lazyGridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()

    val title by viewModel.title.collectAsState()
    val itemsPage by viewModel.itemsPage.collectAsState()
    val songItems by remember(itemsPage) {
        derivedStateOf {
            itemsPage?.items?.filterIsInstance<SongItem>().orEmpty()
        }
    }
    val playableSongItems by remember(songItems) {
        derivedStateOf {
            songItems.filterNot { it.isPremiumLocked }
        }
    }
    val songIndex: Map<String, SongItem> by remember(playableSongItems) {
        derivedStateOf {
            playableSongItems.associateBy { it.id }
        }
    }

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

    LaunchedEffect(lazyListState) {
        snapshotFlow {
            lazyListState.layoutInfo.visibleItemsInfo.any { it.key == "loading" }
        }.collect { shouldLoadMore ->
            if (!shouldLoadMore) return@collect
            viewModel.loadMore()
        }
    }

    LaunchedEffect(lazyGridState) {
        snapshotFlow {
            lazyGridState.layoutInfo.visibleItemsInfo.any { it.key == "loading" }
        }.collect { shouldLoadMore ->
            if (!shouldLoadMore) return@collect
            viewModel.loadMore()
        }
    }

    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()
    val screenBackdrop = rememberLayerBackdrop()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (itemsPage == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(awareInsets)
                    .padding(16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = glassContainerColor(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .interactiveGlassSurface(shape = RoundedCornerShape(32.dp))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp, horizontal = 24.dp)
                    ) {
                        ContainedLoadingIndicator(modifier = Modifier.size(56.dp))
                        Text(
                            text = stringResource(R.string.please_wait),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (itemsPage?.items?.firstOrNull() is SongItem) {
            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(
                    top = awareInsets.calculateTopPadding() + 4.dp,
                    bottom = awareInsets.calculateBottomPadding() + 24.dp,
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(screenBackdrop)
            ) {
                item(
                    key = "header",
                    contentType = CONTENT_TYPE_HEADER
                ) {
                    if (inSelectMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            SelectHeader(
                                selectedItems = selection.mapNotNull { songId ->
                                    songIndex[songId]
                                }.map { it.toMediaMetadata() },
                                totalItemCount = playableSongItems.size,
                                onSelectAll = {
                                    selection.clear()
                                    selection.addAll(playableSongItems.map { it.id })
                                },
                                onDeselectAll = { selection.clear() },
                                menuState = menuState,
                                onDismiss = onExitSelectionMode
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = songItems,
                    key = { index, item -> "${item.id}_$index" }
                ) { index, song ->
                    val isPremiumLocked = song.isPremiumLocked
                    val onCheckedChange: (Boolean) -> Unit = {
                        if (!isPremiumLocked) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            if (it) {
                                selection.add(song.id)
                            } else {
                                selection.remove(song.id)
                            }
                        }
                    }
                    val cardShape = listItemShape(index = index, total = songItems.size)

                    SwipeToQueueBox(
                        item = song.toMediaItem(),
                        enabled = !isPremiumLocked,
                        snackbarHostState = snackbarHostState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 1.5.dp)
                            .animateItem(),
                        content = {
                            Surface(
                                shape = cardShape,
                                color = glassContainerColor(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .interactiveGlassSurface(shape = cardShape)
                            ) {
                                YouTubeListItem(
                                    item = song,
                                    isActive = mediaMetadata?.id == song.id,
                                    isPlaying = isPlaying,
                                    trailingContent = {
                                        if (!isPremiumLocked) {
                                            if (inSelectMode) {
                                                Checkbox(
                                                    checked = song.id in selection,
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
                                                        contentDescription = stringResource(R.string.more_options)
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .combinedClickable(
                                            enabled = !isPremiumLocked,
                                            onClick = {
                                                if (inSelectMode) {
                                                    onCheckedChange(song.id !in selection)
                                                } else if (song.id == mediaMetadata?.id) {
                                                    playerConnection.player.togglePlayPause()
                                                } else if (playableSongItems.isNotEmpty()) {
                                                    val startIdx = playableSongItems.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                                    playerConnection.playQueue(
                                                        ListQueue(
                                                            title = "Artist songs: ${song.artists.firstOrNull()?.name}",
                                                            items = playableSongItems.map { it.toMediaMetadata() },
                                                            startIndex = startIdx
                                                        )
                                                    )
                                                }
                                            },
                                            onLongClick = {
                                                if (!inSelectMode && !isPremiumLocked) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    inSelectMode = true
                                                    onCheckedChange(true)
                                                }
                                            }
                                        )
                                )
                            }
                        }
                    )
                }

                if (itemsPage?.continuation != null) {
                    item(key = "loading") {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                                .animateItem()
                        ) {
                            ContainedLoadingIndicator(modifier = Modifier.size(44.dp))
                        }
                    }
                }
            }
        } else {
            val allItems = itemsPage?.items.orEmpty()
            val playableGridSongs = remember(allItems) {
                allItems.filterIsInstance<SongItem>().filterNot { it.isPremiumLocked }
            }
            LazyVerticalGrid(
                state = lazyGridState,
                columns = GridCells.Adaptive(minSize = GridThumbnailHeight + 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = awareInsets.calculateTopPadding() + 8.dp,
                    bottom = awareInsets.calculateBottomPadding() + 24.dp,
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(screenBackdrop)
            ) {
                itemsIndexed(
                    items = allItems,
                    key = { index, item -> "${item.id}_$index" }
                ) { _, item ->
                    val isPremiumLocked = item.isPremiumLocked
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = glassContainerColor(),
                        modifier = Modifier
                            .animateItem()
                            .interactiveGlassSurface(shape = RoundedCornerShape(22.dp))
                    ) {
                        YouTubeGridItem(
                            item = item,
                            isActive = when (item) {
                                is SongItem -> mediaMetadata?.id == item.id
                                is AlbumItem -> mediaMetadata?.album?.id == item.id
                                else -> false
                            },
                            isPlaying = isPlaying,
                            fillMaxWidth = true,
                            coroutineScope = coroutineScope,
                            modifier = Modifier
                                .combinedClickable(
                                    enabled = !isPremiumLocked,
                                    onClick = {
                                        when (item) {
                                            is SongItem -> {
                                                if (playableGridSongs.isNotEmpty()) {
                                                    val startIdx = playableGridSongs.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
                                                    playerConnection.playQueue(
                                                        ListQueue(
                                                            title = "Artist songs: ${item.artists.firstOrNull()?.name}",
                                                            items = playableGridSongs.map { it.toMediaMetadata() },
                                                            startIndex = startIdx
                                                        )
                                                    )
                                                }
                                            }
                                            is AlbumItem -> navController.navigate("album/${item.id}")
                                            is ArtistItem -> navController.navigate("artist/${item.id}")
                                            is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                                        }
                                    },
                                    onLongClick = {
                                        menuState.show {
                                            when (item) {
                                                is SongItem -> YouTubeSongMenu(
                                                    song = item,
                                                    navController = navController,
                                                    onDismiss = menuState::dismiss
                                                )

                                                is AlbumItem -> YouTubeAlbumMenu(
                                                    albumItem = item,
                                                    navController = navController,
                                                    onDismiss = menuState::dismiss
                                                )

                                                is ArtistItem -> YouTubeArtistMenu(
                                                    artist = item,
                                                    onDismiss = menuState::dismiss
                                                )

                                                is PlaylistItem -> YouTubePlaylistMenu(
                                                    playlist = item,
                                                    coroutineScope = coroutineScope,
                                                    onDismiss = menuState::dismiss
                                                )
                                            }
                                        }
                                    }
                                )
                        )
                    }
                }

                if (itemsPage?.continuation != null) {
                    item(
                        key = "loading",
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                                .animateItem()
                        ) {
                            ContainedLoadingIndicator(modifier = Modifier.size(44.dp))
                        }
                    }
                }
            }
        }

        TopAppBar(
            title = {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = navController::navigateUp,
                    onLongClick = navController::backToMain,
                    modifier = Modifier.testTag("artist_items_back")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back)
                    )
                }
            },
            colors = glassTopAppBarColors(),
            modifier = Modifier.glassTopBarSurface(screenBackdrop),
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
