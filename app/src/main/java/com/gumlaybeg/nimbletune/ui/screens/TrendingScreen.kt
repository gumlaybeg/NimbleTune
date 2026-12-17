@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.gumlaybeg.nimbletune.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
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
import com.gumlaybeg.nimbletune.ui.fresnel.GlassEmphasis
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButtonSize
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelCascadingMenu
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelIconButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelMenuItem
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelSegmentedControl
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTopBar
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.utils.AppleMusicTrendingService
import com.gumlaybeg.nimbletune.utils.AppleTrendingArtist
import com.gumlaybeg.nimbletune.utils.AppleTrendingSong
import com.gumlaybeg.nimbletune.viewmodels.TrendingTab
import com.gumlaybeg.nimbletune.viewmodels.TrendingViewModel

@Suppress("UNUSED_PARAMETER")
@Composable
fun TrendingScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: TrendingViewModel = hiltViewModel(),
) {
    val playerConnection = LocalPlayerConnection.current
    val selectedCountry by viewModel.selectedCountry.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val trendingData by viewModel.trendingData.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val resolvingItemId by viewModel.resolvingItemId.collectAsState()
    val isResolvingChartQueue by viewModel.isResolvingChartQueue.collectAsState()

    var showCountryMenu by remember { mutableStateOf(false) }

    val countryName = remember(selectedCountry) {
        AppleMusicTrendingService.supportedCountries
            .find { it.code == selectedCountry }?.label ?: selectedCountry.uppercase()
    }

    val fresnelColors = FresnelTheme.colors
    val lazyListState = rememberLazyListState()
    val titleAlpha by remember {
        derivedStateOf {
            when {
                lazyListState.firstVisibleItemIndex > 0 -> 1f
                lazyListState.firstVisibleItemScrollOffset > 70 -> 1f
                else -> (lazyListState.firstVisibleItemScrollOffset / 70f).coerceIn(0f, 1f)
            }
        }
    }

    val pullToRefreshState = rememberPullToRefreshState()
    val statusBarTop = WindowInsets.systemBars.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding()
    val awarePadding = LocalPlayerAwareWindowInsets.current.asPaddingValues()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(fresnelColors.groupedBackground)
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
                        .padding(top = statusBarTop + 58.dp)
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                    )
                )
        ) {
            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(
                    top = statusBarTop + 62.dp,
                    bottom = awarePadding.calculateBottomPadding() + 28.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "apple_charts_header") {
                    AppleChartsHeader(
                        countryName = countryName,
                        countryCode = selectedCountry,
                        itemCount = if (selectedTab == TrendingTab.SONGS) {
                            trendingData?.songs?.size ?: 0
                        } else {
                            trendingData?.artists?.size ?: 0
                        },
                        showCountryMenu = showCountryMenu,
                        onOpenCountryMenu = { showCountryMenu = true },
                        onDismissCountryMenu = { showCountryMenu = false },
                        onSelectCountry = { code ->
                            showCountryMenu = false
                            viewModel.selectCountry(code)
                        }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                item(key = "apple_charts_mode_switch") {
                    FresnelSegmentedControl(
                        items = listOf(
                            TrendingTab.SONGS to stringResource(R.string.trending_songs),
                            TrendingTab.ARTISTS to stringResource(R.string.trending_artists),
                        ),
                        selectedKey = selectedTab,
                        onSelected = viewModel::selectTab,
                        itemModifier = { _, tab ->
                            Modifier.testTag(
                                if (tab == TrendingTab.SONGS) "trending_tab_songs" else "trending_tab_artists"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                if (isLoading && trendingData == null) {
                    item(key = "trending_loading") {
                        val cardShape = RoundedCornerShape(20.dp)
                        Surface(
                            shape = cardShape,
                            color = fresnelColors.elevatedBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .border(
                                    width = 0.5.dp,
                                    color = fresnelColors.separator.copy(alpha = if (fresnelColors.isDark) 0.45f else 0.55f),
                                    shape = cardShape,
                                )
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 52.dp, horizontal = 24.dp)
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
                    }
                } else if (errorMessage != null && trendingData == null) {
                    item(key = "trending_error") {
                        val cardShape = RoundedCornerShape(20.dp)
                        Surface(
                            shape = cardShape,
                            color = fresnelColors.elevatedBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .border(
                                    width = 0.5.dp,
                                    color = fresnelColors.separator.copy(alpha = if (fresnelColors.isDark) 0.45f else 0.55f),
                                    shape = cardShape,
                                )
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp, horizontal = 24.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(fresnelColors.destructive.copy(alpha = 0.14f))
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                        contentDescription = null,
                                        tint = fresnelColors.destructive,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.trending_load_error),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = fresnelColors.content,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = fresnelColors.secondaryContent,
                                    textAlign = TextAlign.Center
                                )
                                FresnelButton(
                                    onClick = viewModel::refresh,
                                    emphasis = GlassEmphasis.Prominent,
                                    size = FresnelButtonSize.Medium,
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(stringResource(R.string.retry))
                                }
                            }
                        }
                    }
                } else if (selectedTab == TrendingTab.SONGS) {
                    val songs = trendingData?.songs.orEmpty()
                    val spotlightSong = songs.firstOrNull()
                    if (spotlightSong != null) {
                        item(key = "spotlight_song_${spotlightSong.id}") {
                            AppleSongSpotlightCard(
                                song = spotlightSong,
                                isResolvingSingle = resolvingItemId == spotlightSong.id,
                                isResolvingQueue = isResolvingChartQueue,
                                canPlay = playerConnection != null,
                                onPlaySpotlight = {
                                    playerConnection?.let { viewModel.playTrendingSong(spotlightSong, it) }
                                },
                                onPlayAll = {
                                    playerConnection?.let { viewModel.playTopChartsQueue(it) }
                                }
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    val restSongs = if (songs.size > 1) songs.drop(1) else emptyList()
                    itemsIndexed(
                        items = restSongs,
                        key = { _, song -> "song_${song.rank}_${song.id}" }
                    ) { index, song ->
                        AppleTrendingSongRow(
                            song = song,
                            isFirst = index == 0,
                            isLast = index == restSongs.lastIndex,
                            isResolving = resolvingItemId == song.id,
                            onClick = {
                                playerConnection?.let { viewModel.playTrendingSong(song, it) }
                            },
                            modifier = Modifier.animateItem()
                        )
                    }
                } else {
                    val artists = trendingData?.artists.orEmpty()
                    val spotlightArtist = artists.firstOrNull()
                    if (spotlightArtist != null) {
                        item(key = "spotlight_artist_${spotlightArtist.id}") {
                            AppleArtistSpotlightCard(
                                artist = spotlightArtist,
                                isResolving = resolvingItemId == "artist_${spotlightArtist.id}",
                                onClick = { viewModel.openTrendingArtist(spotlightArtist, navController) }
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    val restArtists = if (artists.size > 1) artists.drop(1) else emptyList()
                    itemsIndexed(
                        items = restArtists,
                        key = { _, artist -> "artist_${artist.rank}_${artist.id}" }
                    ) { index, artist ->
                        AppleTrendingArtistRow(
                            artist = artist,
                            isFirst = index == 0,
                            isLast = index == restArtists.lastIndex,
                            isResolving = resolvingItemId == "artist_${artist.id}",
                            onClick = {
                                viewModel.openTrendingArtist(artist, navController)
                            },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }

        FresnelTopBar(
            onBack = navController::navigateUp,
            onBackLongClick = navController::backToMain,
            title = stringResource(R.string.trending),
            titleAlpha = titleAlpha,
            trailingContent = {
                FresnelIconButton(
                    onClick = viewModel::refresh,
                    size = 40.dp,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.retry),
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
        )
    }
}

@Composable
private fun AppleChartsHeader(
    countryName: String,
    countryCode: String,
    itemCount: Int,
    showCountryMenu: Boolean,
    onOpenCountryMenu: () -> Unit,
    onDismissCountryMenu: () -> Unit,
    onSelectCountry: (String) -> Unit,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = stringResource(R.string.trending_apple_music_subtitle),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                ),
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = countryName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (itemCount > 0) {
                    Text(
                        text = "· ${stringResource(R.string.trending_top_count, itemCount)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Box {
            var countryAnchorBounds by remember { mutableStateOf<Rect?>(null) }

            FresnelButton(
                onClick = onOpenCountryMenu,
                emphasis = GlassEmphasis.Regular,
                size = FresnelButtonSize.Medium,
                modifier = Modifier
                    .onGloballyPositioned { countryAnchorBounds = it.boundsInWindow() }
                    .testTag("trending_country_selector")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = stringResource(R.string.trending_region),
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = countryCode.uppercase(),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.content
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = colors.secondaryContent,
                    modifier = Modifier.size(16.dp)
                )
            }

            if (showCountryMenu) {
                FresnelCascadingMenu(
                    anchorBounds = countryAnchorBounds,
                    title = stringResource(R.string.trending_region),
                    onDismiss = onDismissCountryMenu,
                    items = AppleMusicTrendingService.supportedCountries.map { option ->
                        FresnelMenuItem(
                            id = option.code,
                            title = "${option.label} (${option.code.uppercase()})",
                            isSelected = option.code == countryCode,
                            onClick = { onSelectCountry(option.code) },
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun AppleSongSpotlightCard(
    song: AppleTrendingSong,
    isResolvingSingle: Boolean,
    isResolvingQueue: Boolean,
    canPlay: Boolean,
    onPlaySpotlight: () -> Unit,
    onPlayAll: () -> Unit,
) {
    val colors = FresnelTheme.colors
    val cardShape = RoundedCornerShape(20.dp)
    Surface(
        shape = cardShape,
        color = colors.elevatedBackground,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.5.dp,
                color = colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
                shape = cardShape,
            )
            .testTag("trending_song_item_1")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.12f),
                ) {
                    Text(
                        text = "#1 · ${stringResource(R.string.trending_spotlight_badge)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (song.genres.isNotEmpty()) {
                    Text(
                        text = song.genres.first(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AsyncImage(
                    model = song.artworkUrl,
                    contentDescription = song.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.systemGray5)
                        .border(0.5.dp, colors.separator.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.content,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (song.isExplicit) {
                            ExplicitBadge()
                        }
                    }
                    Text(
                        text = song.artistName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            AnimatedVisibility(visible = canPlay, enter = fadeIn(), exit = fadeOut()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FresnelButton(
                        onClick = onPlaySpotlight,
                        enabled = !isResolvingSingle,
                        emphasis = GlassEmphasis.Prominent,
                        size = FresnelButtonSize.Large,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("trending_play_number_one")
                    ) {
                        if (isResolvingSingle) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.trending_play_number_one),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FresnelButton(
                        onClick = onPlayAll,
                        enabled = !isResolvingQueue,
                        emphasis = GlassEmphasis.Regular,
                        size = FresnelButtonSize.Large,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("trending_play_all_button")
                    ) {
                        if (isResolvingQueue) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.trending_resolving),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.trending_play_all),
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleArtistSpotlightCard(
    artist: AppleTrendingArtist,
    isResolving: Boolean,
    onClick: () -> Unit,
) {
    val colors = FresnelTheme.colors
    val cardShape = RoundedCornerShape(20.dp)
    Surface(
        shape = cardShape,
        color = colors.elevatedBackground,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.5.dp,
                color = colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
                shape = cardShape,
            )
            .clip(cardShape)
            .clickable(onClick = onClick)
            .testTag("trending_artist_item_1")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.12f),
                ) {
                    Text(
                        text = "#1 · ${stringResource(R.string.trending_spotlight_badge)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.trending_chart_tracks, artist.chartCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryContent,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AsyncImage(
                    model = artist.artworkUrl,
                    contentDescription = artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(colors.systemGray5)
                        .border(0.5.dp, colors.separator.copy(alpha = 0.4f), CircleShape)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${artist.topTitle} · #${artist.bestChartRank}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (artist.genres.isNotEmpty()) {
                        Text(
                            text = artist.genres.joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            FresnelButton(
                onClick = onClick,
                enabled = !isResolving,
                emphasis = GlassEmphasis.Prominent,
                size = FresnelButtonSize.Large,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trending_open_artist_one")
            ) {
                if (isResolving) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.trending_open_artist),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AppleTrendingSongRow(
    song: AppleTrendingSong,
    isFirst: Boolean,
    isLast: Boolean,
    isResolving: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FresnelTheme.colors
    val rowShape = RoundedCornerShape(
        topStart = if (isFirst) 18.dp else 0.dp,
        topEnd = if (isFirst) 18.dp else 0.dp,
        bottomStart = if (isLast) 18.dp else 0.dp,
        bottomEnd = if (isLast) 18.dp else 0.dp,
    )
    Surface(
        shape = rowShape,
        color = colors.elevatedBackground,
        modifier = modifier
            .fillMaxWidth()
            .clip(rowShape)
            .clickable(onClick = onClick)
            .testTag("trending_song_item_${song.rank}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 64.dp)
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                AppleChartRankText(rank = song.rank)

                AsyncImage(
                    model = song.artworkUrl,
                    contentDescription = song.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.systemGray5)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (song.isExplicit) {
                            ExplicitBadge()
                        }
                    }
                    Text(
                        text = buildString {
                            append(song.artistName)
                            if (song.genres.isNotEmpty()) {
                                append(" · ")
                                append(song.genres.first())
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = if (colors.isDark) 0.16f else 0.10f))
                ) {
                    if (isResolving) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.recognition_play_now),
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            if (!isLast) {
                FresnelHairlineDivider(insetStart = 104.dp)
            }
        }
    }
}

@Composable
private fun AppleTrendingArtistRow(
    artist: AppleTrendingArtist,
    isFirst: Boolean,
    isLast: Boolean,
    isResolving: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FresnelTheme.colors
    val rowShape = RoundedCornerShape(
        topStart = if (isFirst) 18.dp else 0.dp,
        topEnd = if (isFirst) 18.dp else 0.dp,
        bottomStart = if (isLast) 18.dp else 0.dp,
        bottomEnd = if (isLast) 18.dp else 0.dp,
    )
    Surface(
        shape = rowShape,
        color = colors.elevatedBackground,
        modifier = modifier
            .fillMaxWidth()
            .clip(rowShape)
            .clickable(onClick = onClick)
            .testTag("trending_artist_item_${artist.rank}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 64.dp)
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                AppleChartRankText(rank = artist.rank)

                AsyncImage(
                    model = artist.artworkUrl,
                    contentDescription = artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(colors.systemGray5)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${artist.topTitle} · #${artist.bestChartRank}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(stringResource(R.string.trending_chart_tracks, artist.chartCount))
                            if (artist.genres.isNotEmpty()) {
                                append(" · ")
                                append(artist.genres.first())
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isResolving) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.tertiaryContent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (!isLast) {
                FresnelHairlineDivider(insetStart = 104.dp)
            }
        }
    }
}

@Composable
private fun AppleChartRankText(rank: Int) {
    val colors = FresnelTheme.colors
    Text(
        text = "$rank",
        style = MaterialTheme.typography.titleMedium.copy(
            fontFeatureSettings = "tnum",
            fontWeight = if (rank <= 3) FontWeight.Bold else FontWeight.SemiBold,
        ),
        color = if (rank <= 3) colors.accent else colors.secondaryContent,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(28.dp)
    )
}

@Composable
private fun ExplicitBadge() {
    val colors = FresnelTheme.colors
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.systemGray5
    ) {
        Text(
            text = "E",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colors.secondaryContent,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        )
    }
}
