package com.gumlaybeg.nimbletune.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.StatPeriod
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.ui.component.AlbumGridItem
import com.gumlaybeg.nimbletune.ui.component.ArtistGridItem
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.NavigationTitle
import com.gumlaybeg.nimbletune.ui.component.SongListItem
import com.gumlaybeg.nimbletune.ui.component.glassContainerColor
import com.gumlaybeg.nimbletune.ui.component.glassTopAppBarColors
import com.gumlaybeg.nimbletune.ui.component.glassTopBarSurface
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.component.pointerGlassLiftSquash
import com.gumlaybeg.nimbletune.ui.menu.AlbumMenu
import com.gumlaybeg.nimbletune.ui.menu.ArtistMenu
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.viewmodels.StatsViewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun StatsScreen(
    navController: NavController,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val statPeriod by viewModel.statPeriod.collectAsState()
    val mostPlayedSongs by viewModel.mostPlayedSongs.collectAsState()
    val mostPlayedArtists by viewModel.mostPlayedArtists.collectAsState()
    val mostPlayedAlbums by viewModel.mostPlayedAlbums.collectAsState()
    val playableMostPlayedSongs = remember(mostPlayedSongs) {
        mostPlayedSongs.filterNot { it.id.startsWith("ytp_") }
    }

    val coroutineScope = rememberCoroutineScope()
    val mostPlayedSongTitle = stringResource(R.string.most_played_songs)
    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()
    val screenBackdrop = rememberLayerBackdrop()

    val periods = listOf(
        StatPeriod.`1_WEEK` to pluralStringResource(R.plurals.n_week, 1, 1),
        StatPeriod.`1_MONTH` to pluralStringResource(R.plurals.n_month, 1, 1),
        StatPeriod.`3_MONTH` to pluralStringResource(R.plurals.n_month, 3, 3),
        StatPeriod.`6_MONTH` to pluralStringResource(R.plurals.n_month, 6, 6),
        StatPeriod.`1_YEAR` to pluralStringResource(R.plurals.n_year, 1, 1),
        StatPeriod.ALL to stringResource(R.string.filter_all)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                top = awareInsets.calculateTopPadding() + 8.dp,
                bottom = awareInsets.calculateBottomPadding() + 24.dp,
            ),
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(screenBackdrop)
        ) {
            item(key = "period_selector") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    periods.forEachIndexed { index, (period, label) ->
                        val shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            periods.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        ToggleButton(
                            checked = statPeriod == period,
                            onCheckedChange = { viewModel.statPeriod.value = period },
                            shapes = shapes,
                            modifier = Modifier
                                .pointerGlassLiftSquash(selected = statPeriod == period)
                                .testTag("stat_period_${period.name.lowercase()}")
                        ) {
                            Text(
                                text = label,
                                maxLines = 1,
                                fontWeight = if (statPeriod == period) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            item(key = "mostPlayedSongs") {
                NavigationTitle(
                    title = stringResource(R.string.most_played_songs),
                    modifier = Modifier.animateItem()
                )
            }

            itemsIndexed(
                items = mostPlayedSongs,
                key = { _, song -> song.id }
            ) { index, song ->
                val isPremiumTrack = song.id.startsWith("ytp_")
                val cardShape = listItemShape(index = index, total = mostPlayedSongs.size)
                Surface(
                    shape = cardShape,
                    color = glassContainerColor(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 1.5.dp)
                        .interactiveGlassSurface(
                            shape = cardShape,
                            selected = song.id == mediaMetadata?.id,
                        )
                        .animateItem()
                ) {
                    SongListItem(
                        song = song,
                        onPlay = {
                            if (isPremiumTrack || playableMostPlayedSongs.isEmpty()) return@SongListItem
                            val startIdx = playableMostPlayedSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                            playerConnection.playQueue(
                                ListQueue(
                                    title = mostPlayedSongTitle,
                                    items = playableMostPlayedSongs.map { it.toMediaMetadata() },
                                    startIndex = startIdx
                                )
                            )
                        },
                        onSelectedChange = {},
                        inSelectMode = false,
                        isSelected = false,
                        navController = navController,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "mostPlayedArtists") {
                NavigationTitle(
                    title = stringResource(R.string.most_played_artists),
                    modifier = Modifier.animateItem()
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.animateItem()
                ) {
                    items(
                        items = mostPlayedArtists,
                        key = { it.id }
                    ) { artist ->
                        val cardShape = RoundedCornerShape(22.dp)
                        Surface(
                            shape = cardShape,
                            color = glassContainerColor(),
                            modifier = Modifier
                                .pointerGlassLiftSquash()
                                .interactiveGlassSurface(shape = cardShape)
                                .animateItem()
                        ) {
                            ArtistGridItem(
                                artist = artist,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            navController.navigate("artist/${artist.id}")
                                        },
                                        onLongClick = {
                                            menuState.show {
                                                ArtistMenu(
                                                    originalArtist = artist,
                                                    coroutineScope = coroutineScope,
                                                    onDismiss = menuState::dismiss
                                                )
                                            }
                                        }
                                    )
                            )
                        }
                    }
                }
            }

            if (mostPlayedAlbums.isNotEmpty()) {
                item(key = "mostPlayedAlbums") {
                    NavigationTitle(
                        title = stringResource(R.string.most_played_albums),
                        modifier = Modifier.animateItem()
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.animateItem()
                    ) {
                        items(
                            items = mostPlayedAlbums,
                            key = { it.id }
                        ) { album ->
                            val cardShape = RoundedCornerShape(22.dp)
                            val isActive = album.id == mediaMetadata?.album?.id
                            Surface(
                                shape = cardShape,
                                color = glassContainerColor(),
                                modifier = Modifier
                                    .pointerGlassLiftSquash(selected = isActive)
                                    .interactiveGlassSurface(shape = cardShape, selected = isActive)
                                    .animateItem()
                            ) {
                                AlbumGridItem(
                                    album = album,
                                    isActive = isActive,
                                    isPlaying = isPlaying,
                                    coroutineScope = coroutineScope,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {
                                                navController.navigate("album/${album.id}")
                                            },
                                            onLongClick = {
                                                menuState.show {
                                                    AlbumMenu(
                                                        originalAlbum = album,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss
                                                    )
                                                }
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.stats),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = navController::navigateUp,
                    onLongClick = navController::backToMain,
                    modifier = Modifier.testTag("stats_back")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back)
                    )
                }
            },
            colors = glassTopAppBarColors(
                fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                scrolledFallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            ),
            modifier = Modifier.glassTopBarSurface(screenBackdrop),
        )
    }
}
