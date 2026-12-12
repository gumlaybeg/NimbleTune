package com.gumlaybeg.nimbletune.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import com.gumlaybeg.nimbletune.ui.component.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastForEachReversed
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalDatabase
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.HistorySource
import com.gumlaybeg.nimbletune.constants.InnerTubeCookieKey
import com.gumlaybeg.nimbletune.db.entities.EventWithSong
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.ui.component.HideOnScrollFAB
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.gumlaybeg.nimbletune.ui.component.NavigationTitle
import com.gumlaybeg.nimbletune.ui.component.SelectHeader
import com.gumlaybeg.nimbletune.ui.component.SongListItem
import com.gumlaybeg.nimbletune.ui.component.SwipeToQueueBox
import com.gumlaybeg.nimbletune.ui.component.YouTubeListItem
import com.gumlaybeg.nimbletune.ui.component.glassContainerColor
import com.gumlaybeg.nimbletune.ui.component.glassTopAppBarColors
import com.gumlaybeg.nimbletune.ui.component.glassTopBarSurface
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.component.pointerGlassLiftSquash
import com.gumlaybeg.nimbletune.ui.menu.YouTubeSongMenu
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.utils.rememberPreference
import com.gumlaybeg.nimbletune.viewmodels.DateAgo
import com.gumlaybeg.nimbletune.viewmodels.HistoryViewModel
import com.music.innertube.utils.parseCookieString
import java.time.format.DateTimeFormatter

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun HistoryScreen(
    navController: NavController,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val database = LocalDatabase.current
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    val historySource by viewModel.historySource.collectAsState()
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(isSearching) {
        if (isSearching) {
            focusRequester.requestFocus()
        }
    }
    if (isSearching) {
        BackHandler {
            isSearching = false
            query = TextFieldValue()
        }
    }


    var inSelectMode by rememberSaveable { mutableStateOf(false) }
    val selection = rememberSaveable(
        saver = listSaver<MutableList<Long>, Long>(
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

    // no multiselect for remote hisory (yet)
    val historyPage by viewModel.historyPage

    val innerTubeCookie by rememberPreference(InnerTubeCookieKey, "")
    val isLoggedIn = remember(innerTubeCookie) {
        "SAPISID" in parseCookieString(innerTubeCookie)
    }

    fun dateAgoToString(dateAgo: DateAgo): String {
        return when (dateAgo) {
            DateAgo.Today -> context.getString(R.string.today)
            DateAgo.Yesterday -> context.getString(R.string.yesterday)
            DateAgo.ThisWeek -> context.getString(R.string.this_week)
            DateAgo.LastWeek -> context.getString(R.string.last_week)
            is DateAgo.Other -> dateAgo.date.format(DateTimeFormatter.ofPattern("yyyy/MM"))
        }
    }

    val eventsMap by viewModel.events.collectAsState()
    val filteredEventsMap = remember(eventsMap, query) {
        if (query.text.isEmpty()) eventsMap
        else eventsMap
            .mapValues { (_, songs) ->
                songs.filter { song ->
                    song.song.title.contains(query.text, ignoreCase = true) ||
                            song.song.artists.fastAny { it.name.contains(query.text, ignoreCase = true) }
                }
            }
            .filterValues { it.isNotEmpty() }
    }
    val filteredEventIndex: Map<Long, EventWithSong> by remember(filteredEventsMap) {
        derivedStateOf {
            filteredEventsMap.flatMap { it.value }.associateBy { it.event.id }
        }
    }
    LaunchedEffect(filteredEventsMap) {
        selection.fastForEachReversed { eventId ->
            if (filteredEventIndex[eventId] == null) {
                selection.remove(eventId)
            }
        }
    }

    val lazyListState = rememberLazyListState()
    val shuffleBackdrop = rememberLayerBackdrop()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = lazyListState,
            contentPadding = LocalPlayerAwareWindowInsets.current
                .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                .union(WindowInsets.ime)
                .asPaddingValues(),
            modifier = Modifier
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current
                        .only(WindowInsetsSides.Top)
                )
                .layerBackdrop(shuffleBackdrop)
        ) {
            stickyHeader(
                key = "searchbar"
            ) {
                if (isSearching) {
                    Surface(
                        shape = CircleShape,
                        color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .interactiveGlassSurface(
                                shape = CircleShape,
                                fallbackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            IconButton(
                                onClick = { isSearching = true }
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null
                                )
                            }
                            TextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.search),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleMedium,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    disabledIndicatorColor = Color.Transparent,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(1.dp)) // for Compose ui 1.8
            }

            if (isLoggedIn) {
                item(key = "history_source_selector") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        ToggleButton(
                            checked = historySource == HistorySource.LOCAL,
                            onCheckedChange = { if (it) viewModel.historySource.value = HistorySource.LOCAL },
                            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .pointerGlassLiftSquash(selected = historySource == HistorySource.LOCAL)
                                .testTag("history_source_local")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.local_history),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        ToggleButton(
                            checked = historySource == HistorySource.REMOTE,
                            onCheckedChange = {
                                if (it) {
                                    viewModel.historySource.value = HistorySource.REMOTE
                                    viewModel.fetchRemoteHistory()
                                }
                            },
                            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .pointerGlassLiftSquash(selected = historySource == HistorySource.REMOTE)
                                .testTag("history_source_remote")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudQueue,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.remote_history),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (historySource == HistorySource.REMOTE && isLoggedIn) {
                val page = historyPage
                if (page == null) {
                    item(key = "remote_history_loading") {
                        val loadingShape = RoundedCornerShape(32.dp)
                        Surface(
                            shape = loadingShape,
                            color = glassContainerColor(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                                .interactiveGlassSurface(shape = loadingShape)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 56.dp, horizontal = 24.dp)
                            ) {
                                ContainedLoadingIndicator(modifier = Modifier.size(56.dp))
                                Text(
                                    text = stringResource(R.string.remote_history),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    page.sections?.forEach { section ->
                        stickyHeader {
                            NavigationTitle(
                                title = section.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background)
                            )
                        }

                        val playableSectionSongs = section.songs.filterNot { it.isPremiumLocked }
                        itemsIndexed(
                            items = section.songs,
                            key = { _, song -> "${section.title}_${song.id}" }
                        ) { index, song ->
                            val isPremium = song.isPremiumLocked
                            val itemShape = listItemShape(
                                index = index,
                                total = section.songs.size,
                                cornerRadius = 24.dp,
                                innerRadius = 6.dp
                            )
                            val content: @Composable () -> Unit = {
                                Surface(
                                    shape = itemShape,
                                    color = glassContainerColor(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 1.5.dp)
                                        .interactiveGlassSurface(
                                            shape = itemShape,
                                            selected = song.id == mediaMetadata?.id,
                                        )
                                ) {
                                    YouTubeListItem(
                                        item = song,
                                        isActive = song.id == mediaMetadata?.id,
                                        isPlaying = isPlaying,
                                        trailingContent = {
                                            if (!isPremium) {
                                                IconButton(
                                                    onClick = {
                                                        menuState.show {
                                                            YouTubeSongMenu(
                                                                song = song,
                                                                navController = navController,
                                                                onDismiss = menuState::dismiss
                                                            )
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.MoreVert,
                                                        contentDescription = null
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                enabled = !isPremium,
                                                onClick = {
                                                    if (song.id == mediaMetadata?.id) {
                                                        playerConnection.player.togglePlayPause()
                                                    } else if (playableSectionSongs.isNotEmpty()) {
                                                        val startIdx = playableSectionSongs
                                                            .indexOfFirst { it.id == song.id }
                                                            .coerceAtLeast(0)
                                                        playerConnection.playQueue(
                                                            ListQueue(
                                                                title = context.getString(R.string.queue_remote_history),
                                                                items = playableSectionSongs.map { it.toMediaMetadata() },
                                                                startIndex = startIdx
                                                            )
                                                        )
                                                    }
                                                },
                                                onLongClick = {
                                                    menuState.show {
                                                        YouTubeSongMenu(
                                                            song = song,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                    }
                                                }
                                            )
                                    )
                                }
                            }

                            SwipeToQueueBox(
                                item = song.toMediaItem(),
                                content = { content() },
                                snackbarHostState = snackbarHostState,
                                enabled = !isPremium,
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            } else {
                filteredEventsMap.forEach { (dateAgo, eventsGroup) ->
                    stickyHeader {
                        NavigationTitle(
                            title = dateAgoToString(dateAgo),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                        ) {
                            Spacer(modifier = Modifier.width(16.dp))

                            if (inSelectMode) {
                                val playableEvents = eventsMap.flatMap { group ->
                                    group.value.filterNot { it.song.id.startsWith("ytp_") }
                                }
                                SelectHeader(
                                    selectedItems = playableEvents
                                        .filter { it.event.id in selection }
                                        .map { it.song.toMediaMetadata() },
                                    totalItemCount = playableEvents.size,
                                    onSelectAll = {
                                        selection.clear()
                                        selection.addAll(playableEvents.map { it.event.id })
                                    },
                                    onDeselectAll = { selection.clear() },
                                    menuState = menuState,
                                    onDismiss = onExitSelectionMode,
                                    onRemoveFromHistory = {
                                        val sel = selection.mapNotNull { eventId ->
                                            filteredEventIndex[eventId]?.event
                                        }
                                        database.query {
                                            sel.forEach {
                                                delete(it)
                                            }
                                        }
                                    },
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))
                        }
                    }

                    val playableEventsGroup = eventsGroup.filterNot { it.song.id.startsWith("ytp_") }
                    itemsIndexed(
                        items = eventsGroup,
                        key = { _, event -> event.event.id }
                    ) { index, event ->
                        val itemShape = listItemShape(
                            index = index,
                            total = eventsGroup.size,
                            cornerRadius = 24.dp,
                            innerRadius = 6.dp
                        )
                        val isSelected = selection.contains(event.event.id)
                        Surface(
                            shape = itemShape,
                            color = glassContainerColor(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 1.5.dp)
                                .interactiveGlassSurface(
                                    shape = itemShape,
                                    selected = isSelected || event.song.id == mediaMetadata?.id,
                                )
                                .animateItem()
                        ) {
                            SongListItem(
                                song = event.song,
                                onPlay = {
                                    if (event.song.id == mediaMetadata?.id) {
                                        playerConnection.player.togglePlayPause()
                                    } else if (playableEventsGroup.isNotEmpty()) {
                                        val startIdx = playableEventsGroup
                                            .indexOfFirst { it.event.id == event.event.id }
                                            .coerceAtLeast(0)
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = "${context.getString(R.string.queue_local_history)}: ${
                                                    dateAgoToString(
                                                        dateAgo
                                                    )
                                                }",
                                                items = playableEventsGroup.map { it.song.toMediaMetadata() },
                                                startIndex = startIdx
                                            )
                                        )
                                    }
                                },
                                onSelectedChange = {
                                    inSelectMode = true
                                    if (it) {
                                        selection.add(event.event.id)
                                    } else {
                                        selection.remove(event.event.id)
                                    }
                                },
                                inSelectMode = inSelectMode,
                                isSelected = selection.contains(event.event.id),
                                navController = navController,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        val playableFilteredSongs = filteredEventIndex.values.filterNot { it.song.id.startsWith("ytp_") }
        HideOnScrollFAB(
            visible = playableFilteredSongs.isNotEmpty(),
            lazyListState = lazyListState,
            icon = R.drawable.shuffle,
            backdrop = shuffleBackdrop,
            onClick = {
                playerConnection.playQueue(
                    ListQueue(
                        title = context.getString(R.string.history),
                        items = playableFilteredSongs.map { it.song.toMediaMetadata() },
                        startShuffled = true,
                    )
                )
            }
        )
        TopAppBar(
            title = { Text(stringResource(R.string.history)) },
            navigationIcon = {
                IconButton(
                    onClick = {
                        if (isSearching) {
                            isSearching = false
                            query = TextFieldValue()
                        } else {
                            navController.navigateUp()
                        }
                    },
                    onLongClick = {
                        if (!isSearching) {
                            navController.backToMain()
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null
                    )
                }
            },
            actions = {
                if (!isSearching) {
                    IconButton(
                        onClick = { isSearching = true }
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null
                        )
                    }
                }
            },
            colors = glassTopAppBarColors(
                fallbackColor = Color.Transparent,
                scrolledFallbackColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
            ),
            modifier = Modifier.glassTopBarSurface(shuffleBackdrop),
        )
    }
}
