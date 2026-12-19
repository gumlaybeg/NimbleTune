/**
 * NimbleTune (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
@file:OptIn(ExperimentalSerializationApi::class)

package com.music.innertube.models

import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_ALBUM
import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_ARTIST
import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_AUDIOBOOK
import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_LIBRARY_ARTIST
import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_PLAYLIST
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

private val RESPONSIVE_THUMB_VIDEO_ID_REGEX = Regex("""/(?:vi|vi_webp)/([A-Za-z0-9_-]{11})/""")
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
 * Typical list item
 * Used in [MusicCarouselShelfRenderer], [MusicShelfRenderer]
 * Appears in quick picks, search results, table items, etc.
 */
@Serializable
data class MusicResponsiveListItemRenderer(
    val badges: List<Badges>? = null,
    val fixedColumns: List<FlexColumn>? = null,
    val flexColumns: List<FlexColumn>,
    val thumbnail: ThumbnailRenderer? = null,
    val menu: Menu? = null,
    val playlistItemData: PlaylistItemData? = null,
    val overlay: Overlay? = null,
    val navigationEndpoint: NavigationEndpoint? = null,
    val musicItemRendererDisplayPolicy: String? = null,
) {
    val isPremiumOnly: Boolean
        get() = musicItemRendererDisplayPolicy?.contains("GREY_OUT", ignoreCase = true) == true ||
            musicItemRendererDisplayPolicy?.contains("UNPLAYABLE", ignoreCase = true) == true ||
            badges?.any { badge ->
                val icon = badge.musicInlineBadgeRenderer?.icon?.iconType?.uppercase() ?: ""
                icon.contains("PREMIUM") || icon.contains("UPSELL") || icon.contains("LOCK") || icon.contains("MONETIZATION") || icon.contains("MUSIC_PLUS")
            } == true ||
            flexColumns.any { col ->
                col.musicResponsiveListItemFlexColumnRenderer.text?.runs?.any {
                    it.text.contains("YouTube Music Premium", ignoreCase = true) ||
                        it.text.contains("Premium-only", ignoreCase = true)
                } == true
            } ||
            (isSong && videoId == null)

    val isSong: Boolean
        get() = !isPlaylist && !isAlbum && !isArtist && (
            navigationEndpoint == null ||
            navigationEndpoint.watchEndpoint != null ||
            navigationEndpoint.watchPlaylistEndpoint != null ||
            videoId != null ||
            flexColumns.firstOrNull()?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.firstOrNull() != null
        )
    val isPlaylist: Boolean
        get() = navigationEndpoint?.browseEndpoint?.browseEndpointContextSupportedConfigs?.browseEndpointContextMusicConfig?.pageType == MUSIC_PAGE_TYPE_PLAYLIST
    val isAlbum: Boolean
        get() = navigationEndpoint?.browseEndpoint?.browseEndpointContextSupportedConfigs?.browseEndpointContextMusicConfig?.pageType == MUSIC_PAGE_TYPE_ALBUM ||
                navigationEndpoint?.browseEndpoint?.browseEndpointContextSupportedConfigs?.browseEndpointContextMusicConfig?.pageType == MUSIC_PAGE_TYPE_AUDIOBOOK
    val isArtist: Boolean
        get() = navigationEndpoint?.browseEndpoint?.browseEndpointContextSupportedConfigs?.browseEndpointContextMusicConfig?.pageType == MUSIC_PAGE_TYPE_ARTIST
                || navigationEndpoint?.browseEndpoint?.browseEndpointContextSupportedConfigs?.browseEndpointContextMusicConfig?.pageType == MUSIC_PAGE_TYPE_LIBRARY_ARTIST

    val musicVideoType: String?
        get() =
            overlay
                ?.musicItemThumbnailOverlayRenderer
                ?.content
                ?.musicPlayButtonRenderer
                ?.playNavigationEndpoint
                ?.musicVideoType
                ?: navigationEndpoint?.musicVideoType

    val videoId: String?
        get() = playlistItemData?.videoId
            ?: navigationEndpoint?.watchEndpoint?.videoId
            ?: overlay?.musicItemThumbnailOverlayRenderer?.content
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
            ?: flexColumns.firstNotNullOfOrNull { col ->
                col.musicResponsiveListItemFlexColumnRenderer.text?.runs?.firstNotNullOfOrNull { run ->
                    run.navigationEndpoint?.watchEndpoint?.videoId
                        ?: run.navigationEndpoint?.shareEntityEndpoint?.serializedShareEntity?.let(::extractVideoIdFromSerialized)
                        ?: run.navigationEndpoint?.urlEndpoint?.url?.let { u -> URL_VIDEO_ID_REGEX.find(u)?.groupValues?.getOrNull(1) }
                }
            }
            ?: thumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
                ?.let { RESPONSIVE_THUMB_VIDEO_ID_REGEX.find(it)?.groupValues?.getOrNull(1) }

    fun resolvedOrSyntheticId(title: String, artistHint: String = "", variantHint: String = ""): String {
        val vid = videoId
        if (!vid.isNullOrBlank()) return vid
        return generateSyntheticId(title, artistHint, variantHint)
    }

    companion object {
        fun generateSyntheticId(title: String, artistHint: String = "", variantHint: String = ""): String {
            val base = "$title|$artistHint".trim().lowercase()
            val clean = if (variantHint.isBlank()) base else "$base|${variantHint.trim().lowercase()}"
            val hash = try {
                val md = java.security.MessageDigest.getInstance("SHA-1")
                md.digest(clean.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }.take(11)
            } catch (_: Exception) {
                clean.hashCode().toString().replace("-", "").padEnd(11, '0').take(11)
            }
            return "ytp_$hash"
        }
    }

    @Serializable
    data class FlexColumn(
        @JsonNames("musicResponsiveListItemFixedColumnRenderer")
        val musicResponsiveListItemFlexColumnRenderer: MusicResponsiveListItemFlexColumnRenderer,
    ) {
        @Serializable
        data class MusicResponsiveListItemFlexColumnRenderer(
            val text: Runs? = null,
        )
    }

    @Serializable
    data class PlaylistItemData(
        val playlistSetVideoId: String? = null,
        val videoId: String? = null,
    )

    @Serializable
    data class Overlay(
        val musicItemThumbnailOverlayRenderer: MusicItemThumbnailOverlayRenderer? = null,
    ) {
        @Serializable
        data class MusicItemThumbnailOverlayRenderer(
            val content: Content? = null,
        ) {
            @Serializable
            data class Content(
                val musicPlayButtonRenderer: MusicPlayButtonRenderer? = null,
            ) {
                @Serializable
                data class MusicPlayButtonRenderer(
                    val playNavigationEndpoint: NavigationEndpoint? = null,
                )
            }
        }
    }
}
