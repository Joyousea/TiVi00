package com.example.player

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.ConnectionPool
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * SmartTube/NewPipe-backed YouTube stream & playlist extractor powered by NewPipeExtractor.
 * Performs full JS signatureCipher + n-parameter deobfuscation so VODs and author playlists
 * play natively in ExoPlayer without falling back to fragile CSS-injected WebViews.
 */
object NewPipeYouTubeExtractor {
    private const val EXTRACT_TIMEOUT_MS = 9_000L
    private const val PLAYLIST_TIMEOUT_MS = 10_000L
    private const val DEFAULT_DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val initialized = AtomicBoolean(false)

    data class ExtractedStreams(
        val hlsManifestUrl: String? = null,
        val dashManifestUrl: String? = null,
        val progressiveUrl: String? = null,
        val adaptiveVideoUrl: String? = null,
        val adaptiveAudioUrl: String? = null,
        val adaptiveVideoHeight: Int = 0,
        val fallbackProgressiveUrl: String? = null,
        val isLive: Boolean = false,
        val clientLabel: String = "NewPipe"
    ) {
        fun hasPlayableStream(): Boolean =
            !hlsManifestUrl.isNullOrBlank() ||
                !dashManifestUrl.isNullOrBlank() ||
                !progressiveUrl.isNullOrBlank() ||
                (!adaptiveVideoUrl.isNullOrBlank() && !adaptiveAudioUrl.isNullOrBlank()) ||
                !fallbackProgressiveUrl.isNullOrBlank()
    }

