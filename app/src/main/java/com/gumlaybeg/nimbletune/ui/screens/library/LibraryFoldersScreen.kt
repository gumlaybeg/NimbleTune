package com.gumlaybeg.nimbletune.ui.screens.library

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastSumBy
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.gumlaybeg.nimbletune.LocalDatabase
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_FOLDER
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_HEADER
import com.gumlaybeg.nimbletune.constants.CONTENT_TYPE_SONG
import com.gumlaybeg.nimbletune.constants.FlatSubfoldersKey
import com.gumlaybeg.nimbletune.constants.LastLocalScanKey
import com.gumlaybeg.nimbletune.constants.SongSortDescendingKey
import com.gumlaybeg.nimbletune.constants.SongSortType
import com.gumlaybeg.nimbletune.constants.SongSortTypeKey
import com.gumlaybeg.nimbletune.db.entities.Song
import com.gumlaybeg.nimbletune.models.DirectoryTree
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.ui.component.HideOnScrollFAB
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.SelectHeader
import com.gumlaybeg.nimbletune.ui.component.SongFolderItem
import com.gumlaybeg.nimbletune.ui.component.SongListItem
import com.gumlaybeg.nimbletune.ui.component.SortHeader
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.gumlaybeg.nimbletune.ui.component.glassContainerColor
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.liquidGlassRim
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.component.pointerGlassLiftSquash
import com.gumlaybeg.nimbletune.ui.utils.uninitializedDirectoryTree
import com.gumlaybeg.nimbletune.utils.numberToAlpha
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import com.gumlaybeg.nimbletune.viewmodels.LibrarySongsViewModel
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Stack

