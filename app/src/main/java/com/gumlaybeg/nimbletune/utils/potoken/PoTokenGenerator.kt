/*
 * Copyright (C) 2025-2026 NimbleTune Project
 *
 * SPDX-License-Identifier: GPL-3.0
 */
package com.gumlaybeg.nimbletune.utils.potoken

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import android.webkit.CookieManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import timber.log.Timber

class PoTokenGenerator(context: Context) {
    private val TAG = "PoTokenGenerator"
    private val applicationContext = context.applicationContext

    private val webViewSupported by lazy { runCatching { CookieManager.getInstance() }.isSuccess }
    private var webViewBadImpl = false

    @Volatile
    private var lastFailureElapsedMs = 0L
    @Volatile
    private var consecutiveFailures = 0

    private val webPoTokenGenLock = Mutex()
    private var webPoTokenSessionId: String? = null
    private var webPoTokenStreamingPot: String? = null
    private var webPoTokenGenerator: PoTokenWebView? = null

    private fun currentCooldownMs(): Long = when {
        consecutiveFailures <= 1 -> 5 * 60_000L
        consecutiveFailures == 2 -> 15 * 60_000L
        else -> 30 * 60_000L
    }

    private fun isNetworkConnected(): Boolean {
        val cm = applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun getWebClientPoToken(videoId: String, sessionId: String): PoTokenResult? {
        Timber.tag(TAG).d("WebView state: supported=$webViewSupported, badImpl=$webViewBadImpl")
        if (!webViewSupported || webViewBadImpl) {
            Timber.tag(TAG).d("WebView not available: supported=$webViewSupported, badImpl=$webViewBadImpl")
            return null
        }

        if (!isNetworkConnected()) {
            Timber.tag(TAG).d("Skipping PoToken generation while offline")
            return null
        }

        val failedAt = lastFailureElapsedMs
        val cooldownMs = currentCooldownMs()
        if (failedAt > 0L && (SystemClock.elapsedRealtime() - failedAt) < cooldownMs) {
            Timber.tag(TAG).d("Skipping PoToken generation during cooldown backoff (${cooldownMs / 1000}s)")
            return null
        }

        val startMs = SystemClock.elapsedRealtime()
        return try {
            withTimeout(POTOKEN_TIMEOUT_MS) {
                getWebClientPoToken(videoId, sessionId, forceRecreate = false, deadlineMs = startMs + POTOKEN_TIMEOUT_MS)
            }.also {
                lastFailureElapsedMs = 0L
                consecutiveFailures = 0
            }
        } catch (e: TimeoutCancellationException) {
            consecutiveFailures++
            val nextCooldownSec = currentCooldownMs() / 1000
            Timber.tag(TAG).w("poToken generation timed out after ${POTOKEN_TIMEOUT_MS}ms; backing off ${nextCooldownSec}s (failures=$consecutiveFailures)")
            lastFailureElapsedMs = SystemClock.elapsedRealtime()
            clearGenerator()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: BadWebViewException) {
            Timber.tag(TAG).w("Could not obtain PO token because WebView is unavailable")
            webViewBadImpl = true
            null
        } catch (e: Exception) {
            val isOfflineDns = e.message?.contains("Unable to resolve host", ignoreCase = true) == true ||
                e.message?.contains("UnknownHostException", ignoreCase = true) == true
            if (isOfflineDns) {
                Timber.tag(TAG).d("Skipping PO token while offline (${e::class.simpleName ?: "dns"})")
                lastFailureElapsedMs = SystemClock.elapsedRealtime()
            } else {
                consecutiveFailures++
                val nextCooldownSec = currentCooldownMs() / 1000
                Timber.tag(TAG).w("PO token generation unavailable (${e::class.simpleName ?: "unknown"}: ${e.message}); backing off ${nextCooldownSec}s")
                lastFailureElapsedMs = SystemClock.elapsedRealtime()
                clearGenerator()
            }
            null
        }
    }

    suspend fun close() {
        clearGenerator()
    }

    private suspend fun clearGenerator() {
        webPoTokenGenLock.withLock {
            try {
                withContext(Dispatchers.Main) {
                    webPoTokenGenerator?.close()
                }
            } catch (error: Exception) {
                Timber.tag(TAG).w("PO token WebView cleanup failed type=${error::class.simpleName ?: "unknown"}")
            }
            webPoTokenGenerator = null
            webPoTokenStreamingPot = null
            webPoTokenSessionId = null
        }
    }

    private companion object {
        // sleepy vivo webview botguard can sit there forever, fail fast at 18s and back off hard
        const val POTOKEN_TIMEOUT_MS = 18_000L
        const val MIN_RETRY_BUDGET_MS = 10_000L
    }

    /**
     * @param forceRecreate whether to force the recreation of [webPoTokenGenerator], to be used in
     * case the current [webPoTokenGenerator] threw an error last time
     * [PoTokenWebView.generatePoToken] was called
     */
    private suspend fun getWebClientPoToken(
        videoId: String,
        sessionId: String,
        forceRecreate: Boolean,
        deadlineMs: Long,
    ): PoTokenResult {
        val (poTokenGenerator, streamingPot, hasBeenRecreated) =
            webPoTokenGenLock.withLock {
                val shouldRecreate =
                    forceRecreate || webPoTokenGenerator == null || webPoTokenGenerator!!.isExpired ||
                        webPoTokenGenerator!!.isDead ||
                        webPoTokenSessionId != sessionId

                if (shouldRecreate) {
                    Timber.tag(TAG).d("Creating new PoTokenWebView (forceRecreate=$forceRecreate)")

                    withContext(Dispatchers.Main) {
                        webPoTokenGenerator?.close()
                    }

                    webPoTokenGenerator = null
                    webPoTokenStreamingPot = null
                    webPoTokenSessionId = null

                    val newGenerator = PoTokenWebView.getNewPoTokenGenerator(applicationContext)

                    val newStreamingPot = try {
                        newGenerator.generatePoToken(sessionId)
                    } catch (t: Throwable) {
                        runCatching { newGenerator.close() }
                        throw t
                    }

                    webPoTokenGenerator = newGenerator
                    webPoTokenStreamingPot = newStreamingPot
                    webPoTokenSessionId = sessionId
                    Timber.tag(TAG).d("Streaming PO token generated")
                }

                Triple(webPoTokenGenerator!!, webPoTokenStreamingPot!!, shouldRecreate)
            }

        val playerPot = try {
            poTokenGenerator.generatePoToken(videoId)
        } catch (throwable: Throwable) {
            val remainingMs = deadlineMs - SystemClock.elapsedRealtime()
            if (hasBeenRecreated || remainingMs < MIN_RETRY_BUDGET_MS) {
                // don't spin up a brand new webview with 3 seconds left on the clock like a clown
                throw throwable
            } else {
                Timber.tag(TAG).d("PO-token generation failed (${throwable.message}); recreating WebView with ${remainingMs}ms left")
                return getWebClientPoToken(
                    videoId = videoId,
                    sessionId = sessionId,
                    forceRecreate = true,
                    deadlineMs = deadlineMs,
                )
            }
        }

        Timber.tag(TAG).d("PO token generated successfully")

        return PoTokenResult(
            playerRequestPoToken = streamingPot,
            streamingDataPoToken = playerPot,
        )
    }
}