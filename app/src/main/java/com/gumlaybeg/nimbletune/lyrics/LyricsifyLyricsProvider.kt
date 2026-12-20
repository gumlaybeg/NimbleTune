package com.gumlaybeg.nimbletune.lyrics

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.gumlaybeg.nimbletune.constants.EnableLyricsifyKey
import com.gumlaybeg.nimbletune.constants.LyricsifySessionKey
import com.gumlaybeg.nimbletune.lyrics.lyricsify.CloudflareVerificationRequiredException
import com.gumlaybeg.nimbletune.lyrics.lyricsify.Lyricsify
import com.gumlaybeg.nimbletune.utils.dataStore
import com.gumlaybeg.nimbletune.utils.get
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class LyricsifySession(
    val cookie: String = "",
    val userAgent: String = "",
    val expired: Boolean = false,
)

object LyricsifyLyricsProvider : LyricsProvider {
    override val name = "Lyricsify"

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var appContext: Context? = null

    fun parseSession(raw: String): LyricsifySession =
        if (raw.isBlank()) {
            LyricsifySession()
        } else {
            runCatching { json.decodeFromString<LyricsifySession>(raw) }.getOrDefault(LyricsifySession())
        }

    fun encodeSession(session: LyricsifySession): String = json.encodeToString(session)

    override fun isEnabled(context: Context): Boolean {
        appContext = context.applicationContext
        return context.dataStore[EnableLyricsifyKey] ?: false
    }

    override suspend fun getLyrics(
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
    ): Result<String> {
        val ctx = appContext
        val session = parseSession(ctx?.dataStore?.get(LyricsifySessionKey).orEmpty())

        val result = Lyricsify.getLyrics(
            title = title,
            artist = artist,
            duration = duration,
            cookie = session.cookie.takeIf { it.isNotBlank() },
            userAgent = session.userAgent.takeIf { it.isNotBlank() },
        ).onFailure { if (it is CancellationException) throw it }

        if (ctx != null) {
            result.onFailure { error ->
                if (error is CloudflareVerificationRequiredException && !session.expired) {
                    ctx.dataStore.edit { prefs ->
                        prefs[LyricsifySessionKey] = encodeSession(session.copy(expired = true))
                    }
                }
            }.onSuccess {
                if (session.expired) {
                    ctx.dataStore.edit { prefs ->
                        prefs[LyricsifySessionKey] = encodeSession(session.copy(expired = false))
                    }
                }
            }
        }

        return result
    }

    override suspend fun getAllLyrics(
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
        callback: (String) -> Unit,
    ) {
        val ctx = appContext
        val session = parseSession(ctx?.dataStore?.get(LyricsifySessionKey).orEmpty())
        var gotAny = false

        val result = Lyricsify.getAllLyrics(
            title = title,
            artist = artist,
            duration = duration,
            cookie = session.cookie.takeIf { it.isNotBlank() },
            userAgent = session.userAgent.takeIf { it.isNotBlank() },
        ) { lyrics ->
            gotAny = true
            callback(lyrics)
        }.onFailure { if (it is CancellationException) throw it }

        if (ctx != null) {
            result.onFailure { error ->
                if (error is CloudflareVerificationRequiredException && !session.expired) {
                    ctx.dataStore.edit { prefs ->
                        prefs[LyricsifySessionKey] = encodeSession(session.copy(expired = true))
                    }
                }
            }.onSuccess {
                if (gotAny && session.expired) {
                    ctx.dataStore.edit { prefs ->
                        prefs[LyricsifySessionKey] = encodeSession(session.copy(expired = false))
                    }
                }
            }
        }
    }
}
