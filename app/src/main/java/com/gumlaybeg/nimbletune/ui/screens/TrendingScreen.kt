@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.gumlaybeg.nimbletune.ui.screens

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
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
                    top = statusBarTop + 62.dp,
                    bottom = awarePadding.calculateBottomPadding() + 28.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
                modifier = Modifier.fillMaxSize(),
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
                        },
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
                                if (tab == TrendingTab.SONGS) "trending_tab_songs" else "trending_tab_artists",
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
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
                                    color = fresnelColors.separator.copy(alpha = if (fresnelColors.isDark) 0.4f else 0.55f),
                                    shape = cardShape,
                                ),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 52.dp, horizontal = 24.dp),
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
                                    color = fresnelColors.separator.copy(alpha = if (fresnelColors.isDark) 0.4f else 0.55f),
                                    shape = cardShape,
                                ),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp, horizontal = 24.dp),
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
                                },
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                        }
                    }

                    val restSongs = if (songs.size > 1) songs.drop(1) else emptyList()
                    if (restSongs.isNotEmpty()) {
                        item(key = "trending_songs_card") {
                            val listShape = RoundedCornerShape(20.dp)
                            Surface(
                                shape = listShape,
                                color = fresnelColors.elevatedBackground,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = 0.5.dp,
                                        color = fresnelColors.separator.copy(alpha = if (fresnelColors.isDark) 0.38f else 0.5f),
                                        shape = listShape,
                                    ),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    restSongs.forEachIndexed { index, song ->
                                        AppleTrendingSongRow(
                                            song = song,
                                            isResolving = resolvingItemId == song.id,
                                            onClick = {
                                                playerConnection?.let { viewModel.playTrendingSong(song, it) }
                                            },
                                        )
                                        if (index < restSongs.lastIndex) {
                                            FresnelHairlineDivider(insetStart = 110.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val artists = trendingData?.artists.orEmpty()
                    val spotlightArtist = artists.firstOrNull()
                    if (spotlightArtist != null) {
                        item(key = "spotlight_artist_${spotlightArtist.id}") {
                            AppleArtistSpotlightCard(
                                artist = spotlightArtist,
                                isResolving = resolvingItemId == "artist_${spotlightArtist.id}",
                                onClick = { viewModel.openTrendingArtist(spotlightArtist, navController) },
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                        }
                    }

                    val restArtists = if (artists.size > 1) artists.drop(1) else emptyList()
                    if (restArtists.isNotEmpty()) {
                        item(key = "trending_artists_card") {
                            val listShape = RoundedCornerShape(20.dp)
                            Surface(
                                shape = listShape,
                                color = fresnelColors.elevatedBackground,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = 0.5.dp,
                                        color = fresnelColors.separator.copy(alpha = if (fresnelColors.isDark) 0.38f else 0.5f),
                                        shape = listShape,
                                    ),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    restArtists.forEachIndexed { index, artist ->
                                        AppleTrendingArtistRow(
                                            artist = artist,
                                            isResolving = resolvingItemId == "artist_${artist.id}",
                                            onClick = {
                                                viewModel.openTrendingArtist(artist, navController)
                                            },
                                        )
                                        if (index < restArtists.lastIndex) {
                                            FresnelHairlineDivider(insetStart = 110.dp)
                                        }
                                    }
                                }
                            }
                        }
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
                        painter = painterResource(R.drawable.solar_refresh),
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
            .padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = stringResource(R.string.trending_apple_music_subtitle),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 33.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                ),
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = countryName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (itemCount > 0) {
                    Text(
                        text = "· ${stringResource(R.string.trending_top_count, itemCount)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Box {
            var countryAnchorBounds by remember { mutableStateOf<Rect?>(null) }

            FresnelButton(
                onClick = onOpenCountryMenu,
                emphasis = FresnelEmphasis.Regular,
                size = FresnelButtonSize.Medium,
                modifier = Modifier
                    .onGloballyPositioned { countryAnchorBounds = it.boundsInWindow() }
                    .testTag("trending_country_selector"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.solar_globe),
                    contentDescription = stringResource(R.string.trending_region),
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = countryCode.uppercase(),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.content,
                )
                Icon(
                    painter = painterResource(R.drawable.solar_chevron_down),
                    contentDescription = null,
                    tint = colors.secondaryContent,
                    modifier = Modifier.size(14.dp),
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
    val cardShape = RoundedCornerShape(22.dp)
    Surface(
        shape = cardShape,
        color = colors.elevatedBackground,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.5.dp,
                color = colors.separator.copy(alpha = if (colors.isDark) 0.42f else 0.55f),
                shape = cardShape,
            )
            .clip(cardShape)
            .clickable(enabled = canPlay && !isResolvingSingle, onClick = onPlaySpotlight)
            .testTag("trending_song_item_1"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.accent.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                            Color.Transparent,
                        ),
                    ),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.systemGray5)
                            .border(
                                0.5.dp,
                                colors.separator.copy(alpha = 0.45f),
                                RoundedCornerShape(12.dp),
                            ),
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

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "#1",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp,
                            ),
                            color = colors.accent,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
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
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        song.genres.firstOrNull()?.takeIf { it.isNotBlank() }?.let { genre ->
                            Text(
                                text = genre,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.tertiaryContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FresnelButton(
                        onClick = onPlaySpotlight,
                        enabled = canPlay && !isResolvingSingle,
                        emphasis = FresnelEmphasis.Prominent,
                        size = FresnelButtonSize.Large,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("trending_play_number_one"),
                    ) {
                        if (isResolvingSingle) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.solar_play),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.play),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    FresnelButton(
                        onClick = onPlayAll,
                        enabled = canPlay && !isResolvingQueue,
                        emphasis = FresnelEmphasis.Regular,
                        size = FresnelButtonSize.Large,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("trending_play_all_button"),
                    ) {
                        if (isResolvingQueue) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = colors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.solar_playlist_play),
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.trending_play_all),
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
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
    val cardShape = RoundedCornerShape(22.dp)
    Surface(
        shape = cardShape,
        color = colors.elevatedBackground,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.5.dp,
                color = colors.separator.copy(alpha = if (colors.isDark) 0.42f else 0.55f),
                shape = cardShape,
            )
            .clip(cardShape)
            .clickable(enabled = !isResolving, onClick = onClick)
            .testTag("trending_artist_item_1"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.accent.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                            Color.Transparent,
                        ),
                    ),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(colors.systemGray5)
                            .border(0.5.dp, colors.separator.copy(alpha = 0.45f), CircleShape),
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

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "#1",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp,
                            ),
                            color = colors.accent,
                        )
                        Text(
                            text = artist.name,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                            ),
                            color = colors.content,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        artist.topTitle?.takeIf { it.isNotBlank() }?.let { topTitle ->
                            Text(
                                text = topTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val metaParts = buildList {
                            if (artist.chartCount > 0) add("${artist.chartCount} charting")
                            artist.genres.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
                        }
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.tertiaryContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                FresnelButton(
                    onClick = onClick,
                    enabled = !isResolving,
                    emphasis = FresnelEmphasis.Prominent,
                    size = FresnelButtonSize.Large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trending_open_artist_one"),
                ) {
                    if (isResolving) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.user_rounded_linear),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.view_artist),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleTrendingSongRow(
    song: AppleTrendingSong,
    isResolving: Boolean,
    onClick: () -> Unit,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isResolving, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("trending_song_item_${song.rank}"),
    ) {
        AppleChartRankText(rank = song.rank)

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.systemGray5)
                .border(0.5.dp, colors.separator.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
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

        Spacer(modifier = Modifier.width(12.dp))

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
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (song.isExplicit) {
                    ExplicitBadge()
                }
            }
            Text(
                text = song.artistName,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        if (isResolving) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = colors.accent,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.solar_play),
                contentDescription = stringResource(R.string.play),
                tint = colors.accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun AppleTrendingArtistRow(
    artist: AppleTrendingArtist,
    isResolving: Boolean,
    onClick: () -> Unit,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isResolving, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("trending_artist_item_${artist.rank}"),
    ) {
        AppleChartRankText(rank = artist.rank)

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(colors.systemGray5)
                .border(0.5.dp, colors.separator.copy(alpha = 0.4f), CircleShape),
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

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = artist.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = artist.topTitle?.takeIf { it.isNotBlank() }
                ?: artist.genres.firstOrNull()?.takeIf { it.isNotBlank() }
                ?: if (artist.chartCount > 0) "${artist.chartCount} songs · Best #${artist.bestChartRank}" else ""
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        if (isResolving) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = colors.accent,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.solar_chevron_right),
                contentDescription = null,
                tint = colors.tertiaryContent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun AppleChartRankText(rank: Int) {
    val colors = FresnelTheme.colors
    Text(
        text = rank.toString(),
        style = MaterialTheme.typography.bodyLarge.copy(
            fontWeight = if (rank <= 10) FontWeight.Bold else FontWeight.Medium,
            fontFeatureSettings = "tnum",
        ),
        color = if (rank <= 3) colors.accent else colors.secondaryContent,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(26.dp),
    )
}

@Composable
private fun ExplicitBadge() {
    val colors = FresnelTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(15.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(colors.secondaryContent.copy(alpha = 0.22f)),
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
