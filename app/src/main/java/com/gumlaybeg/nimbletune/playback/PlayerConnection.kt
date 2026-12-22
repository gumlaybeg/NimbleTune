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
import androidx.media3.exoplayer.ExoPlayer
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
import kotlinx.coroutines.Job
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerConnection(
    binder: MusicBinder,
    val database: MusicDatabase,
    scope: CoroutineScope,
) : Player.Listener {
    val service = binder.service

    /**
     * Dynamic accessor so callers always hit the active primary ExoPlayer after
     * a crossfade player-promotion swap.
     */
    val player: ExoPlayer
        get() = service.player

    private var attachedPlayer: Player? = null
    private var playerObserverJob: Job? = null
    private var metadataObserverJob: Job? = null

    val playbackState = MutableStateFlow(player.playbackState)
    private val playWhenReady = MutableStateFlow(player.playWhenReady)
    val isCrossfading: StateFlow<Boolean> = service.isCrossfadingFlow
    val isPlaying = combine(playbackState, playWhenReady, service.isCrossfadingFlow) { state, ready, fading ->
        if (fading) ready else ready && state != STATE_ENDED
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
        updateAttachedPlayer(player)

        // Re-attach listener and refresh all UI flows whenever crossfade promotes a new ExoPlayer.
        playerObserverJob = scope.launch {
            service.playerFlow.collect { newPlayer ->
                if (newPlayer != null && newPlayer !== attachedPlayer) {
                    updateAttachedPlayer(newPlayer)
                }
            }
        }

        // Keep metadata and queue state in sync with authoritative service metadata across swaps.
        metadataObserverJob = scope.launch {
            service.currentMediaMetadata.collect { meta ->
                if (meta != null && meta.id != mediaMetadata.value?.id) {
                    mediaMetadata.value = meta
                    val p = attachedPlayer ?: player
                    currentMediaItemIndex.value = p.currentMediaItemIndex
                    currentWindowIndex.value = p.getCurrentQueueIndex()
                    queueWindows.value = p.getQueueWindows()
                    updateCanSkipPreviousAndNext(p)
                }
            }
        }
    }

    private fun updateAttachedPlayer(newPlayer: Player) {
        attachedPlayer?.removeListener(this)
        attachedPlayer = newPlayer
        newPlayer.addListener(this)

        playbackState.value = newPlayer.playbackState
        playWhenReady.value = newPlayer.playWhenReady
        mediaMetadata.value = MusicVideoEngine.applyVideoPreference(newPlayer.currentMetadata)
        queueTitle.value = service.queueTitle
        queuePlaylistId.value = service.queuePlaylistId
        queueWindows.value = newPlayer.getQueueWindows()
        currentWindowIndex.value = newPlayer.getCurrentQueueIndex()
        currentMediaItemIndex.value = newPlayer.currentMediaItemIndex
        repeatMode.value = newPlayer.repeatMode
        playbackParameters.value = newPlayer.playbackParameters
        isLoading.value = if (service.isCrossfadingFlow.value) false else newPlayer.isLoading
        activeAudioFormat.value = extractAudioFormat(newPlayer.currentTracks)
        error.value = newPlayer.playerError
        updateCanSkipPreviousAndNext(newPlayer)
    }

    fun playQueue(queue: Queue, replace: Boolean = true, isRadio: Boolean = false, title: String? = null) {
        service.playQueue(queue, replace = replace, title = title, isRadio = isRadio)
    }

    fun seekToNext() {
        if (!service.manualSkipToNextWithCrossfade()) {
            player.seekToNext()
        }
    }

    fun seekToPrevious() {
        service.manualSkipToPreviousWithCrossfade()
        player.seekToPrevious()
    }

    fun seekToQueueIndex(targetIndex: Int) {
        if (!service.manualSeekToIndexWithCrossfade(targetIndex)) {
            if (targetIndex in 0 until player.mediaItemCount) {
                player.seekToDefaultPosition(targetIndex)
                player.prepare()
                player.playWhenReady = true
            }
        }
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
        playbackState.value = state
        error.value = player.playerError
    }

    override fun onPlayWhenReadyChanged(newPlayWhenReady: Boolean, reason: Int) {
        playWhenReady.value = newPlayWhenReady
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val active = attachedPlayer ?: player
        mediaMetadata.value = MusicVideoEngine.applyVideoPreference(mediaItem?.metadata)
        currentMediaItemIndex.value = active.currentMediaItemIndex
        currentWindowIndex.value = active.getCurrentQueueIndex()
        playbackParameters.value = active.playbackParameters
        activeAudioFormat.value = extractAudioFormat(active.currentTracks)
        updateCanSkipPreviousAndNext(active)
    }

    override fun onTracksChanged(tracks: Tracks) {
        activeAudioFormat.value = extractAudioFormat(tracks)
    }

    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
        this.playbackParameters.value = playbackParameters
    }

    override fun onIsLoadingChanged(isLoading: Boolean) {
        this.isLoading.value = if (service.isCrossfadingFlow.value) false else isLoading
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        val active = attachedPlayer ?: player
        queueWindows.value = active.getQueueWindows()
        queueTitle.value = service.queueTitle
        queuePlaylistId.value = service.queuePlaylistId
        currentMediaItemIndex.value = active.currentMediaItemIndex
        currentWindowIndex.value = active.getCurrentQueueIndex()
        updateCanSkipPreviousAndNext(active)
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

    private fun updateCanSkipPreviousAndNext(targetPlayer: Player = attachedPlayer ?: player) {
        val timeline = targetPlayer.currentTimeline
        val currentIndex = targetPlayer.currentMediaItemIndex
        if (!timeline.isEmpty && currentIndex in 0 until timeline.windowCount) {
            val window = timeline.getWindow(currentIndex, Timeline.Window())
            canSkipPrevious.value = targetPlayer.isCommandAvailable(COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                || !window.isLive()
                || targetPlayer.isCommandAvailable(COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            canSkipNext.value = window.isLive() && window.isDynamic
                || targetPlayer.isCommandAvailable(COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
        } else {
            canSkipPrevious.value = false
            canSkipNext.value = false
        }
    }

    fun dispose() {
        playerObserverJob?.cancel()
        playerObserverJob = null
        metadataObserverJob?.cancel()
        metadataObserverJob = null
        attachedPlayer?.removeListener(this)
        attachedPlayer = null
    }

    companion object {
        var queueBoard = QueueBoard()
    }
}