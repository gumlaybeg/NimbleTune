@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.gumlaybeg.nimbletune.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import com.gumlaybeg.nimbletune.ui.component.Button
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.rememberMorphingShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.ui.component.glassContainerColor
import com.gumlaybeg.nimbletune.ui.component.glassTopAppBarColors
import com.gumlaybeg.nimbletune.ui.component.glassTopBarSurface
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.component.pointerGlassLiftSquash
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.utils.AppleMusicTrendingService
import com.gumlaybeg.nimbletune.utils.AppleTrendingArtist
import com.gumlaybeg.nimbletune.utils.AppleTrendingSong
import com.gumlaybeg.nimbletune.viewmodels.TrendingTab
import com.gumlaybeg.nimbletune.viewmodels.TrendingViewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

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

    val pullToRefreshState = rememberPullToRefreshState()
    val screenBackdrop = rememberLayerBackdrop()

    Box(modifier = Modifier.fillMaxSize()) {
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
                        .padding(top = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateTopPadding())
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(screenBackdrop)
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                    )
                )
        ) {
            LazyColumn(
                contentPadding = PaddingValues(
                    top = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateTopPadding() + 4.dp,
                    bottom = 28.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "expressive_header") {
                    ExpressiveChartsHeader(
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

                item(key = "expressive_mode_switch") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToggleButton(
                            checked = selectedTab == TrendingTab.SONGS,
                            onCheckedChange = { if (it) viewModel.selectTab(TrendingTab.SONGS) },
                            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .pointerGlassLiftSquash(selected = selectedTab == TrendingTab.SONGS)
                                .testTag("trending_tab_songs")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.trending_songs),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        ToggleButton(
                            checked = selectedTab == TrendingTab.ARTISTS,
                            onCheckedChange = { if (it) viewModel.selectTab(TrendingTab.ARTISTS) },
                            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .pointerGlassLiftSquash(selected = selectedTab == TrendingTab.ARTISTS)
                                .testTag("trending_tab_artists")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.trending_artists),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                if (isLoading && trendingData == null) {
                    item(key = "trending_loading") {
                        val loadingShape = RoundedCornerShape(32.dp)
                        Surface(
                            shape = loadingShape,
                            color = glassContainerColor(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                                .interactiveGlassSurface(shape = loadingShape)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 56.dp, horizontal = 24.dp)
                            ) {
                                ContainedLoadingIndicator(modifier = Modifier.size(56.dp))
                                Text(
                                    text = stringResource(R.string.trending_apple_music_subtitle),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = countryName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (errorMessage != null && trendingData == null) {
                    item(key = "trending_error") {
                        Surface(
                            shape = RoundedCornerShape(32.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp, horizontal = 24.dp)
                            ) {
                                Surface(
                                    shape = MaterialShapes.Cookie9Sided.toShape(),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.trending_load_error),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = viewModel::refresh,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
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
                            ExpressiveSongSpotlightCard(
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
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }

                    val restSongs = if (songs.size > 1) songs.drop(1) else emptyList()
                    itemsIndexed(
                        items = restSongs,
                        key = { _, song -> "song_${song.rank}_${song.id}" }
                    ) { index, song ->
                        ExpressiveSongRow(
                            song = song,
                            index = index,
                            total = restSongs.size,
                            isResolving = resolvingItemId == song.id,
                            onClick = {
                                playerConnection?.let { viewModel.playTrendingSong(song, it) }
                            },
                            modifier = Modifier
                                .animateItem()
                                .padding(bottom = 3.dp)
                        )
                    }
                } else {
                    val artists = trendingData?.artists.orEmpty()
                    val spotlightArtist = artists.firstOrNull()
                    if (spotlightArtist != null) {
                        item(key = "spotlight_artist_${spotlightArtist.id}") {
                            ExpressiveArtistSpotlightCard(
                                artist = spotlightArtist,
                                isResolving = resolvingItemId == "artist_${spotlightArtist.id}",
                                onClick = { viewModel.openTrendingArtist(spotlightArtist, navController) }
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }

                    val restArtists = if (artists.size > 1) artists.drop(1) else emptyList()
                    itemsIndexed(
                        items = restArtists,
                        key = { _, artist -> "artist_${artist.rank}_${artist.id}" }
                    ) { index, artist ->
                        ExpressiveArtistRow(
                            artist = artist,
                            index = index,
                            total = restArtists.size,
                            isResolving = resolvingItemId == "artist_${artist.id}",
                            onClick = {
                                viewModel.openTrendingArtist(artist, navController)
                            },
                            modifier = Modifier
                                .animateItem()
                                .padding(bottom = 3.dp)
                        )
                    }
                }
            }
        }

        TopAppBar(
            title = { Text(stringResource(R.string.trending)) },
            navigationIcon = {
                com.gumlaybeg.nimbletune.ui.component.IconButton(
                    onClick = navController::navigateUp,
                    onLongClick = navController::backToMain
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back)
                    )
                }
            },
            actions = {
                IconButton(onClick = viewModel::refresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.retry)
                    )
                }
            },
            colors = glassTopAppBarColors(
                fallbackColor = Color.Transparent,
                scrolledFallbackColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
            ),
            scrollBehavior = scrollBehavior,
            modifier = Modifier.glassTopBarSurface(screenBackdrop),
        )
    }
}

@Composable
private fun ExpressiveChartsHeader(
    countryName: String,
    countryCode: String,
    itemCount: Int,
    showCountryMenu: Boolean,
    onOpenCountryMenu: () -> Unit,
    onDismissCountryMenu: () -> Unit,
    onSelectCountry: (String) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.trending_apple_music_subtitle),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (itemCount > 0) {
                        Text(
                            text = "· ${stringResource(R.string.trending_top_count, itemCount)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Box {
            Surface(
                shape = CircleShape,
                color = glassContainerColor(MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .pointerGlassLiftSquash()
                    .interactiveGlassSurface(
                        shape = CircleShape,
                        fallbackColor = MaterialTheme.colorScheme.secondaryContainer,
                    )
                    .clip(CircleShape)
                    .clickable(onClick = onOpenCountryMenu)
                    .testTag("trending_country_selector")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = stringResource(R.string.trending_region),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = countryCode.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = showCountryMenu,
                onDismissRequest = onDismissCountryMenu
            ) {
                AppleMusicTrendingService.supportedCountries.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "${option.label} (${option.code.uppercase()})",
                                fontWeight = if (option.code == countryCode) FontWeight.Bold else FontWeight.Normal,
                                color = if (option.code == countryCode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = { onSelectCountry(option.code) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressiveSongSpotlightCard(
    song: AppleTrendingSong,
    isResolvingSingle: Boolean,
    isResolvingQueue: Boolean,
    canPlay: Boolean,
    onPlaySpotlight: () -> Unit,
    onPlayAll: () -> Unit,
) {
    val spotlightShape = RoundedCornerShape(32.dp)
    Surface(
        shape = spotlightShape,
        color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .interactiveGlassSurface(
                shape = spotlightShape,
                fallbackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            .testTag("trending_song_item_1")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.52f),
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                    )
                )
        ) {
            // Subtle atmospheric artwork wash
            AsyncImage(
                model = song.artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.14f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.trending_spotlight_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    if (song.genres.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f)
                        ) {
                            Text(
                                text = song.genres.first(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        AsyncImage(
                            model = song.artworkUrl,
                            contentDescription = song.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(104.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        )
                        Surface(
                            shape = MaterialShapes.Sunny.toShape(),
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "1",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onTertiary
                                )
                            }
                        }
                    }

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
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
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
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        Button(
                            onClick = onPlaySpotlight,
                            enabled = !isResolvingSingle,
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("trending_play_number_one")
                        ) {
                            if (isResolvingSingle) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.trending_play_number_one),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val playAllInteractionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = onPlayAll,
                            enabled = !isResolvingQueue,
                            interactionSource = playAllInteractionSource,
                            shape = rememberMorphingShape(playAllInteractionSource, defaultCorner = 24.dp, pressedCorner = 10.dp),
                            modifier = Modifier
                                .weight(1.15f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("trending_play_all_button")
                        ) {
                            if (isResolvingQueue) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.trending_resolving),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.trending_play_all),
                                    fontWeight = FontWeight.SemiBold,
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
}

@Composable
private fun ExpressiveArtistSpotlightCard(
    artist: AppleTrendingArtist,
    isResolving: Boolean,
    onClick: () -> Unit,
) {
    val spotlightShape = RoundedCornerShape(32.dp)
    Surface(
        shape = spotlightShape,
        color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .pointerGlassLiftSquash()
            .interactiveGlassSurface(
                shape = spotlightShape,
                fallbackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            .clip(spotlightShape)
            .clickable(onClick = onClick)
            .testTag("trending_artist_item_1")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f),
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                    )
                )
        ) {
            AsyncImage(
                model = artist.artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.14f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.trending_spotlight_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f)
                    ) {
                        Text(
                            text = stringResource(R.string.trending_chart_tracks, artist.chartCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AsyncImage(
                        model = artist.artworkUrl,
                        contentDescription = artist.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(104.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = artist.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${artist.topTitle} · #${artist.bestChartRank}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (artist.genres.isNotEmpty()) {
                            Text(
                                text = artist.genres.joinToString(" · "),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Button(
                    onClick = onClick,
                    enabled = !isResolving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("trending_open_artist_one")
                ) {
                    if (isResolving) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(R.string.trending_open_artist),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressiveSongRow(
    song: AppleTrendingSong,
    index: Int,
    total: Int,
    isResolving: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val itemShape = listItemShape(index = index, total = total, cornerRadius = 24.dp, innerRadius = 8.dp)
    val fallbackBg = if (song.rank <= 3) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    Surface(
        shape = itemShape,
        color = glassContainerColor(fallbackBg),
        modifier = modifier
            .fillMaxWidth()
            .pointerGlassLiftSquash(selected = song.rank <= 3)
            .interactiveGlassSurface(
                shape = itemShape,
                selected = song.rank <= 3,
                fallbackColor = fallbackBg,
            )
            .clip(itemShape)
            .clickable(onClick = onClick)
            .testTag("trending_song_item_${song.rank}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            ExpressiveRankBadge(rank = song.rank)

            AsyncImage(
                model = song.artworkUrl,
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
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
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (song.genres.isNotEmpty()) {
                    Text(
                        text = song.genres.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isResolving) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.recognition_play_now),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveArtistRow(
    artist: AppleTrendingArtist,
    index: Int,
    total: Int,
    isResolving: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val itemShape = listItemShape(index = index, total = total, cornerRadius = 24.dp, innerRadius = 8.dp)
    val avatarShape = if (artist.rank <= 3) MaterialShapes.Clover4Leaf.toShape() else CircleShape
    val fallbackBg = if (artist.rank <= 3) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    Surface(
        shape = itemShape,
        color = glassContainerColor(fallbackBg),
        modifier = modifier
            .fillMaxWidth()
            .pointerGlassLiftSquash(selected = artist.rank <= 3)
            .interactiveGlassSurface(
                shape = itemShape,
                selected = artist.rank <= 3,
                fallbackColor = fallbackBg,
            )
            .clip(itemShape)
            .clickable(onClick = onClick)
            .testTag("trending_artist_item_${artist.rank}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            ExpressiveRankBadge(rank = artist.rank)

            AsyncImage(
                model = artist.artworkUrl,
                contentDescription = artist.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(58.dp)
                    .clip(avatarShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${artist.topTitle} · #${artist.bestChartRank}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isResolving) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveRankBadge(rank: Int) {
    when (rank) {
        2 -> Surface(
            shape = MaterialShapes.Cookie9Sided.toShape(),
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "2",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSecondary
                )
            }
        }
        3 -> Surface(
            shape = MaterialShapes.Cookie9Sided.toShape(),
            color = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "3",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onTertiary
                )
            }
        }
        else -> Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "$rank",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ExplicitBadge() {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Text(
            text = "E",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}
