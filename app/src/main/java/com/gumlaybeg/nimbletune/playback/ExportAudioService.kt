package com.gumlaybeg.nimbletune.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.SimpleCache
import com.gumlaybeg.nimbletune.MainActivity
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.db.MusicDatabase
import com.gumlaybeg.nimbletune.di.DownloadCache
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.utils.DebugLogManager
import com.gumlaybeg.nimbletune.utils.Mp4MetadataEmbedder
import com.gumlaybeg.nimbletune.utils.YTPlayerUtils
import com.gumlaybeg.nimbletune.utils.YTPlayerUtils.ExportQuality
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

@AndroidEntryPoint
class ExportAudioService : Service() {

    @Inject
    @DownloadCache
    lateinit var downloadCache: SimpleCache

    @Inject
    lateinit var database: MusicDatabase

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val exportHttpClient: OkHttpClient by lazy { YTPlayerUtils.createPlaybackOkHttpClient() }
    private val notificationManager: NotificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }
    private val terminalNotificationId = AtomicInteger(TERMINAL_NOTIFICATION_BASE_ID)
    private val lastNotifyTimeMs = AtomicLong(0L)

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()
        when (intent?.action) {
            ACTION_EXPORT -> {
                val songId = intent.getStringExtra(EXTRA_SONG_ID)
                val title = intent.getStringExtra(EXTRA_SONG_TITLE).orEmpty()
                val artist = intent.getStringExtra(EXTRA_SONG_ARTIST).orEmpty()
                val albumArtist = intent.getStringExtra(EXTRA_SONG_ALBUM_ARTIST).orEmpty()
                val album = intent.getStringExtra(EXTRA_SONG_ALBUM).orEmpty()
                val thumbnailUrl = intent.getStringExtra(EXTRA_SONG_THUMBNAIL_URL)
                val date = intent.getStringExtra(EXTRA_SONG_DATE)
                val genre = intent.getStringExtra(EXTRA_SONG_GENRE)
                val qualityName = intent.getStringExtra(EXTRA_EXPORT_QUALITY)
                val quality = runCatching {
                    ExportQuality.valueOf(qualityName ?: ExportQuality.ORIGINAL.name)
                }.getOrDefault(ExportQuality.ORIGINAL)

                if (songId.isNullOrBlank()) {
                    if (activeJobs.isEmpty()) stopSelfCompat()
                    return START_NOT_STICKY
                }

                startForegroundCompat(buildProgressNotification(title.ifBlank { songId }, -1f))

                if (activeJobs.containsKey(songId)) {
                    return START_NOT_STICKY
                }

                exportStates.update {
                    it + (songId to ExportJobState.Downloading(songId, title, -1f))
                }

                val job = serviceScope.launch {
                    try {
                        val displayPath = exportTrack(
                            songId = songId,
                            title = title,
                            artist = artist,
                            albumArtist = albumArtist,
                            album = album,
                            thumbnailUrl = thumbnailUrl,
                            date = date,
                            genre = genre,
                            quality = quality,
                        )
                        exportStates.update {
                            it + (songId to ExportJobState.Completed(songId, title, displayPath))
                        }
                        val completedMsg = getString(R.string.export_completed_path, title, displayPath)
                        showTerminalToast(completedMsg)
                        postTerminalNotification(
                            title = title,
                            text = completedMsg,
                            isError = false,
                        )
                    } catch (e: CancellationException) {
                        exportStates.update { it - songId }
                    } catch (e: Exception) {
                        Log.e(TAG, "Audio export failed for $songId", e)
                        DebugLogManager.logError(TAG, "Export failed for $songId: ${e.message}", e)
                        val reason = e.message ?: "Export failed"
                        exportStates.update {
                            it + (songId to ExportJobState.Failed(songId, title, reason))
                        }
                        showTerminalToast(getString(R.string.export_failed, title))
                        postTerminalNotification(
                            title = title,
                            text = getString(R.string.export_failed, title),
                            isError = true,
                        )
                    } finally {
                        activeJobs.remove(songId)
                        if (activeJobs.isEmpty()) {
                            stopSelfCompat()
                        } else {
                            refreshActiveProgressNotification()
                        }
                    }
                }
                activeJobs[songId] = job
            }

            ACTION_CANCEL -> {
                val songId = intent.getStringExtra(EXTRA_SONG_ID)
                if (songId.isNullOrBlank()) {
                    activeJobs.values.forEach { it.cancel() }
                    activeJobs.clear()
                    exportStates.update { map ->
                        map.filterValues { it !is ExportJobState.Downloading }
                    }
                    stopSelfCompat()
                } else {
                    activeJobs.remove(songId)?.cancel()
                    exportStates.update { it - songId }
                    if (activeJobs.isEmpty()) {
                        stopSelfCompat()
                    } else {
                        refreshActiveProgressNotification()
                    }
                }
            }

            else -> {
                if (activeJobs.isEmpty()) {
                    stopSelfCompat()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private suspend fun exportTrack(
        songId: String,
        title: String,
        artist: String,
        albumArtist: String,
        album: String,
        thumbnailUrl: String?,
        date: String?,
        genre: String?,
        quality: ExportQuality,
    ): String {
        val safeTitle = sanitizeFileSegment(title.ifBlank { songId })
        val safeArtist = sanitizeFileSegment(artist)
        val baseName = if (safeArtist.isNotBlank()) "$safeTitle - $safeArtist" else safeTitle
        val truncatedBase = baseName.take(110).trimEnd('.', ' ')
        val tempFile = File(cacheDir, "export_${songId}_${System.currentTimeMillis()}.tmp")

        try {
            var extension = "m4a"
            var mimeType = "audio/mp4"

            val cachedExportOk = if (quality == ExportQuality.ORIGINAL) {
                tryReadFromOfflineCache(songId, tempFile)?.also { (cachedExt, cachedMime) ->
                    extension = cachedExt
                    mimeType = cachedMime
                } != null
            } else false

            if (!cachedExportOk) {
                val streamData = YTPlayerUtils.playerResponseForExport(
                    videoId = songId,
                    exportQuality = quality,
                ).getOrThrow()

                extension = streamData.extension
                mimeType = streamData.mimeType
                downloadFastToTempFile(
                    songId = songId,
                    title = title,
                    url = streamData.streamUrl,
                    headers = streamData.streamHeaders,
                    expectedLength = streamData.format.contentLength,
                    destFile = tempFile,
                )
            }

            if (extension.equals("m4a", ignoreCase = true) || mimeType.contains("mp4", ignoreCase = true)) {
                embedMp4MetadataSafely(
                    file = tempFile,
                    title = title,
                    artist = artist,
                    albumArtist = albumArtist,
                    album = album,
                    thumbnailUrl = thumbnailUrl,
                    date = date,
                    genre = genre,
                )
            }

            val fileName = "$truncatedBase.$extension"
            return saveTempFileToDeviceMusic(
                tempFile = tempFile,
                fileName = fileName,
                title = title,
                artist = artist,
                album = album,
                date = date,
                mimeType = mimeType,
            )
        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    private fun embedMp4MetadataSafely(
        file: File,
        title: String,
        artist: String,
        albumArtist: String,
        album: String,
        thumbnailUrl: String?,
        date: String?,
        genre: String?,
    ) {
        runCatching {
            val coverPair = downloadCoverArtForTagging(thumbnailUrl)
            val embedded = Mp4MetadataEmbedder.embed(
                file = file,
                tags = Mp4MetadataEmbedder.TagData(
                    title = title.ifBlank { null },
                    artist = artist.ifBlank { null },
                    albumArtist = albumArtist.ifBlank { artist.ifBlank { null } },
                    album = album.ifBlank { null },
                    date = date?.ifBlank { null },
                    genre = genre?.ifBlank { null },
                    coverArt = coverPair?.first,
                    coverMimeType = coverPair?.second,
                ),
            )
            if (!embedded) {
                Log.w(TAG, "Skipped MP4 metadata embedding for ${file.name}")
            }
        }.onFailure { e ->
            Log.w(TAG, "Failed to embed MP4 metadata for ${file.name}", e)
        }
    }

    private fun downloadCoverArtForTagging(thumbnailUrl: String?): Pair<ByteArray, String>? {
        val url = thumbnailUrl?.trim().takeUnless { it.isNullOrEmpty() } ?: return null
        return runCatching {
            val req = Request.Builder().url(url).get().build()
            exportHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val rawBytes = resp.body?.bytes() ?: return null
                if (rawBytes.isEmpty()) return null
                val contentType = resp.header("Content-Type")?.substringBefore(';')?.trim()?.lowercase()
                val isJpeg = rawBytes.size >= 3 &&
                    rawBytes[0] == 0xFF.toByte() &&
                    rawBytes[1] == 0xD8.toByte() &&
                    rawBytes[2] == 0xFF.toByte()
                val isPng = rawBytes.size >= 8 &&
                    rawBytes[0] == 0x89.toByte() &&
                    rawBytes[1] == 0x50.toByte() &&
                    rawBytes[2] == 0x4E.toByte() &&
                    rawBytes[3] == 0x47.toByte()
                when {
                    isJpeg -> rawBytes to "image/jpeg"
                    isPng -> rawBytes to "image/png"
                    else -> {
                        val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                            ?: return if (contentType == "image/jpeg" || contentType == "image/png") {
                                rawBytes to contentType
                            } else {
                                null
                            }
                        try {
                            val jpegOut = ByteArrayOutputStream()
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, jpegOut)
                            jpegOut.toByteArray() to "image/jpeg"
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
            }
        }.getOrNull()
    }

    private suspend fun tryReadFromOfflineCache(
        songId: String,
        destFile: File,
    ): Pair<String, String>? {
        val metaLength = ContentMetadata.getContentLength(downloadCache.getContentMetadata(songId))
        val formatEntity = runCatching { database.format(songId).first() }.getOrNull()
        val expectedLength = when {
            metaLength > 0L -> metaLength
            formatEntity != null && formatEntity.contentLength > 0L -> formatEntity.contentLength
            else -> return null
        }

        val cleanMime = formatEntity?.mimeType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        // Playback caches audio/webm by default; when online, skip cached webm so export fetches
        // a universally supported .m4a (audio/mp4) into Music/NimbleTune.
        if (cleanMime.contains("webm") && hasActiveInternetConnection()) {
            return null
        }

        val cachedBytes = downloadCache.getCachedBytes(songId, 0L, expectedLength)
        if (cachedBytes < expectedLength || !downloadCache.isCached(songId, 0L, expectedLength)) {
            return null
        }

        val cacheDataSource = CacheDataSource.Factory()
            .setCache(downloadCache)
            .setUpstreamDataSourceFactory(DefaultDataSource.Factory(this))
            .setCacheWriteDataSinkFactory(null)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
            .createDataSource()

        val dataSpec = DataSpec.Builder()
            .setKey(songId)
            .setUri(songId.toUri())
            .build()

        val buf = ByteArray(BUFFER_SIZE)
        var totalRead = 0L
        cacheDataSource.open(dataSpec)
        try {
            FileOutputStream(destFile).use { out ->
                while (true) {
                    val read = cacheDataSource.read(buf, 0, buf.size)
                    if (read == C.RESULT_END_OF_INPUT || read <= 0) break
                    out.write(buf, 0, read)
                    totalRead += read
                    updateProgress(songId, titleFromState(songId), totalRead.toFloat() / expectedLength.toFloat())
                }
            }
        } finally {
            runCatching { cacheDataSource.close() }
        }

        val (ext, mime) = when {
            cleanMime.contains("webm") -> "webm" to "audio/webm"
            cleanMime.contains("ogg") || cleanMime.contains("opus") -> "ogg" to "audio/ogg"
            else -> "m4a" to "audio/mp4"
        }
        return ext to mime
    }

    private fun hasActiveInternetConnection(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private suspend fun downloadFastToTempFile(
        songId: String,
        title: String,
        url: String,
        headers: Map<String, String>,
        expectedLength: Long?,
        destFile: File,
    ) {
        val probe = probeRemoteStream(url, headers, expectedLength)
        val totalBytes = probe.totalBytes
        if (probe.supportsRanges && totalBytes > PARALLEL_MIN_SIZE_BYTES) {
            parallelRangeDownload(
                songId = songId,
                title = title,
                url = url,
                headers = headers,
                totalBytes = totalBytes,
                destFile = destFile,
            )
        } else {
            singleStreamDownload(
                songId = songId,
                title = title,
                url = url,
                headers = headers,
                expectedTotal = if (totalBytes > 0L) totalBytes else -1L,
                destFile = destFile,
            )
        }
    }

    private data class StreamProbe(
        val totalBytes: Long,
        val supportsRanges: Boolean,
    )

    private fun probeRemoteStream(
        url: String,
        headers: Map<String, String>,
        fallbackLength: Long?,
    ): StreamProbe {
        val reqBuilder = Request.Builder()
            .url(url)
            .get()
            .header("Range", "bytes=0-0")
        headers.forEach { (k, v) -> reqBuilder.header(k, v) }
        val req = reqBuilder.build()
        return runCatching {
            exportHttpClient.newCall(req).execute().use { resp ->
                if (resp.code == 206) {
                    val contentRange = resp.header("Content-Range")
                    val parsedTotal = contentRange?.substringAfterLast('/')?.toLongOrNull()
                    StreamProbe(
                        totalBytes = parsedTotal ?: fallbackLength ?: -1L,
                        supportsRanges = true,
                    )
                } else if (resp.isSuccessful) {
                    val len = resp.header("Content-Length")?.toLongOrNull() ?: fallbackLength ?: -1L
                    val acceptRanges = resp.header("Accept-Ranges").equals("bytes", ignoreCase = true)
                    StreamProbe(totalBytes = len, supportsRanges = acceptRanges && len > 0L)
                } else {
                    StreamProbe(totalBytes = fallbackLength ?: -1L, supportsRanges = false)
                }
            }
        }.getOrDefault(StreamProbe(totalBytes = fallbackLength ?: -1L, supportsRanges = false))
    }

    private suspend fun parallelRangeDownload(
        songId: String,
        title: String,
        url: String,
        headers: Map<String, String>,
        totalBytes: Long,
        destFile: File,
    ) = coroutineScope {
        val chunkCount = PARALLEL_CHUNKS
        val chunkSize = (totalBytes + chunkCount - 1L) / chunkCount
        val downloaded = AtomicLong(0L)

        RandomAccessFile(destFile, "rw").use { raf ->
            raf.setLength(totalBytes)
            val channel = raf.channel
            val jobs = (0 until chunkCount).mapNotNull { chunkIndex ->
                val start = chunkIndex * chunkSize
                if (start >= totalBytes) return@mapNotNull null
                val end = minOf(totalBytes - 1L, start + chunkSize - 1L)
                async(Dispatchers.IO) {
                    val reqBuilder = Request.Builder()
                        .url(url)
                        .get()
                        .header("Range", "bytes=$start-$end")
                    headers.forEach { (k, v) -> reqBuilder.header(k, v) }
                    val rangeReq = reqBuilder.build()
                    exportHttpClient.newCall(rangeReq).execute().use { resp ->
                        if (!resp.isSuccessful && resp.code != 206) {
                            throw IOException("Range chunk failed HTTP ${resp.code}")
                        }
                        val body = resp.body ?: throw IOException("Empty response body")
                        val buf = ByteArray(BUFFER_SIZE)
                        var writeOffset = start
                        body.byteStream().use { input ->
                            while (isActive) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                val byteBuffer = ByteBuffer.wrap(buf, 0, read)
                                while (byteBuffer.hasRemaining()) {
                                    writeOffset += channel.write(byteBuffer, writeOffset)
                                }
                                val totalNow = downloaded.addAndGet(read.toLong())
                                updateProgress(songId, title, totalNow.toFloat() / totalBytes.toFloat())
                            }
                        }
                    }
                }
            }
            jobs.awaitAll()
        }
    }

    private suspend fun singleStreamDownload(
        songId: String,
        title: String,
        url: String,
        headers: Map<String, String>,
        expectedTotal: Long,
        destFile: File,
    ) = coroutineScope {
        val reqBuilder = Request.Builder().url(url).get()
        headers.forEach { (k, v) -> reqBuilder.header(k, v) }
        val request = reqBuilder.build()
        exportHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("Download failed HTTP ${resp.code}")
            }
            val body = resp.body ?: throw IOException("Empty response body")
            val total = if (expectedTotal > 0L) expectedTotal else body.contentLength()
            val buf = ByteArray(BUFFER_SIZE)
            var downloaded = 0L
            FileOutputStream(destFile).use { out ->
                body.byteStream().use { input ->
                    while (isActive) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        out.write(buf, 0, read)
                        downloaded += read
                        val fraction = if (total > 0L) downloaded.toFloat() / total.toFloat() else -1f
                        updateProgress(songId, title, fraction)
                    }
                }
            }
        }
    }

    private suspend fun saveTempFileToDeviceMusic(
        tempFile: File,
        fileName: String,
        title: String,
        artist: String,
        album: String,
        date: String?,
        mimeType: String,
    ): String = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = contentResolver
            val musicRelDir = "${Environment.DIRECTORY_MUSIC}/$EXPORT_SUBFOLDER"
            val downloadsRelDir = "${Environment.DIRECTORY_DOWNLOADS}/$EXPORT_SUBFOLDER"

            var insertedUri: Uri? = null
            var savedRelDir = musicRelDir

            // Android's MediaStore.Audio.Media rejects audio/webm (and some OEM providers reject
            // audio/ogg/opus). Try MediaStore.Audio first for compatible types, and fall back to
            // MediaStore.Downloads which accepts any MIME type without throwing IllegalArgumentException.
            if (!mimeType.equals("audio/webm", ignoreCase = true)) {
                val audioValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                    put(MediaStore.Audio.Media.TITLE, title)
                    if (artist.isNotBlank()) {
                        put(MediaStore.Audio.Media.ARTIST, artist)
                    }
                    if (album.isNotBlank()) {
                        put(MediaStore.Audio.Media.ALBUM, album)
                    }
                    date?.take(4)?.toIntOrNull()?.let { year ->
                        put(MediaStore.Audio.Media.YEAR, year)
                    }
                    put(MediaStore.Audio.Media.RELATIVE_PATH, musicRelDir)
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
                val audioCollection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                insertedUri = try {
                    resolver.insert(audioCollection, audioValues)
                } catch (e: IllegalArgumentException) {
                    Log.w(TAG, "MediaStore.Audio rejected MIME type $mimeType, falling back to Downloads", e)
                    null
                }
            }

            if (insertedUri == null) {
                savedRelDir = downloadsRelDir
                val downloadsCollection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val candidateMimes = buildList {
                    add(mimeType)
                    if (mimeType.contains("webm", ignoreCase = true)) {
                        add("video/webm")
                    }
                    add("application/octet-stream")
                }.distinct()

                for (candidateMime in candidateMimes) {
                    val downloadValues = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, candidateMime)
                        put(MediaStore.Downloads.TITLE, title)
                        put(MediaStore.Downloads.RELATIVE_PATH, downloadsRelDir)
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    insertedUri = try {
                        resolver.insert(downloadsCollection, downloadValues)
                    } catch (e: IllegalArgumentException) {
                        Log.w(TAG, "MediaStore.Downloads rejected MIME type $candidateMime", e)
                        null
                    }
                    if (insertedUri != null) break
                }
            }

            val uri = insertedUri ?: throw IOException("Failed to create MediaStore entry for $mimeType")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    tempFile.inputStream().use { input ->
                        input.copyTo(out, BUFFER_SIZE)
                    }
                } ?: throw IOException("Failed to open output stream")

                val doneValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
                "$savedRelDir/$fileName"
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
        } else {
            val dir = File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), EXPORT_SUBFOLDER)
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, fileName)
            tempFile.inputStream().use { input ->
                FileOutputStream(outFile).use { out ->
                    input.copyTo(out, BUFFER_SIZE)
                }
            }
            MediaScannerConnection.scanFile(
                this@ExportAudioService,
                arrayOf(outFile.absolutePath),
                arrayOf(mimeType),
                null
            )
            outFile.absolutePath
        }
    }

    private fun updateProgress(songId: String, title: String, fraction: Float) {
        val clamped = if (fraction < 0f) -1f else fraction.coerceIn(0f, 1f)
        exportStates.update { map ->
            val current = map[songId] as? ExportJobState.Downloading
            if (current != null) {
                map + (songId to current.copy(progressFraction = clamped))
            } else {
                map + (songId to ExportJobState.Downloading(songId, title, clamped))
            }
        }
        val now = System.currentTimeMillis()
        if (now - lastNotifyTimeMs.get() >= 180L) {
            lastNotifyTimeMs.set(now)
            refreshActiveProgressNotification()
        }
    }

    private fun refreshActiveProgressNotification() {
        val active = exportStates.value.values.filterIsInstance<ExportJobState.Downloading>()
        if (active.isEmpty()) return
        val first = active.first()
        val label = if (active.size == 1) {
            first.title.ifBlank { first.songId }
        } else {
            "${first.title} (+${active.size - 1})"
        }
        val progress = if (active.all { it.progressFraction >= 0f }) {
            active.map { it.progressFraction }.average().toFloat()
        } else {
            -1f
        }
        runCatching {
            notificationManager.notify(
                FOREGROUND_NOTIFICATION_ID,
                buildProgressNotification(label, progress),
            )
        }
    }

    private fun titleFromState(songId: String): String =
        exportStates.value[songId]?.title.orEmpty()

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.export_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildProgressNotification(title: String, progressFraction: Float): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val cancelIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, ExportAudioService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val indeterminate = progressFraction < 0f
        val progressPercent = if (indeterminate) 0 else (progressFraction * 100f).toInt().coerceIn(0, 100)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.download)
            .setContentTitle(getString(R.string.export_audio))
            .setContentText(title)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .setProgress(100, progressPercent, indeterminate)
            .addAction(R.drawable.close, getString(R.string.export_notification_cancel), cancelIntent)
            .build()
    }

    private fun postTerminalNotification(title: String, text: String, isError: Boolean) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(if (isError) R.drawable.error else R.drawable.download)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        runCatching {
            notificationManager.notify(terminalNotificationId.getAndIncrement(), notification)
        }
    }

    private fun showTerminalToast(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                FOREGROUND_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(FOREGROUND_NOTIFICATION_ID, notification)
        }
    }

    private fun stopSelfCompat() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun sanitizeFileSegment(raw: String): String =
        raw.replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]"), "_").trim()

    sealed class ExportJobState(
        open val songId: String,
        open val title: String,
    ) {
        data class Downloading(
            override val songId: String,
            override val title: String,
            val progressFraction: Float,
        ) : ExportJobState(songId, title)

        data class Completed(
            override val songId: String,
            override val title: String,
            val displayPath: String,
        ) : ExportJobState(songId, title)

        data class Failed(
            override val songId: String,
            override val title: String,
            val reason: String,
        ) : ExportJobState(songId, title)
    }

    companion object {
        private const val TAG = "ExportAudioService"
        private const val CHANNEL_ID = "export_audio_channel"
        private const val FOREGROUND_NOTIFICATION_ID = 4101
        private const val TERMINAL_NOTIFICATION_BASE_ID = 4200
        private const val EXPORT_SUBFOLDER = "NimbleTune"
        private const val BUFFER_SIZE = 64 * 1024
        private const val PARALLEL_CHUNKS = 4
        private const val PARALLEL_MIN_SIZE_BYTES = 512L * 1024L

        const val ACTION_EXPORT = "com.gumlaybeg.nimbletune.action.EXPORT_AUDIO"
        const val ACTION_CANCEL = "com.gumlaybeg.nimbletune.action.CANCEL_EXPORT_AUDIO"

        private const val EXTRA_SONG_ID = "extra_song_id"
        private const val EXTRA_SONG_TITLE = "extra_song_title"
        private const val EXTRA_SONG_ARTIST = "extra_song_artist"
        private const val EXTRA_SONG_ALBUM_ARTIST = "extra_song_album_artist"
        private const val EXTRA_SONG_ALBUM = "extra_song_album"
        private const val EXTRA_SONG_THUMBNAIL_URL = "extra_song_thumbnail_url"
        private const val EXTRA_SONG_DATE = "extra_song_date"
        private const val EXTRA_SONG_GENRE = "extra_song_genre"
        private const val EXTRA_EXPORT_QUALITY = "extra_export_quality"

        val exportStates = MutableStateFlow<Map<String, ExportJobState>>(emptyMap())

        fun enqueue(
            context: Context,
            mediaMetadata: MediaMetadata,
            quality: ExportQuality,
        ) {
            if (mediaMetadata.isLocal) return
            val artistString = mediaMetadata.artists.joinToString(", ") { it.name }
            val primaryArtist = mediaMetadata.artists.firstOrNull()?.name.orEmpty()
            val albumTitle = mediaMetadata.album?.title.orEmpty()
            val genreString = mediaMetadata.genre?.joinToString(", ") { it.title }.orEmpty()
            val intent = Intent(context, ExportAudioService::class.java).apply {
                action = ACTION_EXPORT
                putExtra(EXTRA_SONG_ID, mediaMetadata.id)
                putExtra(EXTRA_SONG_TITLE, mediaMetadata.title)
                putExtra(EXTRA_SONG_ARTIST, artistString)
                putExtra(EXTRA_SONG_ALBUM_ARTIST, primaryArtist)
                putExtra(EXTRA_SONG_ALBUM, albumTitle)
                putExtra(EXTRA_SONG_THUMBNAIL_URL, mediaMetadata.thumbnailUrl)
                putExtra(EXTRA_SONG_DATE, mediaMetadata.getDateString())
                putExtra(EXTRA_SONG_GENRE, genreString)
                putExtra(EXTRA_EXPORT_QUALITY, quality.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancel(context: Context, songId: String) {
            val intent = Intent(context, ExportAudioService::class.java).apply {
                action = ACTION_CANCEL
                putExtra(EXTRA_SONG_ID, songId)
            }
            context.startService(intent)
        }
    }
}
