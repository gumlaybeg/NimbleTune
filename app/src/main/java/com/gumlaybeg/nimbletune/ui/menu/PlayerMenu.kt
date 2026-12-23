package com.gumlaybeg.nimbletune.ui.menu

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import com.gumlaybeg.nimbletune.playback.MusicVideoEngine
import com.gumlaybeg.nimbletune.playback.PlayerConnection.Companion.queueBoard
import com.gumlaybeg.nimbletune.playback.queues.YouTubeQueue
import com.gumlaybeg.nimbletune.ui.component.AsyncImageLocal
import com.gumlaybeg.nimbletune.ui.component.BottomSheetState
import com.gumlaybeg.nimbletune.ui.component.DetailsDialog
import com.gumlaybeg.nimbletune.ui.component.ExportAudioBottomSheet
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.ListDialog
import com.gumlaybeg.nimbletune.ui.component.ModernSwitch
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
import com.gumlaybeg.nimbletune.ui.utils.safeNavigate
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
                            showSelectArtistDialog = false
                            onDismiss()
                            playerBottomSheetState.collapseSoft()
                            navController.safeNavigate("artist/${artist.id}")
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
        val disabledVideoIds by MusicVideoEngine.disabledTrackIds.collectAsState()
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
                } else if (disabledVideoIds.contains(mediaMetadata.id)) {
                    AppleMenuRow(
                        iconRes = R.drawable.solar_video,
                        title = stringResource(R.string.video_watch),
                        modifier = Modifier.testTag("player_menu_watch_video"),
                        onClick = {
                            playerConnection.setVideoEnabled(true)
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
                        onDismiss()
                        playerBottomSheetState.collapseSoft()
                        navController.safeNavigate("artist/${mediaMetadata.artists[0].id}")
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
                        onDismiss()
                        playerBottomSheetState.collapseSoft()
                        navController.safeNavigate("album/${mediaMetadata.album.id}")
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
                    // dismiss first so the closing sheet locks out frantic double-taps to equalizer
                    onDismiss()
                    playerBottomSheetState.collapseSoft()
                    navController.safeNavigate("equalizer", skipIfSameRoute = true)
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

private enum class PitchDisplayUnit(val label: String, val shortLabel: String) {
    SEMITONES("Semitones", "st"),
    RATIO("Ratio", "\u00D7"),
    MICROTONES("Microtones", "qt"),
    CENTS("Cents", "\u00A2"),
    OCTAVES("Octaves", "oct"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PitchTempoDialog(
    onDismiss: () -> Unit,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val fresnelColors = FresnelTheme.colors
    val haptic = LocalHapticFeedback.current

    val initialParams = playerConnection.player.playbackParameters
    var tempo by remember {
        mutableFloatStateOf(
            (round(initialParams.speed * 20f) / 20f).coerceIn(0.25f, 2.0f)
        )
    }
    // Store pitch internally in floating-point semitones (-12f..12f) so switching units preserves precision.
    var pitchSemitones by remember {
        mutableFloatStateOf(
            (12f * log2(initialParams.pitch.coerceAtLeast(0.25f))).coerceIn(-12f, 12f)
        )
    }
    var pitchUnit by rememberSaveable { mutableStateOf(PitchDisplayUnit.SEMITONES) }
    var linkTempoPitch by rememberSaveable {
        val initialPitchSt = 12f * log2(initialParams.pitch.coerceAtLeast(0.25f))
        val linkedSpeedSt = 12f * log2(initialParams.speed.coerceAtLeast(0.25f))
        mutableStateOf(
            abs(initialParams.speed - 1f) > 0.01f && abs(initialPitchSt - linkedSpeedSt) < 0.08f
        )
    }

    val applyParams: (Float, Float) -> Unit = { speedVal, semitonesVal ->
        val safeSpeed = if (speedVal.isFinite()) speedVal.coerceIn(0.25f, 2.0f) else 1f
        val safeSt = if (semitonesVal.isFinite()) semitonesVal.coerceIn(-12f, 12f) else 0f
        val safePitch = 2f.pow(safeSt / 12f).coerceIn(0.5f, 2.0f)
        val current = playerConnection.player.playbackParameters
        if (abs(current.speed - safeSpeed) > 0.002f || abs(current.pitch - safePitch) > 0.002f) {
            playerConnection.player.playbackParameters = PlaybackParameters(safeSpeed, safePitch)
        }
    }

    var lastAppliedTimeMs by remember { mutableLongStateOf(0L) }
    var lastAppliedSpeed by remember { mutableFloatStateOf(initialParams.speed) }
    var lastAppliedPitchSt by remember { mutableFloatStateOf(12f * log2(initialParams.pitch.coerceAtLeast(0.5f))) }
    var pendingApplyTick by remember { mutableIntStateOf(0) }
    var lastAppliedTick by remember { mutableIntStateOf(0) }

    val latestTempo by androidx.compose.runtime.rememberUpdatedState(tempo)
    val latestPitchSt by androidx.compose.runtime.rememberUpdatedState(pitchSemitones)
    val coroutineScope = rememberCoroutineScope()
    var flushJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val commitNow: (Float, Float) -> Unit = { speedVal, stVal ->
        applyParams(speedVal, stVal)
        lastAppliedSpeed = speedVal
        lastAppliedPitchSt = stVal
        lastAppliedTimeMs = android.os.SystemClock.elapsedRealtime()
        lastAppliedTick = pendingApplyTick
    }

    // Throttle live slider writes to >= 260ms so Media3's SonicAudioProcessor isn't flushed
    // repeatedly mid-window (which causes audio stalls and dropouts on rapid pitch drags).
    LaunchedEffect(Unit) {
        while (true) {
            if (pendingApplyTick != lastAppliedTick) {
                val elapsed = android.os.SystemClock.elapsedRealtime() - lastAppliedTimeMs
                val bigEnoughDelta = abs(latestTempo - lastAppliedSpeed) >= 0.04f ||
                    abs(latestPitchSt - lastAppliedPitchSt) >= 0.20f
                if (elapsed >= 260L && bigEnoughDelta) {
                    commitNow(latestTempo, latestPitchSt)
                }
            }
            kotlinx.coroutines.delay(80L)
        }
    }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            flushJob?.cancel()
            if (pendingApplyTick != lastAppliedTick) {
                commitNow(latestTempo, latestPitchSt)
            }
        }
    }

    val updatePlaybackParameters: () -> Unit = {
        pendingApplyTick += 1
    }

    val flushPlaybackParameters: () -> Unit = {
        flushJob?.cancel()
        val elapsed = android.os.SystemClock.elapsedRealtime() - lastAppliedTimeMs
        val waitMs = (140L - elapsed).coerceAtLeast(0L)
        if (waitMs == 0L) {
            commitNow(latestTempo, latestPitchSt)
        } else {
            flushJob = coroutineScope.launch {
                kotlinx.coroutines.delay(waitMs)
                commitNow(latestTempo, latestPitchSt)
            }
        }
    }

    val setLinkTempoPitch: (Boolean) -> Unit = { checked ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        linkTempoPitch = checked
        if (checked) {
            val linked = tempo.coerceIn(0.5f, 2.0f)
            val linkedSt = (12f * log2(linked)).coerceIn(-12f, 12f)
            tempo = linked
            pitchSemitones = linkedSt
            pendingApplyTick += 1
            flushPlaybackParameters()
        }
    }

    val formatPitchValue: (Float, PitchDisplayUnit) -> String = { st, unit ->
        when (unit) {
            PitchDisplayUnit.SEMITONES -> {
                val rounded = round(st * 10f) / 10f
                val display = if (abs(rounded - rounded.roundToInt()) < 0.01f) {
                    rounded.roundToInt().toString()
                } else {
                    String.format(Locale.US, "%.1f", rounded)
                }
                "${if (rounded > 0.01f) "+" else ""}$display st"
            }
            PitchDisplayUnit.RATIO -> {
                val ratio = 2f.pow(st / 12f)
                String.format(Locale.US, "%.2f\u00D7", ratio)
            }
            PitchDisplayUnit.MICROTONES -> {
                // Quarter-tones: 1 semitone = 2 quarter-tones (50 cents each).
                val qt = (st * 2f).roundToInt()
                "${if (qt > 0) "+" else ""}$qt qt"
            }
            PitchDisplayUnit.CENTS -> {
                val cents = (st * 100f).roundToInt()
                "${if (cents > 0) "+" else ""}$cents \u00A2"
            }
            PitchDisplayUnit.OCTAVES -> {
                val oct = st / 12f
                val sign = if (oct > 0.005f) "+" else ""
                String.format(Locale.US, "%s%.2f oct", sign, oct)
            }
        }
    }

    val pitchSubtitle: (PitchDisplayUnit) -> String = { unit ->
        when (unit) {
            PitchDisplayUnit.SEMITONES -> "Transpose in semitones"
            PitchDisplayUnit.RATIO -> "Playback pitch multiplier (ratio)"
            PitchDisplayUnit.MICROTONES -> "Quarter-tone microtonal steps (0.5 st)"
            PitchDisplayUnit.CENTS -> "Fine-tune in cents (100\u00A2 = 1 st)"
            PitchDisplayUnit.OCTAVES -> "Shift in octaves (1 oct = 12 st)"
        }
    }

    val isModified = abs(tempo - 1f) > 0.005f || abs(pitchSemitones) > 0.01f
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
                            pitchSemitones = 0f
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

            // Merge Tempo & Pitch toggle card
            FresnelGroupedSection(cornerRadius = 20.dp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { setLinkTempoPitch(!linkTempoPitch) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(fresnelColors.accent.copy(alpha = 0.14f)),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.solar_link),
                            contentDescription = null,
                            tint = fresnelColors.accent,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Merge tempo & pitch",
                            style = IosTypography.body.copy(fontWeight = FontWeight.SemiBold),
                            color = fresnelColors.content,
                        )
                        Text(
                            text = "Single turntable slider (varispeed)",
                            style = IosTypography.caption1,
                            color = fresnelColors.secondaryContent,
                        )
                    }
                    ModernSwitch(
                        checked = linkTempoPitch,
                        onCheckedChange = setLinkTempoPitch,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Unified Apple Music grouped card; direct branch avoids switch/card visual desync.
            FresnelGroupedSection(
                cornerRadius = 20.dp,
                modifier = Modifier.animateContentSize(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                ),
            ) {
                val isLinked = linkTempoPitch
                run {
                    if (isLinked) {
                        val linkedSpeed = tempo.coerceIn(0.5f, 2.0f)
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
                                        text = "Speed & Pitch",
                                        style = IosTypography.body.copy(fontWeight = FontWeight.SemiBold),
                                        color = fresnelColors.content,
                                    )
                                    Text(
                                        text = "Linked varispeed (${formatPitchValue(pitchSemitones, pitchUnit)})",
                                        style = IosTypography.caption1,
                                        color = fresnelColors.secondaryContent,
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (abs(linkedSpeed - 1f) > 0.005f) fresnelColors.accent.copy(alpha = 0.14f)
                                            else fresnelColors.container.copy(alpha = 0.7f)
                                        )
                                        .clickable {
                                            if (abs(linkedSpeed - 1f) > 0.005f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                tempo = 1f
                                                pitchSemitones = 0f
                                                updatePlaybackParameters()
                                            }
                                        }
                                        .padding(horizontal = 11.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%.2f\u00D7", linkedSpeed),
                                        style = IosTypography.subheadline.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = if (abs(linkedSpeed - 1f) > 0.005f) fresnelColors.accent else fresnelColors.content,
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
                                    enabled = linkedSpeed > 0.5f,
                                    onClick = {
                                        val next = (round((linkedSpeed - 0.05f) * 20f) / 20f).coerceIn(0.5f, 2.0f)
                                        if (next != tempo) {
                                            tempo = next
                                            pitchSemitones = (12f * log2(next)).coerceIn(-12f, 12f)
                                            if (abs(next - 1f) < 0.005f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            }
                                            updatePlaybackParameters()
                                        }
                                    },
                                )
                                FresnelSlider(
                                    value = linkedSpeed,
                                    valueRange = 0.5f..2.0f,
                                    onValueChange = { raw ->
                                        val snapped = (round(raw * 20f) / 20f).coerceIn(0.5f, 2.0f)
                                        if (snapped != tempo) {
                                            if (abs(snapped - 1f) < 0.005f && abs(tempo - 1f) >= 0.005f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            }
                                            tempo = snapped
                                            pitchSemitones = (12f * log2(snapped)).coerceIn(-12f, 12f)
                                            updatePlaybackParameters()
                                        }
                                    },
                                    onValueChangeFinished = flushPlaybackParameters,
                                    modifier = Modifier.weight(1f),
                                )
                                AppleMusicStepperCircle(
                                    iconRes = R.drawable.solar_add,
                                    enabled = linkedSpeed < 2.0f,
                                    onClick = {
                                        val next = (round((linkedSpeed + 0.05f) * 20f) / 20f).coerceIn(0.5f, 2.0f)
                                        if (next != tempo) {
                                            tempo = next
                                            pitchSemitones = (12f * log2(next)).coerceIn(-12f, 12f)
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
                                    val selected = abs(linkedSpeed - preset) < 0.01f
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
                                                pitchSemitones = (12f * log2(preset)).coerceIn(-12f, 12f)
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
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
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
                                        onValueChangeFinished = flushPlaybackParameters,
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

                            // Pitch section with selectable units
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
                                            text = pitchSubtitle(pitchUnit),
                                            style = IosTypography.caption1,
                                            color = fresnelColors.secondaryContent,
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (abs(pitchSemitones) > 0.01f) fresnelColors.accent.copy(alpha = 0.14f)
                                                else fresnelColors.container.copy(alpha = 0.7f)
                                            )
                                            .clickable {
                                                if (abs(pitchSemitones) > 0.01f) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    pitchSemitones = 0f
                                                    updatePlaybackParameters()
                                                }
                                            }
                                            .padding(horizontal = 11.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            text = formatPitchValue(pitchSemitones, pitchUnit),
                                            style = IosTypography.subheadline.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = if (abs(pitchSemitones) > 0.01f) fresnelColors.accent else fresnelColors.content,
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                // Pitch unit selector pills
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                ) {
                                    PitchDisplayUnit.entries.forEach { unit ->
                                        val selected = pitchUnit == unit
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
                                                    pitchUnit = unit
                                                }
                                                .padding(horizontal = 11.dp, vertical = 5.dp),
                                        ) {
                                            Text(
                                                text = unit.label,
                                                style = IosTypography.caption1.copy(
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                ),
                                                color = if (selected) Color.White else fresnelColors.content,
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(14.dp))

                                val stepSemitones = when (pitchUnit) {
                                    PitchDisplayUnit.SEMITONES -> 1f
                                    PitchDisplayUnit.MICROTONES -> 0.5f
                                    PitchDisplayUnit.CENTS -> 0.1f
                                    PitchDisplayUnit.OCTAVES -> 0.6f // 0.05 octave
                                    PitchDisplayUnit.RATIO -> 0f // special multiplicative step
                                }

                                val currentRatio = 2f.pow(pitchSemitones / 12f)
                                val sliderMin = if (pitchUnit == PitchDisplayUnit.RATIO) 0.5f else -12f
                                val sliderMax = if (pitchUnit == PitchDisplayUnit.RATIO) 2.0f else 12f
                                val sliderValue = if (pitchUnit == PitchDisplayUnit.RATIO) currentRatio else pitchSemitones

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    AppleMusicStepperCircle(
                                        iconRes = R.drawable.solar_minus,
                                        enabled = pitchSemitones > -12f,
                                        onClick = {
                                            val nextSt = if (pitchUnit == PitchDisplayUnit.RATIO) {
                                                val nextRatio = (round((currentRatio - 0.05f) * 20f) / 20f).coerceIn(0.5f, 2.0f)
                                                (12f * log2(nextRatio)).coerceIn(-12f, 12f)
                                            } else {
                                                (round((pitchSemitones - stepSemitones) / stepSemitones) * stepSemitones).coerceIn(-12f, 12f)
                                            }
                                            if (abs(nextSt - pitchSemitones) > 0.001f) {
                                                pitchSemitones = nextSt
                                                if (abs(nextSt) < 0.01f) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                updatePlaybackParameters()
                                            }
                                        },
                                    )
                                    FresnelSlider(
                                        value = sliderValue.coerceIn(sliderMin, sliderMax),
                                        valueRange = sliderMin..sliderMax,
                                        onValueChange = { raw ->
                                            val nextSt = when (pitchUnit) {
                                                PitchDisplayUnit.SEMITONES -> raw.roundToInt().toFloat().coerceIn(-12f, 12f)
                                                PitchDisplayUnit.MICROTONES -> (round(raw * 2f) / 2f).coerceIn(-12f, 12f)
                                                PitchDisplayUnit.CENTS -> (round(raw * 10f) / 10f).coerceIn(-12f, 12f)
                                                PitchDisplayUnit.OCTAVES -> {
                                                    val oct = (round((raw / 12f) * 20f) / 20f).coerceIn(-1f, 1f)
                                                    oct * 12f
                                                }
                                                PitchDisplayUnit.RATIO -> {
                                                    val snappedRatio = (round(raw * 20f) / 20f).coerceIn(0.5f, 2.0f)
                                                    (12f * log2(snappedRatio)).coerceIn(-12f, 12f)
                                                }
                                            }
                                            if (abs(nextSt - pitchSemitones) > 0.001f) {
                                                if (abs(nextSt) < 0.01f && abs(pitchSemitones) >= 0.01f) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                }
                                                pitchSemitones = nextSt
                                                updatePlaybackParameters()
                                            }
                                        },
                                        onValueChangeFinished = flushPlaybackParameters,
                                        modifier = Modifier.weight(1f),
                                    )
                                    AppleMusicStepperCircle(
                                        iconRes = R.drawable.solar_add,
                                        enabled = pitchSemitones < 12f,
                                        onClick = {
                                            val nextSt = if (pitchUnit == PitchDisplayUnit.RATIO) {
                                                val nextRatio = (round((currentRatio + 0.05f) * 20f) / 20f).coerceIn(0.5f, 2.0f)
                                                (12f * log2(nextRatio)).coerceIn(-12f, 12f)
                                            } else {
                                                (round((pitchSemitones + stepSemitones) / stepSemitones) * stepSemitones).coerceIn(-12f, 12f)
                                            }
                                            if (abs(nextSt - pitchSemitones) > 0.001f) {
                                                pitchSemitones = nextSt
                                                if (abs(nextSt) < 0.01f) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                updatePlaybackParameters()
                                            }
                                        },
                                    )
                                }

                                Spacer(Modifier.height(6.dp))

                                val (minTick, zeroTick, maxTick) = when (pitchUnit) {
                                    PitchDisplayUnit.SEMITONES -> Triple("-12", "0", "+12")
                                    PitchDisplayUnit.RATIO -> Triple("0.5\u00D7", "1.0\u00D7", "2.0\u00D7")
                                    PitchDisplayUnit.MICROTONES -> Triple("-24", "0", "+24")
                                    PitchDisplayUnit.CENTS -> Triple("-1200", "0", "+1200")
                                    PitchDisplayUnit.OCTAVES -> Triple("-1", "0", "+1")
                                }
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 44.dp),
                                ) {
                                    Text(
                                        text = minTick,
                                        style = IosTypography.caption2.copy(fontFeatureSettings = "tnum"),
                                        color = fresnelColors.tertiaryContent,
                                    )
                                    Text(
                                        text = zeroTick,
                                        style = IosTypography.caption2.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = if (abs(pitchSemitones) < 0.01f) fresnelColors.secondaryContent else fresnelColors.tertiaryContent,
                                    )
                                    Text(
                                        text = maxTick,
                                        style = IosTypography.caption2.copy(fontFeatureSettings = "tnum"),
                                        color = fresnelColors.tertiaryContent,
                                    )
                                }
                            }
                        }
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
