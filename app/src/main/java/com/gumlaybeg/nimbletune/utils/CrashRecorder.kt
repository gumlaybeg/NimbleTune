package com.gumlaybeg.nimbletune.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.gumlaybeg.nimbletune.BuildConfig
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.ui.component.TextButton
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashRecorder {
    private const val CRASH_POPUP_FILE = "last_crash_log.txt"
    private const val CRASH_HISTORY_FILE = "crash_history_log.txt"
    private const val MAX_HISTORY_BYTES = 128 * 1024

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var delegateHandler: Thread.UncaughtExceptionHandler? = null

    private val handler = Thread.UncaughtExceptionHandler { thread, throwable ->
        try {
            val ctx = appContextRef
            if (ctx != null) {
                writeCrashReportSync(ctx, thread, throwable)
            }
        } catch (_: Throwable) {
            // Never mask the original crash
        } finally {
            delegateHandler?.uncaughtException(thread, throwable)
        }
    }

    fun install(context: Context) {
        val ctx = context.applicationContext ?: context
        appContextRef = ctx

        val current = Thread.getDefaultUncaughtExceptionHandler()
        if (current !== handler) {
            if (current != null && delegateHandler !== current) {
                delegateHandler = current
            }
            Thread.setDefaultUncaughtExceptionHandler(handler)
        }
    }

    private fun writeCrashReportSync(
        context: Context,
        thread: Thread,
        throwable: Throwable,
    ) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val breadcrumbs = runCatching { DebugLogManager.recentBreadcrumbs(20) }.getOrDefault(emptyList())

        val report = buildString {
            appendLine("=== NimbleTune Crash Report ===")
            appendLine("Time: $timestamp")
            appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) | ${BuildConfig.FLAVOR} | ${BuildConfig.BUILD_TYPE}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.BRAND} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Thread: ${thread.name} (id=${thread.id})")
            appendLine("Exception: ${throwable.javaClass.name}: ${throwable.message ?: "(no message)"}")
            appendLine()
            append(sw.toString().trimEnd())
            appendLine()
            if (breadcrumbs.isNotEmpty()) {
                appendLine()
                appendLine("--- Recent Runtime Breadcrumbs ---")
                breadcrumbs.forEach { appendLine(it) }
            }
        }

        val popupFile = File(context.filesDir, CRASH_POPUP_FILE)
        writeFileWithSync(popupFile, report)

        val historyFile = File(context.filesDir, CRASH_HISTORY_FILE)
        val existingHistory = runCatching {
            if (historyFile.exists()) historyFile.readText() else ""
        }.getOrDefault("")
        val combinedHistory = buildString {
            append(report)
            if (existingHistory.isNotBlank()) {
                appendLine()
                appendLine()
                append(existingHistory)
            }
        }.let { text ->
            if (text.length > MAX_HISTORY_BYTES) text.take(MAX_HISTORY_BYTES) else text
        }
        writeFileWithSync(historyFile, combinedHistory)

        runCatching {
            DebugLogManager.recordCrashSync(context, thread.name, throwable)
        }
    }

    private fun writeFileWithSync(file: File, content: String) {
        FileOutputStream(file).use { fos ->
            fos.write(content.toByteArray(Charsets.UTF_8))
            fos.flush()
            fos.fd.sync()
        }
    }

    /** Returns the unacknowledged latest crash log shown in the startup popup. */
    fun getCrashLog(context: Context): String? {
        return try {
            val ctx = context.applicationContext ?: context
            val file = File(ctx.filesDir, CRASH_POPUP_FILE)
            if (file.exists()) file.readText().takeIf { it.isNotBlank() } else null
        } catch (_: Throwable) {
            null
        }
    }

    /** Returns persisted crash history for Settings -> Debug & Error Logs. */
    fun getCrashHistory(context: Context): String? {
        return try {
            val ctx = context.applicationContext ?: context
            val historyFile = File(ctx.filesDir, CRASH_HISTORY_FILE)
            if (historyFile.exists()) {
                historyFile.readText().takeIf { it.isNotBlank() }
            } else {
                getCrashLog(ctx)
            }
        } catch (_: Throwable) {
            getCrashLog(context)
        }
    }

    /** Dismisses only the startup popup while keeping the crash log in Debug & Error Logs. */
    fun dismissCrashPopup(context: Context) {
        try {
            val ctx = context.applicationContext ?: context
            val popupFile = File(ctx.filesDir, CRASH_POPUP_FILE)
            if (popupFile.exists()) {
                popupFile.delete()
            }
        } catch (_: Throwable) {
        }
    }

    /** Permanently deletes both the popup crash log and crash history. */
    fun clearCrashLog(context: Context) {
        try {
            val ctx = context.applicationContext ?: context
            File(ctx.filesDir, CRASH_POPUP_FILE).takeIf { it.exists() }?.delete()
            File(ctx.filesDir, CRASH_HISTORY_FILE).takeIf { it.exists() }?.delete()
        } catch (_: Throwable) {
        }
    }
}

@Composable
fun CrashLogDialog(
    crashLog: String,
    onDismiss: () -> Unit,
    onClear: () -> Unit = onDismiss,
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = {
            Text(
                text = "Previous Crash Log",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                SelectionContainer {
                    Text(
                        text = crashLog,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Crash Log", crashLog))
                        Toast.makeText(context, "Crash log copied", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Copy")
                }

                Spacer(Modifier.width(2.dp))

                TextButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "NimbleTune Crash Log")
                            putExtra(Intent.EXTRA_TEXT, crashLog)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Crash Log"))
                    }
                ) {
                    Text("Share")
                }

                Spacer(Modifier.width(2.dp))

                TextButton(onClick = onDismiss) {
                    Text(stringResource(android.R.string.ok))
                }

                Spacer(Modifier.width(2.dp))

                TextButton(onClick = onClear) {
                    Text("Clear")
                }
            }
        }
    )
}
