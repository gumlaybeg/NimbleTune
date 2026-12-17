package com.gumlaybeg.nimbletune.ui.menu

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.LibraryAddCheck
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastSumBy
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.LocalDatabase
import com.gumlaybeg.nimbletune.LocalDownloadUtil
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.ListItemHeight
import com.gumlaybeg.nimbletune.db.entities.SongEntity
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.playback.ExoDownloadService
import com.gumlaybeg.nimbletune.playback.PlayerConnection.Companion.queueBoard
import com.gumlaybeg.nimbletune.playback.queues.YouTubeQueue
import com.gumlaybeg.nimbletune.ui.component.AsyncImageLocal
import com.gumlaybeg.nimbletune.ui.component.BottomSheetState
import com.gumlaybeg.nimbletune.ui.component.DetailsDialog
import com.gumlaybeg.nimbletune.ui.component.ExportAudioBottomSheet
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.ListDialog
import com.gumlaybeg.nimbletune.ui.component.MorphingButton
import com.gumlaybeg.nimbletune.ui.component.MorphingOutlinedButton
import com.gumlaybeg.nimbletune.ui.component.NerdStatsDialog
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelVolumeSlider
import com.gumlaybeg.nimbletune.ui.fresnel.IosTypography
import com.gumlaybeg.nimbletune.ui.player.SleepTimerDialog
import com.gumlaybeg.nimbletune.ui.utils.imageCache
import com.gumlaybeg.nimbletune.ui.utils.resize
import com.gumlaybeg.nimbletune.utils.makeTimeString
import com.music.innertube.YouTube
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.round

