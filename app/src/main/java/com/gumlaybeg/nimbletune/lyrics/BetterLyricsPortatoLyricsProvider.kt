package com.gumlaybeg.nimbletune.lyrics

import android.content.Context
import com.gumlaybeg.nimbletune.constants.EnableBetterLyricsPortatoKey
import com.gumlaybeg.nimbletune.lyrics.betterlyrics.BetterLyrics
import com.gumlaybeg.nimbletune.utils.dataStore
import com.gumlaybeg.nimbletune.utils.get

object BetterLyricsPortatoLyricsProvider : LyricsProvider {
    override val name = "BetterLyricsPortato"

    override fun isEnabled(context: Context): Boolean =
        context.dataStore[EnableBetterLyricsPortatoKey] ?: true

    override suspend fun getLyrics(
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
    ): Result<String> = BetterLyrics.getPortatoLyrics(title, artist, duration, album)

    override suspend fun getAllLyrics(
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
        callback: (String) -> Unit,
    ) {
        BetterLyrics.getAllPortatoLyrics(title, artist, duration, album, callback)
    }
}
