/*
 * Copyright (C) 2026  Shubham Gorai
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.shub39.rush.shared.logic.network

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import com.shub39.rush.shared.core.Result
import com.shub39.rush.shared.core.RushLogger
import com.shub39.rush.shared.core.SourceError
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.koin.core.annotation.Single

/**
 * Loads the song page in an offscreen [WebView] and reads the lyrics out of the finished DOM, so
 * the site's browser check runs in a real browser engine on the user's own connection.
 */
@Single
actual class GeniusPageFetcher(private val context: Context) {
    private val mutex = Mutex()

    actual suspend fun fetchLyrics(url: String): Result<String, SourceError> =
        mutex.withLock { withContext(Dispatchers.Main) { load(url) } }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun load(url: String): Result<String, SourceError> {
        val webView = WebView(context.applicationContext)
        try {
            webView.settings.javaScriptEnabled = true
            webView.settings.domStorageEnabled = true
            webView.webViewClient = WebViewClient()
            webView.measure(
                View.MeasureSpec.makeMeasureSpec(VIEW_WIDTH, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(VIEW_HEIGHT, View.MeasureSpec.EXACTLY),
            )
            webView.layout(0, 0, VIEW_WIDTH, VIEW_HEIGHT)
            webView.loadUrl(url)

            var lastState = "loading"
            val lyrics =
                withTimeoutOrNull(TIMEOUT_MS) {
                    var found: String? = null
                    while (found == null) {
                        delay(POLL_MS)
                        val page = webView.readPage()
                        lastState = page?.get("state")?.jsonPrimitive?.contentOrNull ?: lastState
                        found =
                            when (lastState) {
                                "lyrics" -> page?.get("text")?.jsonPrimitive?.contentOrNull
                                "instrumental" -> GeniusLyricsFormatter.INSTRUMENTAL
                                else -> null
                            }
                    }
                    found
                }

            val formatted = lyrics?.let(GeniusLyricsFormatter::format)
            if (formatted.isNullOrBlank()) {
                RushLogger.e(TAG, "No lyrics from page, last state: $lastState")
                return Result.Error(
                    SourceError.Network.REQUEST_FAILED,
                    "Genius page did not load lyrics, last state: $lastState",
                )
            }
            return Result.Success(formatted)
        } finally {
            webView.stopLoading()
            webView.destroy()
        }
    }

    private suspend fun WebView.readPage(): JsonObject? =
        suspendCancellableCoroutine { continuation ->
            evaluateJavascript(READ_PAGE_SCRIPT) { value ->
                val page = runCatching { Json.parseToJsonElement(value).jsonObject }.getOrNull()
                continuation.resume(page)
            }
        }

    private companion object {
        const val TAG = "GeniusPageFetcher"
        const val TIMEOUT_MS = 30_000L
        const val POLL_MS = 500L
        const val VIEW_WIDTH = 1080
        const val VIEW_HEIGHT = 1920

        val READ_PAGE_SCRIPT =
            """
            (function() {
              var containers = document.querySelectorAll('[data-lyrics-container="true"]');
              if (containers.length > 0) {
                var parts = [];
                containers.forEach(function(container) {
                  var copy = container.cloneNode(true);
                  copy.querySelectorAll('[data-exclude-from-selection="true"]')
                    .forEach(function(node) { node.remove(); });
                  copy.querySelectorAll('br')
                    .forEach(function(node) { node.replaceWith('\n'); });
                  parts.push(copy.textContent);
                });
                return { state: 'lyrics', text: parts.join('\n') };
              }
              var placeholder = document.querySelector('[class*="LyricsPlaceholder"]');
              if (placeholder && /instrumental/i.test(placeholder.textContent)) {
                return { state: 'instrumental' };
              }
              if (placeholder) return { state: 'no_lyrics' };
              if (/just a moment|attention required/i.test(document.title)) {
                return { state: 'browser_check' };
              }
              return { state: 'loading' };
            })();
            """
                .trimIndent()
    }
}
