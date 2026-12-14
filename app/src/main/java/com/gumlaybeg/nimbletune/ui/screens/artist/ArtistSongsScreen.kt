package com.gumlaybeg.nimbletune.ui.screens.artist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.ArtistSongSortDescendingKey
import com.gumlaybeg.nimbletune.constants.ArtistSongSortType
import com.gumlaybeg.nimbletune.constants.ArtistSongSortTypeKey
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_HEADER
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.ui.component.HideOnScrollFAB
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.SelectHeader
import com.gumlaybeg.nimbletune.ui.component.SongListItem
import com.gumlaybeg.nimbletune.ui.component.SortHeader
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTheme
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTopBar
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import com.gumlaybeg.nimbletune.viewmodels.ArtistSongsViewModel
import com.music.innertube.YouTube
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistSongsScreen(
    navController: NavController,
    @Suppress("UNUSED_PARAMETER") scrollBehavior: TopAppBarScrollBehavior,
    viewModel: ArtistSongsViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val colors = GlasmioTheme.colors
    val cardBorder = BorderStroke(0.5.dp, colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f))

    val (sortType, onSortTypeChange) = rememberEnumPreference(ArtistSongSortTypeKey, ArtistSongSortType.CREATE_DATE)
    val (sortDescending, onSortDescendingChange) = rememberPreference(ArtistSongSortDescendingKey, true)

    val artist by viewModel.artist.collectAsState()
    val songs by viewModel.songs.collectAsState()
    val playableSongs = remember(songs) {
        songs.filterNot { it.id.startsWith("ytp_") }
    }

    val lazyListState = rememberLazyListState()

    var inSelectMode by rememberSaveable { mutableStateOf(false) }
    val selection = rememberSaveable(
        saver = listSaver<MutableList<String>, String>(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { mutableStateListOf() }
    val onExitSelectionMode = {
        inSelectMode = false
        selection.clear()
    }
    if (inSelectMode) {
        BackHandler(onBack = onExitSelectionMode)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.groupedBackground)
    ) {
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(
                top = awareInsets.calculateTopPadding() + 8.dp,
                bottom = awareInsets.calculateBottomPadding() + 88.dp,
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            item(
                key = "header",
                contentType = CONTENT_TYPE_HEADER
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.elevatedBackground,
                    border = cardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        if (inSelectMode) {
                            SelectHeader(
                                selectedItems = selection.mapNotNull { songId ->
                                    playableSongs.find { it.id == songId }
                                }.map { it.toMediaMetadata() },
                                totalItemCount = playableSongs.size,
                                onSelectAll = {
                                    selection.clear()
                                    selection.addAll(playableSongs.map { it.id })
                                },
                                onDeselectAll = { selection.clear() },
                                menuState = menuState,
                                onDismiss = onExitSelectionMode
                            )
                        } else {
                            SortHeader(
                                sortType = sortType,
                                sortDescending = sortDescending,
                                onSortTypeChange = onSortTypeChange,
                                onSortDescendingChange = onSortDescendingChange,
                                sortTypeText = { sortType ->
                                    when (sortType) {
                                        ArtistSongSortType.CREATE_DATE -> R.string.sort_by_create_date
                                        ArtistSongSortType.NAME -> R.string.sort_by_name
                                        ArtistSongSortType.PLAY_TIME -> R.string.sort_by_play_time
                                    }
                                }
                            )

                            Spacer(Modifier.weight(1f))

                            Text(
                                text = pluralStringResource(R.plurals.n_song, songs.size, songs.size),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = colors.secondaryContent,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                    }
                }
            }

            itemsIndexed(
                items = songs,
                key = { _, item -> item.id }
            ) { index, song ->
                val isPremiumTrack = song.id.startsWith("ytp_")
                val cardShape = listItemShape(index = index, total = songs.size)
                Surface(
                    shape = cardShape,
                    color = colors.elevatedBackground,
                    border = cardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 1.5.dp)
                        .animateItem()
                ) {
                    SongListItem(
                        song = song,
                        onPlay = {
                            if (isPremiumTrack || playableSongs.isEmpty()) return@SongListItem
                            val startIdx = playableSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                            viewModel.viewModelScope.launch(Dispatchers.IO) {
                                val playlistId = YouTube.artist(artist?.id!!).getOrNull()
                                    ?.artist?.shuffleEndpoint?.playlistId

                                CoroutineScope(Dispatchers.Main).launch {
                                    playerConnection.playQueue(
                                        ListQueue(
                                            title = artist?.artist?.name,
                                            items = playableSongs.map { it.toMediaMetadata() },
                                            startIndex = startIdx,
                                            playlistId = playlistId
                                        )
                                    )
                                }
                            }
                        },
                        onSelectedChange = { selected ->
                            if (isPremiumTrack) return@SongListItem
                            inSelectMode = true
                            if (selected) {
                                selection.add(song.id)
                            } else {
                                selection.remove(song.id)
                            }
                        },
                        inSelectMode = inSelectMode,
                        isSelected = selection.contains(song.id),
                        navController = navController,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        GlasmioTopBar(
            onBack = navController::navigateUp,
            onBackLongClick = navController::backToMain,
            backButtonModifier = Modifier.testTag("artist_songs_back"),
            title = artist?.artist?.name?.takeIf { it.isNotBlank() },
            titleAlpha = 1f,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        if (playableSongs.isNotEmpty()) {
            HideOnScrollFAB(
                lazyListState = lazyListState,
                icon = Icons.Rounded.Shuffle,
                onClick = {
                    playerConnection.playQueue(
                        ListQueue(
                            title = artist?.artist?.name,
                            items = playableSongs.map { it.toMediaMetadata() },
                            startShuffled = true,
                            playlistId = null,
                        )
                    )
                }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .align(Alignment.BottomCenter)
        )
    }
}