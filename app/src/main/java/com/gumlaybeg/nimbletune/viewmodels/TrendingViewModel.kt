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
import com.music.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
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

    private val _songMatchCache = ConcurrentHashMap<String, SongItem>()
    private val _artistMatchCache = ConcurrentHashMap<String, ArtistItem>()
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

    private fun songCacheKey(song: AppleTrendingSong): String =
        "${selectedCountry.value}:${song.id}:${song.title}:${song.artistName}"

    private fun normalizeMatchText(raw: String): String {
        if (raw.isBlank()) return ""
        val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace(DIACRITICS_REGEX, "")
        return decomposed
            .lowercase(Locale.ROOT)
            .replace("&", " and ")
            .replace("'", "")
            .replace("\u2019", "")
            .replace(NON_ALNUM_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    private fun stripAppleTitleDecorations(title: String): String {
        return title
            .replace(FEAT_BRACKET_REGEX, " ")
            .replace(FROM_BRACKET_REGEX, " ")
            .replace(SINGLE_EP_SUFFIX_REGEX, "")
            .replace(FEAT_TRAILING_REGEX, "")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
            .ifBlank { title.trim() }
    }

    private fun splitArtistNames(rawArtist: String): List<String> {
        val trimmed = rawArtist.trim()
        if (trimmed.isBlank()) return emptyList()
        val split = trimmed
            .replace(TOPIC_SUFFIX_REGEX, "")
            .split(ARTIST_SPLIT_REGEX)
            .map { normalizeMatchText(it) }
            .filter { it.isNotBlank() }
        val full = normalizeMatchText(trimmed.replace(TOPIC_SUFFIX_REGEX, ""))
        return buildList {
            addAll(split)
            if (full.isNotBlank() && full !in this) add(full)
        }.distinct()
    }

    private fun extractVersionTags(title: String): Set<String> {
        val norm = normalizeMatchText(title)
        if (norm.isBlank()) return emptySet()
        val tags = HashSet<String>()
        VERSION_TAG_KEYWORDS.forEach { tag ->
            if (norm.contains(tag)) tags.add(tag)
        }
        return tags
    }

    private fun scoreSongCandidate(
        song: AppleTrendingSong,
        candidate: SongItem,
    ): Int {
        if (candidate.id.startsWith("ytp_")) return -50_000

        var score = 0
        if (candidate.isPremiumOnly) score -= 1_800

        val targetFull = normalizeMatchText(song.title)
        val targetCore = normalizeMatchText(stripAppleTitleDecorations(song.title))
        val candFull = normalizeMatchText(candidate.title)
        val candCore = normalizeMatchText(stripAppleTitleDecorations(candidate.title))

        if (candCore.isBlank() && candFull.isBlank()) return -50_000

        // Penalize karaoke / soundalike / unwanted remixes & covers unless requested in source title.
        val candNormForSpam = " $candFull "
        if (SPAM_PHRASES.any { candNormForSpam.contains(it) }) {
            score -= 6_000
        }
        val targetTags = extractVersionTags(song.title)
        val candTags = extractVersionTags(candidate.title)
        val unwantedTags = candTags - targetTags
        if (unwantedTags.isNotEmpty()) {
            score -= 2_600 * unwantedTags.size
        }
        val missingRequestedTags = targetTags - candTags
        if (missingRequestedTags.isNotEmpty()) {
            score -= 600 * missingRequestedTags.size
        }

        // Title similarity.
        val targetTokens = targetCore.split(' ').filter { it.length >= 2 || targetCore.length <= 4 }.toSet()
        val candTokens = candCore.split(' ').filter { it.length >= 2 || candCore.length <= 4 }.toSet()
        val commonTokens = targetTokens.intersect(candTokens)

        when {
            candFull == targetFull || candCore == targetCore -> score += 1_400
            targetCore.isNotBlank() && candCore.startsWith("$targetCore ") -> score += 850
            candCore.isNotBlank() && targetCore.startsWith("$candCore ") -> score += 700
            targetCore.length >= 4 && candCore.contains(targetCore) -> score += 550
            candCore.length >= 4 && targetCore.contains(candCore) -> score += 450
        }

        if (targetTokens.isNotEmpty()) {
            val recall = commonTokens.size.toFloat() / targetTokens.size.toFloat()
            val precision = if (candTokens.isNotEmpty()) {
                commonTokens.size.toFloat() / candTokens.size.toFloat()
            } else {
                0f
            }
            score += (recall * 500f).toInt()
            score += (precision * 250f).toInt()
            val missingTokens = targetTokens.size - commonTokens.size
            score -= missingTokens * 420
            if (commonTokens.isEmpty()) {
                score -= 5_000
            }
        }

        // Artist verification.
        val targetArtists = splitArtistNames(song.artistName)
        val primaryTargetArtist = targetArtists.firstOrNull().orEmpty()
        val candArtists = candidate.artists
            .flatMap { splitArtistNames(it.name) }
            .distinct()
        val candArtistTokens = candArtists.flatMap { it.split(' ') }.filter { it.length >= 2 }.toSet()
        val candTitleAndArtists = "$candFull ${candArtists.joinToString(" ")}"

        var artistMatchScore = 0
        if (primaryTargetArtist.isNotBlank()) {
            artistMatchScore = when {
                candArtists.any { it == primaryTargetArtist } -> 1_100
                candArtists.any {
                    it.contains(primaryTargetArtist) ||
                        (it.length >= 3 && primaryTargetArtist.contains(it))
                } -> 820
                else -> {
                    val primaryTokens = primaryTargetArtist.split(' ').filter { it.length >= 2 }.toSet()
                    val matchedPrimaryTokens = primaryTokens.intersect(candArtistTokens)
                    when {
                        primaryTokens.isNotEmpty() && matchedPrimaryTokens.size == primaryTokens.size -> 750
                        matchedPrimaryTokens.isNotEmpty() -> 420
                        candTitleAndArtists.contains(primaryTargetArtist) -> 320
                        else -> 0
                    }
                }
            }
        }

        val secondaryMatched = targetArtists.drop(1).any { sec ->
            candArtists.any { it == sec || it.contains(sec) } || candTitleAndArtists.contains(sec)
        }
        if (artistMatchScore == 0 && secondaryMatched) {
            artistMatchScore = 450
        } else if (secondaryMatched) {
            artistMatchScore += 180
        }

        if (targetArtists.isNotEmpty() && artistMatchScore == 0) {
            // Candidate has zero artist match with the chart entry.
            score -= 2_800
        } else {
            score += artistMatchScore
        }

        // Prefer official ATV audio tracks and plausible track lengths.
        if (candidate.musicVideoType == MUSIC_VIDEO_TYPE_ATV) {
            score += 140
        } else if (!candidate.isVideoSong) {
            score += 80
        }
        candidate.duration?.let { sec ->
            if (sec in 45..900) score += 40
            else if (sec < 30) score -= 400
        }

        return score
    }

    private suspend fun resolveSongOnYouTube(song: AppleTrendingSong): SongItem? {
        val cacheKey = songCacheKey(song)
        _songMatchCache[cacheKey]?.takeUnless { it.id.startsWith("ytp_") }?.let { return it }

        val cleanTitle = stripAppleTitleDecorations(song.title)
        val primaryArtistRaw = song.artistName
            .replace(TOPIC_SUFFIX_REGEX, "")
            .split(ARTIST_SPLIT_REGEX)
            .firstOrNull()
            ?.trim()
            ?.ifBlank { song.artistName.trim() }
            ?: song.artistName.trim()

        val primaryQuery = listOf(song.title.trim(), song.artistName.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val cleanQuery = listOf(cleanTitle, primaryArtistRaw)
            .filter { it.isNotBlank() }
            .joinToString(" ")

        val collected = LinkedHashMap<String, SongItem>()
        fun collectAll(items: List<SongItem>?) {
            items?.forEach { item ->
                if (!item.id.startsWith("ytp_") && !collected.containsKey(item.id)) {
                    collected[item.id] = item
                }
            }
        }

        fun bestScored(): Pair<SongItem, Int>? =
            collected.values
                .map { it to scoreSongCandidate(song, it) }
                .maxByOrNull { it.second }

        // Pass 1: clean query on FILTER_SONG (avoids "(feat. ...)" hurting YTM ranking).
        val firstPass = withContext(Dispatchers.IO) {
            YouTube.search(cleanQuery, YouTube.SearchFilter.FILTER_SONG)
                .getOrNull()?.items?.filterIsInstance<SongItem>()
        }
        collectAll(firstPass)

        val currentBest = bestScored()
        if (currentBest != null && currentBest.second >= 2_200 && !currentBest.first.isPremiumOnly) {
            _songMatchCache[cacheKey] = currentBest.first
            return currentBest.first
        }

        // Pass 2: run unfiltered searchSummary + full query FILTER_SONG if confidence is low.
        val (summaryItems, fullQuerySongs) = withContext(Dispatchers.IO) {
            coroutineScope {
                val summaryDeferred = async {
                    YouTube.searchSummary(cleanQuery).getOrNull()?.summaries
                        ?.flatMap { it.items }
                        ?.filterIsInstance<SongItem>()
                }
                val fullDeferred = if (primaryQuery != cleanQuery) {
                    async {
                        YouTube.search(primaryQuery, YouTube.SearchFilter.FILTER_SONG)
                            .getOrNull()?.items?.filterIsInstance<SongItem>()
                    }
                } else {
                    null
                }
                summaryDeferred.await() to fullDeferred?.await()
            }
        }
        collectAll(summaryItems)
        collectAll(fullQuerySongs)

        val afterPass2 = bestScored()
        if (afterPass2 != null && afterPass2.second >= 1_200 && !afterPass2.first.isPremiumOnly) {
            _songMatchCache[cacheKey] = afterPass2.first
            return afterPass2.first
        }

        // Pass 3: FILTER_VIDEO fallback for releases only uploaded as official videos/audios.
        val videoSongs = withContext(Dispatchers.IO) {
            YouTube.search(cleanQuery, YouTube.SearchFilter.FILTER_VIDEO)
                .getOrNull()?.items?.filterIsInstance<SongItem>()
        }
        collectAll(videoSongs)

        val finalBest = bestScored()
        val match = finalBest
            ?.takeIf { it.second > -1_000 }
            ?.first
        if (match != null) {
            _songMatchCache[cacheKey] = match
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
                            endpoint = WatchEndpoint(videoId = matched.id),
                            preloadItem = matched.toMediaMetadata(),
                        ),
                        title = "${context.getString(R.string.trending)} • Apple Music",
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

    private companion object {
        val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
        val NON_ALNUM_REGEX = Regex("[^\\p{L}\\p{N}]+")
        val MULTI_SPACE_REGEX = Regex("\\s+")
        val TOPIC_SUFFIX_REGEX = Regex("\\s*-\\s*Topic$", RegexOption.IGNORE_CASE)
        val FEAT_BRACKET_REGEX = Regex("""\s*[\(\[]\s*(?:feat\.?|ft\.?|featuring|with)\b[^\)\]]*[\)\]]""", RegexOption.IGNORE_CASE)
        val FROM_BRACKET_REGEX = Regex("""\s*[\(\[]\s*from\b[^\)\]]*[\)\]]""", RegexOption.IGNORE_CASE)
        val SINGLE_EP_SUFFIX_REGEX = Regex("""\s*-\s*(?:Single|EP)\s*$""", RegexOption.IGNORE_CASE)
        val FEAT_TRAILING_REGEX = Regex("""\s+(?:feat\.?|ft\.?|featuring)\s+.*$""", RegexOption.IGNORE_CASE)
        val ARTIST_SPLIT_REGEX = Regex("""\s*(?:,|&|×|\bfeat\.?|\bft\.?|\bfeaturing|\bwith)\s*|\s+x\s+""", RegexOption.IGNORE_CASE)

        val VERSION_TAG_KEYWORDS = listOf(
            "remix",
            "cover",
            "karaoke",
            "instrumental",
            "tribute",
            "parody",
            "slowed",
            "sped up",
            "speed up",
            "reverb",
            "nightcore",
            "8d",
            "acapella",
            "a cappella",
            "live",
            "acoustic",
            "mashup",
            "lofi",
            "lo fi",
            "piano version",
            "guitar cover",
            "ringtone",
        )

        val SPAM_PHRASES = listOf(
            " tribute to ",
            " originally performed by ",
            " in the style of ",
            " made famous by ",
            " karaoke version ",
        )
    }
}
