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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.annotation.DrawableRes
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelGroupedSection
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelSlider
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
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToInt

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
                        .heightIn(min = ListItemHeight)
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
                        .background(colors.systemGray5),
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
                                painter = painterResource(R.drawable.music_note_2_linear),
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
                        .background(colors.systemGray5)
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
                        painter = painterResource(if (isLiked) R.drawable.solar_heart_bold else R.drawable.solar_heart_linear),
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
                iconRes = if (isInLibrary) R.drawable.solar_library_check else R.drawable.music_library_2_linear,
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
                iconRes = R.drawable.solar_playlist_add,
                label = stringResource(R.string.add_to_playlist),
                tint = colors.content,
                onClick = { showChoosePlaylistDialog = true },
                modifier = Modifier.weight(1f),
            )
            if (!mediaMetadata.isLocal) {
                AppleQuickTile(
                    iconRes = R.drawable.solar_share,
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
                    iconRes = R.drawable.solar_playlist_play,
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
                            iconRes = R.drawable.solar_fullscreen,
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
                        iconRes = R.drawable.music_note_2_linear,
                        title = stringResource(R.string.video_audio_only),
                        modifier = Modifier.testTag("player_menu_audio_only"),
                        onClick = {
                            playerConnection.setVideoEnabled(false)
                            onSwitchToAudioOnly?.invoke()
                            onDismiss()
                        },
                    )
                    FresnelHairlineDivider(insetStart = 50.dp)
                }
                AppleMenuRow(
                    iconRes = R.drawable.solar_refresh,
                    title = stringResource(R.string.refetch_audio),
                    modifier = Modifier.testTag("player_menu_refetch_audio"),
                    onClick = {
                        playerConnection.refetchCurrentAudio()
                        onDismiss()
                    },
                )
                FresnelHairlineDivider(insetStart = 50.dp)
                AppleMenuRow(
                    iconRes = R.drawable.solar_radio,
                    title = stringResource(R.string.start_radio),
                    onClick = {
                        playerConnection.playQueue(YouTubeQueue.radio(mediaMetadata), isRadio = true)
                        onDismiss()
                    },
                )
                FresnelHairlineDivider(insetStart = 50.dp)
                AppleMenuRow(
                    iconRes = R.drawable.solar_playlist_play,
                    title = stringResource(R.string.play_next),
                    onClick = {
                        playerConnection.enqueueNext(mediaMetadata.toMediaItem())
                        onDismiss()
                    },
                )
                FresnelHairlineDivider(insetStart = 50.dp)
            }
            AppleMenuRow(
                iconRes = R.drawable.playlist_2_linear,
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
                            iconRes = R.drawable.solar_offline_pin,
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
                            iconRes = R.drawable.solar_download,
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
                    iconRes = R.drawable.solar_download,
                    title = stringResource(R.string.export_audio),
                    modifier = Modifier.testTag("player_menu_export_audio"),
                    onClick = { showExportSheet = true },
                )
            }
        }

        // Group 3: Navigation & Credits / Info
        AppleMenuCard {
            AppleMenuRow(
                iconRes = R.drawable.user_rounded_linear,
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
                    iconRes = R.drawable.vinyl_record_linear,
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
                iconRes = R.drawable.solar_info,
                title = stringResource(R.string.details),
                onClick = { showDetailsDialog = true },
            )
            FresnelHairlineDivider(insetStart = 50.dp)
            AppleMenuRow(
                iconRes = R.drawable.graph_up_bold_duotone,
                title = stringResource(R.string.nerd_stats),
                modifier = Modifier.testTag("player_menu_nerd_stats"),
                onClick = { showNerdStatsDialog = true },
            )
        }

        // Group 4: Audio Effects & Sleep Timer
        AppleMenuCard {
            AppleMenuRow(
                iconRes = R.drawable.solar_equalizer,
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
                iconRes = R.drawable.solar_tuning,
                title = stringResource(R.string.advanced),
                onClick = { showPitchTempoDialog = true },
            )
            FresnelHairlineDivider(insetStart = 50.dp)
            AppleMenuRow(
                iconRes = R.drawable.solar_moon,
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
    @DrawableRes iconRes: Int,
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
            .heightIn(min = 74.dp)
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
            painter = painterResource(iconRes),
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
    @DrawableRes iconRes: Int? = null,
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
                iconRes != null -> Icon(
                    painter = painterResource(iconRes),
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
                painter = painterResource(R.drawable.solar_chevron_right),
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
    val fresnelColors = FresnelTheme.colors
    val haptic = LocalHapticFeedback.current

    var tempo by remember {
        mutableFloatStateOf(
            (round(playerConnection.player.playbackParameters.speed * 20f) / 20f).coerceIn(0.25f, 2.0f)
        )
    }
    var transposeValue by remember {
        mutableIntStateOf(
            round(12 * log2(playerConnection.player.playbackParameters.pitch)).toInt().coerceIn(-12, 12)
        )
    }
    val updatePlaybackParameters: () -> Unit = {
        playerConnection.player.playbackParameters =
            PlaybackParameters(tempo, 2f.pow(transposeValue.toFloat() / 12f))
    }

    val isModified = abs(tempo - 1f) > 0.005f || transposeValue != 0
    val speedPresets = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }

    FresnelModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = fresnelColors.groupedBackground,
        modifier = Modifier.testTag("pitch_tempo_sheet"),
    ) { dismissSheet ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            // Apple Music header row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.advanced),
                    style = IosTypography.title2.copy(fontWeight = FontWeight.Bold),
                    color = fresnelColors.content,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (isModified) fresnelColors.accent.copy(alpha = 0.14f)
                            else fresnelColors.container.copy(alpha = 0.55f)
                        )
                        .clickable(enabled = isModified) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            tempo = 1f
                            transposeValue = 0
                            updatePlaybackParameters()
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.solar_refresh),
                            contentDescription = null,
                            tint = if (isModified) fresnelColors.accent else fresnelColors.tertiaryContent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.reset),
                            style = IosTypography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isModified) fresnelColors.accent else fresnelColors.tertiaryContent,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Unified Apple Music grouped card for Tempo & Pitch
            FresnelGroupedSection(cornerRadius = 20.dp) {
                // Tempo section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(fresnelColors.accent.copy(alpha = 0.14f)),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.solar_speed),
                                contentDescription = null,
                                tint = fresnelColors.accent,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tempo",
                                style = IosTypography.body.copy(fontWeight = FontWeight.SemiBold),
                                color = fresnelColors.content,
                            )
                            Text(
                                text = "Playback speed",
                                style = IosTypography.caption1,
                                color = fresnelColors.secondaryContent,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (abs(tempo - 1f) > 0.005f) fresnelColors.accent.copy(alpha = 0.14f)
                                    else fresnelColors.container.copy(alpha = 0.7f)
                                )
                                .clickable {
                                    if (abs(tempo - 1f) > 0.005f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        tempo = 1f
                                        updatePlaybackParameters()
                                    }
                                }
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.2f\u00D7", tempo),
                                style = IosTypography.subheadline.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (abs(tempo - 1f) > 0.005f) fresnelColors.accent else fresnelColors.content,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppleMusicStepperCircle(
                            iconRes = R.drawable.solar_minus,
                            enabled = tempo > 0.25f,
                            onClick = {
                                val next = (round((tempo - 0.05f) * 20f) / 20f).coerceIn(0.25f, 2.0f)
                                if (next != tempo) {
                                    tempo = next
                                    if (abs(next - 1f) < 0.005f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    }
                                    updatePlaybackParameters()
                                }
                            },
                        )
                        FresnelSlider(
                            value = tempo,
                            valueRange = 0.25f..2.0f,
                            onValueChange = { raw ->
                                val snapped = (round(raw * 20f) / 20f).coerceIn(0.25f, 2.0f)
                                if (snapped != tempo) {
                                    if (abs(snapped - 1f) < 0.005f && abs(tempo - 1f) >= 0.005f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    }
                                    tempo = snapped
                                    updatePlaybackParameters()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        AppleMusicStepperCircle(
                            iconRes = R.drawable.solar_add,
                            enabled = tempo < 2.0f,
                            onClick = {
                                val next = (round((tempo + 0.05f) * 20f) / 20f).coerceIn(0.25f, 2.0f)
                                if (next != tempo) {
                                    tempo = next
                                    if (abs(next - 1f) < 0.005f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    }
                                    updatePlaybackParameters()
                                }
                            },
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        speedPresets.forEach { preset ->
                            val selected = abs(tempo - preset) < 0.01f
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) fresnelColors.accent
                                        else fresnelColors.container.copy(alpha = 0.65f)
                                    )
                                    .border(
                                        width = 0.5.dp,
                                        color = if (selected) Color.Transparent else fresnelColors.separator.copy(alpha = 0.5f),
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        tempo = preset
                                        updatePlaybackParameters()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = if (preset == 1.0f || preset == 2.0f) {
                                        "${preset.toInt()}\u00D7"
                                    } else {
                                        "${preset.toString().trimEnd('0').trimEnd('.')}\u00D7"
                                    },
                                    style = IosTypography.footnote.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (selected) Color.White else fresnelColors.content,
                                )
                            }
                        }
                    }
                }

                FresnelHairlineDivider(insetStart = 56.dp)

                // Pitch section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(fresnelColors.accent.copy(alpha = 0.14f)),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.solar_tuning),
                                contentDescription = null,
                                tint = fresnelColors.accent,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pitch",
                                style = IosTypography.body.copy(fontWeight = FontWeight.SemiBold),
                                color = fresnelColors.content,
                            )
                            Text(
                                text = "Transpose in semitones",
                                style = IosTypography.caption1,
                                color = fresnelColors.secondaryContent,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (transposeValue != 0) fresnelColors.accent.copy(alpha = 0.14f)
                                    else fresnelColors.container.copy(alpha = 0.7f)
                                )
                                .clickable {
                                    if (transposeValue != 0) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        transposeValue = 0
                                        updatePlaybackParameters()
                                    }
                                }
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "${if (transposeValue > 0) "+" else ""}$transposeValue st",
                                style = IosTypography.subheadline.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (transposeValue != 0) fresnelColors.accent else fresnelColors.content,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppleMusicStepperCircle(
                            iconRes = R.drawable.solar_minus,
                            enabled = transposeValue > -12,
                            onClick = {
                                val next = (transposeValue - 1).coerceIn(-12, 12)
                                if (next != transposeValue) {
                                    transposeValue = next
                                    if (next == 0) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    updatePlaybackParameters()
                                }
                            },
                        )
                        FresnelSlider(
                            value = transposeValue.toFloat(),
                            valueRange = -12f..12f,
                            onValueChange = { raw ->
                                val next = raw.roundToInt().coerceIn(-12, 12)
                                if (next != transposeValue) {
                                    if (next == 0) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    transposeValue = next
                                    updatePlaybackParameters()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        AppleMusicStepperCircle(
                            iconRes = R.drawable.solar_add,
                            enabled = transposeValue < 12,
                            onClick = {
                                val next = (transposeValue + 1).coerceIn(-12, 12)
                                if (next != transposeValue) {
                                    transposeValue = next
                                    if (next == 0) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    updatePlaybackParameters()
                                }
                            },
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 44.dp),
                    ) {
                        Text(
                            text = "-12",
                            style = IosTypography.caption2.copy(fontFeatureSettings = "tnum"),
                            color = fresnelColors.tertiaryContent,
                        )
                        Text(
                            text = "0",
                            style = IosTypography.caption2.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (transposeValue == 0) fresnelColors.secondaryContent else fresnelColors.tertiaryContent,
                        )
                        Text(
                            text = "+12",
                            style = IosTypography.caption2.copy(fontFeatureSettings = "tnum"),
                            color = fresnelColors.tertiaryContent,
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Apple Music full-width capsule Done button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(fresnelColors.accent)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        dismissSheet()
                    },
            ) {
                Text(
                    text = "Done",
                    style = IosTypography.headline.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun AppleMusicStepperCircle(
    @DrawableRes iconRes: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = FresnelTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(colors.container.copy(alpha = if (enabled) 0.72f else 0.30f))
            .border(
                width = 0.5.dp,
                color = colors.separator.copy(alpha = if (enabled) 0.55f else 0.25f),
                shape = CircleShape,
            )
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = if (enabled) colors.content else colors.tertiaryContent,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
fun <T> ValueAdjuster(
    @DrawableRes iconRes: Int,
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
            painter = painterResource(iconRes),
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
                painter = painterResource(R.drawable.solar_minus),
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
                painter = painterResource(R.drawable.solar_add),
                contentDescription = null,
            )
        }
    }
}
