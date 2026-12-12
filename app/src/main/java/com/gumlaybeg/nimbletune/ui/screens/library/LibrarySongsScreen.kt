package com.gumlaybeg.nimbletune.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachReversed
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_HEADER
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_SONG
import com.gumlaybeg.nimbletune.constants.SongFilter
import com.gumlaybeg.nimbletune.constants.SongFilterKey
import com.gumlaybeg.nimbletune.constants.SongSortDescendingKey
import com.gumlaybeg.nimbletune.constants.SongSortType
import com.gumlaybeg.nimbletune.constants.SongSortTypeKey
import com.gumlaybeg.nimbletune.extensions.isSyncEnabled
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.ui.component.ChipsRow
import com.gumlaybeg.nimbletune.ui.component.EmptyPlaceholder
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.gumlaybeg.nimbletune.ui.component.HideOnScrollFAB
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.SelectHeader
import com.gumlaybeg.nimbletune.ui.component.SongListItem
import com.gumlaybeg.nimbletune.ui.component.SortHeader
import com.gumlaybeg.nimbletune.ui.component.glassContainerColor
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.liquidGlassRim
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import com.gumlaybeg.nimbletune.viewmodels.LibrarySongsViewModel

@Composable
fun LibrarySongsScreen(
    navController: NavController,
    viewModel: LibrarySongsViewModel = hiltViewModel(),
    libraryFilterContent: @Composable (() -> Unit)? = null
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val snackbarHostState = remember { SnackbarHostState() }

    var filter by rememberEnumPreference(SongFilterKey, SongFilter.LIKED)
    libraryFilterContent?.let { filter = SongFilter.LIBRARY }

    val (sortType, onSortTypeChange) = rememberEnumPreference(SongSortTypeKey, SongSortType.CREATE_DATE)
    val (sortDescending, onSortDescendingChange) = rememberPreference(SongSortDescendingKey, true)

    val songs by viewModel.allSongs.collectAsState()
    val playableSongs = remember(songs) {
        songs?.filterNot { it.id.startsWith("ytp_") }.orEmpty()
    }
    val isSyncingRemoteLikedSongs by viewModel.isSyncingRemoteLikedSongs.collectAsState()
    val isSyncingRemoteSongs by viewModel.isSyncingRemoteSongs.collectAsState()

    val lazyListState = rememberLazyListState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val scrollToTop = backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            lazyListState.animateScrollToItem(0)
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
        }
    }

    // multiselect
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

    LaunchedEffect(inSelectMode) {
        backStackEntry?.savedStateHandle?.set("inSelectMode", inSelectMode)
    }

    LaunchedEffect(playableSongs) {
        selection.fastForEachReversed { songId ->
            if (playableSongs.find { it.id == songId } == null) {
                selection.remove(songId)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (context.isSyncEnabled()) {
            when (filter) {
                SongFilter.LIKED -> viewModel.syncLikedSongs()
                SongFilter.LIBRARY -> viewModel.syncLibrarySongs()
                else -> return@LaunchedEffect
            }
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
            ChipsRow(
                chips = listOf(
                    SongFilter.LIKED to stringResource(R.string.filter_liked),
                    SongFilter.LIBRARY to stringResource(R.string.filter_library),
                    SongFilter.DOWNLOADED to stringResource(R.string.filter_downloaded)
                ),
                currentValue = filter,
                onValueUpdate = {
                    filter = it
                    if (context.isSyncEnabled()) {
                        if (it == SongFilter.LIKED) viewModel.syncLikedSongs()
                        else if (it == SongFilter.LIBRARY) viewModel.syncLibrarySongs()
                    }
                },
                isLoading = { itemFilter ->
                    (itemFilter == SongFilter.LIKED && isSyncingRemoteLikedSongs) ||
                        (itemFilter == SongFilter.LIBRARY && isSyncingRemoteSongs)
                },
                modifier = Modifier.padding(vertical = 2.dp)
            )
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
                if (inSelectMode && songs != null) {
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
                        sortTypeText = { type ->
                            when (type) {
                                SongSortType.CREATE_DATE -> if (filter == SongFilter.LIKED) R.string.sort_by_like_date else R.string.sort_by_create_date
                                SongSortType.MODIFIED_DATE -> R.string.sort_by_date_modified
                                SongSortType.RELEASE_DATE -> R.string.sort_by_date_released
                                SongSortType.NAME -> R.string.sort_by_name
                                SongSortType.ARTIST -> R.string.sort_by_artist
                                SongSortType.PLAY_TIME -> R.string.sort_by_play_time
                                SongSortType.PLAY_COUNT -> R.string.sort_by_play_count
                            }
                        }
                    )

                    Spacer(Modifier.weight(1f))

                    songs?.let { list ->
                        Surface(
                            shape = CircleShape,
                            color = glassContainerColor(MaterialTheme.colorScheme.secondaryContainer),
                            modifier = Modifier.liquidGlassRim(CircleShape)
                        ) {
                            Text(
                                text = pluralStringResource(R.plurals.n_song, list.size, list.size),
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
    }

    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()

    val shuffleBackdrop = rememberLayerBackdrop()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = awareInsets.calculateTopPadding() + 4.dp,
                bottom = awareInsets.calculateBottomPadding() + 24.dp,
            ),
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(shuffleBackdrop)
        ) {
            item(
                key = "header",
                contentType = CONTENT_TYPE_HEADER
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    libraryFilterContent?.let { it() } ?: filterContent()
                    headerContent()
                }
            }

            songs?.let { list ->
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
                                icon = Icons.Rounded.MusicNote,
                                text = stringResource(R.string.library_song_empty),
                            )
                        }
                    }
                }
                itemsIndexed(
                    items = list,
                    key = { _, item -> item.id },
                    contentType = { _, _ -> CONTENT_TYPE_SONG }
                ) { index, song ->
                    val isPremiumTrack = song.id.startsWith("ytp_")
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
                        SongListItem(
                            song = song,
                            showInLibraryIcon = filter != SongFilter.LIBRARY,
                            onPlay = {
                                if (isPremiumTrack || playableSongs.isEmpty()) return@SongListItem
                                val startIdx = playableSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                playerConnection.playQueue(
                                    ListQueue(
                                        title = context.getString(R.string.queue_all_songs),
                                        items = playableSongs.map { it.toMediaMetadata() },
                                        startIndex = startIdx
                                    )
                                )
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
        }

        HideOnScrollFAB(
            visible = playableSongs.isNotEmpty(),
            lazyListState = lazyListState,
            icon = Icons.Rounded.Shuffle,
            backdrop = shuffleBackdrop,
            onClick = {
                playerConnection.playQueue(
                    ListQueue(
                        title = context.getString(R.string.queue_all_songs),
                        items = playableSongs.map { it.toMediaMetadata() },
                        startShuffled = true,
                    )
                )
            }
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .align(Alignment.BottomCenter)
        )
    }
}

