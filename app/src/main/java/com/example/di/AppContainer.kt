package com.example.di

import android.content.Context
import android.webkit.CookieManager
import com.example.data.Repository
import com.example.dvr.DvrStorageManager
import com.example.player.YouTubeStreamResolver

/**
 * Application-scoped dependency container (manual DI).
 *
 * Lifecycle boundary:
 * - Application-scoped (held here, zero Activity/View references):
 *   [repository], [dvrStorageManager], [youtubeResolver].
 * - Activity/View-scoped (created in MainActivity.onCreate and released in onDestroy):
 *   DualEngineManager, StreamRecorder, LocalWebServer.
 */
class AppContainer(applicationContext: Context) {

    private val appContext: Context = applicationContext.applicationContext ?: applicationContext

    val repository: Repository by lazy {
        Repository.getInstance(appContext)
    }

    val dvrStorageManager: DvrStorageManager by lazy {
        DvrStorageManager(appContext)
    }

    val youtubeResolver: YouTubeStreamResolver by lazy {
        YouTubeStreamResolver(
            cookieProvider = { url ->
                runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
            }
        )
    }
}