    private val sharedClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .writeTimeout(4, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun ensureInitialized(httpClient: OkHttpClient? = null) {
        if (initialized.compareAndSet(false, true)) {
            runCatching {
                NewPipe.init(
                    OkHttpNewPipeDownloader(httpClient ?: sharedClient),
                    Localization("zh", "TW"),
                    ContentCountry("TW")
                )
            }.onFailure {
                initialized.set(false)
            }
        }
    }

    suspend fun extractStreams(
        videoUrl: String,
        maxHeight: Int = 720,
        preferLive: Boolean = false,
        httpClient: OkHttpClient? = null
    ): ExtractedStreams? = withContext(Dispatchers.IO) {
        withTimeoutOrNull(EXTRACT_TIMEOUT_MS) {
            runCatching {
                ensureInitialized(httpClient)
                val info = StreamInfo.getInfo(ServiceList.YouTube, videoUrl)
                val isLive = preferLive ||
                    info.streamType == StreamType.LIVE_STREAM ||
                    info.streamType == StreamType.AUDIO_LIVE_STREAM
                val capHeight = maxHeight.coerceIn(360, 1080)

                val hls = info.hlsUrl?.trim()?.takeIf { isHttpUrl(it) }
                val dash = info.dashMpdUrl?.trim()?.takeIf { isHttpUrl(it) }

                if (isLive) {
                    if (hls != null || dash != null) {
                        return@runCatching ExtractedStreams(
                            hlsManifestUrl = hls,
                            dashManifestUrl = dash,
                            isLive = true
                        )
                    }
                    return@runCatching null
                }

                // VOD / author playlist: choose best progressive >=480p, else adaptive H.264/VP9 + AAC/Opus,
                // else DASH/HLS manifest, else 360p progressive fallback.
                val muxed = info.videoStreams.filter { it.isUrl && isHttpUrl(it.content) }
                val bestHighMuxed = pickBestVideoStream(
                    streams = muxed.filter { parseHeight(it) in 480..capHeight },
                    capHeight = capHeight
                )
                val bestAnyMuxed = bestHighMuxed ?: pickBestVideoStream(
                    streams = muxed,
                    capHeight = capHeight
                )

                val videoOnly = info.videoOnlyStreams.filter { it.isUrl && isHttpUrl(it.content) }
                val audioOnly = info.audioStreams.filter { it.isUrl && isHttpUrl(it.content) }
                val bestAdaptiveVideo = pickBestVideoStream(videoOnly, capHeight)
                val bestAdaptiveAudio = pickBestAudioStream(audioOnly)

                val bestAdaptiveHeight = bestAdaptiveVideo?.let { parseHeight(it) } ?: 0
                val useAdaptive = bestAdaptiveVideo != null &&
                    bestAdaptiveAudio != null &&
                    bestAdaptiveHeight >= (bestHighMuxed?.let { parseHeight(it) } ?: 0) &&
                    (bestAdaptiveHeight > 360 || bestAnyMuxed == null)

                when {
                    useAdaptive -> ExtractedStreams(
                        hlsManifestUrl = null,
                        dashManifestUrl = dash,
                        adaptiveVideoUrl = bestAdaptiveVideo.content,
                        adaptiveAudioUrl = bestAdaptiveAudio.content,
                        adaptiveVideoHeight = bestAdaptiveHeight,
                        fallbackProgressiveUrl = bestAnyMuxed?.content ?: hls,
                        isLive = false
                    )
                    bestHighMuxed != null -> ExtractedStreams(
                        progressiveUrl = bestHighMuxed.content,
                        dashManifestUrl = dash,
                        isLive = false
                    )
                    dash != null -> ExtractedStreams(
                        dashManifestUrl = dash,
                        fallbackProgressiveUrl = bestAnyMuxed?.content ?: hls,
                        isLive = false
                    )
                    hls != null -> ExtractedStreams(
                        hlsManifestUrl = hls,
                        fallbackProgressiveUrl = bestAnyMuxed?.content,
                        isLive = false
                    )
                    bestAnyMuxed != null -> ExtractedStreams(
                        fallbackProgressiveUrl = bestAnyMuxed.content,
                        isLive = false
                    )
                    else -> null
                }
            }.getOrNull()
        }
    }

    suspend fun extractVideoList(
        rawUrl: String,
        maxItems: Int = 40,
        httpClient: OkHttpClient? = null
    ): YouTubeStreamResolver.YouTubePlaylistInfo? = withContext(Dispatchers.IO) {
        withTimeoutOrNull(PLAYLIST_TIMEOUT_MS) {
            runCatching {
                ensureInitialized(httpClient)
                val normalized = YouTubeStreamResolver.normalizeYouTubeUrl(rawUrl)
                val lower = normalized.lowercase(Locale.ROOT)
                val isPlaylist = lower.contains("list=") || lower.contains("/playlist")
                if (isPlaylist) {
                    val info = PlaylistInfo.getInfo(ServiceList.YouTube, normalized)
                    val items = info.relatedItems
                        .filterIsInstance<StreamInfoItem>()
                        .take(maxItems)
                        .mapNotNull { mapStreamItem(it) }
                    if (items.isEmpty()) return@runCatching null
                    return@runCatching YouTubeStreamResolver.YouTubePlaylistInfo(
                        title = info.name?.ifBlank { null } ?: "YouTube 播放列表",
                        sourceUrl = normalized,
                        videos = items
                    )
                }

                val channelUrl = normalized.substringBefore('?').substringBefore('#')
                    .replace(Regex("""/(?:videos|streams|live|shorts|playlists)/?$""", RegexOption.IGNORE_CASE), "")
                val channelInfo = ChannelInfo.getInfo(ServiceList.YouTube, channelUrl)
                val preferLive = lower.endsWith("/streams") || lower.endsWith("/live")
                val preferredTab = if (preferLive) ChannelTabs.LIVESTREAMS else ChannelTabs.VIDEOS
                val tabHandler = channelInfo.tabs.firstOrNull { it.contentFilters.contains(preferredTab) }
                    ?: channelInfo.tabs.firstOrNull { it.contentFilters.contains(ChannelTabs.VIDEOS) }
                    ?: channelInfo.tabs.firstOrNull()
                    ?: return@runCatching null
                val tabInfo = ChannelTabInfo.getInfo(ServiceList.YouTube, tabHandler)
                val items = tabInfo.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .take(maxItems)
                    .mapNotNull { mapStreamItem(it) }
                if (items.isEmpty()) return@runCatching null
                YouTubeStreamResolver.YouTubePlaylistInfo(
                    title = channelInfo.name?.ifBlank { null } ?: YouTubeStreamResolver.deriveFallbackTitle(normalized),
                    sourceUrl = normalized,
                    videos = items
                )
            }.getOrNull()
        }
    }

    private fun mapStreamItem(item: StreamInfoItem): YouTubeStreamResolver.YouTubeVideoItem? {
        val url = item.url ?: return null
        val id = YouTubeStreamResolver.extractDirectVideoId(url) ?: return null
        val isLive = item.streamType == StreamType.LIVE_STREAM ||
            item.streamType == StreamType.AUDIO_LIVE_STREAM
        val dur = if (!isLive && item.duration > 0) formatDuration(item.duration) else ""
        val meta = item.textualUploadDate.orEmpty()
        return YouTubeStreamResolver.YouTubeVideoItem(
            videoId = id,
            title = item.name?.trim().orEmpty().ifBlank { id },
            durationText = dur,
            metaText = meta,
            isLive = isLive
        )
    }

    private fun formatDuration(totalSec: Long): String {
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%d:%02d", m, s)
    }

    private fun pickBestVideoStream(streams: List<VideoStream>, capHeight: Int): VideoStream? {
        if (streams.isEmpty()) return null
        val withinCap = streams.filter { parseHeight(it) in 1..capHeight }
        val pool = if (withinCap.isNotEmpty()) withinCap else streams
        return pool.maxWithOrNull(
            compareBy<VideoStream> { parseHeight(it) }
                .thenBy { videoCodecRank(it) }
                .thenBy { it.bitrate }
        )
    }

    private fun pickBestAudioStream(streams: List<AudioStream>): AudioStream? {
        if (streams.isEmpty()) return null
        return streams.maxWithOrNull(
            compareBy<AudioStream> { audioCodecRank(it) }
                .thenBy { if (it.averageBitrate in 1..192) it.averageBitrate else 0 }
        )
    }

    private fun videoCodecRank(stream: VideoStream): Int {
        val mime = stream.format?.mimeType.orEmpty().lowercase(Locale.ROOT)
        val codec = stream.codec.orEmpty().lowercase(Locale.ROOT)
        return when {
            mime.contains("mp4") || codec.contains("avc1") || codec.contains("h264") -> 3
            mime.contains("webm") || codec.contains("vp9") || codec.contains("vp09") -> 2
            codec.contains("av01") -> 1
            else -> 0
        }
    }

    private fun audioCodecRank(stream: AudioStream): Int {
        val mime = stream.format?.mimeType.orEmpty().lowercase(Locale.ROOT)
        return when {
            mime.contains("mp4") || mime.contains("m4a") || mime.contains("mp4a") -> 2
            mime.contains("webm") || mime.contains("opus") -> 1
            else -> 0
        }
    }

    private fun parseHeight(stream: VideoStream): Int {
        if (stream.height > 0) return stream.height
        val res = stream.resolution.orEmpty()
        return Regex("""(\d{3,4})p""", RegexOption.IGNORE_CASE).find(res)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    }

    private fun isHttpUrl(url: String): Boolean =
        url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)

