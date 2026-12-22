package com.gumlaybeg.nimbletune.ui.menu

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LocalLiquidGlassEnabled
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelCascadingMenu
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelMenuItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastSumBy
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.LocalDatabase
import com.gumlaybeg.nimbletune.LocalDownloadUtil
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.ListItemHeight
import com.gumlaybeg.nimbletune.constants.ListThumbnailSize
import com.gumlaybeg.nimbletune.constants.ThumbnailCornerRadius
import com.gumlaybeg.nimbletune.db.entities.Event
import com.gumlaybeg.nimbletune.db.entities.PlaylistSong
import com.gumlaybeg.nimbletune.db.entities.Song
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.ExoDownloadService
import com.gumlaybeg.nimbletune.playback.PlayerConnection.Companion.queueBoard
import com.gumlaybeg.nimbletune.playback.queues.YouTubeQueue
import com.gumlaybeg.nimbletune.ui.component.AsyncImageLocal
import com.gumlaybeg.nimbletune.ui.component.DetailsDialog
import com.gumlaybeg.nimbletune.ui.component.DownloadGridMenu
import com.gumlaybeg.nimbletune.ui.component.ExportAudioBottomSheet
import com.gumlaybeg.nimbletune.ui.component.GridMenu
import com.gumlaybeg.nimbletune.ui.component.GridMenuItem
import com.gumlaybeg.nimbletune.ui.component.ListDialog
import com.gumlaybeg.nimbletune.ui.component.ListItem
import com.gumlaybeg.nimbletune.ui.component.TextFieldDialog
import com.gumlaybeg.nimbletune.ui.utils.imageCache
import com.gumlaybeg.nimbletune.ui.utils.safeNavigate
import com.gumlaybeg.nimbletune.utils.joinByBullet
import com.gumlaybeg.nimbletune.utils.makeTimeString
import com.music.innertube.YouTube
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun SongMenu(
    originalSong: Song,
    playlistSong: PlaylistSong? = null,
    playlistBrowseId: String? = null,
    event: Event? = null,
    navController: NavController,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val downloadUtil = LocalDownloadUtil.current
    val clipboardManager = LocalClipboard.current

    val playerConnection = LocalPlayerConnection.current ?: return
    val songState = database.song(originalSong.id).collectAsState(initial = originalSong)
    val song = songState.value ?: originalSong
    val download by LocalDownloadUtil.current.getDownload(originalSong.id).collectAsState(initial = null)
    val coroutineScope = rememberCoroutineScope()

    val currentFormat by playerConnection.currentFormat.collectAsState(initial = null)

    var showEditDialog by rememberSaveable {
        mutableStateOf(false)
    }

    LaunchedEffect(song.song.liked) {
        downloadUtil.autoDownloadIfLiked(song.song)
    }

    if (showEditDialog) {
        TextFieldDialog(
            icon = { Icon(painter = painterResource(R.drawable.solar_edit), contentDescription = null) },
            title = { Text(text = stringResource(R.string.edit_song)) },
            onDismiss = { showEditDialog = false },
            initialTextFieldValue = TextFieldValue(song.song.title, TextRange(song.song.title.length)),
            onDone = { title ->
                onDismiss()
                database.query {
                    update(song.song.copy(title = title))
                }
            }
        )
    }

    var showChooseQueueDialog by rememberSaveable {
        mutableStateOf(false)
    }

    AddToQueueDialog(
        isVisible = showChooseQueueDialog,
        onAdd = { queueName ->
            val shouldReload = queueBoard.addQueue(queueName, listOf(song.toMediaMetadata()), playerConnection,
                forceInsert = true, delta = false)
            if (shouldReload) {
                queueBoard.setCurrQueue(playerConnection)
            }
        },
        onDismiss = {
            showChooseQueueDialog = false
        }
    )

    var showChoosePlaylistDialog by rememberSaveable {
        mutableStateOf(false)
    }

    AddToPlaylistDialog(
        isVisible = showChoosePlaylistDialog,
        onGetSong = { playlist ->
            coroutineScope.launch(Dispatchers.IO) {
                playlist.playlist.browseId?.let { browseId ->
                    YouTube.addToPlaylist(browseId, song.id)
                }
            }
            listOf(song.id)
        },
        onDismiss = { showChoosePlaylistDialog = false }
    )

    var showSelectArtistDialog by rememberSaveable {
        mutableStateOf(false)
    }

    if (showSelectArtistDialog) {
        ListDialog(
            onDismiss = { showSelectArtistDialog = false }
        ) {
            items(
                items = song.artists,
                key = { it.id }
            ) { artist ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(ListItemHeight)
                        .clickable {
                            showSelectArtistDialog = false
                            onDismiss()
                            navController.safeNavigate("artist/${artist.id}")
                        }
                        .padding(horizontal = 12.dp),
                ) {
                    Box(
                        modifier = Modifier.padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = artist.thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(ListThumbnailSize)
                                .clip(CircleShape)
                        )
                    }
                    Text(
                        text = artist.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }

    var showDetailsDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showExportSheet by rememberSaveable {
        mutableStateOf(false)
    }

    if (showDetailsDialog) {
        DetailsDialog(
            mediaMetadata = song.toMediaMetadata(),
            currentFormat = currentFormat,
            currentPlayCount = song.playCount?.fastSumBy { it.count }?: 0,
            volume = playerConnection.player.volume,
            clipboardManager = clipboardManager,
            setVisibility = {showDetailsDialog = it }
        )
    }

    if (showExportSheet) {
        ExportAudioBottomSheet(
            mediaMetadata = song.toMediaMetadata(),
            onDismiss = { showExportSheet = false }
        )
    }

    ListItem(
        title = song.song.title,
        subtitle = joinByBullet(
            song.artists.joinToString { it.name },
            makeTimeString(song.song.duration * 1000L)
        ),
        thumbnailContent = {
            if (song.song.isLocal) {
                AsyncImageLocal(
                    image = { imageCache.getLocalThumbnail(song.song.localPath, true) },
                    contentDescription = null,
                    modifier = Modifier.size(ListThumbnailSize).clip(RoundedCornerShape(ThumbnailCornerRadius))
                )
            }
            else {
                AsyncImage(
                    model = song.song.thumbnailUrl,
                    contentDescription = null,
                    modifier = Modifier.size(ListThumbnailSize).clip(RoundedCornerShape(ThumbnailCornerRadius))
                )
            }
        },
        trailingContent = {
            IconButton(
                onClick = {
                    database.query {
                        update(song.song.toggleLike())
                    }
                }
            ) {
                Icon(
                    painter = painterResource(if (song.song.liked) R.drawable.solar_heart_bold else R.drawable.solar_heart_linear),
                    tint = if (song.song.liked) MaterialTheme.colorScheme.error else LocalContentColor.current,
                    contentDescription = null
                )
            }
        }
    )

    val playlists by database.editablePlaylistsByCreateDateAsc().collectAsState(initial = emptyList())

    run {
        val cascadingMenuItems = remember(song, playlists, download, playlistSong) {
            val list = mutableListOf<FresnelMenuItem>()

            if (!song.song.isLocal) {
                list.add(
                    FresnelMenuItem(
                        id = "start_radio",
                        title = context.getString(R.string.start_radio),
                        iconRes = R.drawable.solar_radio,
                        onClick = {
                            onDismiss()
                            playerConnection.playQueue(YouTubeQueue.radio(song.toMediaMetadata()), isRadio = true)
                        }
                    )
                )
            }

            list.add(
                FresnelMenuItem(
                    id = "play_next",
                    title = context.getString(R.string.play_next),
                    iconRes = R.drawable.solar_playlist_play,
                    onClick = {
                        onDismiss()
                        playerConnection.enqueueNext(song.toMediaItem())
                    }
                )
            )

            list.add(
                FresnelMenuItem(
                    id = "edit_song",
                    title = context.getString(R.string.edit),
                    secondaryText = "Edit title and metadata",
                    iconRes = R.drawable.solar_edit,
                    onClick = {
                        showEditDialog = true
                    }
                )
            )

            list.add(
                FresnelMenuItem(
                    id = "add_to_queue",
                    title = context.getString(R.string.add_to_queue),
                    iconRes = R.drawable.playlist_2_linear,
                    onClick = {
                        showChooseQueueDialog = true
                    }
                )
            )

            // Cascading submenu for playlists
            val playlistSubItems = playlists.map { pl ->
                FresnelMenuItem(
                    id = "playlist_${pl.id}",
                    title = pl.title,
                    iconRes = R.drawable.solar_playlist_add,
                    onClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            pl.playlist.browseId?.let { browseId ->
                                YouTube.addToPlaylist(browseId, song.id)
                            }
                        }
                        database.transaction {
                            insert(song.toMediaMetadata())
                        }
                        onDismiss()
                    }
                )
            }
            list.add(
                FresnelMenuItem(
                    id = "add_to_playlist",
                    title = context.getString(R.string.add_to_playlist),
                    iconRes = R.drawable.solar_playlist_add,
                    subItems = playlistSubItems.ifEmpty { null },
                    onClick = if (playlistSubItems.isEmpty()) { { showChoosePlaylistDialog = true } } else null
                )
            )

            if (song.artists.isNotEmpty()) {
                if (song.artists.size == 1) {
                    list.add(
                        FresnelMenuItem(
                            id = "view_artist",
                            title = context.getString(R.string.view_artist),
                            secondaryText = song.artists[0].name,
                            iconRes = R.drawable.user_rounded_linear,
                            onClick = {
                                onDismiss()
                                navController.safeNavigate("artist/${song.artists[0].id}")
                            }
                        )
                    )
                } else {
                    list.add(
                        FresnelMenuItem(
                            id = "view_artist",
                            title = context.getString(R.string.view_artist),
                            iconRes = R.drawable.user_rounded_linear,
                            subItems = song.artists.map { a ->
                                FresnelMenuItem(
                                    id = "artist_${a.id}",
                                    title = a.name,
                                    iconRes = R.drawable.user_rounded_linear,
                                    onClick = {
                                        onDismiss()
                                        navController.safeNavigate("artist/${a.id}")
                                    }
                                )
                            }
                        )
                    )
                }
            }

            if (song.song.albumId != null && !song.song.isLocal) {
                list.add(
                    FresnelMenuItem(
                        id = "view_album",
                        title = context.getString(R.string.view_album),
                        secondaryText = song.song.albumName,
                        iconRes = R.drawable.vinyl_record_linear,
                        onClick = {
                            onDismiss()
                            navController.safeNavigate("album/${song.song.albumId}")
                        }
                    )
                )
            }

            if (!song.song.isLocal) {
                list.add(
                    FresnelMenuItem(
                        id = "share",
                        title = context.getString(R.string.share),
                        iconRes = R.drawable.solar_share,
                        subItems = listOf(
                            FresnelMenuItem(
                                id = "share_link",
                                title = "Share via...",
                                iconRes = R.drawable.solar_share,
                                onClick = {
                                    onDismiss()
                                    val intent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=${song.id}")
                                    }
                                    context.startActivity(Intent.createChooser(intent, null))
                                }
                            ),
                            FresnelMenuItem(
                                id = "copy_link",
                                title = "Copy Link",
                                iconRes = R.drawable.solar_copy,
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("Song Link", "https://music.youtube.com/watch?v=${song.id}")
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                }
                            )
                        )
                    )
                )
            }

            list.add(
                FresnelMenuItem(
                    id = "details",
                    title = context.getString(R.string.details),
                    iconRes = R.drawable.solar_info,
                    onClick = {
                        showDetailsDialog = true
                    }
                )
            )

            if (!song.song.isLocal) {
                val inLib = song.song.inLibrary != null
                list.add(
                    FresnelMenuItem(
                        id = "library",
                        title = context.getString(if (inLib) R.string.remove_from_library else R.string.add_to_library),
                        iconRes = if (inLib) R.drawable.solar_library_check else R.drawable.music_library_2_linear,
                        onClick = {
                            database.query {
                                update(song.song.toggleLibrary())
                            }
                        }
                    )
                )

                if (download?.state == androidx.media3.exoplayer.offline.Download.STATE_COMPLETED) {
                    list.add(
                        FresnelMenuItem(
                            id = "remove_download",
                            title = context.getString(R.string.remove_download),
                            iconRes = R.drawable.solar_offline_pin,
                            isDestructive = true,
                            onClick = {
                                DownloadService.sendRemoveDownload(
                                    context,
                                    ExoDownloadService::class.java,
                                    song.id,
                                    false
                                )
                                onDismiss()
                            }
                        )
                    )
                } else {
                    list.add(
                        FresnelMenuItem(
                            id = "download",
                            title = context.getString(R.string.download),
                            iconRes = R.drawable.solar_download,
                            onClick = {
                                downloadUtil.download(song.toMediaMetadata())
                                onDismiss()
                            }
                        )
                    )
                }
            }

            if (playlistSong != null) {
                list.add(
                    FresnelMenuItem(
                        id = "remove_from_playlist",
                        title = context.getString(R.string.remove_from_playlist),
                        iconRes = R.drawable.solar_playlist_remove,
                        isDestructive = true,
                        onClick = {
                            database.transaction {
                                coroutineScope.launch {
                                    playlistBrowseId?.let { playlistId ->
                                        if (playlistSong.map.setVideoId != null) {
                                            YouTube.removeFromPlaylist(
                                                playlistId, playlistSong.map.songId, playlistSong.map.setVideoId
                                            )
                                        }
                                    }
                                }
                                move(playlistSong.map.playlistId, playlistSong.map.position, Int.MAX_VALUE)
                                delete(playlistSong.map.copy(position = Int.MAX_VALUE))
                            }
                            onDismiss()
                        }
                    )
                )
            }

            if (event != null) {
                list.add(
                    FresnelMenuItem(
                        id = "remove_from_history",
                        title = context.getString(R.string.remove_from_history),
                        iconRes = R.drawable.solar_trash,
                        isDestructive = true,
                        onClick = {
                            onDismiss()
                            database.query {
                                delete(event)
                            }
                        }
                    )
                )
            }

            list
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            FresnelCascadingMenu(
                items = cascadingMenuItems,
                title = song.song.title,
                modifier = Modifier.fillMaxWidth(),
                onDismissRequest = onDismiss,
            )
        }
    }
}
