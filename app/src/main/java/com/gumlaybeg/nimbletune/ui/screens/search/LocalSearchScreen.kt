package com.gumlaybeg.nimbletune.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_LIST
import com.gumlaybeg.nimbletune.db.entities.Album
import com.gumlaybeg.nimbletune.db.entities.Artist
import com.gumlaybeg.nimbletune.db.entities.Playlist
import com.gumlaybeg.nimbletune.db.entities.Song
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.ui.component.AlbumListItem
import com.gumlaybeg.nimbletune.ui.component.ArtistListItem
import com.gumlaybeg.nimbletune.ui.component.ChipsRow
import com.gumlaybeg.nimbletune.ui.component.EmptyPlaceholder
import com.gumlaybeg.nimbletune.ui.component.PlaylistListItem
import com.gumlaybeg.nimbletune.ui.component.SongListItem
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioHairlineDivider
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTheme
import com.gumlaybeg.nimbletune.viewmodels.LocalFilter
import com.gumlaybeg.nimbletune.viewmodels.LocalSearchViewModel
import kotlinx.coroutines.flow.drop

@Composable
fun LocalSearchScreen(
    query: String,
    navController: NavController,
    onDismiss: () -> Unit,
    viewModel: LocalSearchViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val glasmioColors = GlasmioTheme.colors

    val searchFilter by viewModel.filter.collectAsState()
    val result by viewModel.result.collectAsState()

    val lazyListState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        snapshotFlow { lazyListState.firstVisibleItemScrollOffset }
            .drop(1)
            .collect {
                keyboardController?.hide()
            }
    }

    LaunchedEffect(query) {
        viewModel.query.value = query
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glasmioColors.groupedBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChipsRow(
                chips = listOf(
                    LocalFilter.ALL to stringResource(R.string.filter_all),
                    LocalFilter.SONG to stringResource(R.string.filter_songs),
                    LocalFilter.ALBUM to stringResource(R.string.filter_albums),
                    LocalFilter.ARTIST to stringResource(R.string.filter_artists),
                    LocalFilter.PLAYLIST to stringResource(R.string.filter_playlists)
                ),
                currentValue = searchFilter,
                onValueUpdate = { viewModel.filter.value = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )

            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                modifier = Modifier.weight(1f)
            ) {
                result.map.forEach { (filter, items) ->
                    if (result.filter == LocalFilter.ALL) {
                        item(key = filter) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp, bottom = 6.dp)
                                    .clickable { viewModel.filter.value = filter }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        when (filter) {
                                            LocalFilter.SONG -> R.string.filter_songs
                                            LocalFilter.ALBUM -> R.string.filter_albums
                                            LocalFilter.ARTIST -> R.string.filter_artists
                                            LocalFilter.PLAYLIST -> R.string.filter_playlists
                                            LocalFilter.ALL -> error("")
                                        }
                                    ),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = glasmioColors.content,
                                    modifier = Modifier.weight(1f)
                                )

                                Icon(
                                    Icons.AutoMirrored.Rounded.NavigateNext,
                                    contentDescription = null,
                                    tint = glasmioColors.tertiaryContent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        items = items,
                        key = { _, it -> it.id },
                        contentType = { _, _ -> CONTENT_TYPE_LIST }
                    ) { index, item ->
                        val isFirst = index == 0
                        val isLast = index == items.lastIndex
                        val rowShape = RoundedCornerShape(
                            topStart = if (isFirst) 18.dp else 0.dp,
                            topEnd = if (isFirst) 18.dp else 0.dp,
                            bottomStart = if (isLast) 18.dp else 0.dp,
                            bottomEnd = if (isLast) 18.dp else 0.dp,
                        )
                        Surface(
                            shape = rowShape,
                            color = glasmioColors.elevatedBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                when (item) {
                                    is Song -> {
                                        val isPremiumTrack = item.id.startsWith("ytp_")
                                        SongListItem(
                                            song = item,
                                            onPlay = {
                                                if (isPremiumTrack) return@SongListItem
                                                val playableSongs = result.map
                                                    .getOrDefault(LocalFilter.SONG, emptyList())
                                                    .filterIsInstance<Song>()
                                                    .filterNot { it.id.startsWith("ytp_") }
                                                if (playableSongs.isNotEmpty()) {
                                                    playerConnection.playQueue(
                                                        ListQueue(
                                                            title = "${context.getString(R.string.queue_searched_songs_ot)} $query",
                                                            items = playableSongs.map { it.toMediaMetadata() },
                                                            startIndex = playableSongs.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
                                                        )
                                                    )
                                                }
                                            },
                                            onSelectedChange = { },
                                            inSelectMode = false,
                                            isSelected = false,
                                            navController = navController,
                                        )
                                    }

                                    is Album -> AlbumListItem(
                                        album = item,
                                        isActive = item.id == mediaMetadata?.album?.id,
                                        isPlaying = isPlaying,
                                        modifier = Modifier.clickable {
                                            onDismiss()
                                            navController.navigate("album/${item.id}")
                                        }
                                    )

                                    is Artist -> ArtistListItem(
                                        artist = item,
                                        modifier = Modifier.clickable {
                                            onDismiss()
                                            navController.navigate("artist/${item.id}")
                                        }
                                    )

                                    is Playlist -> PlaylistListItem(
                                        playlist = item,
                                        modifier = Modifier.clickable {
                                            onDismiss()
                                            navController.navigate("local_playlist/${item.id}")
                                        }
                                    )
                                }
                                if (!isLast) {
                                    GlasmioHairlineDivider(insetStart = 72.dp)
                                }
                            }
                        }
                    }
                }

                if (result.query.isNotEmpty() && result.map.isEmpty()) {
                    item(key = "no_result") {
                        val cardShape = RoundedCornerShape(20.dp)
                        Surface(
                            shape = cardShape,
                            color = glasmioColors.elevatedBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                                .animateItem()
                                .border(0.5.dp, glasmioColors.separator.copy(alpha = 0.5f), cardShape)
                        ) {
                            EmptyPlaceholder(
                                icon = Icons.Rounded.Search,
                                text = stringResource(R.string.no_results_found),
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
    }
}