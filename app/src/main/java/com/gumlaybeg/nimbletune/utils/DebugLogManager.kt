package com.gumlaybeg.nimbletune.utils

import android.content.Context
import android.os.Build
import android.util.Log
import com.gumlaybeg.nimbletune.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class DebugLogLevel(val label: String) {
    ERROR("ERROR"),
    WARN("WARN"),
    INFO("INFO"),
}

data class DebugLogEntry(
    val id: Long,
    val timestampMs: Long,
    val level: DebugLogLevel,
    val tag: String,
    val message: String,
    val stackTrace: String? = null,
)

object DebugLogManager {
    private const val MAX_ENTRIES = 350
    private const val LOG_FILE_NAME = "debug_error_logs.txt"

    private val lock = Any()
    private val nextId = AtomicLong(1L)
    private val entriesBuffer = ArrayDeque<DebugLogEntry>(MAX_ENTRIES)
    private val _logs = MutableStateFlow<List<DebugLogEntry>>(emptyList())
    val logs: StateFlow<List<DebugLogEntry>> = _logs.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        synchronized(lock) {
            if (appContext != null) return
            appContext = context.applicationContext ?: context
            loadPersistedErrors()
        }
    }

    fun logError(tag: String, message: String, throwable: Throwable? = null) {
        val stack = throwable?.let {
            StringWriter().also { sw -> it.printStackTrace(PrintWriter(sw)) }.toString().trim()
        }
        Log.e(tag, message, throwable)
        appendEntry(DebugLogLevel.ERROR, tag, message, stack, syncFlush = false)
    }

    fun recordCrashSync(context: Context, threadName: String, throwable: Throwable) {
        init(context)
        val stack = StringWriter().also { sw -> throwable.printStackTrace(PrintWriter(sw)) }.toString().trim()
        val msg = "FATAL CRASH on [$threadName]: ${throwable.javaClass.simpleName}: ${throwable.message ?: "(no message)"}"
        appendEntry(DebugLogLevel.ERROR, "UncaughtCrash", msg, stack, syncFlush = true)
    }

    fun logWarn(tag: String, message: String) {
        Log.w(tag, message)
        appendEntry(DebugLogLevel.WARN, tag, message, null, syncFlush = false)
    }

    fun logInfo(tag: String, message: String) {
        Log.d(tag, message)
        appendEntry(DebugLogLevel.INFO, tag, message, null, syncFlush = false)
    }

    fun recentBreadcrumbs(limit: Int = 20): List<String> {
        val formatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        return synchronized(lock) {
            entriesBuffer.take(limit).reversed().map { entry ->
                "[${formatter.format(Date(entry.timestampMs))}] [${entry.level.label}] [${entry.tag}] ${entry.message}"
            }
        }
    }

    private fun appendEntry(
        level: DebugLogLevel,
        tag: String,
        message: String,
        stackTrace: String?,
        syncFlush: Boolean,
    ) {
        val cleanMessage = message.ifBlank { "(no message)" }
        val entry = DebugLogEntry(
            id = nextId.getAndIncrement(),
            timestampMs = System.currentTimeMillis(),
            level = level,
            tag = tag,
            message = cleanMessage,
            stackTrace = stackTrace,
        )
        synchronized(lock) {
            if (entriesBuffer.size >= MAX_ENTRIES) {
                entriesBuffer.removeLastOrNull()
            }
            entriesBuffer.addFirst(entry)
            _logs.value = entriesBuffer.toList()
            if (level == DebugLogLevel.ERROR || level == DebugLogLevel.WARN || syncFlush) {
                persistLogsLocked(syncFlush = syncFlush)
            }
        }
    }

    fun clear() {
        synchronized(lock) {
            entriesBuffer.clear()
            _logs.value = emptyList()
            try {
                appContext?.let { File(it.filesDir, LOG_FILE_NAME).delete() }
            } catch (_: Throwable) {
            }
        }
    }

    fun exportAllText(context: Context): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
        val snapshot = logs.value
        val crashLog = CrashRecorder.getCrashHistory(context) ?: CrashRecorder.getCrashLog(context)
        return buildString {
            appendLine("=== NimbleTune Debug & Error Logs ===")
            appendLine("Generated: ${formatter.format(Date())}")
            appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) | ${BuildConfig.FLAVOR} | ${BuildConfig.BUILD_TYPE}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.BRAND} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine()
            if (!crashLog.isNullOrBlank()) {
                appendLine("--- CRASH HISTORY ---")
                appendLine(crashLog.trim())
                appendLine()
            }
            appendLine("--- RUNTIME LOGS (${snapshot.size} entries, newest first) ---")
            if (snapshot.isEmpty()) {
                appendLine("(No runtime logs captured yet)")
            } else {
                for (entry in snapshot) {
                    appendLine("[${formatter.format(Date(entry.timestampMs))}] [${entry.level.label}] [${entry.tag}] ${entry.message}")
                    if (!entry.stackTrace.isNullOrBlank()) {
                        appendLine(entry.stackTrace)
                    }
                    appendLine()
                }
            }
        }
    }

    private fun persistLogsLocked(syncFlush: Boolean = false) {
        val ctx = appContext ?: return
        try {
            val errorEntries = entriesBuffer.filter { it.level == DebugLogLevel.ERROR || it.level == DebugLogLevel.WARN }.take(120)
            val content = buildString {
                for (entry in errorEntries) {
                    append(entry.timestampMs)
                    append('|')
                    append(entry.level.name)
                    append('|')
                    append(entry.tag.replace('|', '/').replace('\n', ' '))
                    append('|')
                    append(entry.message.replace('|', '/').replace('\n', ' '))
                    append('|')
                    append(entry.stackTrace?.replace("\n", "\\n")?.replace('|', '/') ?: "")
                    append('\n')
                }
            }
            val file = File(ctx.filesDir, LOG_FILE_NAME)
            FileOutputStream(file).use { fos ->
                fos.write(content.toByteArray(Charsets.UTF_8))
                fos.flush()
                if (syncFlush) {
                    fos.fd.sync()
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun loadPersistedErrors() {
        val ctx = appContext ?: return
        try {
            val file = File(ctx.filesDir, LOG_FILE_NAME)
            if (!file.exists()) return
            val lines = file.readLines()
            for (line in lines) {
                if (line.isBlank()) continue
                val parts = line.split('|', limit = 5)
                if (parts.size < 4) continue
                val ts = parts[0].toLongOrNull() ?: continue
                val level = runCatching { DebugLogLevel.valueOf(parts[1]) }.getOrDefault(DebugLogLevel.ERROR)
                val tag = parts[2]
                val msg = parts[3]
                val stack = parts.getOrNull(4)?.takeIf { it.isNotBlank() }?.replace("\\n", "\n")
                if (entriesBuffer.size < MAX_ENTRIES) {
                    entriesBuffer.addLast(
                        DebugLogEntry(
                            id = nextId.getAndIncrement(),
                            timestampMs = ts,
                            level = level,
                            tag = tag,
                            message = msg,
                            stackTrace = stack,
                        )
                    )
                }
            }
            _logs.value = entriesBuffer.toList()
        } catch (_: Throwable) {
        }
    }
}
