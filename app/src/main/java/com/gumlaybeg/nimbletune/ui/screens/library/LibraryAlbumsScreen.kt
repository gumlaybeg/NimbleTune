package com.gumlaybeg.nimbletune.ui.screens.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AlbumFilter
import com.gumlaybeg.nimbletune.constants.AlbumFilterKey
import com.gumlaybeg.nimbletune.constants.AlbumSortDescendingKey
import com.gumlaybeg.nimbletune.constants.AlbumSortType
import com.gumlaybeg.nimbletune.constants.AlbumSortTypeKey
import com.gumlaybeg.nimbletune.constants.AlbumViewTypeKey
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_ALBUM
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_HEADER
import com.gumlaybeg.nimbletune.constants.GridThumbnailHeight
import com.gumlaybeg.nimbletune.constants.LibraryViewType
import com.gumlaybeg.nimbletune.constants.LibraryViewTypeKey
import com.gumlaybeg.nimbletune.extensions.isSyncEnabled
import com.gumlaybeg.nimbletune.ui.component.ChipsRow
import com.gumlaybeg.nimbletune.ui.component.EmptyPlaceholder
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LibraryAlbumGridItem
import com.gumlaybeg.nimbletune.ui.component.LibraryAlbumListItem
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.SortHeader
import com.gumlaybeg.nimbletune.ui.component.glassContainerColor
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.liquidGlassRim
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.component.pointerGlassLiftSquash
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import com.gumlaybeg.nimbletune.viewmodels.LibraryAlbumsViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryAlbumsScreen(
    navController: NavController,
    viewModel: LibraryAlbumsViewModel = hiltViewModel(),
    libraryFilterContent: @Composable() (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val coroutineScope = rememberCoroutineScope()

    var filter by rememberEnumPreference(AlbumFilterKey, AlbumFilter.LIKED)
    libraryFilterContent?.let { filter = AlbumFilter.LIKED }

    var albumViewType by rememberEnumPreference(AlbumViewTypeKey, LibraryViewType.GRID)
    val libraryViewType by rememberEnumPreference(LibraryViewTypeKey, LibraryViewType.GRID)
    val viewType = if (libraryFilterContent != null) libraryViewType else albumViewType

    val (sortType, onSortTypeChange) = rememberEnumPreference(AlbumSortTypeKey, AlbumSortType.CREATE_DATE)
    val (sortDescending, onSortDescendingChange) = rememberPreference(AlbumSortDescendingKey, true)

    val albums by viewModel.allAlbums.collectAsState()
    val isSyncingLibraryAlbums by viewModel.isSyncingRemoteAlbums.collectAsState()

    val lazyListState = rememberLazyListState()
    val lazyGridState = rememberLazyGridState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val scrollToTop = backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

    LaunchedEffect(Unit) { if (context.isSyncEnabled()) viewModel.syncAlbums() }

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            when (viewType) {
                LibraryViewType.LIST -> lazyListState.animateScrollToItem(0)
                LibraryViewType.GRID -> lazyGridState.animateScrollToItem(0)
            }
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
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
                ChipsRow(
                    chips = listOf(
                        AlbumFilter.LIKED to stringResource(R.string.filter_liked),
                        AlbumFilter.LIBRARY to stringResource(R.string.filter_library),
                        AlbumFilter.DOWNLOADED to stringResource(R.string.filter_downloaded)
                    ),
                    currentValue = filter,
                    onValueUpdate = {
                        filter = it
                        if (context.isSyncEnabled()) {
                            if (it == AlbumFilter.LIBRARY) viewModel.syncAlbums()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    isLoading = { itemFilter -> itemFilter == AlbumFilter.LIBRARY && isSyncingLibraryAlbums }
                )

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
                            albumViewType = albumViewType.toggle()
                        },
                    ) {
                        Icon(
                            imageVector = when (albumViewType) {
                                LibraryViewType.LIST -> Icons.AutoMirrored.Rounded.List
                                LibraryViewType.GRID -> Icons.Rounded.GridView
                            },
                            contentDescription = stringResource(R.string.albums)
                        )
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
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                SortHeader(
                    sortType = sortType,
                    sortDescending = sortDescending,
                    onSortTypeChange = onSortTypeChange,
                    onSortDescendingChange = onSortDescendingChange,
                    sortTypeText = { type ->
                        when (type) {
                            AlbumSortType.CREATE_DATE -> R.string.sort_by_create_date
                            AlbumSortType.NAME -> R.string.sort_by_name
                            AlbumSortType.ARTIST -> R.string.sort_by_artist
                            AlbumSortType.YEAR -> R.string.sort_by_year
                            AlbumSortType.SONG_COUNT -> R.string.sort_by_song_count
                            AlbumSortType.LENGTH -> R.string.sort_by_length
                            AlbumSortType.PLAY_TIME -> R.string.sort_by_play_time
                        }
                    }
                )

                Spacer(Modifier.weight(1f))

                albums?.let { list ->
                    Surface(
                        shape = CircleShape,
                        color = glassContainerColor(MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.liquidGlassRim(CircleShape)
                    ) {
                        Text(
                            text = pluralStringResource(R.plurals.n_album, list.size, list.size),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }

    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (viewType) {
            LibraryViewType.LIST ->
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

                    albums?.let { list ->
                        if (list.isEmpty()) {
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
                                        icon = Icons.Rounded.Album,
                                        text = stringResource(R.string.library_album_empty),
                                    )
                                }
                            }
                        }
                        itemsIndexed(
                            items = list,
                            key = { _, it -> it.id },
                            contentType = { _, _ -> CONTENT_TYPE_ALBUM }
                        ) { index, album ->
                            val rowShape = listItemShape(index = index, total = list.size)
                            Surface(
                                shape = rowShape,
                                color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 1.5.dp)
                                    .interactiveGlassSurface(shape = rowShape)
                                    .animateItem()
                            ) {
                                LibraryAlbumListItem(
                                    navController = navController,
                                    menuState = menuState,
                                    album = album,
                                    isActive = album.id == mediaMetadata?.album?.id,
                                    isPlaying = isPlaying,
                                )
                            }
                        }
                    }
                }

            LibraryViewType.GRID ->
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

                    albums?.let { list ->
                        if (list.isEmpty()) {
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
                                        icon = Icons.Rounded.Album,
                                        text = stringResource(R.string.library_album_empty),
                                    )
                                }
                            }
                        }
                        items(
                            items = list,
                            key = { it.id },
                            contentType = { CONTENT_TYPE_ALBUM }
                        ) { album ->
                            val gridShape = RoundedCornerShape(22.dp)
                            Surface(
                                shape = gridShape,
                                color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier
                                    .interactiveGlassSurface(shape = gridShape)
                                    .animateItem()
                            ) {
                                LibraryAlbumGridItem(
                                    navController = navController,
                                    menuState = menuState,
                                    coroutineScope = coroutineScope,
                                    album = album,
                                    isActive = album.id == mediaMetadata?.album?.id,
                                    isPlaying = isPlaying,
                                )
                            }
                        }
                    }
                }
        }
    }
}

