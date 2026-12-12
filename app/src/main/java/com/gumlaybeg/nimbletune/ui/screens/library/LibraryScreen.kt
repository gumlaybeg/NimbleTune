package com.gumlaybeg.nimbletune.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_HEADER
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_LIST
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_PLAYLIST
import com.gumlaybeg.nimbletune.constants.EnabledTabsKey
import com.gumlaybeg.nimbletune.constants.GridThumbnailHeight
import com.gumlaybeg.nimbletune.constants.LibraryFilter
import com.gumlaybeg.nimbletune.constants.LibraryFilterKey
import com.gumlaybeg.nimbletune.constants.LibrarySortDescendingKey
import com.gumlaybeg.nimbletune.constants.LibrarySortType
import com.gumlaybeg.nimbletune.constants.LibrarySortTypeKey
import com.gumlaybeg.nimbletune.constants.LibraryViewType
import com.gumlaybeg.nimbletune.constants.LibraryViewTypeKey
import com.gumlaybeg.nimbletune.constants.ShowLikedAndDownloadedPlaylist
import com.gumlaybeg.nimbletune.db.entities.Album
import com.gumlaybeg.nimbletune.db.entities.Artist
import com.gumlaybeg.nimbletune.db.entities.Playlist
import com.gumlaybeg.nimbletune.db.entities.PlaylistEntity
import com.gumlaybeg.nimbletune.ui.component.AutoPlaylistGridItem
import com.gumlaybeg.nimbletune.ui.component.AutoPlaylistListItem
import com.gumlaybeg.nimbletune.ui.component.ChipsLazyRow
import com.gumlaybeg.nimbletune.ui.component.EmptyPlaceholder
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LibraryAlbumGridItem
import com.gumlaybeg.nimbletune.ui.component.LibraryAlbumListItem
import com.gumlaybeg.nimbletune.ui.component.LibraryArtistGridItem
import com.gumlaybeg.nimbletune.ui.component.LibraryArtistListItem
import com.gumlaybeg.nimbletune.ui.component.LibraryPlaylistGridItem
import com.gumlaybeg.nimbletune.ui.component.LibraryPlaylistListItem
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.SortHeader
import com.gumlaybeg.nimbletune.ui.component.glassContainerColor
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.component.pointerGlassLiftSquash
import com.gumlaybeg.nimbletune.ui.screens.settings.DEFAULT_ENABLED_TABS
import com.gumlaybeg.nimbletune.ui.screens.settings.NavigationTab
import com.gumlaybeg.nimbletune.utils.decodeTabString
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import com.gumlaybeg.nimbletune.viewmodels.LibraryViewModel

