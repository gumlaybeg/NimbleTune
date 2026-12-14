package com.gumlaybeg.nimbletune.ui.screens.library

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_HEADER
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_PLAYLIST
import com.gumlaybeg.nimbletune.constants.GridThumbnailHeight
import com.gumlaybeg.nimbletune.constants.LibraryViewType
import com.gumlaybeg.nimbletune.constants.LibraryViewTypeKey
import com.gumlaybeg.nimbletune.constants.PlaylistFilter
import com.gumlaybeg.nimbletune.constants.PlaylistFilterKey
import com.gumlaybeg.nimbletune.constants.PlaylistSortDescendingKey
import com.gumlaybeg.nimbletune.constants.PlaylistSortType
import com.gumlaybeg.nimbletune.constants.PlaylistSortTypeKey
import com.gumlaybeg.nimbletune.constants.PlaylistViewTypeKey
import com.gumlaybeg.nimbletune.constants.ShowLikedAndDownloadedPlaylist
import com.gumlaybeg.nimbletune.db.entities.PlaylistEntity
import com.gumlaybeg.nimbletune.extensions.isSyncEnabled
import com.gumlaybeg.nimbletune.ui.component.AutoPlaylistGridItem
import com.gumlaybeg.nimbletune.ui.component.AutoPlaylistListItem
import com.gumlaybeg.nimbletune.ui.component.ChipsRow
import com.gumlaybeg.nimbletune.ui.component.CreatePlaylistDialog
import com.gumlaybeg.nimbletune.ui.component.EmptyPlaceholder
import com.gumlaybeg.nimbletune.ui.component.HideOnScrollFAB
import com.gumlaybeg.nimbletune.ui.component.LibraryPlaylistGridItem
import com.gumlaybeg.nimbletune.ui.component.LibraryPlaylistListItem
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.SortHeader
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioIconButton
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTheme
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import com.gumlaybeg.nimbletune.viewmodels.LibraryPlaylistsViewModel

