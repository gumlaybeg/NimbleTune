package com.gumlaybeg.nimbletune.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalDatabase
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.SuggestionItemHeight
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.SearchBarIconOffsetX
import com.gumlaybeg.nimbletune.ui.component.SwipeToQueueBox
import com.gumlaybeg.nimbletune.ui.component.YouTubeListItem
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioHairlineDivider
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTheme
import com.gumlaybeg.nimbletune.ui.menu.YouTubeAlbumMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeArtistMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubePlaylistMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeSongMenu
import com.gumlaybeg.nimbletune.viewmodels.OnlineSearchSuggestionViewModel
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import kotlinx.coroutines.flow.drop

@Composable
fun OnlineSearchScreen(
    query: String,
    onQueryChange: (TextFieldValue) -> Unit,
    navController: NavController,
    onSearch: (String) -> Unit,
    onDismiss: () -> Unit,
    viewModel: OnlineSearchSuggestionViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val context = LocalContext.current
    val database = LocalDatabase.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val scope = rememberCoroutineScope()

    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val viewState by viewModel.viewState.collectAsState()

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

    val glasmioColors = GlasmioTheme.colors
    val totalSuggestionCount = viewState.history.size + viewState.suggestions.size

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glasmioColors.groupedBackground)
    ) {
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (query.isBlank()) {
                item(key = "music_recognition_banner") {
                    val bannerShape = RoundedCornerShape(18.dp)
                    Surface(
                        onClick = {
                            onDismiss()
                            navController.navigate("recognize")
                        },
                        shape = bannerShape,
                        color = glasmioColors.elevatedBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .border(
                                width = 0.5.dp,
                                color = glasmioColors.separator.copy(alpha = if (glasmioColors.isDark) 0.45f else 0.55f),
                                shape = bannerShape,
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(glasmioColors.accent.copy(alpha = if (glasmioColors.isDark) 0.22f else 0.12f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = stringResource(R.string.music_recognition),
                                    tint = glasmioColors.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.music_recognition),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = glasmioColors.content
                                )
                                Text(
                                    text = stringResource(R.string.recognition_tap_to_sing),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glasmioColors.secondaryContent
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = glasmioColors.tertiaryContent
                            )
                        }
                    }
                }
            }

            itemsIndexed(
                items = viewState.history,
                key = { _, it -> it.query }
            ) { index, history ->
                val isFirst = index == 0
                val isLast = index == totalSuggestionCount - 1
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
                        SuggestionItem(
                            query = history.query,
                            online = false,
                            onClick = {
                                onSearch(history.query)
                                onDismiss()
                            },
                            onDelete = {
                                database.query {
                                    delete(history)
                                }
                            },
                            onFillTextField = {
                                onQueryChange(
                                    TextFieldValue(
                                        text = history.query,
                                        selection = TextRange(history.query.length)
                                    )
                                )
                            }
                        )
                        if (!isLast) {
                            GlasmioHairlineDivider(insetStart = 52.dp)
                        }
                    }
                }
            }

            itemsIndexed(
                items = viewState.suggestions,
                key = { _, it -> it }
            ) { index, suggestion ->
                val globalIndex = viewState.history.size + index
                val isFirst = globalIndex == 0
                val isLast = globalIndex == totalSuggestionCount - 1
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
                        SuggestionItem(
                            query = suggestion,
                            online = true,
                            onClick = {
                                onSearch(suggestion)
                                onDismiss()
                            },
                            onFillTextField = {
                                onQueryChange(
                                    TextFieldValue(
                                        text = suggestion,
                                        selection = TextRange(suggestion.length)
                                    )
                                )
                            }
                        )
                        if (!isLast) {
                            GlasmioHairlineDivider(insetStart = 52.dp)
                        }
                    }
                }
            }

            if (viewState.items.isNotEmpty() && totalSuggestionCount > 0) {
                item(key = "results_spacer") {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            itemsIndexed(
                items = viewState.items,
                key = { _, it -> it.id }
            ) { index, item ->
                val isFirst = index == 0
                val isLast = index == viewState.items.lastIndex
                val rowShape = RoundedCornerShape(
                    topStart = if (isFirst) 18.dp else 0.dp,
                    topEnd = if (isFirst) 18.dp else 0.dp,
                    bottomStart = if (isLast) 18.dp else 0.dp,
                    bottomEnd = if (isLast) 18.dp else 0.dp,
                )
                val content: @Composable () -> Unit = {
                    Surface(
                        shape = rowShape,
                        color = glasmioColors.elevatedBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            YouTubeListItem(
                                item = item,
                                isActive = when (item) {
                                    is SongItem -> mediaMetadata?.id == item.id
                                    is AlbumItem -> mediaMetadata?.album?.id == item.id
                                    else -> false
                                },
                                isPlaying = isPlaying,
                                trailingContent = {
                                    if (!item.isPremiumLocked) {
                                        IconButton(
                                            onClick = {
                                                menuState.show {
                                                    when (item) {
                                                        is SongItem ->
                                                            YouTubeSongMenu(
                                                                song = item,
                                                                navController = navController,
                                                                onDismiss = menuState::dismiss,
                                                            )

                                                        is AlbumItem ->
                                                            YouTubeAlbumMenu(
                                                                albumItem = item,
                                                                navController = navController,
                                                                onDismiss = menuState::dismiss,
                                                            )

                                                        is ArtistItem ->
                                                            YouTubeArtistMenu(
                                                                artist = item,
                                                                onDismiss = menuState::dismiss,
                                                            )

                                                        is PlaylistItem ->
                                                            YouTubePlaylistMenu(
                                                                playlist = item,
                                                                coroutineScope = scope,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = stringResource(R.string.more_options)
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.clickable(enabled = !item.isPremiumLocked) {
                                    if (item.isPremiumLocked) return@clickable
                                    when (item) {
                                        is SongItem -> {
                                            if (item.id == mediaMetadata?.id) {
                                                playerConnection.player.togglePlayPause()
                                            } else {
                                                val songSuggestions = viewState.items
                                                    .filterIsInstance<SongItem>()
                                                    .filterNot { it.isPremiumLocked }
                                                if (songSuggestions.isNotEmpty()) {
                                                    playerConnection.playQueue(
                                                        ListQueue(
                                                            title = "${context.getString(R.string.queue_searched_songs_ot)} $query",
                                                            items = songSuggestions.map { it.toMediaMetadata() },
                                                            startIndex = songSuggestions.indexOf(item).coerceAtLeast(0)
                                                        ),
                                                        replace = true,
                                                    )
                                                    onDismiss()
                                                }
                                            }
                                        }

                                        is AlbumItem -> {
                                            navController.navigate("album/${item.id}")
                                            onDismiss()
                                        }

                                        is ArtistItem -> {
                                            navController.navigate("artist/${item.id}")
                                            onDismiss()
                                        }

                                        is PlaylistItem -> {
                                            navController.navigate("online_playlist/${item.id}")
                                            onDismiss()
                                        }
                                    }
                                }
                            )
                            if (!isLast) {
                                GlasmioHairlineDivider(insetStart = 72.dp)
                            }
                        }
                    }
                }

                if (item !is SongItem) {
                    content()
                } else {
                    SwipeToQueueBox(
                        item = item.toMediaItem(),
                        content = { content() },
                        snackbarHostState = snackbarHostState,
                        enabled = !item.isPremiumLocked
                    )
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

@Composable
fun SuggestionItem(
    modifier: Modifier = Modifier,
    query: String,
    online: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit = {},
    onFillTextField: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(SuggestionItemHeight)
            .clickable(onClick = onClick)
            .padding(end = SearchBarIconOffsetX)
    ) {
        Icon(
            if (online) Icons.Rounded.Search else Icons.Rounded.History,
            contentDescription = null,
            tint = GlasmioTheme.colors.secondaryContent,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Text(
            text = query,
            color = GlasmioTheme.colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (!online) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.alpha(0.6f)
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.delete)
                )
            }
        }

        IconButton(
            onClick = onFillTextField,
            modifier = Modifier.alpha(0.6f)
        ) {
            Icon(
                Icons.Rounded.ArrowOutward,
                contentDescription = query
            )
        }
    }
}
