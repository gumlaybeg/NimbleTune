/**
 * NimbleTune (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.innertube.models

import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_ALBUM
import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_ARTIST
import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_AUDIOBOOK
import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_PLAYLIST
import kotlinx.serialization.Serializable

private val YT_THUMB_VIDEO_ID_REGEX = Regex("""/(?:vi|vi_webp)/([A-Za-z0-9_-]{11})/""")
private val URL_VIDEO_ID_REGEX = Regex("""[?&]v=([A-Za-z0-9_-]{11})""")
private val SHARE_ENTITY_REGEX = Regex("""[A-Za-z0-9_-]{11}""")

private fun extractVideoIdFromSerialized(serialized: String?): String? {
    if (serialized.isNullOrBlank()) return null
    return try {
        val decoded = android.util.Base64.decode(serialized, android.util.Base64.DEFAULT)
        val text = String(decoded, Charsets.ISO_8859_1)
        SHARE_ENTITY_REGEX.findAll(text).map { it.value }.firstOrNull { it.length == 11 }
    } catch (_: Exception) {
        null
    }
}

/**
 * Two row: a big thumbnail, a title, and a subtitle
 * Used in [GridRenderer] and [MusicCarouselRenderer]
 * Item type: song, video, album, playlist, artist
 */
@Serializable
data class MusicTwoRowItemRenderer(
    val title: Runs,
    val subtitle: Runs? = null,
    val subtitleBadges: List<Badges>? = null,
    val menu: Menu? = null,
    val thumbnailRenderer: ThumbnailRenderer,
    val navigationEndpoint: NavigationEndpoint? = null,
    val thumbnailOverlay: MusicResponsiveListItemRenderer.Overlay? = null,
    val musicItemRendererDisplayPolicy: String? = null,
) {
    val isPremiumOnly: Boolean
        get() = musicItemRendererDisplayPolicy?.contains("GREY_OUT", ignoreCase = true) == true ||
            musicItemRendererDisplayPolicy?.contains("UNPLAYABLE", ignoreCase = true) == true ||
            subtitleBadges?.any { badge ->
                val icon = badge.musicInlineBadgeRenderer?.icon?.iconType?.uppercase() ?: ""
                icon.contains("PREMIUM") || icon.contains("UPSELL") || icon.contains("LOCK") || icon.contains("MONETIZATION") || icon.contains("MUSIC_PLUS")
            } == true ||
            subtitle?.runs?.any {
                it.text.contains("YouTube Music Premium", ignoreCase = true) ||
                    it.text.contains("Premium-only", ignoreCase = true)
            } == true ||
            (isSong && videoId == null)

    val videoId: String?
        get() = (navigationEndpoint?.endpoint as? WatchEndpoint)?.videoId
            ?: navigationEndpoint?.watchEndpoint?.videoId
            ?: thumbnailOverlay?.musicItemThumbnailOverlayRenderer?.content
                ?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchEndpoint?.videoId
            ?: menu?.menuRenderer?.items?.firstNotNullOfOrNull {
                it.menuNavigationItemRenderer?.navigationEndpoint?.watchEndpoint?.videoId
                    ?: it.menuServiceItemRenderer?.serviceEndpoint?.queueAddEndpoint?.queueTarget?.videoId
                    ?: it.menuNavigationItemRenderer?.navigationEndpoint?.shareEntityEndpoint?.serializedShareEntity?.let(::extractVideoIdFromSerialized)
                    ?: it.menuServiceItemRenderer?.serviceEndpoint?.shareEntityEndpoint?.serializedShareEntity?.let(::extractVideoIdFromSerialized)
                    ?: it.menuNavigationItemRenderer?.navigationEndpoint?.urlEndpoint?.url?.let { u -> URL_VIDEO_ID_REGEX.find(u)?.groupValues?.getOrNull(1) }
            }
            ?: navigationEndpoint?.shareEntityEndpoint?.serializedShareEntity?.let(::extractVideoIdFromSerialized)
            ?: navigationEndpoint?.urlEndpoint?.url?.let { URL_VIDEO_ID_REGEX.find(it)?.groupValues?.getOrNull(1) }
            ?: thumbnailRenderer.musicThumbnailRenderer?.getThumbnailUrl()
                ?.let { YT_THUMB_VIDEO_ID_REGEX.find(it)?.groupValues?.getOrNull(1) }

    fun resolvedOrSyntheticId(title: String, artistHint: String = ""): String {
        val vid = videoId
        if (!vid.isNullOrBlank()) return vid
        val clean = "$title|$artistHint".trim().lowercase()
        val hash = try {
            val md = java.security.MessageDigest.getInstance("SHA-1")
            md.digest(clean.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }.take(11)
        } catch (_: Exception) {
            clean.hashCode().toString().replace("-", "").padEnd(11, '0').take(11)
        }
        return "ytp_$hash"
    }

    val isSong: Boolean
        get() = !isPlaylist && !isAlbum && !isArtist && (
            navigationEndpoint?.endpoint is WatchEndpoint ||
            videoId != null ||
            (title.runs?.firstOrNull()?.text != null && subtitle?.runs != null)
        )
    val isPlaylist: Boolean
        get() =
            navigationEndpoint?.browseEndpoint
                ?.browseEndpointContextSupportedConfigs
                ?.browseEndpointContextMusicConfig
                ?.pageType ==
                MUSIC_PAGE_TYPE_PLAYLIST
    val isAlbum: Boolean
        get() =
            navigationEndpoint?.browseEndpoint
                ?.browseEndpointContextSupportedConfigs
                ?.browseEndpointContextMusicConfig
                ?.pageType ==
                MUSIC_PAGE_TYPE_ALBUM ||
                navigationEndpoint?.browseEndpoint
                    ?.browseEndpointContextSupportedConfigs
                    ?.browseEndpointContextMusicConfig
                    ?.pageType ==
                MUSIC_PAGE_TYPE_AUDIOBOOK
    val isArtist: Boolean
        get() =
            navigationEndpoint?.browseEndpoint
                ?.browseEndpointContextSupportedConfigs
                ?.browseEndpointContextMusicConfig
                ?.pageType ==
                MUSIC_PAGE_TYPE_ARTIST

    val musicVideoType: String?
        get() =
            thumbnailOverlay
                ?.musicItemThumbnailOverlayRenderer
                ?.content
                ?.musicPlayButtonRenderer
                ?.playNavigationEndpoint
                ?.musicVideoType
                ?: navigationEndpoint?.musicVideoType
}
