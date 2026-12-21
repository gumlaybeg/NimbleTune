@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.gumlaybeg.nimbletune.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButtonSize
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelCascadingMenu
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelEmphasis
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelIconButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelMenuItem
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTopBar
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.utils.AppleMusicTrendingService
import com.gumlaybeg.nimbletune.utils.AppleNewReleaseItem
import com.gumlaybeg.nimbletune.utils.AppleTrendingArtist
import com.gumlaybeg.nimbletune.utils.AppleTrendingSong
import com.gumlaybeg.nimbletune.utils.TrendingDataSource
import com.gumlaybeg.nimbletune.viewmodels.TrendingTab
import com.gumlaybeg.nimbletune.viewmodels.TrendingViewModel

private val ArtworkSize = 54.dp
private val RankColumnWidth = 28.dp
private val RowHorizontalPadding = 16.dp
private val DividerInsetStart = RowHorizontalPadding + ArtworkSize + 8.dp + RankColumnWidth + 8.dp

@Suppress("UNUSED_PARAMETER")
@Composable
fun TrendingScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: TrendingViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current
    val selectedCountry by viewModel.selectedCountry.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val selectedGenre by viewModel.selectedGenre.collectAsState()
    val trendingData by viewModel.trendingData.collectAsState()
    val newReleases by viewModel.newReleases.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()
    val canLoadMore by viewModel.canLoadMore.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val resolvingItemId by viewModel.resolvingItemId.collectAsState()
    val isResolvingChartQueue by viewModel.isResolvingChartQueue.collectAsState()

    var showGenreMenu by remember { mutableStateOf(false) }
    var showCountryMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var countryAnchorBounds by remember { mutableStateOf<Rect?>(null) }
    var moreAnchorBounds by remember { mutableStateOf<Rect?>(null) }

    val availableGenres = remember(trendingData, selectedTab) {
        val raw = if (selectedTab == TrendingTab.SONGS) {
            trendingData?.songs.orEmpty().flatMap { it.genres }
        } else {
            trendingData?.artists.orEmpty().flatMap { it.genres }
        }
        raw.map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("Music", ignoreCase = true) }
            .distinctBy { it.lowercase() }
            .sorted()
    }

    val filteredSongs = remember(trendingData, selectedGenre) {
        val songs = trendingData?.songs.orEmpty()
        val genre = selectedGenre
        if (genre.isNullOrBlank()) songs
        else songs.filter { song -> song.genres.any { it.equals(genre, ignoreCase = true) } }
    }

    val filteredArtists = remember(trendingData, selectedGenre) {
        val artists = trendingData?.artists.orEmpty()
        val genre = selectedGenre
        if (genre.isNullOrBlank()) artists
        else artists.filter { artist -> artist.genres.any { it.equals(genre, ignoreCase = true) } }
    }

    val countryName = remember(selectedCountry) {
        AppleMusicTrendingService.supportedCountries
            .find { it.code == selectedCountry }?.label ?: selectedCountry.uppercase()
    }

    val fresnelColors = FresnelTheme.colors
    val lazyListState = rememberLazyListState()
    var hasScrolledPastTop by remember { mutableStateOf(false) }
    LaunchedEffect(
        lazyListState.isScrollInProgress,
        lazyListState.firstVisibleItemIndex,
        lazyListState.firstVisibleItemScrollOffset,
    ) {
        if (lazyListState.isScrollInProgress &&
            (lazyListState.firstVisibleItemIndex > 0 || lazyListState.firstVisibleItemScrollOffset > 48)
        ) {
            hasScrolledPastTop = true
        }
    }
    LaunchedEffect(newReleases.size) {
        if (newReleases.isNotEmpty() && !hasScrolledPastTop) {
            lazyListState.scrollToItem(0)
        }
    }
    val headerTitle = if (selectedTab == TrendingTab.SONGS) {
        stringResource(R.string.trending_top_songs)
    } else {
        stringResource(R.string.trending_top_artists)
    }

    val titleAlpha by remember {
        derivedStateOf {
            when {
                lazyListState.firstVisibleItemIndex > 0 -> 1f
                lazyListState.firstVisibleItemScrollOffset > 56 -> 1f
                else -> (lazyListState.firstVisibleItemScrollOffset / 56f).coerceIn(0f, 1f)
            }
        }
    }

    val pullToRefreshState = rememberPullToRefreshState()
    val statusBarTop = WindowInsets.systemBars.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding()
    val awarePadding = LocalPlayerAwareWindowInsets.current.asPaddingValues()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(fresnelColors.groupedBackground),
    ) {
        PullToRefreshBox(
            state = pullToRefreshState,
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refresh,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullToRefreshState,
                    isRefreshing = isRefreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = statusBarTop + 58.dp),
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                    ),
                ),
        ) {
            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(
                    top = statusBarTop + 56.dp,
                    bottom = awarePadding.calculateBottomPadding() + 28.dp,
                ),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (newReleases.isNotEmpty()) {
                    item(key = "apple_new_releases_section") {
                        AppleMusicNewSection(
                            items = newReleases,
                            resolvingItemId = resolvingItemId,
                            onItemClick = { item -> viewModel.openNewRelease(item, navController) },
                        )
                    }
                }

                item(key = "apple_top_charts_header") {
                    AppleTopChartsHeaderRow(
                        title = headerTitle,
                        selectedGenre = selectedGenre,
                        availableGenres = availableGenres,
                        showGenreMenu = showGenreMenu,
                        onOpenGenreMenu = { showGenreMenu = true },
                        onDismissGenreMenu = { showGenreMenu = false },
                        onSelectGenre = { genre ->
                            showGenreMenu = false
                            viewModel.selectGenre(genre)
                        },
                    )
                }

                if (isLoading && trendingData == null) {
                    item(key = "trending_loading") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 84.dp, horizontal = 24.dp),
                        ) {
                            ContainedLoadingIndicator(modifier = Modifier.size(48.dp))
                            Text(
                                text = stringResource(R.string.trending_apple_music_subtitle),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = fresnelColors.content,
                            )
                            Text(
                                text = countryName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = fresnelColors.secondaryContent,
                            )
                        }
                    }
                } else if (errorMessage != null && trendingData == null) {
                    item(key = "trending_error") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 72.dp, horizontal = 24.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(fresnelColors.destructive.copy(alpha = 0.14f)),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.solar_trending_up),
                                    contentDescription = null,
                                    tint = fresnelColors.destructive,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.trending_load_error),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = fresnelColors.content,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = fresnelColors.secondaryContent,
                                textAlign = TextAlign.Center,
                            )
                            FresnelButton(
                                onClick = viewModel::refresh,
                                emphasis = FresnelEmphasis.Prominent,
                                size = FresnelButtonSize.Medium,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.solar_refresh),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }
                } else if (selectedTab == TrendingTab.SONGS) {
                    itemsIndexed(
                        items = filteredSongs,
                        key = { index, song -> "song_${index}_${song.id}" },
                    ) { index, song ->
                        val displayRank = if (selectedGenre == null) song.rank else index + 1
                        AppleMusicSongChartRow(
                            song = song,
                            displayRank = displayRank,
                            isResolving = resolvingItemId == song.id,
                            onPlay = {
                                playerConnection?.let { viewModel.playTrendingSong(song, it) }
                            },
                            onPlayNext = {
                                playerConnection?.let {
                                    viewModel.enqueueTrendingSong(song, it, playNext = true)
                                }
                            },
                            onAddToQueue = {
                                playerConnection?.let {
                                    viewModel.enqueueTrendingSong(song, it, playNext = false)
                                }
                            },
                            onViewArtist = {
                                viewModel.openArtistByName(song.artistName, navController)
                            },
                            onShare = {
                                val shareText = buildString {
                                    append("${song.title} — ${song.artistName}")
                                    song.appleUrl?.takeIf { it.isNotBlank() }?.let {
                                        append("\n")
                                        append(it)
                                    }
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, song.title))
                            },
                        )
                        if (index < filteredSongs.lastIndex) {
                            FresnelHairlineDivider(insetStart = DividerInsetStart)
                        }
                    }
                } else {
                    itemsIndexed(
                        items = filteredArtists,
                        key = { index, artist -> "artist_${index}_${artist.id}" },
                    ) { index, artist ->
                        val displayRank = if (selectedGenre == null) artist.rank else index + 1
                        AppleMusicArtistChartRow(
                            artist = artist,
                            displayRank = displayRank,
                            isResolving = resolvingItemId == "artist_${artist.id}",
                            onClick = { viewModel.openTrendingArtist(artist, navController) },
                            onShare = {
                                val shareText = buildString {
                                    append(artist.name)
                                    artist.appleUrl?.takeIf { it.isNotBlank() }?.let {
                                        append("\n")
                                        append(it)
                                    }
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, artist.name))
                            },
                        )
                        if (index < filteredArtists.lastIndex) {
                            FresnelHairlineDivider(insetStart = DividerInsetStart)
                        }
                    }
                }

                trendingData?.let { data ->
                    if (canLoadMore && errorMessage == null) {
                        item(key = "trending_load_more") {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 18.dp, bottom = 6.dp, start = 16.dp, end = 16.dp),
                            ) {
                                FresnelButton(
                                    onClick = viewModel::loadMore,
                                    enabled = !isLoadingMore,
                                    emphasis = FresnelEmphasis.Regular,
                                    size = FresnelButtonSize.Medium,
                                    modifier = Modifier.testTag("trending_load_more"),
                                ) {
                                    if (isLoadingMore) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = fresnelColors.accent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Text(text = stringResource(R.string.trending_load_more))
                                }
                            }
                        }
                    }

                    item(key = "trending_source_attribution") {
                        val attributionRes = when (data.source) {
                            TrendingDataSource.APPLE_MUSIC -> R.string.trending_data_from_apple_music
                            TrendingDataSource.ITUNES -> R.string.trending_data_from_itunes
                        }
                        Text(
                            text = stringResource(attributionRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = fresnelColors.secondaryContent.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp, bottom = 8.dp, start = 16.dp, end = 16.dp),
                        )
                    }
                }
            }
        }

        FresnelTopBar(
            onBack = navController::navigateUp,
            onBackLongClick = navController::backToMain,
            title = headerTitle,
            titleAlpha = titleAlpha,
            trailingContent = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        FresnelIconButton(
                            onClick = { showCountryMenu = true },
                            size = 40.dp,
                            modifier = Modifier
                                .onGloballyPositioned { countryAnchorBounds = it.boundsInWindow() }
                                .testTag("trending_country_selector"),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.solar_globe),
                                contentDescription = stringResource(R.string.trending_region),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (showCountryMenu) {
                            FresnelCascadingMenu(
                                anchorBounds = countryAnchorBounds,
                                title = stringResource(R.string.trending_region),
                                onDismiss = { showCountryMenu = false },
                                items = AppleMusicTrendingService.supportedCountries.map { option ->
                                    FresnelMenuItem(
                                        id = option.code,
                                        title = "${option.label} (${option.code.uppercase()})",
                                        isSelected = option.code == selectedCountry,
                                        onClick = {
                                            showCountryMenu = false
                                            viewModel.selectCountry(option.code)
                                        },
                                    )
                                },
                            )
                        }
                    }

                    Box {
                        FresnelIconButton(
                            onClick = { showMoreMenu = true },
                            size = 40.dp,
                            modifier = Modifier
                                .onGloballyPositioned { moreAnchorBounds = it.boundsInWindow() }
                                .testTag("trending_more_menu"),
                        ) {
                            if (isResolvingChartQueue) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = fresnelColors.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.solar_more_horiz),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (showMoreMenu) {
                            FresnelCascadingMenu(
                                anchorBounds = moreAnchorBounds,
                                title = countryName,
                                onDismiss = { showMoreMenu = false },
                                items = buildList {
                                    add(
                                        FresnelMenuItem(
                                            id = "tab_songs",
                                            title = stringResource(R.string.trending_top_songs),
                                            iconRes = R.drawable.music_note_2_linear,
                                            isSelected = selectedTab == TrendingTab.SONGS,
                                            onClick = {
                                                showMoreMenu = false
                                                viewModel.selectTab(TrendingTab.SONGS)
                                            },
                                        ),
                                    )
                                    add(
                                        FresnelMenuItem(
                                            id = "tab_artists",
                                            title = stringResource(R.string.trending_top_artists),
                                            iconRes = R.drawable.user_rounded_linear,
                                            isSelected = selectedTab == TrendingTab.ARTISTS,
                                            onClick = {
                                                showMoreMenu = false
                                                viewModel.selectTab(TrendingTab.ARTISTS)
                                            },
                                        ),
                                    )
                                    if (playerConnection != null && trendingData?.songs?.isNotEmpty() == true) {
                                        add(
                                            FresnelMenuItem(
                                                id = "play_all",
                                                title = stringResource(R.string.trending_play_all),
                                                iconRes = R.drawable.solar_playlist_play,
                                                isDividerBefore = true,
                                                onClick = {
                                                    showMoreMenu = false
                                                    playerConnection.let { viewModel.playTopChartsQueue(it) }
                                                },
                                            ),
                                        )
                                    }
                                    add(
                                        FresnelMenuItem(
                                            id = "refresh",
                                            title = stringResource(R.string.retry),
                                            iconRes = R.drawable.solar_refresh,
                                            isDividerBefore = playerConnection == null || trendingData?.songs.isNullOrEmpty(),
                                            onClick = {
                                                showMoreMenu = false
                                                viewModel.refresh()
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun AppleTopChartsHeaderRow(
    title: String,
    selectedGenre: String?,
    availableGenres: List<String>,
    showGenreMenu: Boolean,
    onOpenGenreMenu: () -> Unit,
    onDismissGenreMenu: () -> Unit,
    onSelectGenre: (String?) -> Unit,
) {
    val colors = FresnelTheme.colors
    val allGenresLabel = stringResource(R.string.trending_all_genres)
    var genreAnchorBounds by remember { mutableStateOf<Rect?>(null) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RowHorizontalPadding, vertical = 10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
            ),
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .onGloballyPositioned { genreAnchorBounds = it.boundsInWindow() }
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = availableGenres.isNotEmpty(), onClick = onOpenGenreMenu)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("trending_genre_selector"),
            ) {
                Text(
                    text = selectedGenre ?: allGenresLabel,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    painter = painterResource(R.drawable.solar_chevron_down),
                    contentDescription = null,
                    tint = colors.content,
                    modifier = Modifier.size(16.dp),
                )
            }

            if (showGenreMenu) {
                FresnelCascadingMenu(
                    anchorBounds = genreAnchorBounds,
                    title = allGenresLabel,
                    onDismiss = onDismissGenreMenu,
                    items = buildList {
                        add(
                            FresnelMenuItem(
                                id = "genre_all",
                                title = allGenresLabel,
                                isSelected = selectedGenre == null,
                                onClick = { onSelectGenre(null) },
                            ),
                        )
                        availableGenres.forEach { genre ->
                            add(
                                FresnelMenuItem(
                                    id = "genre_${genre.lowercase()}",
                                    title = genre,
                                    isSelected = selectedGenre.equals(genre, ignoreCase = true),
                                    onClick = { onSelectGenre(genre) },
                                ),
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun AppleMusicSongChartRow(
    song: AppleTrendingSong,
    displayRank: Int,
    isResolving: Boolean,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onViewArtist: () -> Unit,
    onShare: () -> Unit,
) {
    val colors = FresnelTheme.colors
    var showRowMenu by remember { mutableStateOf(false) }
    var menuAnchorBounds by remember { mutableStateOf<Rect?>(null) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isResolving, onClick = onPlay)
            .padding(horizontal = RowHorizontalPadding, vertical = 9.dp)
            .testTag("trending_song_item_$displayRank"),
    ) {
        Box(
            modifier = Modifier
                .size(ArtworkSize)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.systemGray5)
                .border(0.5.dp, colors.separator.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = song.artworkUrl,
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                placeholder = painterResource(R.drawable.music_note_2_linear),
                error = painterResource(R.drawable.music_note_2_linear),
                modifier = Modifier.fillMaxSize(),
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        AppleChartRankText(rank = displayRank)

        Spacer(modifier = Modifier.width(8.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 19.sp,
                    ),
                    color = colors.content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (song.isExplicit) {
                    ExplicitBadge()
                }
            }
            Text(
                text = song.artistName,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                ),
                color = colors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .onGloballyPositioned { menuAnchorBounds = it.boundsInWindow() }
                    .clickable(enabled = !isResolving) { showRowMenu = true },
            ) {
                if (isResolving) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = colors.accent,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.solar_more_horiz),
                        contentDescription = null,
                        tint = colors.content.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (showRowMenu) {
                FresnelCascadingMenu(
                    anchorBounds = menuAnchorBounds,
                    title = song.title,
                    onDismiss = { showRowMenu = false },
                    items = listOf(
                        FresnelMenuItem(
                            id = "play_${song.id}",
                            title = stringResource(R.string.play),
                            iconRes = R.drawable.solar_play,
                            onClick = {
                                showRowMenu = false
                                onPlay()
                            },
                        ),
                        FresnelMenuItem(
                            id = "next_${song.id}",
                            title = stringResource(R.string.play_next),
                            iconRes = R.drawable.solar_playlist_play,
                            onClick = {
                                showRowMenu = false
                                onPlayNext()
                            },
                        ),
                        FresnelMenuItem(
                            id = "queue_${song.id}",
                            title = stringResource(R.string.add_to_queue),
                            iconRes = R.drawable.solar_playlist_add,
                            onClick = {
                                showRowMenu = false
                                onAddToQueue()
                            },
                        ),
                        FresnelMenuItem(
                            id = "artist_${song.id}",
                            title = stringResource(R.string.view_artist),
                            iconRes = R.drawable.user_rounded_linear,
                            isDividerBefore = true,
                            onClick = {
                                showRowMenu = false
                                onViewArtist()
                            },
                        ),
                        FresnelMenuItem(
                            id = "share_${song.id}",
                            title = stringResource(R.string.share),
                            iconRes = R.drawable.solar_share,
                            onClick = {
                                showRowMenu = false
                                onShare()
                            },
                        ),
                    ),
                )
            }
        }
    }
}

@Composable
private fun AppleMusicArtistChartRow(
    artist: AppleTrendingArtist,
    displayRank: Int,
    isResolving: Boolean,
    onClick: () -> Unit,
    onShare: () -> Unit,
) {
    val colors = FresnelTheme.colors
    var showRowMenu by remember { mutableStateOf(false) }
    var menuAnchorBounds by remember { mutableStateOf<Rect?>(null) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isResolving, onClick = onClick)
            .padding(horizontal = RowHorizontalPadding, vertical = 9.dp)
            .testTag("trending_artist_item_$displayRank"),
    ) {
        Box(
            modifier = Modifier
                .size(ArtworkSize)
                .clip(CircleShape)
                .background(colors.systemGray5)
                .border(0.5.dp, colors.separator.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = artist.artworkUrl,
                contentDescription = artist.name,
                contentScale = ContentScale.Crop,
                placeholder = painterResource(R.drawable.user_rounded_linear),
                error = painterResource(R.drawable.user_rounded_linear),
                modifier = Modifier.fillMaxSize(),
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        AppleChartRankText(rank = displayRank)

        Spacer(modifier = Modifier.width(8.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = artist.name,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = colors.content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = artist.topTitle?.takeIf { it.isNotBlank() }
                ?: artist.genres.firstOrNull()?.takeIf { it.isNotBlank() }
                ?: if (artist.chartCount > 0) "${artist.chartCount} songs · Best #${artist.bestChartRank}" else ""
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                    ),
                    color = colors.secondaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .onGloballyPositioned { menuAnchorBounds = it.boundsInWindow() }
                    .clickable(enabled = !isResolving) { showRowMenu = true },
            ) {
                if (isResolving) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = colors.accent,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.solar_more_horiz),
                        contentDescription = null,
                        tint = colors.content.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (showRowMenu) {
                FresnelCascadingMenu(
                    anchorBounds = menuAnchorBounds,
                    title = artist.name,
                    onDismiss = { showRowMenu = false },
                    items = listOf(
                        FresnelMenuItem(
                            id = "open_artist_${artist.id}",
                            title = stringResource(R.string.view_artist),
                            iconRes = R.drawable.user_rounded_linear,
                            onClick = {
                                showRowMenu = false
                                onClick()
                            },
                        ),
                        FresnelMenuItem(
                            id = "share_artist_${artist.id}",
                            title = stringResource(R.string.share),
                            iconRes = R.drawable.solar_share,
                            onClick = {
                                showRowMenu = false
                                onShare()
                            },
                        ),
                    ),
                )
            }
        }
    }
}

@Composable
private fun AppleChartRankText(rank: Int) {
    val colors = FresnelTheme.colors
    Text(
        text = rank.toString(),
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
        ),
        color = colors.content,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(RankColumnWidth),
    )
}

@Composable
private fun ExplicitBadge() {
    val colors = FresnelTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(14.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(colors.secondaryContent.copy(alpha = 0.24f)),
    ) {
        Text(
            text = "E",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 10.sp,
            ),
            color = colors.secondaryContent,
        )
    }
}

@Composable
private fun AppleMusicNewSection(
    items: List<AppleNewReleaseItem>,
    resolvingItemId: String?,
    onItemClick: (AppleNewReleaseItem) -> Unit,
) {
    val colors = FresnelTheme.colors
    val rowState = rememberLazyListState()
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = rowState)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 18.dp),
    ) {
        Text(
            text = stringResource(R.string.trending_new_title),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 30.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
            ),
            color = colors.content,
            modifier = Modifier.padding(horizontal = RowHorizontalPadding, vertical = 6.dp),
        )

        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(
            state = rowState,
            flingBehavior = snapBehavior,
            contentPadding = PaddingValues(horizontal = RowHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(
                items = items,
                key = { item -> "new_release_${item.id}" },
            ) { item ->
                AppleNewReleaseCard(
                    item = item,
                    isResolving = resolvingItemId == "new_${item.id}",
                    onClick = { onItemClick(item) },
                )
            }
        }
    }
}

@Composable
private fun AppleNewReleaseCard(
    item: AppleNewReleaseItem,
    isResolving: Boolean,
    onClick: () -> Unit,
) {
    val colors = FresnelTheme.colors
    val cardShape = RoundedCornerShape(14.dp)
    val thumbShape = RoundedCornerShape(10.dp)

    Column(
        modifier = Modifier
            .width(304.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !isResolving,
                onClick = onClick,
            )
            .padding(vertical = 2.dp),
    ) {
        Text(
            text = item.eyebrow,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.45.sp,
            ),
            color = colors.secondaryContent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.3).sp,
            ),
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = item.artistName,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.2).sp,
            ),
            color = colors.secondaryContent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(cardShape)
                .background(colors.elevatedBackground)
                .border(
                    width = 0.5.dp,
                    color = colors.separator.copy(alpha = if (colors.isDark) 0.35f else 0.45f),
                    shape = cardShape,
                ),
        ) {
            AsyncImage(
                model = item.artworkUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.38f to Color.Black.copy(alpha = 0.12f),
                                1.0f to Color.Black.copy(alpha = 0.78f),
                            ),
                        ),
                    ),
            )

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Text(
                    text = item.blurb,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        lineHeight = 17.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = Color.White.copy(alpha = 0.94f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                val coverUrl = item.coverArtworkUrl
                if (!coverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = coverUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(thumbShape)
                            .border(
                                width = 0.75.dp,
                                color = Color.White.copy(alpha = 0.28f),
                                shape = thumbShape,
                            ),
                    )
                }
            }

            if (isResolving) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f)),
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

