package com.example.player

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

/**
 * Official YouTube IFrame Player Core controller backed by android-youtube-player.
 * Replaces fragile CSS-hijacked WebView playback for VODs, author playlists, and embeddable live streams
 * with clean hardware-synced audio + video and real player state/error callbacks.
 */
class YouTubeCorePlayerController(
    context: Context,
    private val playerView: YouTubePlayerView,
    private val callbacks: Callbacks
) {
    interface Callbacks {
        fun onFirstFrameRendered(sessionId: Long)
        fun onStreamError(sessionId: Long, reason: String)
        fun onLoadingStateChanged(sessionId: Long, isLoading: Boolean)
    }

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile private var activeSessionId: Long = 0L
    @Volatile private var isInitialized: Boolean = false
    @Volatile private var isInitializing: Boolean = false
    @Volatile private var activeVideoId: String? = null
    @Volatile private var pendingVideoId: String? = null
    @Volatile private var firstFrameNotified: Boolean = false
    @Volatile private var isMutedState: Boolean = false
    @Volatile private var isPausedState: Boolean = false
    @Volatile private var mutedKickAttempted: Boolean = false
    @Volatile private var isReleased: Boolean = false
    private var youTubePlayer: YouTubePlayer? = null
    private var startupWatchdog: Runnable? = null
    private var autoplayKickRunnable: Runnable? = null

    init {
        playerView.enableAutomaticInitialization = false
        playerView.visibility = View.GONE
    }

    fun play(sessionId: Long, videoId: String) {
        if (isReleased) return
        val cleanId = videoId.trim()
        if (cleanId.isBlank()) {
            callbacks.onStreamError(sessionId, "无效的 YouTube 视频 ID")
            return
        }
        runOnMain {
            activeSessionId = sessionId
            activeVideoId = cleanId
            firstFrameNotified = false
            isPausedState = false
            mutedKickAttempted = false
            playerView.alpha = 1f
            playerView.visibility = View.VISIBLE
            playerView.requestLayout()
            callbacks.onLoadingStateChanged(sessionId, true)
            scheduleStartupWatchdog(sessionId)
            scheduleAutoplayKick(sessionId, cleanId)

            val readyPlayer = youTubePlayer
            if (isInitialized && readyPlayer != null) {
                if (isMutedState) readyPlayer.mute() else readyPlayer.unMute()
                readyPlayer.loadVideo(cleanId, 0f)
                return@runOnMain
            }

            pendingVideoId = cleanId
            if (isInitializing) return@runOnMain
            isInitializing = true
            runCatching {
                val options = IFramePlayerOptions.Builder(appContext)
                    .controls(0)
                    .rel(0)
                    .autoplay(1)
                    .ivLoadPolicy(3)
                    .ccLoadPolicy(0)
                    .origin("https://www.youtube.com")
                    .build()
                playerView.initialize(object : AbstractYouTubePlayerListener() {
                    override fun onReady(player: YouTubePlayer) {
                        if (isReleased) return
                        youTubePlayer = player
                        isInitialized = true
                        isInitializing = false
                        if (activeSessionId == 0L) {
                            pendingVideoId = null
                            return
                        }
                        val vid = pendingVideoId ?: activeVideoId ?: return
                        pendingVideoId = null
                        if (isMutedState) player.mute() else player.unMute()
                        player.loadVideo(vid, 0f)
                    }

                    override fun onStateChange(
                        player: YouTubePlayer,
                        state: PlayerConstants.PlayerState
                    ) {
                        if (isReleased) return
                        val sid = activeSessionId
                        if (sid == 0L || activeSessionId != sid) return
                        when (state) {
                            PlayerConstants.PlayerState.PLAYING -> {
                                cancelStartupWatchdog()
                                cancelAutoplayKick()
                                if (!firstFrameNotified) {
                                    firstFrameNotified = true
                                    if (!isMutedState) {
                                        runCatching { player.unMute() }
                                    }
                                    callbacks.onLoadingStateChanged(sid, false)
                                    callbacks.onFirstFrameRendered(sid)
                                }
                            }
                            PlayerConstants.PlayerState.BUFFERING -> {
                                if (!firstFrameNotified) {
                                    callbacks.onLoadingStateChanged(sid, true)
                                }
                            }
                            PlayerConstants.PlayerState.VIDEO_CUED -> {
                                if (!firstFrameNotified && !isPausedState) {
                                    runCatching { player.play() }
                                }
                            }
                            else -> Unit
                        }
                    }

                    override fun onError(
                        player: YouTubePlayer,
                        error: PlayerConstants.PlayerError
                    ) {
                        if (isReleased) return
                        val sid = activeSessionId
                        if (sid == 0L || activeSessionId != sid) return
                        cancelStartupWatchdog()
                        cancelAutoplayKick()
                        callbacks.onLoadingStateChanged(sid, false)
                        val msg = when (error) {
                            PlayerConstants.PlayerError.VIDEO_NOT_PLAYABLE_IN_EMBEDDED_PLAYER ->
                                "YouTube 禁止嵌入播放 (150)"
                            PlayerConstants.PlayerError.VIDEO_NOT_FOUND ->
                                "YouTube 视频不存在或已下架"
                            PlayerConstants.PlayerError.INVALID_PARAMETER_IN_REQUEST ->
                                "YouTube 参数无效"
                            PlayerConstants.PlayerError.REQUEST_MISSING_HTTP_REFERER ->
                                "YouTube 嵌入来源受限 (153)"
                            PlayerConstants.PlayerError.HTML_5_PLAYER ->
                                "YouTube 核心播放器异常"
                            else -> "YouTube 播放器加载失败"
                        }
                        callbacks.onStreamError(sid, msg)
                    }
                }, options)
            }.onFailure { err ->
                isInitializing = false
                cancelStartupWatchdog()
                callbacks.onLoadingStateChanged(sessionId, false)
                callbacks.onStreamError(sessionId, "YouTube 核心初始化失败：${err.message ?: "未知错误"}")
            }
        }
    }

    fun pause() {
        if (isReleased) return
        runOnMain {
            isPausedState = true
            runCatching { youTubePlayer?.pause() }
        }
    }

    fun resume() {
        if (isReleased) return
        runOnMain {
            isPausedState = false
            runCatching { youTubePlayer?.play() }
        }
    }

    fun setMuted(muted: Boolean) {
        isMutedState = muted
        if (isReleased) return
        runOnMain {
            runCatching {
                if (muted) youTubePlayer?.mute() else youTubePlayer?.unMute()
            }
        }
    }

    fun stopAndHide() {
        if (isReleased) return
        runOnMain {
            cancelStartupWatchdog()
            cancelAutoplayKick()
            activeSessionId = 0L
            pendingVideoId = null
            firstFrameNotified = false
            mutedKickAttempted = false
            runCatching { youTubePlayer?.pause() }
            playerView.visibility = View.GONE
        }
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        activeSessionId = 0L
        pendingVideoId = null
        cancelStartupWatchdog()
        cancelAutoplayKick()
        mainHandler.removeCallbacksAndMessages(null)
        val cleanup = {
            youTubePlayer = null
            isInitialized = false
            isInitializing = false
            runCatching { playerView.release() }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) cleanup() else mainHandler.post { cleanup() }
    }

    private fun scheduleAutoplayKick(sessionId: Long, videoId: String) {
        cancelAutoplayKick()
        if (isReleased) return
        val task = Runnable {
            if (isReleased || activeSessionId != sessionId || firstFrameNotified || isPausedState || mutedKickAttempted) return@Runnable
            val p = youTubePlayer ?: return@Runnable
            mutedKickAttempted = true
            runCatching {
                p.mute()
                p.play()
                p.loadVideo(videoId, 0f)
            }
        }
        autoplayKickRunnable = task
        mainHandler.postDelayed(task, AUTOPLAY_KICK_MS)
    }

    private fun cancelAutoplayKick() {
        autoplayKickRunnable?.let { mainHandler.removeCallbacks(it) }
        autoplayKickRunnable = null
    }

    private fun scheduleStartupWatchdog(sessionId: Long) {
        cancelStartupWatchdog()
        if (isReleased) return
        val task = Runnable {
            if (isReleased || activeSessionId != sessionId || firstFrameNotified) return@Runnable
            cancelAutoplayKick()
            callbacks.onLoadingStateChanged(sessionId, false)
            callbacks.onStreamError(sessionId, "YouTube 核心播放器超时")
        }
        startupWatchdog = task
        mainHandler.postDelayed(task, STARTUP_TIMEOUT_MS)
    }

    private fun cancelStartupWatchdog() {
        startupWatchdog?.let { mainHandler.removeCallbacks(it) }
        startupWatchdog = null
    }

    private fun runOnMain(action: () -> Unit) {
        if (isReleased) return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            if (!isReleased) action()
        } else {
            mainHandler.post { if (!isReleased) action() }
        }
    }

    companion object {
        private const val AUTOPLAY_KICK_MS = 2_800L
        private const val STARTUP_TIMEOUT_MS = 7_500L
    }
}