@Composable
fun LibraryScreen(
    navController: NavController,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current

    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val coroutineScope = rememberCoroutineScope()

    var viewType by rememberEnumPreference(LibraryViewTypeKey, LibraryViewType.GRID)
    val enabledTabs by rememberPreference(EnabledTabsKey, defaultValue = DEFAULT_ENABLED_TABS)
    var filter by rememberEnumPreference(LibraryFilterKey, LibraryFilter.ALL)

    val (sortType, onSortTypeChange) = rememberEnumPreference(LibrarySortTypeKey, LibrarySortType.CREATE_DATE)
    val (sortDescending, onSortDescendingChange) = rememberPreference(LibrarySortDescendingKey, true)
    val (showLikedAndDownloadedPlaylist) = rememberPreference(ShowLikedAndDownloadedPlaylist, true)

    val allItems by viewModel.allItems.collectAsState()

    val isSyncingRemotePlaylists by viewModel.isSyncingRemotePlaylists.collectAsState()
    val isSyncingRemoteAlbums by viewModel.isSyncingRemoteAlbums.collectAsState()
    val isSyncingRemoteArtists by viewModel.isSyncingRemoteArtists.collectAsState()
    val isSyncingRemoteSongs by viewModel.isSyncingRemoteSongs.collectAsState()
    val isSyncingRemoteLikedSongs by viewModel.isSyncingRemoteLikedSongs.collectAsState()

    val likedPlaylist = PlaylistEntity(id = "liked", name = stringResource(id = R.string.liked_songs))
    val downloadedPlaylist = PlaylistEntity(id = "downloaded", name = stringResource(id = R.string.downloaded_songs))

    val lazyListState = rememberLazyListState()
    val lazyGridState = rememberLazyGridState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val scrollToTop = backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

    val filterString = when (filter) {
        LibraryFilter.ALBUMS -> stringResource(R.string.albums)
        LibraryFilter.ARTISTS -> stringResource(R.string.artists)
        LibraryFilter.PLAYLISTS -> stringResource(R.string.playlists)
        LibraryFilter.SONGS -> stringResource(R.string.songs)
        LibraryFilter.FOLDERS -> stringResource(R.string.folders)
        LibraryFilter.ALL -> ""
    }

    val defaultFilter: Collection<Pair<LibraryFilter, String>> = decodeTabString(enabledTabs).map {
        when (it) {
            NavigationTab.ALBUM -> LibraryFilter.ALBUMS to stringResource(R.string.albums)
            NavigationTab.ARTIST -> LibraryFilter.ARTISTS to stringResource(R.string.artists)
            NavigationTab.PLAYLIST -> LibraryFilter.PLAYLISTS to stringResource(R.string.playlists)
            NavigationTab.SONG -> LibraryFilter.SONGS to stringResource(R.string.songs)
            NavigationTab.FOLDERS -> LibraryFilter.FOLDERS to stringResource(R.string.folders)
            else -> LibraryFilter.ALL to stringResource(R.string.home)
        }
    }.filterNot { it.first == LibraryFilter.ALL }

    val chips = remember { SnapshotStateList<Pair<LibraryFilter, String>>() }

    var filterSelected by remember {
        mutableStateOf(filter)
    }

    LaunchedEffect(Unit) {
        if (filter == LibraryFilter.ALL) {
            chips.addAll(defaultFilter)
        } else {
            chips.add(filter to filterString)
        }
    }

    LaunchedEffect(filter) {
        if (filter == LibraryFilter.ALL) {
            defaultFilter.forEachIndexed { index, it ->
                if (!chips.contains(it)) chips.add(index, it)
            }
            filterSelected = LibraryFilter.ALL
        } else {
            filterSelected = filter
            chips.filter { it.first != filter }
                .onEach {
                    if (chips.contains(it)) chips.remove(it)
                }
        }
    }

    val filterContent = @Composable {
        Surface(
            shape = CircleShape,
            color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .interactiveGlassSurface(shape = CircleShape)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp)
            ) {
                ChipsLazyRow(
                    chips = chips,
                    currentValue = filter,
                    onValueUpdate = {
                        filter = if (filter == LibraryFilter.ALL) {
                            it
                        } else {
                            LibraryFilter.ALL
                        }
                    },
                    modifier = Modifier.weight(1f),
                    selected = { it == filterSelected },
                    isLoading = { itemFilter ->
                        (itemFilter == LibraryFilter.PLAYLISTS && isSyncingRemotePlaylists)
                            || (itemFilter == LibraryFilter.ALBUMS && isSyncingRemoteAlbums)
                            || (itemFilter == LibraryFilter.ARTISTS && isSyncingRemoteArtists)
                            || (itemFilter == LibraryFilter.SONGS && (isSyncingRemoteSongs || isSyncingRemoteLikedSongs))
                    }
                )

                if (filter != LibraryFilter.SONGS) {
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        shape = CircleShape,
                        color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                        modifier = Modifier
                            .pointerGlassLiftSquash()
                            .interactiveGlassSurface(
                                shape = CircleShape,
                                fallbackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                    ) {
                        IconButton(
                            onClick = {
                                viewType = viewType.toggle()
                            },
                        ) {
                            Icon(
                                imageVector = when (viewType) {
                                    LibraryViewType.LIST -> Icons.AutoMirrored.Rounded.List
                                    LibraryViewType.GRID -> Icons.Rounded.GridView
                                },
                                contentDescription = stringResource(R.string.library)
                            )
                        }
                    }
                }
            }
        }
    }

    val headerContent = @Composable {
        val headerShape = RoundedCornerShape(24.dp)
        Surface(
            shape = headerShape,
            color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .interactiveGlassSurface(shape = headerShape)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                SortHeader(
                    sortType = sortType,
                    sortDescending = sortDescending,
                    onSortTypeChange = onSortTypeChange,
                    onSortDescendingChange = onSortDescendingChange,
                    sortTypeText = { type ->
                        when (type) {
                            LibrarySortType.CREATE_DATE -> R.string.sort_by_create_date
                            LibrarySortType.NAME -> R.string.sort_by_name
                        }
                    }
                )
            }
        }
    }

    if (filter != LibraryFilter.ALL) {
        BackHandler {
            filter = LibraryFilter.ALL
        }
    }

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            when (viewType) {
                LibraryViewType.LIST -> lazyListState.animateScrollToItem(0)
                LibraryViewType.GRID -> lazyGridState.animateScrollToItem(0)
            }
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
        }
    }

    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (filter) {
            LibraryFilter.ALBUMS ->
                LibraryAlbumsScreen(
                    navController,
                    libraryFilterContent = filterContent
                )

            LibraryFilter.ARTISTS ->
                LibraryArtistsScreen(
                    navController,
                    libraryFilterContent = filterContent
                )

            LibraryFilter.PLAYLISTS ->
                LibraryPlaylistsScreen(
                    navController,
                    libraryFilterContent = filterContent
                )

            LibraryFilter.SONGS ->
                LibrarySongsScreen(
                    navController,
                    libraryFilterContent = filterContent
                )

            LibraryFilter.FOLDERS ->
                LibraryFoldersScreen(
                    navController,
                    filterContent = filterContent
                )

            LibraryFilter.ALL -> {
                val distinctItems = remember(allItems) { allItems.distinctBy { it.hashCode() } }
                val prefixCount = if (showLikedAndDownloadedPlaylist) 2 else 0
                val totalCount = prefixCount + distinctItems.size

                when (viewType) {
                    LibraryViewType.LIST -> {
                        LazyColumn(
                            state = lazyListState,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = awareInsets.calculateTopPadding() + 4.dp,
                                bottom = awareInsets.calculateBottomPadding() + 24.dp,
                            ),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item(
                                key = "filter",
                                contentType = CONTENT_TYPE_HEADER
                            ) {
                                filterContent()
                            }

                            item(
                                key = "header",
                                contentType = CONTENT_TYPE_HEADER
                            ) {
                                headerContent()
                            }

                            if (showLikedAndDownloadedPlaylist) {
                                item(
                                    key = likedPlaylist.id,
                                    contentType = { CONTENT_TYPE_PLAYLIST }
                                ) {
                                    val likedShape = listItemShape(index = 0, total = totalCount)
                                    Surface(
                                        shape = likedShape,
                                        color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 1.5.dp)
                                            .interactiveGlassSurface(shape = likedShape)
                                            .pointerGlassLiftSquash()
                                            .animateItem()
                                    ) {
                                        AutoPlaylistListItem(
                                            playlist = likedPlaylist,
                                            thumbnail = Icons.Rounded.Favorite,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    navController.navigate("auto_playlist/${likedPlaylist.id}")
                                                }
                                        )
                                    }
                                }

                                item(
                                    key = downloadedPlaylist.id,
                                    contentType = { CONTENT_TYPE_PLAYLIST }
                                ) {
                                    val downloadedShape = listItemShape(index = 1, total = totalCount)
                                    Surface(
                                        shape = downloadedShape,
                                        color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 1.5.dp)
                                            .interactiveGlassSurface(shape = downloadedShape)
                                            .pointerGlassLiftSquash()
                                            .animateItem()
                                    ) {
                                        AutoPlaylistListItem(
                                            playlist = downloadedPlaylist,
                                            thumbnail = Icons.Rounded.CloudDownload,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    navController.navigate("auto_playlist/${downloadedPlaylist.id}")
                                                }
                                        )
                                    }
                                }
                            }

                            if (distinctItems.isEmpty() && !showLikedAndDownloadedPlaylist) {
                                item {
                                    val emptyShape = RoundedCornerShape(28.dp)
                                    Surface(
                                        shape = emptyShape,
                                        color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp)
                                            .interactiveGlassSurface(shape = emptyShape)
                                            .animateItem()
                                    ) {
                                        EmptyPlaceholder(
                                            icon = Icons.AutoMirrored.Rounded.List,
                                            text = stringResource(R.string.library_empty),
                                        )
                                    }
                                }
                            }

                            itemsIndexed(
                                items = distinctItems,
                                key = { _, it -> it.hashCode() },
                                contentType = { _, _ -> CONTENT_TYPE_LIST }
                            ) { index, item ->
                                val itemShape = listItemShape(index = prefixCount + index, total = totalCount)
                                Surface(
                                    shape = itemShape,
                                    color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 1.5.dp)
                                        .interactiveGlassSurface(shape = itemShape)
                                        .animateItem()
                                ) {
                                    when (item) {
                                        is Album -> {
                                            LibraryAlbumListItem(
                                                navController = navController,
                                                menuState = menuState,
                                                album = item,
                                                isActive = item.id == mediaMetadata?.album?.id,
                                                isPlaying = isPlaying,
                                            )
                                        }

                                        is Artist -> {
                                            LibraryArtistListItem(
                                                navController = navController,
                                                menuState = menuState,
                                                coroutineScope = coroutineScope,
                                                artist = item
                                            )
                                        }

                                        is Playlist -> {
                                            LibraryPlaylistListItem(
                                                navController = navController,
                                                menuState = menuState,
                                                coroutineScope = coroutineScope,
                                                playlist = item,
                                            )
                                        }

                                        else -> {}
                                    }
                                }
                            }
                        }
                    }

                    LibraryViewType.GRID -> {
                        LazyVerticalGrid(
                            state = lazyGridState,
                            columns = GridCells.Adaptive(minSize = GridThumbnailHeight + 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = awareInsets.calculateTopPadding() + 4.dp,
                                bottom = awareInsets.calculateBottomPadding() + 24.dp,
                            ),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item(
                                key = "filter",
                                span = { GridItemSpan(maxLineSpan) },
                                contentType = CONTENT_TYPE_HEADER
                            ) {
                                filterContent()
                            }

                            item(
                                key = "header",
                                span = { GridItemSpan(maxLineSpan) },
                                contentType = CONTENT_TYPE_HEADER
                            ) {
                                headerContent()
                            }

                            if (showLikedAndDownloadedPlaylist) {
                                item(
                                    key = likedPlaylist.id,
                                    contentType = { CONTENT_TYPE_PLAYLIST }
                                ) {
                                    val likedGridShape = RoundedCornerShape(22.dp)
                                    Surface(
                                        shape = likedGridShape,
                                        color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                                        modifier = Modifier
                                            .interactiveGlassSurface(shape = likedGridShape)
                                            .pointerGlassLiftSquash()
                                            .animateItem()
                                    ) {
                                        AutoPlaylistGridItem(
                                            playlist = likedPlaylist,
                                            thumbnail = Icons.Rounded.Favorite,
                                            fillMaxWidth = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    navController.navigate("auto_playlist/${likedPlaylist.id}")
                                                }
                                        )
                                    }
                                }

                                item(
                                    key = downloadedPlaylist.id,
                                    contentType = { CONTENT_TYPE_PLAYLIST }
                                ) {
                                    val downloadedGridShape = RoundedCornerShape(22.dp)
                                    Surface(
                                        shape = downloadedGridShape,
                                        color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                                        modifier = Modifier
                                            .interactiveGlassSurface(shape = downloadedGridShape)
                                            .pointerGlassLiftSquash()
                                            .animateItem()
                                    ) {
                                        AutoPlaylistGridItem(
                                            playlist = downloadedPlaylist,
                                            thumbnail = Icons.Rounded.CloudDownload,
                                            fillMaxWidth = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    navController.navigate("auto_playlist/${downloadedPlaylist.id}")
                                                }
                                        )
                                    }
                                }
                            }

                            if (distinctItems.isEmpty() && !showLikedAndDownloadedPlaylist) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    val emptyShape = RoundedCornerShape(28.dp)
                                    Surface(
                                        shape = emptyShape,
                                        color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp)
                                            .interactiveGlassSurface(shape = emptyShape)
                                            .animateItem()
                                    ) {
                                        EmptyPlaceholder(
                                            icon = Icons.AutoMirrored.Rounded.List,
                                            text = stringResource(R.string.library_empty),
                                        )
                                    }
                                }
                            }

                            items(
                                items = distinctItems,
                                key = { it.hashCode() },
                                contentType = { CONTENT_TYPE_LIST }
                            ) { item ->
                                val gridShape = RoundedCornerShape(22.dp)
                                Surface(
                                    shape = gridShape,
                                    color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                                    modifier = Modifier
                                        .interactiveGlassSurface(shape = gridShape)
                                        .animateItem()
                                ) {
                                    when (item) {
                                        is Album -> {
                                            LibraryAlbumGridItem(
                                                navController = navController,
                                                menuState = menuState,
                                                coroutineScope = coroutineScope,
                                                album = item,
                                                isActive = item.id == mediaMetadata?.album?.id,
                                                isPlaying = isPlaying,
                                            )
                                        }

                                        is Artist -> {
                                            LibraryArtistGridItem(
                                                navController = navController,
                                                menuState = menuState,
                                                coroutineScope = coroutineScope,
                                                artist = item
                                            )
                                        }

                                        is Playlist -> {
                                            LibraryPlaylistGridItem(
                                                navController = navController,
                                                menuState = menuState,
                                                coroutineScope = coroutineScope,
                                                playlist = item,
                                            )
                                        }

                                        else -> {}
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

