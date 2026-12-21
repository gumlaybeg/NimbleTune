package com.gumlaybeg.nimbletune.viewmodels

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.ContentCountryKey
import com.gumlaybeg.nimbletune.constants.SYSTEM_DEFAULT
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.PlayerConnection
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.playback.queues.YouTubeQueue
import com.gumlaybeg.nimbletune.utils.AppleMusicTrendingService
import com.gumlaybeg.nimbletune.utils.AppleNewReleaseItem
import com.gumlaybeg.nimbletune.utils.AppleTrendingArtist
import com.gumlaybeg.nimbletune.utils.AppleTrendingData
import com.gumlaybeg.nimbletune.utils.AppleTrendingSong
import com.gumlaybeg.nimbletune.utils.TrendingDataSource
import com.gumlaybeg.nimbletune.utils.dataStore
import com.gumlaybeg.nimbletune.utils.get
import com.gumlaybeg.nimbletune.utils.reportException
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.Locale
import javax.inject.Inject

enum class TrendingTab {
    SONGS,
    ARTISTS,
}

@HiltViewModel
class TrendingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private fun resolveInitialCountry(): String {
        val pref = context.dataStore[ContentCountryKey]
        val raw = if (pref.isNullOrBlank() || pref == SYSTEM_DEFAULT) {
            Locale.getDefault().country
        } else {
            pref
        }.lowercase()
        return if (AppleMusicTrendingService.supportedCountries.any { it.code == raw }) raw else "us"
    }

    val selectedCountry = MutableStateFlow(resolveInitialCountry())
    val selectedTab = MutableStateFlow(TrendingTab.SONGS)
    val selectedGenre = MutableStateFlow<String?>(null)
    val trendingData = MutableStateFlow<AppleTrendingData?>(null)
    val newReleases = MutableStateFlow<List<AppleNewReleaseItem>>(emptyList())
    val isLoading = MutableStateFlow(true)
    val isRefreshing = MutableStateFlow(false)
    val isLoadingMore = MutableStateFlow(false)
    val currentLimit = MutableStateFlow(50)
    val canLoadMore = MutableStateFlow(false)
    val errorMessage = MutableStateFlow<String?>(null)
    val resolvingItemId = MutableStateFlow<String?>(null)
    val isResolvingChartQueue = MutableStateFlow(false)

    private val _songMatchCache = mutableMapOf<String, SongItem>()
    private val _artistMatchCache = mutableMapOf<String, ArtistItem>()
    private var loadJob: Job? = null

    init {
        loadTrending(refresh = false, limit = 50)
    }

    private fun maxLimitFor(source: TrendingDataSource): Int = when (source) {
        TrendingDataSource.APPLE_MUSIC -> 100
        TrendingDataSource.ITUNES -> 200
    }

    fun selectTab(tab: TrendingTab) {
        selectedTab.value = tab
    }

    fun selectGenre(genre: String?) {
        selectedGenre.value = genre
    }

    fun selectCountry(countryCode: String) {
        if (selectedCountry.value == countryCode) return
        selectedCountry.value = countryCode
        currentLimit.value = 50
        canLoadMore.value = false
        loadTrending(refresh = false, limit = 50)
    }

    fun refresh() {
        loadTrending(refresh = true, limit = currentLimit.value)
    }

    fun loadMore() {
        if (isLoading.value || isRefreshing.value || isLoadingMore.value || !canLoadMore.value) return
        val current = trendingData.value ?: return
        val maxLimit = maxLimitFor(current.source)
        val nextLimit = (currentLimit.value + 50).coerceAtMost(maxLimit)
        if (nextLimit <= currentLimit.value) {
            canLoadMore.value = false
            return
        }
        loadTrending(refresh = false, limit = nextLimit, loadingMore = true)
    }

    private fun loadTrending(
        refresh: Boolean,
        limit: Int = currentLimit.value,
        loadingMore: Boolean = false,
    ) {
        loadJob?.cancel()
        lateinit var currentJob: Job
        currentJob = viewModelScope.launch {
            when {
                loadingMore -> isLoadingMore.value = true
                refresh -> isRefreshing.value = true
                else -> isLoading.value = true
            }
            if (!loadingMore) {
                errorMessage.value = null
            }
            try {
                val (data, releases) = coroutineScope {
                    val trendingDeferred = async {
                        withTimeout(20_000L) {
                            AppleMusicTrendingService.fetchTrending(selectedCountry.value, limit = limit)
                        }
                    }
                    val newReleasesDeferred = if (!loadingMore) {
                        async {
                            runCatching {
                                withTimeout(12_000L) {
                                    AppleMusicTrendingService.fetchNewReleases(selectedCountry.value, limit = 18)
                                }
                            }.getOrNull()
                        }
                    } else {
                        null
                    }
                    trendingDeferred.await() to newReleasesDeferred?.await()
                }
                trendingData.value = data
                if (releases != null) {
                    newReleases.value = releases
                }
                currentLimit.value = data.limit
                canLoadMore.value = data.songs.size >= data.limit && data.limit < maxLimitFor(data.source)
                val activeGenre = selectedGenre.value
                if (activeGenre != null) {
                    val exists = data.songs.any { s -> s.genres.any { it.equals(activeGenre, ignoreCase = true) } } ||
                        data.artists.any { a -> a.genres.any { it.equals(activeGenre, ignoreCase = true) } }
                    if (!exists) {
                        selectedGenre.value = null
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                reportException(e)
                val msg = e.localizedMessage ?: context.getString(R.string.trending_load_error)
                if (loadingMore && trendingData.value != null) {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                } else {
                    errorMessage.value = msg
                }
            } finally {
                if (loadJob == currentJob) {
                    isLoading.value = false
                    isRefreshing.value = false
                    isLoadingMore.value = false
                }
            }
        }
        loadJob = currentJob
    }

    private suspend fun resolveSongOnYouTube(song: AppleTrendingSong): SongItem? {
        _songMatchCache[song.id]?.let { return it }
        val query = "${song.title} ${song.artistName}"
        val songFiltered = withContext(Dispatchers.IO) {
            YouTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items
                ?.filterIsInstance<SongItem>()
                ?.firstOrNull()
        }
        val match = songFiltered ?: withContext(Dispatchers.IO) {
            YouTube.searchSummary(query).getOrNull()?.summaries
                ?.flatMap { it.items }
                ?.filterIsInstance<SongItem>()
                ?.firstOrNull()
        }
        if (match != null) {
            _songMatchCache[song.id] = match
        }
        return match
    }

    fun playTrendingSong(song: AppleTrendingSong, playerConnection: PlayerConnection) {
        if (resolvingItemId.value != null) return
        viewModelScope.launch {
            resolvingItemId.value = song.id
            try {
                val matched = resolveSongOnYouTube(song)
                if (matched != null) {
                    playerConnection.playQueue(
                        YouTubeQueue(
                            endpoint = matched.endpoint ?: WatchEndpoint(videoId = matched.id),
                            preloadItem = matched.toMediaMetadata()
                        ),
                        title = "${context.getString(R.string.trending)} • Apple Music"
                    )
                } else {
                    Toast.makeText(context, R.string.trending_not_found, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                reportException(e)
                Toast.makeText(context, R.string.trending_not_found, Toast.LENGTH_SHORT).show()
            } finally {
                resolvingItemId.value = null
            }
        }
    }

    fun playTopChartsQueue(playerConnection: PlayerConnection) {
        val songs = trendingData.value?.songs.orEmpty().take(15)
        if (songs.isEmpty() || isResolvingChartQueue.value) return
        viewModelScope.launch {
            isResolvingChartQueue.value = true
            try {
                val resolved = coroutineScope {
                    songs.map { song ->
                        async { runCatching { resolveSongOnYouTube(song) }.getOrNull() }
                    }.awaitAll().filterNotNull()
                }
                if (resolved.isNotEmpty()) {
                    playerConnection.playQueue(
                        ListQueue(
                            title = "${context.getString(R.string.trending)} (${selectedCountry.value.uppercase()})",
                            items = resolved.map { it.toMediaMetadata() },
                        ),
                        replace = true,
                    )
                } else {
                    Toast.makeText(context, R.string.trending_not_found, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                reportException(e)
                Toast.makeText(context, R.string.trending_not_found, Toast.LENGTH_SHORT).show()
            } finally {
                isResolvingChartQueue.value = false
            }
        }
    }

    fun enqueueTrendingSong(
        song: AppleTrendingSong,
        playerConnection: PlayerConnection,
        playNext: Boolean,
    ) {
        if (resolvingItemId.value != null) return
        viewModelScope.launch {
            resolvingItemId.value = song.id
            try {
                val matched = resolveSongOnYouTube(song)
                if (matched != null) {
                    val mediaItem = matched.toMediaItem()
                    if (playNext) {
                        playerConnection.enqueueNext(mediaItem)
                        Toast.makeText(context, R.string.play_next, Toast.LENGTH_SHORT).show()
                    } else {
                        playerConnection.enqueueEnd(mediaItem)
                        Toast.makeText(context, R.string.add_to_queue, Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, R.string.trending_not_found, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                reportException(e)
                Toast.makeText(context, R.string.trending_not_found, Toast.LENGTH_SHORT).show()
            } finally {
                resolvingItemId.value = null
            }
        }
    }

    fun openArtistByName(artistName: String, navController: NavController) {
        if (artistName.isBlank() || resolvingItemId.value != null) return
        viewModelScope.launch {
            resolvingItemId.value = "artist_name_$artistName"
            try {
                val cached = _artistMatchCache[artistName.lowercase()]
                val matched = cached ?: withContext(Dispatchers.IO) {
                    YouTube.search(artistName, YouTube.SearchFilter.FILTER_ARTIST).getOrNull()?.items
                        ?.filterIsInstance<ArtistItem>()
                        ?.firstOrNull()
                }
                if (matched != null) {
                    _artistMatchCache[artistName.lowercase()] = matched
                    navController.navigate("artist/${matched.id}")
                } else {
                    navController.navigate("search/${Uri.encode(artistName)}")
                }
            } catch (e: Exception) {
                reportException(e)
                navController.navigate("search/${Uri.encode(artistName)}")
            } finally {
                resolvingItemId.value = null
            }
        }
    }

    fun openTrendingArtist(artist: AppleTrendingArtist, navController: NavController) {
        if (resolvingItemId.value != null) return
        viewModelScope.launch {
            resolvingItemId.value = "artist_${artist.id}"
            try {
                val cached = _artistMatchCache[artist.name.lowercase()]
                val matched = cached ?: withContext(Dispatchers.IO) {
                    YouTube.search(artist.name, YouTube.SearchFilter.FILTER_ARTIST).getOrNull()?.items
                        ?.filterIsInstance<ArtistItem>()
                        ?.firstOrNull()
                }
                if (matched != null) {
                    _artistMatchCache[artist.name.lowercase()] = matched
                    navController.navigate("artist/${matched.id}")
                } else {
                    navController.navigate("search/${Uri.encode(artist.name)}")
                }
            } catch (e: Exception) {
                reportException(e)
                navController.navigate("search/${Uri.encode(artist.name)}")
            } finally {
                resolvingItemId.value = null
            }
        }
    }

    fun openNewRelease(item: AppleNewReleaseItem, navController: NavController) {
        if (resolvingItemId.value != null) return
        viewModelScope.launch {
            resolvingItemId.value = "new_${item.id}"
            val query = "${item.title} ${item.artistName}".trim()
            try {
                if (item.kind == "playlist") {
                    val matchedPlaylist = withContext(Dispatchers.IO) {
                        YouTube.search(item.title, YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST)
                            .getOrNull()?.items
                            ?.filterIsInstance<PlaylistItem>()
                            ?.firstOrNull()
                            ?: YouTube.search(item.title, YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST)
                                .getOrNull()?.items
                                ?.filterIsInstance<PlaylistItem>()
                                ?.firstOrNull()
                    }
                    if (matchedPlaylist != null) {
                        navController.navigate("online_playlist/${matchedPlaylist.id}")
                    } else {
                        navController.navigate("search/${Uri.encode(query)}")
                    }
                } else {
                    val matchedAlbum = withContext(Dispatchers.IO) {
                        YouTube.search(query, YouTube.SearchFilter.FILTER_ALBUM).getOrNull()?.items
                            ?.filterIsInstance<AlbumItem>()
                            ?.firstOrNull()
                    }
                    if (matchedAlbum != null) {
                        navController.navigate("album/${matchedAlbum.browseId}")
                    } else {
                        navController.navigate("search/${Uri.encode(query)}")
                    }
                }
            } catch (e: Exception) {
                reportException(e)
                navController.navigate("search/${Uri.encode(query)}")
            } finally {
                resolvingItemId.value = null
            }
        }
    }
}
