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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.gumlaybeg.nimbletune.db.entities.SongEntity
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.ExoDownloadService
import com.gumlaybeg.nimbletune.playback.PlayerConnection.Companion.queueBoard
import com.gumlaybeg.nimbletune.playback.queues.YouTubeQueue
import com.gumlaybeg.nimbletune.ui.component.DownloadGridMenu
import com.gumlaybeg.nimbletune.ui.component.ExportAudioBottomSheet
import com.gumlaybeg.nimbletune.ui.component.GridMenu
import com.gumlaybeg.nimbletune.ui.component.GridMenuItem
import com.gumlaybeg.nimbletune.ui.component.ListDialog
import com.gumlaybeg.nimbletune.ui.component.ListItem
import com.gumlaybeg.nimbletune.ui.utils.resize
import com.gumlaybeg.nimbletune.utils.joinByBullet
import com.gumlaybeg.nimbletune.utils.makeTimeString
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun YouTubeSongMenu(
    song: SongItem,
    navController: NavController,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val downloadUtil = LocalDownloadUtil.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val librarySong by database.song(song.id).collectAsState(initial = null)
    val download by LocalDownloadUtil.current.getDownload(song.id).collectAsState(initial = null)
    val artists = remember {
        song.artists.mapNotNull {
            it.id?.let { artistId ->
                MediaMetadata.Artist(id = artistId, name = it.name)
            }
        }
    }

    var showChooseQueueDialog by rememberSaveable {
        mutableStateOf(false)
    }

    LaunchedEffect(librarySong?.song?.liked) {
        librarySong?.let {
            downloadUtil.autoDownloadIfLiked(it.song)
        }
    }

    AddToQueueDialog(
        isVisible = showChooseQueueDialog,
        onAdd = { queueName ->
            queueBoard.addQueue(queueName, listOf(song.toMediaMetadata()), playerConnection,
                forceInsert = true, delta = false)
            queueBoard.setCurrQueue(playerConnection)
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
            database.transaction {
                insert(song.toMediaMetadata())
            }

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
            items(artists) { artist ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(ListItemHeight)
                        .clickable {
                            navController.navigate("artist/${artist.id}")
                            showSelectArtistDialog = false
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillParentMaxWidth()
                            .height(ListItemHeight)
                            .clickable {
                                navController.navigate("artist/${artist.id}")
                                showSelectArtistDialog = false
                                onDismiss()
                            }
                            .padding(horizontal = 24.dp),
                    ) {
                        Text(
                            text = artist.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    var showExportSheet by rememberSaveable {
        mutableStateOf(false)
    }

    if (showExportSheet) {
        ExportAudioBottomSheet(
            mediaMetadata = song.toMediaMetadata(),
            onDismiss = { showExportSheet = false }
        )
    }

    ListItem(
        title = song.title,
        subtitle = joinByBullet(
            song.artists.joinToString { it.name },
            song.duration?.let { makeTimeString(it * 1000L) }
        ),
        thumbnailContent = {
            AsyncImage(
                model = song.thumbnail.resize(544, 544),
                contentDescription = null,
                modifier = Modifier
                    .size(ListThumbnailSize)
                    .clip(RoundedCornerShape(ThumbnailCornerRadius))
            )
        },
        trailingContent = {
            IconButton(
                onClick = {
                    database.transaction {
                        librarySong.let { librarySong ->
                            if (librarySong == null) {
                                insert(song.toMediaMetadata(), SongEntity::toggleLike)
                            } else {
                                update(librarySong.song.toggleLike())
                            }
                        }
                    }
                }
            ) {
                Icon(
                    painter = painterResource(if (librarySong?.song?.liked == true) R.drawable.favorite else R.drawable.favorite_border),
                    tint = if (librarySong?.song?.liked == true) MaterialTheme.colorScheme.error else LocalContentColor.current,
                    contentDescription = null
                )
            }
        }
    )

    val liquidGlassEnabled = LocalLiquidGlassEnabled.current
    val playlists by database.editablePlaylistsByCreateDateAsc().collectAsState(initial = emptyList())

    if (liquidGlassEnabled) {
        val cascadingMenuItems = remember(song, playlists, download, artists) {
            val list = mutableListOf<FresnelMenuItem>()

            list.add(
                FresnelMenuItem(
                    id = "start_radio",
                    title = context.getString(R.string.start_radio),
                    icon = Icons.Rounded.Radio,
                    onClick = {
                        playerConnection.playQueue(YouTubeQueue.radio(song.toMediaMetadata()))
                        onDismiss()
                    }
                )
            )

            list.add(
                FresnelMenuItem(
                    id = "play_next",
                    title = context.getString(R.string.play_next),
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    onClick = {
                        playerConnection.enqueueNext(song.toMediaItem())
                        onDismiss()
                    }
                )
            )

            list.add(
                FresnelMenuItem(
                    id = "add_to_queue",
                    title = context.getString(R.string.add_to_queue),
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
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
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    onClick = {
                        database.transaction {
                            insert(song.toMediaMetadata())
                        }
                        coroutineScope.launch(Dispatchers.IO) {
                            pl.playlist.browseId?.let { browseId ->
                                YouTube.addToPlaylist(browseId, song.id)
                            }
                        }
                        onDismiss()
                    }
                )
            }
            list.add(
                FresnelMenuItem(
                    id = "add_to_playlist",
                    title = context.getString(R.string.add_to_playlist),
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    subItems = playlistSubItems.ifEmpty { null },
                    onClick = if (playlistSubItems.isEmpty()) { { showChoosePlaylistDialog = true } } else null
                )
            )

            if (artists.isNotEmpty()) {
                if (artists.size == 1) {
                    list.add(
                        FresnelMenuItem(
                            id = "view_artist",
                            title = context.getString(R.string.view_artist),
                            secondaryText = artists[0].name,
                            icon = Icons.Rounded.Person,
                            onClick = {
                                navController.navigate("artist/${artists[0].id}")
                                onDismiss()
                            }
                        )
                    )
                } else {
                    list.add(
                        FresnelMenuItem(
                            id = "view_artist",
                            title = context.getString(R.string.view_artist),
                            icon = Icons.Rounded.Person,
                            subItems = artists.map { a ->
                                FresnelMenuItem(
                                    id = "artist_${a.id}",
                                    title = a.name,
                                    icon = Icons.Rounded.Person,
                                    onClick = {
                                        navController.navigate("artist/${a.id}")
                                        onDismiss()
                                    }
                                )
                            }
                        )
                    )
                }
            }

            song.album?.let { album ->
                list.add(
                    FresnelMenuItem(
                        id = "view_album",
                        title = context.getString(R.string.view_album),
                        secondaryText = album.name,
                        icon = Icons.Rounded.Album,
                        onClick = {
                            navController.navigate("album/${album.id}")
                            onDismiss()
                        }
                    )
                )
            }

            // Cascading submenu for share
            list.add(
                FresnelMenuItem(
                    id = "share",
                    title = context.getString(R.string.share),
                    icon = Icons.Rounded.Share,
                    subItems = listOf(
                        FresnelMenuItem(
                            id = "share_link",
                            title = "Share via...",
                            icon = Icons.Rounded.Share,
                            onClick = {
                                val intent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, song.shareLink)
                                }
                                context.startActivity(Intent.createChooser(intent, null))
                                onDismiss()
                            }
                        ),
                        FresnelMenuItem(
                            id = "copy_link",
                            title = "Copy Link",
                            icon = Icons.Rounded.ContentCopy,
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Song Link", song.shareLink)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        )
                    )
                )
            )

            // Download item
            if (download?.state == androidx.media3.exoplayer.offline.Download.STATE_COMPLETED) {
                list.add(
                    FresnelMenuItem(
                        id = "remove_download",
                        title = context.getString(R.string.remove_download),
                        icon = Icons.Rounded.OfflinePin,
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
                        icon = Icons.Rounded.FileDownload,
                        onClick = {
                            database.transaction {
                                insert(song.toMediaMetadata())
                            }
                            downloadUtil.download(song.toMediaMetadata())
                            onDismiss()
                        }
                    )
                )
            }

            list.add(
                FresnelMenuItem(
                    id = "export_audio",
                    title = context.getString(R.string.export_audio),
                    icon = Icons.Rounded.FileDownload,
                    onClick = {
                        showExportSheet = true
                    }
                )
            )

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
                title = song.title,
                modifier = Modifier.fillMaxWidth(),
                onDismissRequest = onDismiss,
            )
        }
    } else {
        HorizontalDivider()

        GridMenu(
            contentPadding = PaddingValues(
                start = 8.dp,
                top = 8.dp,
                end = 8.dp,
                bottom = 16.dp
            )
        ) {
            GridMenuItem(
                icon = Icons.Rounded.Radio,
                title = R.string.start_radio
            ) {
                playerConnection.playQueue(YouTubeQueue.radio(song.toMediaMetadata()))
                onDismiss()
            }
            GridMenuItem(
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                title = R.string.play_next
            ) {
                playerConnection.enqueueNext(song.toMediaItem())
                onDismiss()
            }
            GridMenuItem(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                title = R.string.add_to_queue
            ) {
                showChooseQueueDialog = true
            }
            GridMenuItem(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                title = R.string.add_to_playlist
            ) {
                showChoosePlaylistDialog = true
            }
            DownloadGridMenu(
                state = download?.state,
                onDownload = {
                    database.transaction {
                        insert(song.toMediaMetadata())
                    }
                    downloadUtil.download(song.toMediaMetadata())
                },
                onRemoveDownload = {
                    DownloadService.sendRemoveDownload(
                        context,
                        ExoDownloadService::class.java,
                        song.id,
                        false
                    )
                }
            )
            GridMenuItem(
                modifier = Modifier.testTag("youtube_song_menu_export_audio"),
                icon = Icons.Rounded.FileDownload,
                title = R.string.export_audio
            ) {
                showExportSheet = true
            }
            if (artists.isNotEmpty()) {
                GridMenuItem(
                    icon = Icons.Rounded.Person,
                    title = R.string.view_artist
                ) {
                    if (artists.size == 1) {
                        navController.navigate("artist/${artists[0].id}")
                        onDismiss()
                    } else {
                        showSelectArtistDialog = true
                    }
                }
            }
            song.album?.let { album ->
                GridMenuItem(
                    icon = Icons.Rounded.Album,
                    title = R.string.view_album
                ) {
                    navController.navigate("album/${album.id}")
                    onDismiss()
                }
            }
            GridMenuItem(
                icon = Icons.Rounded.Share,
                title = R.string.share
            ) {
                val intent = Intent().apply {
                    action = Intent.ACTION_SEND
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, song.shareLink)
                }
                context.startActivity(Intent.createChooser(intent, null))
                onDismiss()
            }
        }
    }
}
