package com.gumlaybeg.nimbletune.utils

import android.content.pm.PackageManager
import com.gumlaybeg.nimbletune.ui.screens.settings.NavigationTab
import java.util.concurrent.CancellationException

private fun Throwable.isBenignOrCancellation(): Boolean {
    var current: Throwable? = this
    var depth = 0
    while (current != null && depth < 16) {
        if (current is CancellationException) return true
        if (current is kotlinx.coroutines.CancellationException) return true
        val msg = current.message?.lowercase().orEmpty()
        val className = current.javaClass.name.lowercase()
        if (className.contains("cancellation") || msg.contains("was cancelled") || msg.contains("job was cancelled")) {
            return true
        }
        if (msg.contains("no lyrics available") || msg.contains("no tracks found on paxsenix") ||
            msg.contains("lyrics unavailable") || msg.contains("lyrics endpoint not found") ||
            msg.contains("no subtitles available") || msg.contains("precondition check failed")
        ) {
            return true
        }
        current = current.cause
        depth++
    }
    return false
}

fun reportException(throwable: Throwable) {
    if (throwable.isBenignOrCancellation()) {
        val msg = throwable.message?.takeIf { it.isNotBlank() } ?: throwable.javaClass.simpleName
        DebugLogManager.logInfo("Exception", msg)
        return
    }
    throwable.printStackTrace()
    DebugLogManager.logError(
        tag = "Exception",
        message = throwable.message?.takeIf { it.isNotBlank() } ?: throwable.javaClass.simpleName,
        throwable = throwable,
    )
}

/**
 * Converts the enable tabs list (string) to NavigationTab
 *
 * @param str Encoded string
 */
fun decodeTabString(str: String): List<NavigationTab> {
    return str.toCharArray().map {
        when (it) {
            'H' -> NavigationTab.HOME
            'S' -> NavigationTab.SONG
            'F' -> NavigationTab.FOLDERS
            'A' -> NavigationTab.ARTIST
            'B' -> NavigationTab.ALBUM
            'L' -> NavigationTab.PLAYLIST
            else -> {
                NavigationTab.NULL // this case should never happen. Just shut the compiler up
            }
        }
    }
}

/**
 * Converts the NavigationTab tabs list to string
 *
 * @param list Decoded NavigationTab list
 */
fun encodeTabString(list: List<NavigationTab>): String {
    var encoded = ""
    list.subList(0, list.indexOf(NavigationTab.NULL)).forEach {
        encoded += when (it) {
            NavigationTab.HOME -> "H"
            NavigationTab.SONG -> "S"
            NavigationTab.FOLDERS -> "F"
            NavigationTab.ARTIST -> "A"
            NavigationTab.ALBUM -> "B"
            NavigationTab.PLAYLIST -> "L"
            else -> { "" }
        }
    }

    return encoded
}

/**
 * Check if a package with the specified package name is installed
 */
fun isPackageInstalled(packageName: String, packageManager: PackageManager): Boolean {
    return try {
        packageManager.getPackageInfo(packageName, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }
}