@SuppressLint("StateFlowValueCalledInComposition")
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryFoldersScreen(
    navController: NavController,
    viewModel: LibrarySongsViewModel = hiltViewModel(),
    filterContent: @Composable (() -> Unit)? = null
) {
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val snackbarHostState = remember { SnackbarHostState() }

    val songs by viewModel.localSongDirectoryTree.collectAsState()

    val folderStack = remember { Stack<DirectoryTree>() }
    val flatSubfolders by rememberPreference(FlatSubfoldersKey, defaultValue = true)
    val lastLocalScan by rememberPreference(LastLocalScanKey, LocalDateTime.now().atOffset(ZoneOffset.UTC).toEpochSecond())

    val (sortType, onSortTypeChange) = rememberEnumPreference(SongSortTypeKey, SongSortType.CREATE_DATE)
    val (sortDescending, onSortDescendingChange) = rememberPreference(SongSortDescendingKey, true)

    val lazyListState = rememberLazyListState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val scrollToTop = backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

    LaunchedEffect(flatSubfolders, lastLocalScan) {
        folderStack.clear()
    }

    var currDir by remember {
        mutableStateOf(uninitializedDirectoryTree)
    }

    LaunchedEffect(songs) {
        if (songs == uninitializedDirectoryTree) {
            viewModel.localSongDirectoryTree.value = viewModel.getLocalSongs(database).value
        }

        folderStack.clear()
        if (songs == uninitializedDirectoryTree) {
            folderStack.push(uninitializedDirectoryTree)
        } else {
            folderStack.push(
                if (flatSubfolders) songs!!.toFlattenedTree()
                else songs
            )

            currDir = folderStack.peek()
        }
    }

    val mutableSongs = remember {
        mutableStateListOf<Song>()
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

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            lazyListState.animateScrollToItem(0)
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
        }
    }

    LaunchedEffect(sortType, sortDescending, currDir) {
        val tempList = currDir.files.map { it }.toMutableList()
        tempList.sortBy {
            when (sortType) {
                SongSortType.CREATE_DATE -> numberToAlpha(it.song.inLibrary?.toEpochSecond(ZoneOffset.UTC) ?: -1L)
                SongSortType.MODIFIED_DATE -> numberToAlpha(it.song.getDateModifiedLong() ?: -1L)
                SongSortType.RELEASE_DATE -> numberToAlpha(it.song.getDateLong() ?: -1L)
                SongSortType.NAME -> it.song.title.lowercase()
                SongSortType.ARTIST -> it.artists.joinToString { artist -> artist.name }.lowercase()
                SongSortType.PLAY_TIME -> numberToAlpha(it.song.totalPlayTime)
                SongSortType.PLAY_COUNT -> numberToAlpha((it.playCount?.fastSumBy { it.count })?.toLong() ?: 0L)
            }
        }
        currDir.subdirs.sortBy { it.currentDir.lowercase() }

        if (sortDescending) {
            currDir.subdirs.reverse()
            tempList.reverse()
        }

        mutableSongs.clear()
        mutableSongs.addAll(tempList)
    }

    BackHandler(folderStack.size > 1) {
        folderStack.pop()
        currDir = folderStack.peek()
    }

    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()
    val playableSongs = remember(mutableSongs.toList()) {
        mutableSongs.filterNot { it.id.startsWith("ytp_") }
    }
    val folderPrefixCount = if (folderStack.size > 1) 1 else 0
    val totalFolderCount = folderPrefixCount + currDir.subdirs.size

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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    filterContent?.let { it() }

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
                                    sortTypeText = { type ->
                                        when (type) {
                                            SongSortType.CREATE_DATE -> R.string.sort_by_create_date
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

                                Surface(
                                    shape = CircleShape,
                                    color = glassContainerColor(MaterialTheme.colorScheme.secondaryContainer),
                                    modifier = Modifier.liquidGlassRim(CircleShape)
                                ) {
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.n_song, currDir.toList().size, currDir.toList().size
                                        ),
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

            if (folderStack.size > 1) {
                item(
                    key = "previous",
                    contentType = CONTENT_TYPE_FOLDER
                ) {
                    val prevShape = listItemShape(index = 0, total = totalFolderCount)
                    Surface(
                        shape = prevShape,
                        color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 1.5.dp)
                            .interactiveGlassSurface(shape = prevShape)
                            .pointerGlassLiftSquash()
                            .animateItem()
                    ) {
                        SongFolderItem(
                            folderTitle = "..",
                            subtitle = "Previous folder",
                            modifier = Modifier.clickable {
                                if (folderStack.size > 1) {
                                    folderStack.pop()
                                    currDir = folderStack.peek()
                                }
                            }
                        )
                    }
                }
            }

            itemsIndexed(
                items = currDir.subdirs,
                key = { _, item -> item.uid },
                contentType = { _, _ -> CONTENT_TYPE_FOLDER }
            ) { index, folder ->
                val folderShape = listItemShape(index = folderPrefixCount + index, total = totalFolderCount)
                Surface(
                    shape = folderShape,
                    color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.5.dp)
                        .interactiveGlassSurface(shape = folderShape)
                        .pointerGlassLiftSquash()
                        .animateItem()
                ) {
                    SongFolderItem(
                        folder = folder,
                        subtitle = "${folder.toList().size} Song${if (folder.toList().size > 1) "" else "s"}",
                        modifier = Modifier.combinedClickable {
                            currDir = folderStack.push(folder)
                        },
                        menuState = menuState,
                        navController = navController
                    )
                }
            }

            if (currDir.subdirs.isNotEmpty() && mutableSongs.isNotEmpty()) {
                item(
                    key = "folder_songs_divider",
                ) {
                    HorizontalDivider(
                        thickness = DividerDefaults.Thickness,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                    )
                }
            }

            itemsIndexed(
                items = mutableSongs,
                key = { _, item -> item.id },
                contentType = { _, _ -> CONTENT_TYPE_SONG }
            ) { index, song ->
                val isPremiumTrack = song.id.startsWith("ytp_")
                val songShape = listItemShape(index = index, total = mutableSongs.size)
                Surface(
                    shape = songShape,
                    color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.5.dp)
                        .interactiveGlassSurface(shape = songShape)
                        .animateItem()
                ) {
                    SongListItem(
                        song = song,
                        onPlay = {
                            if (isPremiumTrack || playableSongs.isEmpty()) return@SongListItem
                            val startIdx = playableSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                            playerConnection.playQueue(
                                ListQueue(
                                    title = currDir.currentDir,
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

        HideOnScrollFAB(
            visible = currDir.toList().any { !it.id.startsWith("ytp_") },
            lazyListState = lazyListState,
            icon = Icons.Rounded.Shuffle,
            backdrop = shuffleBackdrop,
            onClick = {
                val items = currDir.toSortedList(sortType, sortDescending)
                    .filterNot { it.id.startsWith("ytp_") }
                if (items.isNotEmpty()) {
                    playerConnection.playQueue(
                        ListQueue(
                            title = currDir.currentDir,
                            items = items.map { it.toMediaMetadata() },
                            startShuffled = true
                        )
                    )
                }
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

