package com.gumlaybeg.nimbletune.extensions

import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata.MEDIA_TYPE_MUSIC
import androidx.media3.common.MediaMetadata.MEDIA_TYPE_VIDEO
import com.gumlaybeg.nimbletune.db.entities.Song
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.ui.utils.resize
import com.music.innertube.models.SongItem

private const val EXTRA_IS_VIDEO = "nimbletune_is_video"

val MediaItem.metadata: MediaMetadata?
    get() = localConfiguration?.tag as? MediaMetadata

val MediaItem.isVideoItem: Boolean
    get() = metadata?.isVideo == true || mediaMetadata.extras?.getBoolean(EXTRA_IS_VIDEO, false) == true

fun Song.toMediaItem() = MediaItem.Builder()
    .setMediaId(song.id)
    .setUri(song.id)
    .setCustomCacheKey(song.id)
    .setTag(toMediaMetadata())
    .setMediaMetadata(
        androidx.media3.common.MediaMetadata.Builder()
            .setTitle(song.title)
            .setSubtitle(artists.joinToString { it.name })
            .setArtist(artists.joinToString { it.name })
            .setArtworkUri(song.thumbnailUrl?.resize(544, 544)?.toUri())
            .setAlbumTitle(song.albumName)
            .setMediaType(if (song.isVideo) MEDIA_TYPE_VIDEO else MEDIA_TYPE_MUSIC)
            .setExtras(Bundle().apply { putBoolean(EXTRA_IS_VIDEO, song.isVideo) })
            .build()
    )
    .build()

fun SongItem.toMediaItem(): MediaItem {
    val meta = toMediaMetadata()
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(id)
        .setCustomCacheKey(id)
        .setTag(meta)
        .setMediaMetadata(
            androidx.media3.common.MediaMetadata.Builder()
                .setTitle(title)
                .setSubtitle(artists.joinToString { it.name })
                .setArtist(artists.joinToString { it.name })
                .setArtworkUri(thumbnail.resize(544, 544).toUri())
                .setAlbumTitle(album?.name)
                .setMediaType(if (isVideoSong) MEDIA_TYPE_VIDEO else MEDIA_TYPE_MUSIC)
                .setExtras(Bundle().apply { putBoolean(EXTRA_IS_VIDEO, isVideoSong) })
                .build()
        )
        .build()
}

fun MediaMetadata.toMediaItem() = MediaItem.Builder()
    .setMediaId(id)
    .setUri(id)
    .setCustomCacheKey(id)
    .setTag(this)
    .setMediaMetadata(
        androidx.media3.common.MediaMetadata.Builder()
            .setTitle(title)
            .setSubtitle(artists.joinToString { it.name })
            .setArtist(artists.joinToString { it.name })
            .setArtworkUri(thumbnailUrl?.resize(544, 544)?.toUri())
            .setAlbumTitle(album?.title)
            .setMediaType(if (isVideo) MEDIA_TYPE_VIDEO else MEDIA_TYPE_MUSIC)
            .setExtras(Bundle().apply { putBoolean(EXTRA_IS_VIDEO, isVideo) })
            .build()
    )
    .build()
