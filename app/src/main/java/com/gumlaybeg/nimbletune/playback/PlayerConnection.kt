package com.gumlaybeg.nimbletune.playback

import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM
import androidx.media3.common.Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM
import androidx.media3.common.Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.Timeline
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import com.gumlaybeg.nimbletune.db.MusicDatabase
import com.gumlaybeg.nimbletune.db.entities.LyricsEntity
import com.gumlaybeg.nimbletune.extensions.currentMetadata
import com.gumlaybeg.nimbletune.extensions.getCurrentQueueIndex
import com.gumlaybeg.nimbletune.extensions.getQueueWindows
import com.gumlaybeg.nimbletune.extensions.metadata
import com.gumlaybeg.nimbletune.playback.MusicService.MusicBinder
import com.gumlaybeg.nimbletune.playback.queues.Queue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerConnection(
    binder: MusicBinder,
    val database: MusicDatabase,
    scope: CoroutineScope,
) : Player.Listener {
    val service = binder.service
    val player = service.player

    val playbackState = MutableStateFlow(player.playbackState)
    private val playWhenReady = MutableStateFlow(player.playWhenReady)
    val isPlaying = combine(playbackState, playWhenReady) { playbackState, playWhenReady ->
        playWhenReady && playbackState != STATE_ENDED
    }.stateIn(scope, SharingStarted.Lazily, player.playWhenReady && player.playbackState != STATE_ENDED)
    val waitingForNetworkConnection: StateFlow<Boolean> = service.waitingForNetworkConnection.asStateFlow()
    val mediaMetadata = MutableStateFlow(MusicVideoEngine.applyVideoPreference(player.currentMetadata))
    val currentSong = mediaMetadata.flatMapLatest {
        database.song(it?.id)
    }
    val currentLyrics: Flow<LyricsEntity?> = mediaMetadata.flatMapLatest { mediaMetadata ->
        if (mediaMetadata != null) {
            flow<LyricsEntity?> {
                var fallbackLyrics: String? = null
                val existingDbLyrics = database.lyrics(mediaMetadata.id).first()
                if (existingDbLyrics == null) {
                    fallbackLyrics = service.lyricsHelper.getLyrics(mediaMetadata, database)
                }
                var sawNonNullDb = existingDbLyrics != null
                database.lyrics(mediaMetadata.id).collect { dbEntity ->
                    if (dbEntity != null) {
                        sawNonNullDb = true
                        emit(dbEntity)
                    } else if (!sawNonNullDb && fallbackLyrics != null) {
                        emit(LyricsEntity(id = mediaMetadata.id, lyrics = fallbackLyrics))
                    } else if (sawNonNullDb) {
                        emit(LyricsEntity(id = mediaMetadata.id, lyrics = LyricsEntity.LYRICS_NOT_FOUND))
                    }
                }
            }
        } else {
            flowOf(null)
        }
    }
    val currentFormat = mediaMetadata.flatMapLatest { mediaMetadata ->
        database.format(mediaMetadata?.id)
    }

    private val currentMediaItemIndex = MutableStateFlow(-1)

    val queueTitle = MutableStateFlow<String?>(null)
    val queueWindows = MutableStateFlow<List<Timeline.Window>>(emptyList())

    var queuePlaylistId = MutableStateFlow<String?>(null)
    val currentWindowIndex = MutableStateFlow(-1)

    val repeatMode = MutableStateFlow(REPEAT_MODE_OFF)

    val canSkipPrevious = MutableStateFlow(true)
    val canSkipNext = MutableStateFlow(true)

    val error = MutableStateFlow<PlaybackException?>(null)

    val playbackParameters = MutableStateFlow(player.playbackParameters)
    val isLoading = MutableStateFlow(player.isLoading)
    val activeAudioFormat = MutableStateFlow(extractAudioFormat(player.currentTracks))
    val videoSize: StateFlow<VideoSize> = MusicVideoEngine.videoSize
    val hasRenderedVideoFrame: StateFlow<Boolean> = combine(
        MusicVideoEngine.shownVideoId,
        mediaMetadata,
    ) { shownId, meta ->
        shownId != null && shownId == meta?.id
    }.stateIn(scope, SharingStarted.Lazily, false)
    val videoIsBuffering: StateFlow<Boolean> = MusicVideoEngine.isBuffering
    val crossfadeState: StateFlow<CrossfadeTransitionState> = service.crossfadeState.asStateFlow()
    val autoMixState: StateFlow<AutoMixUiState> = service.autoMixState
    val currentPlaybackClient: StateFlow<PlaybackClientInfo?> = combine(
        mediaMetadata,
        service.playbackClients
    ) { meta, clients ->
        meta?.id?.let { clients[it] }
    }.stateIn(
        scope,
        SharingStarted.Lazily,
        player.currentMetadata?.id?.let { service.playbackClients.value[it] }
    )
    val equalizerState: StateFlow<EqualizerState> = service.equalizerManager.state

    init {
        player.addListener(this)

        playbackState.value = player.playbackState
        playWhenReady.value = player.playWhenReady
        mediaMetadata.value = MusicVideoEngine.applyVideoPreference(player.currentMetadata)
        queueTitle.value = service.queueTitle
        queuePlaylistId.value = service.queuePlaylistId
        queueWindows.value = player.getQueueWindows()
        currentWindowIndex.value = player.getCurrentQueueIndex()
        currentMediaItemIndex.value = player.currentMediaItemIndex
        repeatMode.value = player.repeatMode
        playbackParameters.value = player.playbackParameters
        isLoading.value = player.isLoading
        activeAudioFormat.value = extractAudioFormat(player.currentTracks)
    }

    fun playQueue(queue: Queue, replace: Boolean = true, isRadio: Boolean = false, title: String? = null) {
        service.playQueue(queue, replace = replace, title = title, isRadio = isRadio)
    }

    /**
     * Add item to queue, right after current playing item
     */
    fun enqueueNext(item: MediaItem) = enqueueNext(listOf(item))

    /**
     * Add items to queue, right after current playing item
     */
    fun enqueueNext(items: List<MediaItem>) {
        service.enqueueNext(items)
    }

    /**
     * Add item to end of current queue
     */
    fun enqueueEnd(item: MediaItem) = enqueueEnd(listOf(item))

    /**
     * Add items to end of current queue
     */
    fun enqueueEnd(items: List<MediaItem>) {
        service.enqueueEnd(items)
    }

    fun toggleLike() {
        service.toggleLike()
    }

    fun toggleLibrary() {
        service.toggleLibrary()
    }

    fun setVideoEnabled(enabled: Boolean) {
        service.setCurrentTrackVideoEnabled(enabled)
        mediaMetadata.value = MusicVideoEngine.applyVideoPreference(player.currentMetadata)
    }

    fun refetchCurrentAudio() {
        service.refetchCurrentAudio()
    }

    fun setEqEnabled(enabled: Boolean) = service.equalizerManager.setEnabled(enabled)
    fun selectEqPreset(presetIndex: Int) = service.equalizerManager.selectPreset(presetIndex)
    fun setEqBandLevel(bandIndex: Int, levelMb: Short) = service.equalizerManager.setBandLevel(bandIndex, levelMb)
    fun setBassBoost(strength: Int) = service.equalizerManager.setBassBoost(strength)
    fun setVirtualizer(strength: Int) = service.equalizerManager.setVirtualizer(strength)
    fun resetEqualizer() = service.equalizerManager.reset()

    override fun onPlaybackStateChanged(state: Int) {
        if (service.isCrossfadeHandoffInProgress &&
            (state == Player.STATE_BUFFERING || state == STATE_ENDED)
        ) {
            // Keep UI steady while the aux player seamlessly carries audio through handoff.
            return
        }
        playbackState.value = state
        error.value = player.playerError
    }

    override fun onPlayWhenReadyChanged(newPlayWhenReady: Boolean, reason: Int) {
        if (service.isCrossfadeHandoffInProgress && !newPlayWhenReady &&
            reason != Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST
        ) {
            return
        }
        playWhenReady.value = newPlayWhenReady
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        mediaMetadata.value = MusicVideoEngine.applyVideoPreference(mediaItem?.metadata)
        currentMediaItemIndex.value = player.currentMediaItemIndex
        currentWindowIndex.value = player.getCurrentQueueIndex()
        playbackParameters.value = player.playbackParameters
        activeAudioFormat.value = extractAudioFormat(player.currentTracks)
        updateCanSkipPreviousAndNext()
    }

    override fun onTracksChanged(tracks: Tracks) {
        activeAudioFormat.value = extractAudioFormat(tracks)
    }

    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
        this.playbackParameters.value = playbackParameters
    }

    override fun onIsLoadingChanged(isLoading: Boolean) {
        this.isLoading.value = if (service.isCrossfadeHandoffInProgress) false else isLoading
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        queueWindows.value = player.getQueueWindows()
        queueTitle.value = service.queueTitle
        queuePlaylistId.value = service.queuePlaylistId
        currentMediaItemIndex.value = player.currentMediaItemIndex
        currentWindowIndex.value = player.getCurrentQueueIndex()
        updateCanSkipPreviousAndNext()
    }

    /**
     * Shuffles the queue
     */
    fun triggerShuffle() {
        service.triggerShuffle()
        updateCanSkipPreviousAndNext()
    }

    override fun onRepeatModeChanged(mode: Int) {
        repeatMode.value = mode
        updateCanSkipPreviousAndNext()
    }

    override fun onPlayerErrorChanged(playbackError: PlaybackException?) {
        error.value = playbackError
    }

    private fun extractAudioFormat(tracks: Tracks): Format? {
        for (group in tracks.groups) {
            if (!group.isSelected) continue
            for (i in 0 until group.length) {
                if (group.isTrackSelected(i)) {
                    val format = group.getTrackFormat(i)
                    if (MimeTypes.isAudio(format.sampleMimeType) || format.sampleRate != Format.NO_VALUE) {
                        return format
                    }
                }
            }
        }
        return null
    }

    private fun updateCanSkipPreviousAndNext() {
        val timeline = player.currentTimeline
        val currentIndex = player.currentMediaItemIndex
        if (!timeline.isEmpty && currentIndex in 0 until timeline.windowCount) {
            val window = timeline.getWindow(currentIndex, Timeline.Window())
            canSkipPrevious.value = player.isCommandAvailable(COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                    || !window.isLive()
                    || player.isCommandAvailable(COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            canSkipNext.value = window.isLive() && window.isDynamic
                    || player.isCommandAvailable(COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
        } else {
            canSkipPrevious.value = false
            canSkipNext.value = false
        }
    }

    fun dispose() {
        player.removeListener(this)
    }

    companion object {
        var queueBoard = QueueBoard()
    }
}