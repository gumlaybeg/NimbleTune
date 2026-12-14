package com.gumlaybeg.nimbletune.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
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
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.NavigationTitle
import com.gumlaybeg.nimbletune.ui.component.SongListItem
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioChip
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTheme
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTopBar
import com.gumlaybeg.nimbletune.ui.menu.AlbumMenu
import com.gumlaybeg.nimbletune.ui.menu.ArtistMenu
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.viewmodels.StatsViewModel

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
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
    val colors = GlasmioTheme.colors
    val cardBorder = BorderStroke(
        width = 0.5.dp,
        color = colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
    )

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
            .background(colors.groupedBackground)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                top = awareInsets.calculateTopPadding() + 8.dp,
                bottom = awareInsets.calculateBottomPadding() + 24.dp,
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "period_selector") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    periods.forEach { (period, label) ->
                        GlasmioChip(
                            label = label,
                            selected = statPeriod == period,
                            onClick = { viewModel.statPeriod.value = period },
                            modifier = Modifier.testTag("stat_period_${period.name.lowercase()}"),
                        )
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
                val isActive = song.id == mediaMetadata?.id
                val cardShape = listItemShape(index = index, total = mostPlayedSongs.size)
                Surface(
                    shape = cardShape,
                    color = colors.elevatedBackground,
                    border = if (isActive) {
                        BorderStroke(1.dp, colors.accent.copy(alpha = 0.65f))
                    } else {
                        cardBorder
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 1.5.dp)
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
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.elevatedBackground,
                            border = cardBorder,
                            modifier = Modifier.animateItem()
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
                            val isActive = album.id == mediaMetadata?.album?.id
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.elevatedBackground,
                                border = if (isActive) {
                                    BorderStroke(1.dp, colors.accent.copy(alpha = 0.65f))
                                } else {
                                    cardBorder
                                },
                                modifier = Modifier.animateItem()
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

        GlasmioTopBar(
            onBack = navController::navigateUp,
            onBackLongClick = navController::backToMain,
            backButtonModifier = Modifier.testTag("stats_back"),
            title = stringResource(R.string.stats),
            titleAlpha = 1f,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}