@Composable
fun PlayerMenu(
    mediaMetadata: MediaMetadata?,
    navController: NavController,
    playerBottomSheetState: BottomSheetState,
    onDismiss: () -> Unit,
    onOpenFullscreenVideo: (() -> Unit)? = null,
    onSwitchToAudioOnly: (() -> Unit)? = null,
) {
    mediaMetadata ?: return
    val context = LocalContext.current
    val database = LocalDatabase.current
    val downloadUtil = LocalDownloadUtil.current
    val clipboardManager = LocalClipboard.current

    val playerConnection = LocalPlayerConnection.current ?: return
    val playerVolume by playerConnection.service.playerVolume.collectAsState()
    val currentFormat by playerConnection.currentFormat.collectAsState(initial = null)
    val librarySong by database.song(mediaMetadata.id).collectAsState(initial = null)
    val coroutineScope = rememberCoroutineScope()

    val download by downloadUtil.getDownload(mediaMetadata.id).collectAsState(initial = null)

    var showChooseQueueDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(librarySong?.song?.liked) {
        librarySong?.let {
            downloadUtil.autoDownloadIfLiked(it.song)
        }
    }

    AddToQueueDialog(
        isVisible = showChooseQueueDialog,
        onAdd = { queueName ->
            queueBoard.addQueue(queueName, listOf(mediaMetadata), playerConnection, forceInsert = true, delta = false)
            queueBoard.setCurrQueue(playerConnection)
        },
        onDismiss = {
            showChooseQueueDialog = false
            onDismiss()
        },
    )

    var showChoosePlaylistDialog by rememberSaveable { mutableStateOf(false) }

    AddToPlaylistDialog(
        isVisible = showChoosePlaylistDialog,
        onGetSong = { playlist ->
            database.transaction {
                insert(mediaMetadata)
            }
            coroutineScope.launch(Dispatchers.IO) {
                playlist.playlist.browseId?.let { YouTube.addToPlaylist(it, mediaMetadata.id) }
            }
            listOf(mediaMetadata.id)
        },
        onDismiss = { showChoosePlaylistDialog = false },
    )

    var showSelectArtistDialog by rememberSaveable { mutableStateOf(false) }

    if (showSelectArtistDialog) {
        ListDialog(
            onDismiss = { showSelectArtistDialog = false },
        ) {
            items(mediaMetadata.artists) { artist ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillParentMaxWidth()
                        .height(ListItemHeight)
                        .clickable {
                            navController.navigate("artist/${artist.id}")
                            showSelectArtistDialog = false
                            playerBottomSheetState.collapseSoft()
                            onDismiss()
                        }
                        .padding(horizontal = 24.dp),
                ) {
                    Text(
                        text = artist.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    var showPitchTempoDialog by rememberSaveable { mutableStateOf(false) }

    if (showPitchTempoDialog) {
        PitchTempoDialog(
            onDismiss = { showPitchTempoDialog = false },
        )
    }

    val sleepTimerEnabled = remember(
        playerConnection.service.sleepTimer.triggerTime,
        playerConnection.service.sleepTimer.pauseWhenSongEnd,
    ) {
        playerConnection.service.sleepTimer.isActive
    }

    var sleepTimerTimeLeft by remember { mutableLongStateOf(0L) }

    LaunchedEffect(sleepTimerEnabled) {
        if (sleepTimerEnabled) {
            while (isActive) {
                sleepTimerTimeLeft = if (playerConnection.service.sleepTimer.pauseWhenSongEnd) {
                    playerConnection.player.duration - playerConnection.player.currentPosition
                } else {
                    playerConnection.service.sleepTimer.triggerTime - System.currentTimeMillis()
                }
                delay(1000L)
            }
        }
    }

    var showSleepTimerDialog by remember { mutableStateOf(false) }

    if (showSleepTimerDialog) {
        SleepTimerDialog(
            onDismiss = { showSleepTimerDialog = false },
            onConfirm = { minutes ->
                showSleepTimerDialog = false
                playerConnection.service.sleepTimer.start(minutes)
            },
            onEndOfSong = {
                showSleepTimerDialog = false
                playerConnection.service.sleepTimer.start(-1)
            },
        )
    }

    var showDetailsDialog by rememberSaveable { mutableStateOf(false) }
    var showNerdStatsDialog by rememberSaveable { mutableStateOf(false) }
    var showExportSheet by rememberSaveable { mutableStateOf(false) }

    if (showDetailsDialog) {
        DetailsDialog(
            mediaMetadata = mediaMetadata,
            currentFormat = currentFormat,
            currentPlayCount = librarySong?.playCount?.fastSumBy { it.count } ?: 0,
            volume = playerConnection.player.volume,
            clipboardManager = clipboardManager,
            setVisibility = { showDetailsDialog = it },
        )
    }

    if (showNerdStatsDialog) {
        NerdStatsDialog(
            playerConnection = playerConnection,
            mediaMetadata = mediaMetadata,
            currentFormat = currentFormat,
            clipboardManager = clipboardManager,
            onDismiss = { showNerdStatsDialog = false },
        )
    }

    if (showExportSheet) {
        ExportAudioBottomSheet(
            mediaMetadata = mediaMetadata,
            onDismiss = { showExportSheet = false },
        )
    }

    val colors = FresnelTheme.colors
    val isLiked = librarySong?.song?.liked == true
    val isInLibrary = librarySong?.song?.inLibrary != null && !librarySong!!.song.isLocal

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 16.dp),
    ) {
        // Apple Music Track Header Card
        AppleMenuCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.secondaryBackground),
                ) {
                    when {
                        mediaMetadata.isLocal -> {
                            AsyncImageLocal(
                                image = { imageCache.getLocalThumbnail(mediaMetadata.localPath, true) },
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        mediaMetadata.thumbnailUrl != null -> {
                            AsyncImage(
                                model = mediaMetadata.thumbnailUrl.resize(160, 160),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = colors.secondaryContent,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = mediaMetadata.title,
                        style = IosTypography.headline,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = buildString {
                        append(mediaMetadata.artists.joinToString { it.name })
                        if (mediaMetadata.album != null && mediaMetadata.album.title.isNotBlank()) {
                            append(" \u2022 ")
                            append(mediaMetadata.album.title)
                        }
                    }
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = IosTypography.subheadline,
                            color = colors.secondaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.secondaryBackground)
                        .clickable {
                            database.transaction {
                                val current = librarySong
                                if (current == null) {
                                    insert(mediaMetadata, SongEntity::toggleLike)
                                } else {
                                    update(current.song.toggleLike())
                                }
                            }
                        },
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.filter_liked),
                        tint = if (isLiked) colors.destructive else colors.secondaryContent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Quick Action Tiles Row (Library / Add to Playlist / Share or Queue)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            AppleQuickTile(
                icon = if (isInLibrary) Icons.Rounded.LibraryAddCheck else Icons.Rounded.LibraryAdd,
                label = stringResource(if (isInLibrary) R.string.remove_from_library else R.string.add_to_library),
                tint = if (isInLibrary) colors.accent else colors.content,
                onClick = {
                    if (isInLibrary) {
                        database.query {
                            toggleInLibrary(mediaMetadata.id, null)
                        }
                    } else {
                        database.transaction {
                            insert(mediaMetadata)
                            toggleInLibrary(mediaMetadata.id, LocalDateTime.now())
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            )
            AppleQuickTile(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                label = stringResource(R.string.add_to_playlist),
                tint = colors.content,
                onClick = { showChoosePlaylistDialog = true },
                modifier = Modifier.weight(1f),
            )
            if (!mediaMetadata.isLocal) {
                AppleQuickTile(
                    icon = Icons.Rounded.Share,
                    label = stringResource(R.string.share),
                    tint = colors.content,
                    onClick = {
                        val intent = Intent().apply {
                            action = Intent.ACTION_SEND
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=${mediaMetadata.id}")
                        }
                        context.startActivity(Intent.createChooser(intent, null))
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                )
            } else {
                AppleQuickTile(
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    label = stringResource(R.string.play_next),
                    tint = colors.content,
                    onClick = {
                        playerConnection.enqueueNext(mediaMetadata.toMediaItem())
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Apple Music Capsule Volume Slider
        FresnelVolumeSlider(
            value = playerVolume,
            onValueChange = { playerConnection.service.playerVolume.value = it },
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 0.5.dp,
                    color = colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
                    shape = RoundedCornerShape(26.dp),
                ),
        )

        // Group 1: Playback, Video & Queue
        AppleMenuCard {
            if (!mediaMetadata.isLocal) {
                if (mediaMetadata.isVideo) {
                    if (onOpenFullscreenVideo != null) {
                        AppleMenuRow(
                            icon = Icons.Rounded.Fullscreen,
                            title = stringResource(R.string.video_fullscreen),
                            modifier = Modifier.testTag("player_menu_fullscreen_video"),
                            onClick = {
                                onDismiss()
                                onOpenFullscreenVideo()
                            },
                        )
                        FresnelHairlineDivider(insetStart = 50.dp)
                    }
                    AppleMenuRow(
                        icon = Icons.Rounded.MusicNote,
                        title = stringResource(R.string.video_audio_only),
                        modifier = Modifier.testTag("player_menu_audio_only"),
                        onClick = {
                            playerConnection.setVideoEnabled(false)
                            onSwitchToAudioOnly?.invoke()
                            onDismiss()
                        },
                    )
                } else {
                    AppleMenuRow(
                        icon = Icons.Rounded.OndemandVideo,
                        title = stringResource(R.string.video_watch),
                        modifier = Modifier.testTag("player_menu_watch_video"),
                        onClick = {
                            playerConnection.setVideoEnabled(true)
                            onDismiss()
                            onOpenFullscreenVideo?.invoke()
                        },
                    )
                }
                FresnelHairlineDivider(insetStart = 50.dp)
                AppleMenuRow(
                    icon = Icons.Rounded.Radio,
                    title = stringResource(R.string.start_radio),
                    onClick = {
                        playerConnection.playQueue(YouTubeQueue.radio(mediaMetadata), isRadio = true)
                        onDismiss()
                    },
                )
                FresnelHairlineDivider(insetStart = 50.dp)
                AppleMenuRow(
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    title = stringResource(R.string.play_next),
                    onClick = {
                        playerConnection.enqueueNext(mediaMetadata.toMediaItem())
                        onDismiss()
                    },
                )
                FresnelHairlineDivider(insetStart = 50.dp)
            }
            AppleMenuRow(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                title = stringResource(R.string.add_to_queue),
                onClick = { showChooseQueueDialog = true },
            )
        }

        // Group 2: Offline & Export
        if (!mediaMetadata.isLocal) {
            AppleMenuCard {
                when (download?.state) {
                    Download.STATE_COMPLETED -> {
                        AppleMenuRow(
                            icon = Icons.Rounded.OfflinePin,
                            iconTint = colors.accent,
                            title = stringResource(R.string.remove_download),
                            onClick = {
                                DownloadService.sendRemoveDownload(
                                    context,
                                    ExoDownloadService::class.java,
                                    mediaMetadata.id,
                                    false,
                                )
                            },
                        )
                    }
                    Download.STATE_QUEUED, Download.STATE_DOWNLOADING -> {
                        AppleMenuRow(
                            iconContent = {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.accent,
                                )
                            },
                            title = stringResource(R.string.downloading),
                            onClick = {
                                DownloadService.sendRemoveDownload(
                                    context,
                                    ExoDownloadService::class.java,
                                    mediaMetadata.id,
                                    false,
                                )
                            },
                        )
                    }
                    else -> {
                        AppleMenuRow(
                            icon = Icons.Rounded.Download,
                            title = stringResource(R.string.download),
                            onClick = {
                                database.transaction {
                                    insert(mediaMetadata)
                                }
                                downloadUtil.download(mediaMetadata)
                            },
                        )
                    }
                }
                FresnelHairlineDivider(insetStart = 50.dp)
                AppleMenuRow(
                    icon = Icons.Rounded.FileDownload,
                    title = stringResource(R.string.export_audio),
                    modifier = Modifier.testTag("player_menu_export_audio"),
                    onClick = { showExportSheet = true },
                )
            }
        }

        // Group 3: Navigation & Credits / Info
        AppleMenuCard {
            AppleMenuRow(
                painter = painterResource(R.drawable.artist),
                title = stringResource(R.string.view_artist),
                trailingText = mediaMetadata.artists.joinToString { it.name }.takeIf { it.isNotBlank() },
                showChevron = true,
                onClick = {
                    if (mediaMetadata.artists.size == 1) {
                        navController.navigate("artist/${mediaMetadata.artists[0].id}")
                        playerBottomSheetState.collapseSoft()
                        onDismiss()
                    } else {
                        showSelectArtistDialog = true
                    }
                },
            )
            if (mediaMetadata.album != null && !mediaMetadata.isLocal) {
                FresnelHairlineDivider(insetStart = 50.dp)
                AppleMenuRow(
                    painter = painterResource(R.drawable.album),
                    title = stringResource(R.string.view_album),
                    trailingText = mediaMetadata.album.title.takeIf { it.isNotBlank() },
                    showChevron = true,
                    onClick = {
                        navController.navigate("album/${mediaMetadata.album.id}")
                        playerBottomSheetState.collapseSoft()
                        onDismiss()
                    },
                )
            }
            FresnelHairlineDivider(insetStart = 50.dp)
            AppleMenuRow(
                icon = Icons.Rounded.Info,
                title = stringResource(R.string.details),
                onClick = { showDetailsDialog = true },
            )
            FresnelHairlineDivider(insetStart = 50.dp)
            AppleMenuRow(
                icon = Icons.Rounded.QueryStats,
                title = stringResource(R.string.nerd_stats),
                modifier = Modifier.testTag("player_menu_nerd_stats"),
                onClick = { showNerdStatsDialog = true },
            )
        }

        // Group 4: Audio Effects & Sleep Timer
        AppleMenuCard {
            AppleMenuRow(
                icon = Icons.Rounded.GraphicEq,
                title = stringResource(R.string.equalizer),
                showChevron = true,
                modifier = Modifier.testTag("player_menu_equalizer"),
                onClick = {
                    playerBottomSheetState.collapseSoft()
                    navController.navigate("equalizer")
                    onDismiss()
                },
            )
            FresnelHairlineDivider(insetStart = 50.dp)
            AppleMenuRow(
                icon = Icons.Rounded.Tune,
                title = stringResource(R.string.advanced),
                onClick = { showPitchTempoDialog = true },
            )
            FresnelHairlineDivider(insetStart = 50.dp)
            AppleMenuRow(
                icon = Icons.Rounded.Bedtime,
                iconTint = if (sleepTimerEnabled) colors.accent else colors.content,
                title = stringResource(R.string.sleep_timer),
                trailingText = if (sleepTimerEnabled) makeTimeString(sleepTimerTimeLeft) else null,
                trailingTint = colors.accent,
                onClick = {
                    if (sleepTimerEnabled) playerConnection.service.sleepTimer.clear()
                    else showSleepTimerDialog = true
                },
            )
        }
    }
}

@Composable
private fun AppleMenuCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = FresnelTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.elevatedBackground)
            .border(
                width = 0.5.dp,
                color = colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
                shape = shape,
            ),
        content = content,
    )
}

@Composable
private fun AppleQuickTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FresnelTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        modifier = modifier
            .height(74.dp)
            .clip(shape)
            .background(colors.elevatedBackground)
            .border(
                width = 0.5.dp,
                color = colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = IosTypography.caption1,
            fontWeight = FontWeight.Medium,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AppleMenuRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    painter: Painter? = null,
    iconContent: (@Composable () -> Unit)? = null,
    iconTint: Color = FresnelTheme.colors.content,
    trailingText: String? = null,
    trailingTint: Color = FresnelTheme.colors.secondaryContent,
    showChevron: Boolean = false,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(22.dp),
        ) {
            when {
                icon != null -> Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp),
                )
                painter != null -> Icon(
                    painter = painter,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp),
                )
                iconContent != null -> iconContent()
            }
        }

        Text(
            text = title,
            style = IosTypography.body,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = IosTypography.subheadline,
                color = trailingTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(120.dp),
                textAlign = TextAlign.End,
            )
        }

        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.tertiaryContent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PitchTempoDialog(
    onDismiss: () -> Unit,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }

    val animateDismiss: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                sheetState.hide()
            }.invokeOnCompletion {
                onDismiss()
            }
        }
    }

    var tempo by remember {
        mutableFloatStateOf(playerConnection.player.playbackParameters.speed)
    }
    var transposeValue by remember {
        mutableIntStateOf(round(12 * log2(playerConnection.player.playbackParameters.pitch)).toInt())
    }
    val updatePlaybackParameters = {
        playerConnection.player.playbackParameters = PlaybackParameters(tempo, 2f.pow(transposeValue.toFloat() / 12))
    }

    FresnelModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("pitch_tempo_sheet"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.advanced),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Start),
            )
            Spacer(Modifier.height(16.dp))
            ValueAdjuster(
                icon = Icons.Rounded.SlowMotionVideo,
                currentValue = tempo,
                values = (0..35).map { round((0.25f + it * 0.05f) * 100) / 100 },
                onValueUpdate = {
                    tempo = it
                    updatePlaybackParameters()
                },
                valueText = { "x$it" },
                modifier = Modifier.padding(bottom = 12.dp),
            )
            ValueAdjuster(
                icon = Icons.Rounded.Tune,
                currentValue = transposeValue,
                values = (-12..12).toList(),
                onValueUpdate = {
                    transposeValue = it
                    updatePlaybackParameters()
                },
                valueText = { "${if (it > 0) "+" else ""}$it" },
            )
            Spacer(Modifier.height(20.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                MorphingOutlinedButton(
                    onClick = {
                        tempo = 1f
                        transposeValue = 0
                        updatePlaybackParameters()
                    },
                ) {
                    Text(stringResource(R.string.reset))
                }
                Spacer(Modifier.weight(1f))
                MorphingButton(onClick = animateDismiss) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}

@Composable
fun <T> ValueAdjuster(
    icon: ImageVector,
    currentValue: T,
    values: List<T>,
    onValueUpdate: (T) -> Unit,
    valueText: (T) -> String,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(28.dp),
        )

        IconButton(
            enabled = currentValue != values.first(),
            onClick = {
                onValueUpdate(values[values.indexOf(currentValue) - 1])
            },
        ) {
            Icon(
                imageVector = Icons.Rounded.RemoveCircleOutline,
                contentDescription = null,
            )
        }

        Text(
            text = valueText(currentValue),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(80.dp),
        )

        IconButton(
            enabled = currentValue != values.last(),
            onClick = {
                onValueUpdate(values[values.indexOf(currentValue) + 1])
            },
        ) {
            Icon(
                imageVector = Icons.Rounded.AddCircleOutline,
                contentDescription = null,
            )
        }
    }
}
