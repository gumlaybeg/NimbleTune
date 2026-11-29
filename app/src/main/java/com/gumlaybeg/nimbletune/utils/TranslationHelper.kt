package com.gumlaybeg.nimbletune.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object TranslationHelper {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun normalizeTargetLanguage(langCode: String): String {
        val lower = langCode.trim().lowercase()
        return when {
            lower.startsWith("zh-cn") || lower.startsWith("zh-hans") || lower == "zh" -> "zh-CN"
            lower.startsWith("zh-tw") || lower.startsWith("zh-hk") || lower.startsWith("zh-hant") -> "zh-TW"
            lower == "iw" -> "he"
            lower.contains("-") -> lower.substringBefore("-")
            else -> lower.ifBlank { "en" }
        }
    }

    suspend fun translate(text: String, targetLang: String): String? = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext text
        runCatching {
            val encodedText = URLEncoder.encode(text, "UTF-8")
            val tl = normalizeTargetLanguage(targetLang)
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$tl&dt=t&q=$encodedText"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string() ?: return@runCatching null
                val rootArray = JSONArray(body)
                val sentences = rootArray.optJSONArray(0) ?: return@runCatching null
                buildString {
                    for (i in 0 until sentences.length()) {
                        val segment = sentences.optJSONArray(i)?.optString(0)
                        if (!segment.isNullOrEmpty()) append(segment)
                    }
                }.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }
}