    private class OkHttpNewPipeDownloader(
        private val client: OkHttpClient
    ) : Downloader() {
        override fun execute(request: Request): Response {
            val httpMethod = request.httpMethod()
            val url = request.url()
            val headers = request.headers()
            val dataToSend = request.dataToSend()

            val body = dataToSend?.toRequestBody(
                headers["Content-Type"]?.firstOrNull()?.toMediaTypeOrNull()
            )
            val reqBuilder = okhttp3.Request.Builder()
                .method(httpMethod, if (httpMethod == "POST" || httpMethod == "PUT") {
                    body ?: ByteArray(0).toRequestBody(null)
                } else {
                    null
                })
                .url(url)
                .header("User-Agent", DEFAULT_DESKTOP_UA)

            for ((headerName, headerValues) in headers) {
                if (headerName.equals("User-Agent", ignoreCase = true)) {
                    headerValues.firstOrNull()?.let { reqBuilder.header("User-Agent", it) }
                } else if (headerValues.size > 1) {
                    reqBuilder.removeHeader(headerName)
                    headerValues.forEach { reqBuilder.addHeader(headerName, it) }
                } else if (headerValues.size == 1) {
                    reqBuilder.header(headerName, headerValues[0])
                }
            }

            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.code == 429) {
                    throw ReCaptchaException("reCaptcha Challenge requested", url)
                }
                val responseBody = resp.body?.string()
                val latestUrl = resp.request.url.toString()
                return Response(
                    resp.code,
                    resp.message,
                    toMultimap(resp.headers),
                    responseBody,
                    latestUrl
                )
            }
        }

        private fun toMultimap(headers: Headers): Map<String, List<String>> = headers.toMultimap()
    }
}