@Composable
fun LibraryPlaylistsScreen(
    navController: NavController,
    viewModel: LibraryPlaylistsViewModel = hiltViewModel(),
    libraryFilterContent: @Composable() (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val coroutineScope = rememberCoroutineScope()
    val colors = GlasmioTheme.colors
    val cardBorder = BorderStroke(0.5.dp, colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f))

    var filter by rememberEnumPreference(PlaylistFilterKey, PlaylistFilter.LIBRARY)
    libraryFilterContent?.let { filter = PlaylistFilter.LIBRARY }

    var playlistViewType by rememberEnumPreference(PlaylistViewTypeKey, LibraryViewType.GRID)
    val libraryViewType by rememberEnumPreference(LibraryViewTypeKey, LibraryViewType.GRID)
    val viewType = if (libraryFilterContent != null) libraryViewType else playlistViewType

    val (sortType, onSortTypeChange) = rememberEnumPreference(PlaylistSortTypeKey, PlaylistSortType.CREATE_DATE)
    val (sortDescending, onSortDescendingChange) = rememberPreference(PlaylistSortDescendingKey, true)
    val (showLikedAndDownloadedPlaylist) = rememberPreference(ShowLikedAndDownloadedPlaylist, true)

    val playlists by viewModel.allPlaylists.collectAsState()
    val isSyncingRemotePlaylists by viewModel.isSyncingRemotePlaylists.collectAsState()

    val likedPlaylist = PlaylistEntity(id = "liked", name = stringResource(id = R.string.liked_songs))
    val downloadedPlaylist = PlaylistEntity(id = "downloaded", name = stringResource(id = R.string.downloaded_songs))

    val lazyListState = rememberLazyListState()
    val lazyGridState = rememberLazyGridState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val scrollToTop = backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

    var showCreatePlaylistDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { if (context.isSyncEnabled()) viewModel.syncPlaylists() }

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            when (viewType) {
                LibraryViewType.LIST -> lazyListState.animateScrollToItem(0)
                LibraryViewType.GRID -> lazyGridState.animateScrollToItem(0)
            }
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false }
        )
    }

    val filterContent = @Composable {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            ChipsRow(
                chips = listOf(
                    PlaylistFilter.LIBRARY to stringResource(R.string.filter_library),
                    PlaylistFilter.DOWNLOADED to stringResource(R.string.filter_downloaded)
                ),
                currentValue = filter,
                onValueUpdate = {
                    filter = it
                    if (context.isSyncEnabled()) {
                        if (it == PlaylistFilter.LIBRARY) viewModel.syncPlaylists()
                    }
                },
                isLoading = { itemFilter ->
                    itemFilter == PlaylistFilter.LIBRARY && isSyncingRemotePlaylists
                },
                modifier = Modifier.weight(1f)
            )

            Spacer(Modifier.width(6.dp))
            GlasmioIconButton(
                onClick = { playlistViewType = playlistViewType.toggle() },
                size = 38.dp,
            ) {
                Icon(
                    imageVector = when (playlistViewType) {
                        LibraryViewType.LIST -> Icons.AutoMirrored.Rounded.List
                        LibraryViewType.GRID -> Icons.Rounded.GridView
                    },
                    contentDescription = stringResource(R.string.playlists),
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }

    val headerContent = @Composable {
        val headerShape = RoundedCornerShape(16.dp)
        Surface(
            shape = headerShape,
            color = colors.elevatedBackground,
            border = cardBorder,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                SortHeader(
                    sortType = sortType,
                    sortDescending = sortDescending,
                    onSortTypeChange = onSortTypeChange,
                    onSortDescendingChange = onSortDescendingChange,
                    sortTypeText = { type ->
                        when (type) {
                            PlaylistSortType.CREATE_DATE -> R.string.sort_by_create_date
                            PlaylistSortType.NAME -> R.string.sort_by_name
                            PlaylistSortType.SONG_COUNT -> R.string.sort_by_song_count
                        }
                    }
                )

                Spacer(Modifier.weight(1f))

                playlists?.let { list ->
                    Text(
                        text = pluralStringResource(R.plurals.n_playlist, list.size, list.size),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = colors.secondaryContent,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
            }
        }
    }

    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()
    val prefixCount = if (showLikedAndDownloadedPlaylist) 2 else 0
    val totalListCount = prefixCount + (playlists?.size ?: 0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.groupedBackground)
    ) {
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
                        libraryFilterContent?.let { it() } ?: filterContent()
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
                            val likedShape = listItemShape(index = 0, total = totalListCount)
                            Surface(
                                shape = likedShape,
                                color = colors.elevatedBackground,
                                border = cardBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 1.5.dp)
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
                            val downloadedShape = listItemShape(index = 1, total = totalListCount)
                            Surface(
                                shape = downloadedShape,
                                color = colors.elevatedBackground,
                                border = cardBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 1.5.dp)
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

                    playlists?.let { list ->
                        if (list.isEmpty() && !showLikedAndDownloadedPlaylist) {
                            item {
                                val emptyShape = RoundedCornerShape(22.dp)
                                Surface(
                                    shape = emptyShape,
                                    color = colors.elevatedBackground,
                                    border = cardBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp)
                                        .animateItem()
                                ) {
                                    EmptyPlaceholder(
                                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                        text = stringResource(R.string.library_playlist_empty),
                                    )
                                }
                            }
                        }
                        itemsIndexed(
                            items = list,
                            key = { _, it -> it.id },
                            contentType = { _, _ -> CONTENT_TYPE_PLAYLIST }
                        ) { index, playlist ->
                            val rowShape = listItemShape(index = prefixCount + index, total = totalListCount)
                            Surface(
                                shape = rowShape,
                                color = colors.elevatedBackground,
                                border = cardBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 1.5.dp)
                                    .animateItem()
                            ) {
                                LibraryPlaylistListItem(
                                    navController = navController,
                                    menuState = menuState,
                                    coroutineScope = coroutineScope,
                                    playlist = playlist,
                                )
                            }
                        }
                    }
                }

                HideOnScrollFAB(
                    lazyListState = lazyListState,
                    icon = Icons.Rounded.Add,
                    onClick = {
                        showCreatePlaylistDialog = true
                    }
                )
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
                        libraryFilterContent?.let { it() } ?: filterContent()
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
                            val likedGridShape = RoundedCornerShape(18.dp)
                            Surface(
                                shape = likedGridShape,
                                color = colors.elevatedBackground,
                                border = cardBorder,
                                modifier = Modifier.animateItem()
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
                            val downloadedGridShape = RoundedCornerShape(18.dp)
                            Surface(
                                shape = downloadedGridShape,
                                color = colors.elevatedBackground,
                                border = cardBorder,
                                modifier = Modifier.animateItem()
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

                    playlists?.let { list ->
                        if (list.isEmpty() && !showLikedAndDownloadedPlaylist) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                val emptyShape = RoundedCornerShape(22.dp)
                                Surface(
                                    shape = emptyShape,
                                    color = colors.elevatedBackground,
                                    border = cardBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp)
                                        .animateItem()
                                ) {
                                    EmptyPlaceholder(
                                        icon = R.drawable.queue_music,
                                        text = stringResource(R.string.library_playlist_empty),
                                    )
                                }
                            }
                        }
                        items(
                            items = list,
                            key = { it.id },
                            contentType = { CONTENT_TYPE_PLAYLIST }
                        ) { playlist ->
                            val gridShape = RoundedCornerShape(18.dp)
                            Surface(
                                shape = gridShape,
                                color = colors.elevatedBackground,
                                border = cardBorder,
                                modifier = Modifier.animateItem()
                            ) {
                                LibraryPlaylistGridItem(
                                    navController = navController,
                                    menuState = menuState,
                                    coroutineScope = coroutineScope,
                                    playlist = playlist,
                                )
                            }
                        }
                    }
                }

                HideOnScrollFAB(
                    lazyListState = lazyGridState,
                    icon = Icons.Rounded.Add,
                    onClick = {
                        showCreatePlaylistDialog = true
                    }
                )
            }
        }
    }
}

