package com.gumlaybeg.nimbletune.ui.utils

import kotlin.math.roundToInt

private val GOOGLE_USER_CONTENT_HOST_REGEX =
    "^https?://([a-z0-9-]+\\.)?(googleusercontent|ggpht)\\.com/.*".toRegex()
private val WH_PARAM_REGEX = "=w(\\d+)-h(\\d+)[^?&#]*".toRegex()
private val S_PARAM_REGEX = "=s(\\d+)".toRegex()
private val YTIMG_THUMBNAIL_REGEX =
    "^(https?://i\\d*\\.ytimg\\.com/vi/[^/]+/)(?:default|mqdefault|hqdefault|sddefault|hq720)\\.jpg(\\?.*)?$".toRegex()
private val MZSTATIC_ARTWORK_REGEX =
    "^(https?://is\\d*-ssl\\.mzstatic\\.com/image/thumb/.*/)\\d+x\\d+bb(\\.[a-zA-Z0-9]+)(\\?.*)?$".toRegex()

fun String.resize(
    width: Int? = null,
    height: Int? = null,
): String {
    if (width == null && height == null) return this

    val targetSize = maxOf(width ?: 0, height ?: 0)

    if (this matches GOOGLE_USER_CONTENT_HOST_REGEX) {
        WH_PARAM_REGEX.find(this)?.let { match ->
            val origW = match.groupValues[1].toIntOrNull() ?: 0
            val origH = match.groupValues[2].toIntOrNull() ?: 0
            val w = width ?: if (height != null && origH > 0) {
                (height.toDouble() / origH * origW).roundToInt().coerceAtLeast(1)
            } else origW
            val h = height ?: if (width != null && origW > 0) {
                (width.toDouble() / origW * origH).roundToInt().coerceAtLeast(1)
            } else origH

            if (w > 0 && h > 0) {
                val base = substring(0, match.range.first)
                val suffix = substring(match.range.last + 1)
                val cropFlag = if (width != null && height != null) "-p" else ""
                return "$base=w$w-h$h$cropFlag-l95-rj$suffix"
            }
        }

        if (S_PARAM_REGEX.containsMatchIn(this)) {
            if (targetSize > 0) {
                return S_PARAM_REGEX.replaceFirst(this, "=s$targetSize")
            }
        }

        if (targetSize > 0 && !contains("=")) {
            return "$this=w$targetSize-h$targetSize-l95-rj"
        }
    }

    if (targetSize > 0) {
        MZSTATIC_ARTWORK_REGEX.matchEntire(this)?.let { match ->
            return "${match.groupValues[1]}${targetSize}x${targetSize}bb${match.groupValues[2]}${match.groupValues[3]}"
        }
    }

    if (targetSize >= 720) {
        YTIMG_THUMBNAIL_REGEX.matchEntire(this)?.let { match ->
            return "${match.groupValues[1]}maxresdefault.jpg${match.groupValues[2].orEmpty()}"
        }
    } else if (targetSize >= 480) {
        YTIMG_THUMBNAIL_REGEX.matchEntire(this)?.let { match ->
            return "${match.groupValues[1]}sddefault.jpg${match.groupValues[2].orEmpty()}"
        }
    }

    return this
}
