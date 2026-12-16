package com.gumlaybeg.nimbletune.ui.screens.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AppBarHeight
import com.gumlaybeg.nimbletune.constants.SearchFilterHeight
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.ui.component.ChipsRow
import com.gumlaybeg.nimbletune.ui.component.EmptyPlaceholder
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.NavigationTitle
import com.gumlaybeg.nimbletune.ui.component.SwipeToQueueBox
import com.gumlaybeg.nimbletune.ui.component.YouTubeListItem
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.menu.YouTubeAlbumMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeArtistMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubePlaylistMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeSongMenu
import com.gumlaybeg.nimbletune.viewmodels.OnlineSearchViewModel
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_ALBUM
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_ARTIST
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_COMMUNITY_PLAYLIST
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_FEATURED_PLAYLIST
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_SONG
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_VIDEO
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.YTItem
import kotlinx.coroutines.launch

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun OnlineSearchResult(
    navController: NavController,
    viewModel: OnlineSearchViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val fresnelColors = FresnelTheme.colors

    val searchFilter by viewModel.filter.collectAsState()
    val searchSummary = viewModel.summaryPage
    val itemsPage by remember(searchFilter) {
        derivedStateOf {
            searchFilter?.value?.let {
                viewModel.viewStateMap[it]
            }
        }
    }

    LaunchedEffect(lazyListState) {
        snapshotFlow {
            lazyListState.layoutInfo.visibleItemsInfo.any { it.key == "loading" }
        }.collect { shouldLoadMore ->
            if (!shouldLoadMore) return@collect
            viewModel.loadMore()
        }
    }

    val ytItemContent: @Composable LazyItemScope.(YTItem, List<YTItem>, Int, Int) -> Unit =
        { item: YTItem, collection: List<YTItem>, index: Int, total: Int ->
            val isFirst = index == 0
            val isLast = index == total - 1
            val rowShape = RoundedCornerShape(
                topStart = if (isFirst) 18.dp else 0.dp,
                topEnd = if (isFirst) 18.dp else 0.dp,
                bottomStart = if (isLast) 18.dp else 0.dp,
                bottomEnd = if (isLast) 18.dp else 0.dp,
            )
            val content: @Composable () -> Unit = {
                Surface(
                    shape = rowShape,
                    color = fresnelColors.elevatedBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        YouTubeListItem(
                            item = item,
                            isActive = when (item) {
                                is SongItem -> mediaMetadata?.id == item.id
                                is AlbumItem -> mediaMetadata?.album?.id == item.id
                                else -> false
                            },
                            isPlaying = isPlaying,
                            trailingContent = {
                                if (!item.isPremiumLocked) {
                                    IconButton(
                                        onClick = {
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
                                    ) {
                                        Icon(
                                            Icons.Rounded.MoreVert,
                                            contentDescription = stringResource(R.string.more_options)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .combinedClickable(
                                    enabled = !item.isPremiumLocked,
                                    onClick = {
                                        if (item.isPremiumLocked) return@combinedClickable
                                        when (item) {
                                            is SongItem -> {
                                                if (item.id == mediaMetadata?.id) {
                                                    playerConnection.player.togglePlayPause()
                                                } else {
                                                    val songSuggestions = collection
                                                        .filterIsInstance<SongItem>()
                                                        .filterNot { it.isPremiumLocked }
                                                    if (songSuggestions.isNotEmpty()) {
                                                        playerConnection.playQueue(
                                                            ListQueue(
                                                                title = "${context.getString(R.string.queue_searched_songs_ot)} ${viewModel.query}",
                                                                items = songSuggestions.map { it.toMediaMetadata() },
                                                                startIndex = songSuggestions.indexOf(item).coerceAtLeast(0)
                                                            ),
                                                            replace = true,
                                                        )
                                                    }
                                                }
                                            }

                                            is AlbumItem -> navController.navigate("album/${item.id}")
                                            is ArtistItem -> navController.navigate("artist/${item.id}")
                                            is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                                        }
                                    },
                                    onLongClick = {
                                        if (item.isPremiumLocked) return@combinedClickable
                                        menuState.show {
                                            when (item) {
                                                is SongItem -> YouTubeSongMenu(
                                                    song = item,
                                                    navController = navController,
                                                    onDismiss = menuState::dismiss
                                                )

                                                else -> {}
                                            }
                                        }
                                    }
                                )
                                .animateItem()
                        )
                        if (!isLast) {
                            FresnelHairlineDivider(insetStart = 72.dp)
                        }
                    }
                }
            }

            if (item !is SongItem) content()
            else SwipeToQueueBox(
                item = item.toMediaItem(),
                content = { content() },
                snackbarHostState = snackbarHostState,
                enabled = !item.isPremiumLocked
            )
        }

    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(fresnelColors.groupedBackground)
    ) {
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = awareInsets.calculateTopPadding() + SearchFilterHeight + 12.dp,
                bottom = awareInsets.calculateBottomPadding() + 24.dp,
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            if (searchFilter == null) {
                searchSummary?.summaries?.forEach { summary ->
                    if (summary.items.isNotEmpty()) {
                        item {
                            NavigationTitle(summary.title)
                        }

                        itemsIndexed(
                            items = summary.items,
                            key = { _, item -> "${summary.title}/${item.id}" }
                        ) { index, item ->
                            ytItemContent(item, summary.items, index, summary.items.size)
                        }
                    }
                }

                if (searchSummary != null && (searchSummary.summaries.isEmpty() || searchSummary.summaries.all { it.items.isEmpty() })) {
                    item {
                        val cardShape = RoundedCornerShape(20.dp)
                        Surface(
                            shape = cardShape,
                            color = fresnelColors.elevatedBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                                .animateItem()
                                .border(0.5.dp, fresnelColors.separator.copy(alpha = 0.5f), cardShape)
                        ) {
                            EmptyPlaceholder(
                                icon = Icons.Rounded.Search,
                                text = stringResource(R.string.no_results_found),
                            )
                        }
                    }
                }

                if (viewModel.isSummaryError) {
                    item {
                        val cardShape = RoundedCornerShape(20.dp)
                        Surface(
                            shape = cardShape,
                            color = fresnelColors.elevatedBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                                .animateItem()
                                .border(0.5.dp, fresnelColors.separator.copy(alpha = 0.5f), cardShape)
                        ) {
                            EmptyPlaceholder(
                                icon = Icons.Rounded.Search,
                                text = stringResource(R.string.error_no_internet),
                            )
                        }
                    }
                }
            } else {
                val results = itemsPage?.items.orEmpty()
                itemsIndexed(
                    items = results,
                    key = { _, item -> item.id }
                ) { index, item ->
                    ytItemContent(item, results, index, results.size)
                }

                if (itemsPage?.continuation != null) {
                    item(key = "loading") {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                        ) {
                            ContainedLoadingIndicator(modifier = Modifier.size(44.dp))
                        }
                    }
                }

                if (itemsPage?.items?.isEmpty() == true) {
                    item {
                        val cardShape = RoundedCornerShape(20.dp)
                        Surface(
                            shape = cardShape,
                            color = fresnelColors.elevatedBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                                .animateItem()
                                .border(0.5.dp, fresnelColors.separator.copy(alpha = 0.5f), cardShape)
                        ) {
                            EmptyPlaceholder(
                                icon = Icons.Rounded.Search,
                                text = stringResource(R.string.no_results_found),
                            )
                        }
                    }
                }
            }

            val showSummaryShimmer = searchFilter == null && searchSummary == null && viewModel.isSummaryLoading && !viewModel.isSummaryError
            val showFilterShimmer = searchFilter != null && itemsPage == null
            if (showSummaryShimmer || showFilterShimmer) {
                item {
                    val cardShape = RoundedCornerShape(20.dp)
                    Surface(
                        shape = cardShape,
                        color = fresnelColors.elevatedBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .border(0.5.dp, fresnelColors.separator.copy(alpha = 0.5f), cardShape)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp, horizontal = 24.dp)
                        ) {
                            ContainedLoadingIndicator(modifier = Modifier.size(48.dp))
                            Text(
                                text = stringResource(R.string.please_wait),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = fresnelColors.secondaryContent
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .align(Alignment.BottomCenter)
        )

        ChipsRow(
            chips = listOf(
                null to stringResource(R.string.filter_all),
                FILTER_SONG to stringResource(R.string.filter_songs),
                FILTER_VIDEO to stringResource(R.string.filter_videos),
                FILTER_ALBUM to stringResource(R.string.filter_albums),
                FILTER_ARTIST to stringResource(R.string.filter_artists),
                FILTER_COMMUNITY_PLAYLIST to stringResource(R.string.filter_community_playlists),
                FILTER_FEATURED_PLAYLIST to stringResource(R.string.filter_featured_playlists)
            ),
            currentValue = searchFilter,
            onValueUpdate = {
                if (viewModel.filter.value != it) {
                    viewModel.filter.value = it
                }
                coroutineScope.launch {
                    lazyListState.animateScrollToItem(0)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
                .padding(top = AppBarHeight + 6.dp)
        )
    }
}
