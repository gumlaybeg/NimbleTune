package com.gumlaybeg.nimbletune.ui.screens.artist

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.google.material.color.score.Score
import com.gumlaybeg.nimbletune.LocalDatabase
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.db.entities.ArtistEntity
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.playback.queues.YouTubeQueue
import com.gumlaybeg.nimbletune.ui.component.AlbumGridItem
import com.gumlaybeg.nimbletune.ui.component.FilledTonalButton
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LocalLiquidGlassEnabled
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.SongListItem
import com.gumlaybeg.nimbletune.ui.component.SwipeToQueueBox
import com.gumlaybeg.nimbletune.ui.component.YouTubeGridItem
import com.gumlaybeg.nimbletune.ui.component.YouTubeListItem
import com.gumlaybeg.nimbletune.ui.component.glassContentColor
import com.gumlaybeg.nimbletune.ui.component.glassLiftSquash
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.isGlassSupported
import com.gumlaybeg.nimbletune.ui.component.liquidGlass
import com.gumlaybeg.nimbletune.ui.component.pointerGlassLiftSquash
import com.gumlaybeg.nimbletune.ui.component.shimmer.ListItemPlaceHolder
import com.gumlaybeg.nimbletune.ui.component.shimmer.ShimmerHost
import com.gumlaybeg.nimbletune.ui.component.shimmer.TextPlaceholder
import com.gumlaybeg.nimbletune.ui.menu.AlbumMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeAlbumMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeArtistMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubePlaylistMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeSongMenu
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.ui.utils.resize
import com.gumlaybeg.nimbletune.viewmodels.ArtistViewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
)
@Composable
fun ArtistScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: ArtistViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val artistPage = viewModel.artistPage
    val libraryArtist by viewModel.libraryArtist.collectAsState()
    val librarySongs by viewModel.librarySongs.collectAsState()
    val libraryAlbums by viewModel.libraryAlbums.collectAsState()

    val totalPlayCount = remember(librarySongs) {
        librarySongs.sumOf { song -> song.playCount?.sumOf { it.count } ?: 0 }
    }

    val lazyListState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    var gradientColors by remember { mutableStateOf<List<Color>>(emptyList()) }
    val fallbackColor = MaterialTheme.colorScheme.surface.toArgb()
    val backgroundColor = MaterialTheme.colorScheme.background

    val thumbnail = artistPage?.artist?.thumbnail ?: libraryArtist?.artist?.thumbnailUrl
    val artistName = artistPage?.artist?.title ?: libraryArtist?.artist?.name ?: stringResource(R.string.unknown)
    val isLocalArtist = libraryArtist?.artist?.isLocalArtist == true
    val isArtistLoading = viewModel.isLoading && artistPage == null && !isLocalArtist
    val artistError = viewModel.error

    LaunchedEffect(thumbnail) {
        if (thumbnail != null && !thumbnail.startsWith("/storage")) {
            val request = ImageRequest.Builder(context)
                .data(thumbnail.resize(300, 300))
                .size(120, 120)
                .allowHardware(false)
                .build()

            val result = runCatching {
                context.imageLoader.execute(request).drawable
            }.getOrNull()

            val bitmap = (result as? BitmapDrawable)?.bitmap
            if (bitmap != null) {
                gradientColors = withContext(Dispatchers.Default) {
                    val swatches = Palette.from(bitmap)
                        .maximumColorCount(16)
                        .resizeBitmapArea(100 * 100)
                        .generate()
                        .swatches
                        .associate { it.rgb to it.population }

                    if (swatches.isEmpty()) {
                        emptyList()
                    } else {
                        Score.score(swatches, 5, fallbackColor, true)
                            .map { Color(it) }
                            .sortedByDescending { it.luminance() }
                    }
                }
            }
        } else {
            gradientColors = emptyList()
        }
    }

    val accentTint by animateColorAsState(
        targetValue = gradientColors.firstOrNull() ?: MaterialTheme.colorScheme.primary,
        animationSpec = tween(420),
        label = "appleArtistAccent",
    )

    val showTopBarTitle by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex > 0 || lazyListState.firstVisibleItemScrollOffset > 460
        }
    }
    val topBarAlpha by animateFloatAsState(
        targetValue = if (showTopBarTitle) 1f else 0f,
        animationSpec = tween(220),
        label = "appleArtistTopBarAlpha",
    )

    val statusBarTop = WindowInsets.systemBars.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding()
    val playerAwareBottom = LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val screenBackdrop = rememberLayerBackdrop()

    val topSongsSection = remember(artistPage) {
        artistPage?.sections?.firstOrNull { s -> s.items.isNotEmpty() && s.items.all { it is SongItem && !it.isVideoSong } }
            ?: artistPage?.sections?.firstOrNull { s -> s.items.isNotEmpty() && s.items.all { it is SongItem } }
    }
    val latestAlbumItem = remember(artistPage) {
        val albumCandidates = artistPage?.sections.orEmpty()
            .flatMap { it.items }
            .filterIsInstance<AlbumItem>()
        albumCandidates.maxByOrNull { it.year ?: 0 } ?: albumCandidates.firstOrNull()
    }
    val localLatestAlbum = remember(libraryAlbums) {
        libraryAlbums.maxByOrNull { it.album.year ?: 0 }
    }

    val isSubscribed = libraryArtist?.artist?.bookmarkedAt != null
    val playEndpoint = artistPage?.artist?.playEndpoint
    val shuffleEndpoint = artistPage?.artist?.shuffleEndpoint ?: playEndpoint
    val radioEndpoint = artistPage?.artist?.radioEndpoint

    val playableRemoteTopSongs = remember(topSongsSection) {
        topSongsSection?.items
            ?.filterIsInstance<SongItem>()
            ?.distinctBy { it.id }
            ?.filterNot { it.isPremiumLocked }
            .orEmpty()
    }

    val onToggleSubscribe: () -> Unit = {
        val isSubscribing = !isSubscribed
        database.transaction {
            val artist = libraryArtist?.artist
            if (artist != null) {
                update(artist.localToggleLike())
            } else {
                artistPage?.artist?.let {
                    insert(
                        ArtistEntity(
                            id = it.id,
                            name = it.title,
                            channelId = it.channelId,
                            thumbnailUrl = it.thumbnail,
                        ).localToggleLike()
                    )
                }
            }
        }
        if (!isLocalArtist) {
            coroutineScope.launch(Dispatchers.IO) {
                runCatching {
                    val artistId = artistPage?.artist?.id ?: libraryArtist?.artist?.id ?: return@launch
                    val channelId = artistPage?.artist?.channelId ?: libraryArtist?.artist?.channelId
                    val targetChannelId = channelId ?: YouTube.getChannelId(artistId)
                    if (targetChannelId.isNotEmpty()) {
                        YouTube.subscribeChannel(targetChannelId, isSubscribing)
                    }
                }
            }
        }
    }

    val onPlayArtist: () -> Unit = {
        when {
            playableRemoteTopSongs.isNotEmpty() -> {
                playerConnection.playQueue(
                    ListQueue(
                        title = artistName,
                        items = playableRemoteTopSongs.map { it.toMediaMetadata() },
                        startIndex = 0,
                    )
                )
            }
            playEndpoint != null && !isLocalArtist -> {
                playerConnection.playQueue(
                    YouTubeQueue(playEndpoint),
                    isRadio = false,
                    title = artistName,
                )
            }
            librarySongs.isNotEmpty() -> {
                playerConnection.playQueue(
                    ListQueue(
                        title = artistName,
                        items = librarySongs.map { it.toMediaMetadata() },
                        startIndex = 0,
                    )
                )
            }
        }
    }

    val onShuffleArtist: () -> Unit = {
        when {
            shuffleEndpoint != null && !isLocalArtist -> {
                playerConnection.playQueue(
                    YouTubeQueue(shuffleEndpoint),
                    isRadio = true,
                    title = artistName,
                )
            }
            playableRemoteTopSongs.isNotEmpty() -> {
                playerConnection.playQueue(
                    ListQueue(
                        title = artistName,
                        items = playableRemoteTopSongs.map { it.toMediaMetadata() },
                        startShuffled = true,
                    )
                )
            }
            librarySongs.isNotEmpty() -> {
                playerConnection.playQueue(
                    ListQueue(
                        title = artistName,
                        items = librarySongs.map { it.toMediaMetadata() },
                        startShuffled = true,
                    )
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(bottom = playerAwareBottom + 28.dp),
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(screenBackdrop),
        ) {
            if (isArtistLoading) {
                item(key = "shimmer") {
                    ShimmerHost {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(390.dp)
                                .background(MaterialTheme.colorScheme.onSurface)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextPlaceholder(height = 36.dp, modifier = Modifier.fillMaxWidth(0.58f))
                            TextPlaceholder(height = 18.dp, modifier = Modifier.fillMaxWidth(0.42f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Spacer(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onSurface)
                                )
                                Spacer(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onSurface)
                                )
                            }
                        }
                        repeat(5) { ListItemPlaceHolder() }
                    }
                }
            } else if (artistPage == null && libraryArtist == null && artistError != null) {
                item(key = "artist_error") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 120.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(52.dp),
                        )
                        Text(
                            text = stringResource(R.string.artist_load_error),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        artistError.localizedMessage?.takeIf { it.isNotBlank() }?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        FilledTonalButton(
                            onClick = { viewModel.fetchArtistsFromYTM() },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(text = stringResource(R.string.retry))
                        }
                    }
                }
            } else {
                // 1. Apple Music Edge-to-Edge Hero Header
                item(key = "apple_artist_hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 340.dp, max = 440.dp)
                            .aspectRatio(0.95f)
                    ) {
                        if (thumbnail != null) {
                            AsyncImage(
                                model = thumbnail.resize(1200, 1200),
                                contentDescription = artistName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                accentTint.copy(alpha = 0.55f),
                                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                    modifier = Modifier.size(96.dp),
                                )
                            }
                        }

                        // Multi-stop bottom fade blending cleanly into background
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.24f),
                                        0.38f to Color.Transparent,
                                        0.68f to backgroundColor.copy(alpha = 0.62f),
                                        1.0f to backgroundColor,
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = artistName,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = 36.sp,
                                    lineHeight = 40.sp,
                                    letterSpacing = (-0.5).sp,
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            val metaLine = remember(
                                artistPage?.monthlyListenerCount,
                                artistPage?.subscriberCountText,
                                totalPlayCount,
                            ) {
                                listOfNotNull(
                                    artistPage?.monthlyListenerCount?.takeIf { it.isNotBlank() },
                                    artistPage?.subscriberCountText?.takeIf { it.isNotBlank() },
                                    totalPlayCount.takeIf { it > 0 }?.let { "$it plays in library" },
                                ).joinToString(" • ")
                            }
                            if (metaLine.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // 2. Apple Music Action Pill Bar (Play • Shuffle • Follow • Radio)
                item(key = "apple_artist_actions") {
                    val hasPlay = playableRemoteTopSongs.isNotEmpty() || playEndpoint != null || librarySongs.isNotEmpty()
                    val hasShuffle = shuffleEndpoint != null || playableRemoteTopSongs.isNotEmpty() || librarySongs.isNotEmpty()
                    val actionsBackdrop = rememberLayerBackdrop()

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(backgroundColor)
                                .layerBackdrop(actionsBackdrop)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (hasPlay) {
                                val playInteraction = remember { MutableInteractionSource() }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .glassLiftSquash(
                                            interactionSource = playInteraction,
                                            enabled = true,
                                            liftScale = 1.055f,
                                            pressScale = 0.94f,
                                            squashStrength = 0.055f,
                                        )
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .semantics { role = Role.Button }
                                        .clickable(
                                            interactionSource = playInteraction,
                                            indication = null,
                                            onClick = onPlayArtist,
                                        )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = stringResource(R.string.play),
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.play),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            if (hasShuffle) {
                                val shuffleInteraction = remember { MutableInteractionSource() }
                                val shuffleShape = CircleShape
                                val shuffleTint = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.56f)
                                val contentTint = glassContentColor()
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .glassLiftSquash(
                                            interactionSource = shuffleInteraction,
                                            enabled = true,
                                            liftScale = 1.055f,
                                            pressScale = 0.94f,
                                            squashStrength = 0.055f,
                                        )
                                        .clip(shuffleShape)
                                        .liquidGlass(
                                            shape = shuffleShape,
                                            surfaceTint = shuffleTint,
                                            backdropOverride = actionsBackdrop,
                                        )
                                        .semantics { role = Role.Button }
                                        .clickable(
                                            interactionSource = shuffleInteraction,
                                            indication = null,
                                            onClick = onShuffleArtist,
                                        )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shuffle,
                                            contentDescription = stringResource(R.string.shuffle),
                                            tint = contentTint,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.shuffle),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = contentTint,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            val followInteraction = remember { MutableInteractionSource() }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .interactiveGlassSurface(
                                        shape = CircleShape,
                                        interactionSource = followInteraction,
                                        selected = isSubscribed,
                                        surfaceTint = if (isSubscribed) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                        } else null,
                                        backdropOverride = actionsBackdrop,
                                        liftScale = 1.08f,
                                    )
                                    .semantics { role = Role.Button }
                                    .clickable(
                                        interactionSource = followInteraction,
                                        indication = null,
                                        onClick = onToggleSubscribe,
                                    )
                            ) {
                                Icon(
                                    imageVector = if (isSubscribed) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                                    contentDescription = if (isSubscribed) "Subscribed" else "Subscribe",
                                    tint = if (isSubscribed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            radioEndpoint?.let { endpoint ->
                                val radioInteraction = remember { MutableInteractionSource() }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .interactiveGlassSurface(
                                            shape = CircleShape,
                                            interactionSource = radioInteraction,
                                            backdropOverride = actionsBackdrop,
                                            liftScale = 1.08f,
                                        )
                                        .semantics { role = Role.Button }
                                        .clickable(
                                            interactionSource = radioInteraction,
                                            indication = null,
                                            onClick = {
                                                playerConnection.playQueue(
                                                    YouTubeQueue(endpoint),
                                                    isRadio = true,
                                                    title = "Radio: $artistName",
                                                )
                                            },
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Radio,
                                        contentDescription = stringResource(R.string.radio),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Apple Music "Latest Release" Spotlight Card
                if (latestAlbumItem != null) {
                    item(key = "apple_latest_release_${latestAlbumItem.id}") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 18.dp, bottom = 6.dp)
                        ) {
                            AppleSectionHeader(
                                title = "Latest Release",
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (useGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .pointerGlassLiftSquash(liftScale = 1.035f)
                                    .interactiveGlassSurface(
                                        shape = RoundedCornerShape(20.dp),
                                        fallbackColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    )
                                    .combinedClickable(
                                        onClick = { navController.navigate("album/${latestAlbumItem.id}") },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            menuState.show {
                                                YouTubeAlbumMenu(
                                                    albumItem = latestAlbumItem,
                                                    navController = navController,
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        },
                                    ),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp),
                                ) {
                                    AsyncImage(
                                        model = latestAlbumItem.thumbnail.resize(480, 480),
                                        contentDescription = latestAlbumItem.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(92.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        latestAlbumItem.year?.let { year ->
                                            Text(
                                                text = year.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Spacer(Modifier.height(2.dp))
                                        }
                                        Text(
                                            text = latestAlbumItem.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        latestAlbumItem.artists?.takeIf { it.isNotEmpty() }?.let { arts ->
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = arts.joinToString { it.name },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                } else if (isLocalArtist && localLatestAlbum != null) {
                    item(key = "local_latest_release_${localLatestAlbum.id}") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 18.dp, bottom = 6.dp)
                        ) {
                            AppleSectionHeader(
                                title = "Latest Release",
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .pointerGlassLiftSquash(liftScale = 1.035f)
                                    .interactiveGlassSurface(
                                        shape = RoundedCornerShape(20.dp),
                                        fallbackColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    )
                                    .combinedClickable(
                                        onClick = { navController.navigate("album/${localLatestAlbum.id}") },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            menuState.show {
                                                AlbumMenu(
                                                    originalAlbum = localLatestAlbum,
                                                    navController = navController,
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        },
                                    ),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp),
                                ) {
                                    AsyncImage(
                                        model = localLatestAlbum.album.thumbnailUrl?.resize(480, 480),
                                        contentDescription = localLatestAlbum.album.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(92.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        localLatestAlbum.album.year?.let { year ->
                                            Text(
                                                text = year.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Text(
                                            text = localLatestAlbum.album.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Local Library Songs (shown if user has songs from this artist saved locally)
                if (librarySongs.isNotEmpty()) {
                    item(key = "library_songs_header") {
                        Spacer(Modifier.height(18.dp))
                        AppleSectionHeader(
                            title = stringResource(R.string.filter_library),
                            onClick = { navController.navigate("artist/${viewModel.artistId}/songs") },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }

                    itemsIndexed(
                        items = librarySongs.take(5),
                        key = { _, item -> "local_song_${item.id}" },
                    ) { index, song ->
                        SongListItem(
                            song = song,
                            onPlay = {
                                if (song.id == mediaMetadata?.id) {
                                    playerConnection.player.togglePlayPause()
                                } else {
                                    playerConnection.playQueue(
                                        ListQueue(
                                            title = artistName,
                                            items = librarySongs.map { it.toMediaMetadata() },
                                            startIndex = index,
                                        )
                                    )
                                }
                            },
                            onSelectedChange = {},
                            inSelectMode = false,
                            isSelected = false,
                            navController = navController,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                                .animateItem(),
                        )
                    }
                }

                // 5. Local Library Albums (offline/local artists)
                if (isLocalArtist && libraryAlbums.isNotEmpty()) {
                    item(key = "library_albums_header") {
                        Spacer(Modifier.height(18.dp))
                        AppleSectionHeader(
                            title = stringResource(R.string.albums),
                            onClick = { navController.navigate("artist/${viewModel.artistId}/albums") },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                    item(key = "library_albums_grid") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                )
                            ),
                        ) {
                            items(
                                items = libraryAlbums,
                                key = { "local_album_${it.id}" },
                            ) { album ->
                                AlbumGridItem(
                                    album = album,
                                    isActive = album.id == mediaMetadata?.album?.id,
                                    isPlaying = isPlaying,
                                    coroutineScope = coroutineScope,
                                    modifier = Modifier
                                        .combinedClickable(
                                            onClick = { navController.navigate("album/${album.id}") },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    AlbumMenu(
                                                        originalAlbum = album,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        )
                                        .animateItem(),
                                )
                            }
                        }
                    }
                }

                // 6. YouTube Artist Sections (Apple Music editorial ordering & framing)
                artistPage?.sections?.fastForEach { section ->
                    if (section.items.isNotEmpty()) {
                        item(
                            key = "youtube_section_header_${section.title}_${section.items.firstOrNull()?.id.orEmpty()}_${section.moreEndpoint?.browseId.orEmpty()}",
                        ) {
                            Spacer(Modifier.height(18.dp))
                            AppleSectionHeader(
                                title = section.title,
                                onClick = section.moreEndpoint?.let {
                                    {
                                        navController.navigate(
                                            "artist/${viewModel.artistId}/items?browseId=${it.browseId}?params=${it.params}",
                                        )
                                    }
                                },
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                        }

                        if (section === topSongsSection) {
                            val distinctSongs = section.items.distinctBy { it.id }.filterIsInstance<SongItem>()
                            val playableTopSongs = distinctSongs.filterNot { it.isPremiumLocked }
                            itemsIndexed(
                                items = distinctSongs,
                                key = { _, it -> "youtube_song_${it.id}" },
                            ) { idx, song ->
                                SwipeToQueueBox(
                                    item = song.toMediaItem(),
                                    snackbarHostState = snackbarHostState,
                                    enabled = !song.isPremiumLocked,
                                    content = {
                                        YouTubeListItem(
                                            item = song,
                                            albumIndex = idx + 1,
                                            isActive = mediaMetadata?.id == song.id,
                                            isPlaying = isPlaying,
                                            trailingContent = {
                                                IconButton(
                                                    onClick = {
                                                        menuState.show {
                                                            YouTubeSongMenu(
                                                                song = song,
                                                                navController = navController,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                        }
                                                    },
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MoreVert,
                                                        contentDescription = null,
                                                    )
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp)
                                                .combinedClickable(
                                                    enabled = !song.isPremiumLocked,
                                                    onClick = {
                                                        if (song.id == mediaMetadata?.id) {
                                                            playerConnection.player.togglePlayPause()
                                                        } else if (playableTopSongs.isNotEmpty()) {
                                                            playerConnection.playQueue(
                                                                ListQueue(
                                                                    title = "${artistPage.artist.title}: ${section.title}",
                                                                    items = playableTopSongs.map { it.toMediaMetadata() },
                                                                    startIndex = playableTopSongs.indexOf(song).coerceAtLeast(0),
                                                                )
                                                            )
                                                        }
                                                    },
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        menuState.show {
                                                            YouTubeSongMenu(
                                                                song = song,
                                                                navController = navController,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                        }
                                                    },
                                                )
                                                .animateItem(),
                                        )
                                    },
                                )
                            }
                        } else {
                            val isVideoSection = section.title.contains("video", ignoreCase = true) ||
                                section.items.all { it is SongItem && it.isVideoSong }
                            val isSimilarArtistsSection = section.items.all { it is ArtistItem }

                            item(
                                key = "youtube_section_grid_${section.title}_${section.items.firstOrNull()?.id.orEmpty()}_${section.moreEndpoint?.browseId.orEmpty()}",
                            ) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(if (isVideoSection) 12.dp else 8.dp),
                                    modifier = Modifier.animateContentSize(
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        )
                                    ),
                                ) {
                                    items(
                                        items = section.items.distinctBy { it.id },
                                        key = {
                                            val type = when (it) {
                                                is SongItem -> "song"
                                                is AlbumItem -> "album"
                                                is ArtistItem -> "artist"
                                                is PlaylistItem -> "playlist"
                                            }
                                            "youtube_${type}_${it.id}"
                                        },
                                    ) { item ->
                                        if (isVideoSection && item is SongItem) {
                                            AppleMusicVideoCard(
                                                song = item,
                                                modifier = Modifier
                                                    .animateItem()
                                                    .combinedClickable(
                                                        enabled = !item.isPremiumLocked,
                                                        onClick = {
                                                            playerConnection.playQueue(
                                                                YouTubeQueue(
                                                                    WatchEndpoint(videoId = item.id),
                                                                    item.toMediaMetadata(),
                                                                ),
                                                                title = artistName,
                                                            )
                                                        },
                                                        onLongClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            menuState.show {
                                                                YouTubeSongMenu(
                                                                    song = item,
                                                                    navController = navController,
                                                                    onDismiss = menuState::dismiss,
                                                                )
                                                            }
                                                        },
                                                    ),
                                            )
                                        } else if (isSimilarArtistsSection && item is ArtistItem) {
                                            AppleSimilarArtistCard(
                                                artist = item,
                                                modifier = Modifier
                                                    .animateItem()
                                                    .combinedClickable(
                                                        onClick = { navController.navigate("artist/${item.id}") },
                                                        onLongClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            menuState.show {
                                                                YouTubeArtistMenu(
                                                                    artist = item,
                                                                    onDismiss = menuState::dismiss,
                                                                )
                                                            }
                                                        },
                                                    ),
                                            )
                                        } else {
                                            YouTubeGridItem(
                                                item = item,
                                                isActive = when (item) {
                                                    is SongItem -> mediaMetadata?.id == item.id
                                                    is AlbumItem -> mediaMetadata?.album?.id == item.id
                                                    else -> false
                                                },
                                                isPlaying = isPlaying,
                                                coroutineScope = coroutineScope,
                                                modifier = Modifier
                                                    .animateItem()
                                                    .combinedClickable(
                                                        enabled = !item.isPremiumLocked,
                                                        onClick = {
                                                            when (item) {
                                                                is SongItem -> playerConnection.playQueue(
                                                                    YouTubeQueue(
                                                                        WatchEndpoint(videoId = item.id),
                                                                        item.toMediaMetadata(),
                                                                    ),
                                                                    title = artistName,
                                                                )
                                                                is AlbumItem -> navController.navigate("album/${item.id}")
                                                                is ArtistItem -> navController.navigate("artist/${item.id}")
                                                                is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                                                            }
                                                        },
                                                        onLongClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            menuState.show {
                                                                when (item) {
                                                                    is SongItem -> YouTubeSongMenu(
                                                                        song = item,
                                                                        navController = navController,
                                                                        onDismiss = menuState::dismiss,
                                                                    )
                                                                    is AlbumItem -> YouTubeAlbumMenu(
                                                                        albumItem = item,
                                                                        navController = navController,
                                                                        onDismiss = menuState::dismiss,
                                                                    )
                                                                    is ArtistItem -> YouTubeArtistMenu(
                                                                        artist = item,
                                                                        onDismiss = menuState::dismiss,
                                                                    )
                                                                    is PlaylistItem -> YouTubePlaylistMenu(
                                                                        playlist = item,
                                                                        coroutineScope = coroutineScope,
                                                                        onDismiss = menuState::dismiss,
                                                                    )
                                                                }
                                                            }
                                                        },
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Apple Music Editorial "About {Artist}" Card
                artistPage?.description?.takeIf { it.isNotBlank() }?.let { description ->
                    item(key = "apple_about_artist") {
                        var isDescriptionExpanded by rememberSaveable { mutableStateOf(false) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            AppleSectionHeader(title = "About $artistName")
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (useGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerGlassLiftSquash(liftScale = 1.02f)
                                    .interactiveGlassSurface(
                                        shape = RoundedCornerShape(20.dp),
                                        fallbackColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    )
                                    .animateContentSize()
                                    .clickable { isDescriptionExpanded = !isDescriptionExpanded },
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = if (isDescriptionExpanded) Int.MAX_VALUE else 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = if (isDescriptionExpanded) "Less" else "More",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Apple Music Floating Translucent / Liquid Glass Navigation Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .alpha(topBarAlpha)
                    .background(backgroundColor.copy(alpha = 0.90f))
                    .border(
                        width = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f * topBarAlpha),
                    )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = statusBarTop + 8.dp, bottom = 8.dp, start = 14.dp, end = 14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .size(42.dp)
                        .pointerGlassLiftSquash(liftScale = 1.08f)
                        .interactiveGlassSurface(
                            shape = CircleShape,
                            backdropOverride = screenBackdrop,
                            surfaceTint = if (useGlass) null else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                        ),
                ) {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Text(
                    text = artistName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .alpha(topBarAlpha),
                    textAlign = TextAlign.Center,
                )

                val shareLink = artistPage?.artist?.shareLink
                if (shareLink != null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(42.dp)
                            .pointerGlassLiftSquash(liftScale = 1.08f)
                            .interactiveGlassSurface(
                                shape = CircleShape,
                                backdropOverride = screenBackdrop,
                                surfaceTint = if (useGlass) null else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                            ),
                    ) {
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Artist Link", shareLink)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = stringResource(R.string.share),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.size(42.dp))
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun AppleSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onClick)
                        .padding(vertical = 2.dp)
                } else {
                    Modifier
                }
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (onClick != null) {
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun AppleMusicVideoCard(
    song: SongItem,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .pointerGlassLiftSquash(liftScale = 1.04f)
            .width(232.dp)
            .alpha(if (song.isPremiumLocked) 0.42f else 1f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    width = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(14.dp),
                ),
        ) {
            AsyncImage(
                model = song.thumbnail.resize(640, 360),
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        song.artists.takeIf { it.isNotEmpty() }?.let { arts ->
            Text(
                text = arts.joinToString { it.name },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AppleSimilarArtistCard(
    artist: ArtistItem,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .pointerGlassLiftSquash(liftScale = 1.055f)
            .width(124.dp)
            .padding(vertical = 4.dp),
    ) {
        AsyncImage(
            model = artist.thumbnail?.resize(400, 400),
            contentDescription = artist.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(116.dp)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = artist.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}