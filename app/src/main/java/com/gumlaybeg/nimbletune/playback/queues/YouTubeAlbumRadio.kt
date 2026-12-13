package com.gumlaybeg.nimbletune.playback.queues

import com.music.innertube.YouTube
import com.music.innertube.models.WatchEndpoint
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.withContext

class YouTubeAlbumRadio(
    override val playlistId: String,
    override val startShuffled: Boolean = false
) : Queue {
    override val preloadItem: MediaMetadata? = null
    private val endpoint = WatchEndpoint(
        playlistId = playlistId,
        params = "wAEB"
    )
    private var continuation: String? = null

    override suspend fun getInitialStatus(): Queue.Status = withContext(IO) {
        val albumSongs = YouTube.albumSongs(playlistId).getOrThrow()
        val nextResult = YouTube.next(endpoint, continuation).getOrThrow()
        continuation = nextResult.continuation
        val albumIds = albumSongs.mapTo(HashSet()) { it.id }
        val extraItems = nextResult.items.filterNot { it.id in albumIds }
        val albumMetadata = albumSongs.map { it.toMediaMetadata().copy(isVideo = false) }
        val extraMetadata = extraItems.map { it.toMediaMetadata().copy(isVideo = false) }
        Queue.Status(
            title = nextResult.title,
            items = albumMetadata + extraMetadata,
            mediaItemIndex = nextResult.currentIndex ?: 0
        )
    }

    override fun hasNextPage(): Boolean = continuation != null

    override suspend fun nextPage(): List<MediaMetadata> {
        val nextResult = withContext(IO) {
            YouTube.next(endpoint, continuation).getOrThrow()
        }
        continuation = nextResult.continuation
        return nextResult.items.map { it.toMediaMetadata() }
    }
}
