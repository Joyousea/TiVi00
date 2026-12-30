package com.example.server

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.example.data.Repository
import com.example.data.local.JsonCodec
import com.example.model.Channel
import com.example.model.EngineType
import com.example.model.SourceType
import com.example.model.StreamSource
import com.example.model.UserScript
import com.example.player.YouTubeStreamResolver
import io.ktor.http.ContentDisposition
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.cio.CIOApplicationEngine
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.defaultheaders.DefaultHeaders
import io.ktor.server.plugins.origin
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receiveText
import io.ktor.server.response.header
import io.ktor.server.response.respondText
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.pingPeriod
import io.ktor.server.websocket.timeout
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.IOException
import java.net.BindException
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

/**
 * Modern LAN management & remote-control server powered by Ktor 3.6.3 Embedded Server (CIO engine),
 * WebSockets (/ws) for sub-second bidirectional state sync, and kotlinx.serialization JSON codec.
 * Serves the Vite-bundled single-file Liquid Glass console from assets/web/index.html.
 */
class LocalWebServer(
    private val context: Context,
    private val repository: Repository,
    private val remoteListener: RemoteControlListener,
    port: Int = DEFAULT_PORT
) {

    @Serializable
    data class SourceStatusOption(
        val index: Int,
        val label: String,
        val engine: String,
        val health: String
    )

    @Serializable
    data class PlayerStatusSnapshot(
        val channelId: String = "",
        val channelName: String = "",
        val channelGroup: String = "",
        val channelNumber: Int = 0,
        val totalChannels: Int = 0,
        val favoriteCount: Int = 0,
        val isFavorite: Boolean = false,
        val sourceIndex: Int = 0,
        val sourceTotal: Int = 0,
        val sourceLabel: String = "",
        val sourceHealth: String = "",
        val engineType: String = "",
        val quality: String = "",
        val isPaused: Boolean = false,
        val isMuted: Boolean = false,
        val isRawMode: Boolean = false,
        val volumePercent: Int = 0,
        val brightnessPercent: Int = 50,
        val resizeModeLabel: String = "",
        val decoderLabel: String = "",
        val webRenderLabel: String = "",
        val autoTakeoverLabel: String = "",
        val sleepTimerRemainingMinutes: Int = 0,
        val currentProgram: String = "",
        val nextProgram: String = "",
        val previousChannelId: String = "",
        val previousChannelName: String = "",
        val previousChannelNumber: Int = 0,
        val isRecording: Boolean = false,
        val recordingChannelId: String = "",
        val recordingChannelName: String = "",
        val recordingDurationSec: Long = 0L,
        val recordingBytes: Long = 0L,
        val recordingReconnectCount: Int = 0,
        val recordingFormat: String = "TS",
        val sources: List<SourceStatusOption> = emptyList()
    )

    interface RemoteControlListener {
        fun onRemoteUp()
        fun onRemoteDown()
        fun onRemoteNextSource()
        fun onRemoteToggleRawMode()
        fun onRemoteReload()
        fun onRemotePlayChannel(channelId: String)

        fun getStatusSnapshot(): PlayerStatusSnapshot = PlayerStatusSnapshot()
        fun getSourceHealthLabel(url: String): String = ""
        fun onRemoteTogglePlayPause() = Unit
        fun onRemoteToggleMute() = Unit
        fun onRemoteSetVolume(percent: Int) = Unit
        fun onRemoteSetBrightness(percent: Int) = Unit
        fun onRemoteSelectSource(sourceIndex: Int) = Unit
        fun onRemoteCycleResizeMode() = Unit
        fun onRemoteToggleDecoder() = Unit
        fun onRemoteToggleFavorite(channelId: String): Boolean = false
        fun onRemoteSetSleepTimer(minutes: Int) = Unit
        fun onRemoteResetSourceHealth() = Unit
        fun onRemoteTogglePip() = Unit
        fun onRemoteSyncEpg() = Unit
        fun onActiveClientsChanged(activeCount: Int) = Unit
        fun onRemoteCast(channel: Channel, savedToFavorites: Boolean) = Unit
        fun onRemoteLastChannel() = Unit
        fun onRemoteKey(keyName: String) = Unit
        fun onRemoteToggleDrawer() = Unit
        fun onRemoteOpenSources() = Unit
        fun onRemoteToggleManage() = Unit
        fun onRemoteFavoriteCurrent() = Unit
        fun onRemoteAdjustVolume(deltaStep: Int) = Unit
        fun onRemoteJumpNumber(channelNumber: Int) = Unit
        fun onRemoteToggleRecord() = Unit
        fun onRemoteStartRecord(channelId: String, durationMinutes: Int): Boolean = false
        fun onRemoteStopRecord(): Boolean = false
        fun onRemoteDeleteRecording(recordingId: String): Boolean = false
        fun onRemoteExportRecordingMp4(recordingId: String, replaceOriginal: Boolean): Boolean = false
        fun getDvrSettingsSnapshot(): Map<String, Any> = emptyMap()
        fun onRemoteUpdateDvrSettings(
            format: String?,
            keepOriginal: Boolean?,
            qualityPolicy: String?,
            reconnectPolicy: String?,
            minFreeSpaceMb: Int?
        ): Boolean = false
        fun getRecordingsSnapshot(): List<Map<String, Any>> = emptyList()
    }

    private val appContext = context.applicationContext ?: context
    private val mainHandler = Handler(Looper.getMainLooper())
    private val jsonCodec = JsonCodec.json
    private val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val startedAtElapsedMs = SystemClock.elapsedRealtime()
    private val activeClients = ConcurrentHashMap<String, Long>()
    private val wsSessions = ConcurrentHashMap<String, DefaultWebSocketServerSession>()

    @Volatile
    private var lastReportedClientCount = -1

    @Volatile
    private var engine: EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration>? = null

    @Volatile
    private var pushLoopJob: Job? = null

    @Volatile
    private var cachedIndexHtml: String? = null

    var boundPort: Int = port
        private set

    val listeningPort: Int
        get() = boundPort

    val activeWebSocketCount: Int
        get() = wsSessions.size

    fun start() {
        val ktorServer = embeddedServer(
            factory = CIO,
            host = "0.0.0.0",
            port = boundPort
        ) {
            install(DefaultHeaders) {
                header("X-Content-Type-Options", "nosniff")
                header("Referrer-Policy", "no-referrer")
                header("X-Powered-By", "Ktor-CIO/3.6")
            }

            install(ContentNegotiation) {
                json(jsonCodec)
            }

            install(CORS) {
                allowMethod(HttpMethod.Options)
                allowMethod(HttpMethod.Get)
                allowMethod(HttpMethod.Post)
                allowMethod(HttpMethod.Delete)
                allowHeader(HttpHeaders.ContentType)
                allowHeader(HttpHeaders.Accept)
                allowHost("localhost", schemes = listOf("http", "https"))
                allowHost("127.0.0.1", schemes = listOf("http", "https"))
                allowOrigins { origin -> isTrustedLanOrigin(origin, null) }
            }

            install(WebSockets) {
                pingPeriod = 15.seconds
                timeout = 30.seconds
                maxFrameSize = 256 * 1024L
                masking = false
            }

            install(StatusPages) {
                exception<Throwable> { call, cause ->
                    call.respondJson(
                        HttpStatusCode.InternalServerError,
                        mapOf("ok" to false, "error" to (cause.message ?: "Internal server error"))
                    )
                }
            }

            intercept(ApplicationCallPipeline.Monitoring) {
                val uri = call.request.local.uri.substringBefore('?').trimEnd('/').ifEmpty { "/" }
                recordHttpHeartbeat(call, uri)
            }

            routing {
                // Vite single-file compressed console
                get("/") { serveWebConsole(call) }
                get("/index.html") { serveWebConsole(call) }

                // Bidirectional real-time WebSocket hub
                webSocket("/ws") {
                    val sessionId = "ws_${System.nanoTime()}"
                    wsSessions[sessionId] = this
                    reportActiveClients()
                    try {
                        // Send immediate initial status & metadata snapshot
                        sendSafe(buildWsEnvelope("status", buildStatusPayload()))
                        for (frame in incoming) {
                            when (frame) {
                                is Frame.Text -> handleWsIncomingText(this, frame.readText())
                                is Frame.Close -> break
                                else -> Unit
                            }
                        }
                    } finally {
                        wsSessions.remove(sessionId)
                        reportActiveClients()
                    }
                }

                // REST API (100% compatible with legacy console + extended telemetry)
                get("/api/status") { call.respondJson(HttpStatusCode.OK, buildStatusPayload()) }
                get("/api/channels") { handleGetChannels(call) }
                post("/api/channels") { handlePostChannels(call) }
                delete("/api/channels") { handleDeleteChannel(call) }
                post("/api/favorites") { handlePostFavorites(call) }
                post("/api/import") { handlePostImport(call) }
                post("/api/import/text") { handlePostImportText(call) }
                post("/api/import/url") { handlePostImportUrl(call) }
                get("/api/export/txt") { handleExportTxt(call) }
                get("/api/export/m3u") { handleExportM3u(call) }
                get("/api/export/json") { handleExportJsonBackup(call) }
                post("/api/backup/restore") { handleRestoreJsonBackup(call) }
                get("/api/scripts") { handleGetScripts(call) }
                post("/api/scripts") { handlePostScripts(call) }
                get("/api/subscription") { handleGetSubscription(call) }
                post("/api/subscription/sync") { handlePostSubscriptionSync(call) }
                post("/api/subscription/epg") { handlePostSyncEpg(call) }
                post("/api/system/restore-builtin") { handlePostRestoreBuiltin(call) }
                post("/api/system/reset") { handlePostSystemReset(call) }
                post("/api/cast") { handlePostCast(call) }
                get("/api/recordings") { handleGetRecordings(call) }
                post("/api/record/start") { handlePostRecordStart(call) }
                post("/api/record/stop") { handlePostRecordStop(call) }
                post("/api/record/delete") { handlePostRecordDelete(call) }
                post("/api/record/export-mp4") { handlePostRecordExportMp4(call) }
                get("/api/dvr/settings") { handleGetDvrSettings(call) }
                post("/api/dvr/settings") { handlePostDvrSettings(call) }
                post("/api/remote") { handlePostRemote(call) }

                get("/api/{...}") {
                    call.respondJson(
                        HttpStatusCode.NotFound,
                        mapOf("ok" to false, "error" to "API not found: ${call.request.local.uri}")
                    )
                }
            }
        }

        ktorServer.start(wait = false)
        engine = ktorServer
        startPushLoop()
    }

    fun stop() {
        pushLoopJob?.cancel()
        pushLoopJob = null
        val closingSessions = wsSessions.values.toList()
        wsSessions.clear()
        activeClients.clear()
        reportActiveClientsIfChanged(0)
        runCatching {
            serverScope.launch {
                closingSessions.forEach { s ->
                    runCatching { s.close(CloseReason(CloseReason.Codes.GOING_AWAY, "Server stopping")) }
                }
            }
        }
        runCatching { engine?.stop(gracePeriodMillis = 150, timeoutMillis = 600) }
        engine = null
        serverScope.cancel()
    }

    /** Push instant player/DVR state update to all connected WebSocket clients. */
    fun broadcastStatus() {
        if (wsSessions.isEmpty()) return
        serverScope.launch {
            val payload = buildWsEnvelope("status", buildStatusPayload())
            broadcastText(payload)
        }
    }

    /** Notify connected WebSocket clients to refresh channel list (e.g. after edit/import/sync). */
    fun broadcastEvent(eventType: String, message: String = "") {
        if (wsSessions.isEmpty()) return
        serverScope.launch {
            val envelope = buildJsonObject {
                put("type", eventType)
                put("ts", System.currentTimeMillis())
                if (message.isNotBlank()) put("message", message)
            }.toString()
            broadcastText(envelope)
        }
    }

    private fun startPushLoop() {
        pushLoopJob?.cancel()
        pushLoopJob = serverScope.launch {
            while (isActive) {
                delay(WS_PUSH_INTERVAL_MS)
                if (wsSessions.isNotEmpty()) {
                    val payload = buildWsEnvelope("status", buildStatusPayload())
                    broadcastText(payload)
                }
            }
        }
    }

    private suspend fun broadcastText(text: String) {
        val dead = mutableListOf<String>()
        for ((id, session) in wsSessions.entries) {
            val ok = runCatching {
                session.send(Frame.Text(text))
            }.isSuccess
            if (!ok) dead += id
        }
        if (dead.isNotEmpty()) {
            dead.forEach { wsSessions.remove(it) }
            reportActiveClients()
        }
    }

    private suspend fun DefaultWebSocketServerSession.sendSafe(text: String) {
        runCatching { send(Frame.Text(text)) }
    }

    private suspend fun handleWsIncomingText(session: DefaultWebSocketServerSession, raw: String) {
        val msg = runCatching { jsonCodec.decodeFromString(WsIncomingMessage.serializer(), raw) }.getOrNull()
            ?: run {
                session.sendSafe(buildJsonObject {
                    put("type", "error")
                    put("error", "Invalid WebSocket JSON")
                }.toString())
                return
            }

        when (msg.type.lowercase(Locale.ROOT).trim()) {
            "ping" -> {
                session.sendSafe(buildJsonObject {
                    put("type", "pong")
                    put("clientTs", msg.ts ?: 0L)
                    put("serverTs", System.currentTimeMillis())
                }.toString())
            }
            "get_status" -> {
                session.sendSafe(buildWsEnvelope("status", buildStatusPayload()))
            }
            "command" -> {
                val cmd = (msg.command ?: msg.cmd).orEmpty().trim().uppercase(Locale.ROOT)
                val (ok, err) = executeRemoteCommand(cmd, msg.channelId?.trim().orEmpty(), msg.value)
                session.sendSafe(buildJsonObject {
                    put("type", "ack")
                    put("ok", ok)
                    put("command", cmd)
                    if (!err.isNullOrBlank()) put("error", err)
                }.toString())
                if (ok) {
                    delay(120)
                    broadcastStatus()
                }
            }
            else -> {
                session.sendSafe(buildJsonObject {
                    put("type", "error")
                    put("error", "Unknown WS message type: ${msg.type}")
                }.toString())
            }
        }
    }

    private fun buildWsEnvelope(type: String, dataMap: Map<String, Any>): String {
        val obj = JsonObject(
            mapOf(
                "type" to JsonPrimitive(type),
                "ts" to JsonPrimitive(System.currentTimeMillis()),
                "data" to JsonCodec.toJsonElement(dataMap)
            )
        )
        return obj.toString()
    }

    private fun recordHttpHeartbeat(call: ApplicationCall, uri: String) {
        if (uri == "/favicon.ico" || uri == "/ws") return
        val ip = call.request.origin.remoteAddress.ifBlank { return }
        val uaHash = call.request.headers[HttpHeaders.UserAgent]?.hashCode() ?: 0
        val clientKey = "$ip#$uaHash"
        val now = SystemClock.elapsedRealtime()
        activeClients[clientKey] = now
        val cutoff = now - CLIENT_ACTIVE_WINDOW_MS
        activeClients.entries.removeIf { it.value < cutoff }
        reportActiveClients()
    }

    private fun totalActiveClientCount(): Int {
        val cutoff = SystemClock.elapsedRealtime() - CLIENT_ACTIVE_WINDOW_MS
        activeClients.entries.removeIf { it.value < cutoff }
        return activeClients.size + wsSessions.size
    }

    private fun reportActiveClients() {
        reportActiveClientsIfChanged(totalActiveClientCount())
    }

    private fun reportActiveClientsIfChanged(count: Int) {
        if (count == lastReportedClientCount) return
        lastReportedClientCount = count
        mainHandler.post { remoteListener.onActiveClientsChanged(count) }
    }

    private suspend fun serveWebConsole(call: ApplicationCall) {
        val html = cachedIndexHtml ?: appContext.assets.open(WEB_ASSET_PATH).use {
            String(it.readBytes(), Charsets.UTF_8)
        }.also { cachedIndexHtml = it }
        call.response.header(HttpHeaders.CacheControl, "no-store")
        call.respondText(html, ContentType.Text.Html.withCharset(Charsets.UTF_8), HttpStatusCode.OK)
    }

    private suspend fun buildStatusPayload(): Map<String, Any> {
        val snapshot = runCatching { remoteListener.getStatusSnapshot() }.getOrDefault(PlayerStatusSnapshot())
        val channels = repository.getChannelsSnapshot()
        val config = repository.getConfigSnapshot()
        val sourceCount = channels.sumOf { it.sources.size }
        val now = SystemClock.elapsedRealtime()
        val uptimeSec = ((now - startedAtElapsedMs) / 1000L).coerceAtLeast(0L)
        val totalClients = totalActiveClientCount()
        reportActiveClientsIfChanged(totalClients)
        val (dismissedCh, dismissedSrc) = repository.getDismissedBuiltinCounts()
        return mapOf(
            "ok" to true,
            "engine" to "ktor-cio/3.6.3",
            "wsEnabled" to true,
            "wsClients" to wsSessions.size,
            "status" to snapshot,
            "channelCount" to channels.size,
            "sourceCount" to sourceCount,
            "favoriteCount" to config.favoriteChannelIds.size,
            "favorites" to config.favoriteChannelIds,
            "lastSyncTimestampMs" to config.lastSyncTimestampMs,
            "subscriptionCount" to config.subscriptions.size,
            "dismissedBuiltinChannels" to dismissedCh,
            "dismissedBuiltinSources" to dismissedSrc,
            "activeClients" to totalClients,
            "uptimeSec" to uptimeSec,
            "port" to boundPort
        )
    }

    private suspend fun handleGetChannels(call: ApplicationCall) {
        val channels = repository.getChannelsSnapshot()
        val favIds = repository.getFavoriteChannelIdsSnapshot()
        val groups = channels.map { it.group }.distinct()
        val payload = channels.mapIndexed { index, ch ->
            val (curProg, _) = repository.getCurrentAndNextProgram(ch)
            val sourcesPayload = ch.sources.map { s ->
                mapOf(
                    "url" to s.url,
                    "engine" to s.engine.name,
                    "userAgent" to s.userAgent,
                    "referer" to s.referer,
                    "label" to s.label,
                    "health" to runCatching { remoteListener.getSourceHealthLabel(s.url) }.getOrDefault("")
                )
            }
            mapOf(
                "number" to (index + 1),
                "id" to ch.id,
                "name" to ch.name,
                "group" to ch.group,
                "logo" to ch.logo,
                "sourceType" to ch.sourceType.name,
                "isFavorite" to (ch.id in favIds),
                "currentProgram" to curProg?.title.orEmpty(),
                "sources" to sourcesPayload
            )
        }
        val (dismissedCh, dismissedSrc) = repository.getDismissedBuiltinCounts()
        call.respondJson(
            HttpStatusCode.OK,
            mapOf(
                "ok" to true,
                "channels" to payload,
                "groups" to groups,
                "favoriteIds" to favIds.toList(),
                "dismissedBuiltinChannels" to dismissedCh,
                "dismissedBuiltinSources" to dismissedSrc
            )
        )
    }

    private suspend fun handlePostChannels(call: ApplicationCall) {
        val body = call.receiveCappedText()
        if (body.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "请求体不能为空"))
            return
        }
        val req = runCatching { jsonCodec.decodeFromString(ChannelMutationRequest.serializer(), body) }.getOrNull()
        if (req == null) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "JSON 格式错误"))
            return
        }

        val action = req.action?.lowercase(Locale.ROOT)?.trim().orEmpty()
        if (action == "delete") {
            val targetId = req.id?.trim().orEmpty()
            if (targetId.isBlank()) {
                call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "缺少频道 ID"))
                return
            }
            val removed = repository.removeChannel(targetId)
            broadcastEvent("channels_updated")
            call.respondJson(HttpStatusCode.OK, mapOf("ok" to removed, "deletedId" to targetId))
            return
        }
        if (action == "batch_delete") {
            val ids = req.ids.orEmpty().map { it.trim() }.filter { it.isNotBlank() }.distinct().take(MAX_BATCH_DELETE)
            if (ids.isEmpty()) {
                call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "请先选择要删除的频道"))
                return
            }
            var deleted = 0
            for (id in ids) {
                if (repository.removeChannel(id)) deleted++
            }
            broadcastEvent("channels_updated")
            call.respondJson(HttpStatusCode.OK, mapOf("ok" to (deleted > 0), "deletedCount" to deleted))
            return
        }
        if (action == "delete_source") {
            val targetId = req.id?.trim().orEmpty()
            val sourceIndex = req.sourceIndex ?: -1
            if (targetId.isBlank() || sourceIndex < 0) {
                call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "缺少有效的频道 ID 或线路序号"))
                return
            }
            val (removed, channelRemoved) = repository.removeChannelSource(targetId, sourceIndex)
            broadcastEvent("channels_updated")
            call.respondJson(
                HttpStatusCode.OK,
                mapOf(
                    "ok" to removed,
                    "deletedId" to targetId,
                    "sourceIndex" to sourceIndex,
                    "channelRemoved" to channelRemoved
                )
            )
            return
        }

        val chDto = req.channel ?: req.toChannelPayload()
        val name = chDto.name?.trim().orEmpty()
        if (name.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "频道名称不能为空"))
            return
        }

        val sources = chDto.sources.orEmpty().mapIndexedNotNull { idx, s ->
            val url = s.url?.trim().orEmpty()
            if (!isAllowedStreamOrWebUrl(url)) null else StreamSource(
                url = url,
                engine = parseEngineType(s.engine),
                userAgent = s.userAgent?.trim().orEmpty(),
                referer = s.referer?.trim().orEmpty(),
                label = s.label?.trim()?.ifBlank { null } ?: "线路${idx + 1}"
            )
        }.toMutableList()

        if (sources.isEmpty()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "至少需要一条有效 http/https 播放地址"))
            return
        }

        val safeLogo = chDto.logo?.trim().orEmpty().takeIf { it.isEmpty() || isHttpUrl(it) }.orEmpty()
        val channel = Channel(
            id = chDto.id?.trim().orEmpty(),
            name = name,
            group = chDto.group?.trim()?.ifBlank { null } ?: Repository.DEFAULT_WEB_GROUP,
            logo = safeLogo,
            sources = sources,
            sourceType = SourceType.CUSTOM
        )
        repository.addOrUpdateCustomChannel(channel)
        broadcastEvent("channels_updated")
        call.respondJson(HttpStatusCode.OK, mapOf("ok" to true))
    }

    private suspend fun handleDeleteChannel(call: ApplicationCall) {
        val targetId = call.request.queryParameters["id"]?.trim().orEmpty()
        if (targetId.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "缺少频道 ID"))
            return
        }
        val removed = repository.removeChannel(targetId)
        broadcastEvent("channels_updated")
        call.respondJson(HttpStatusCode.OK, mapOf("ok" to removed, "deletedId" to targetId))
    }

    private suspend fun handlePostFavorites(call: ApplicationCall) {
        val body = call.receiveCappedText()
        val req = runCatching { jsonCodec.decodeFromString(FavoriteRequest.serializer(), body) }.getOrNull()
        val channelId = req?.channelId?.trim().orEmpty()
        if (channelId.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "缺少频道 ID"))
            return
        }
        val isFav = repository.toggleFavoriteChannel(channelId)
        mainHandler.post { remoteListener.onRemoteToggleFavorite(channelId) }
        broadcastStatus()
        call.respondJson(
            HttpStatusCode.OK,
            mapOf(
                "ok" to true,
                "channelId" to channelId,
                "isFavorite" to isFav,
                "favoriteCount" to repository.getFavoriteChannelIdsSnapshot().size
            )
        )
    }

    private suspend fun handlePostImport(call: ApplicationCall) {
        val rawBody = call.receiveCappedText()
        if (rawBody.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "导入文本为空"))
            return
        }
        val (textToImport, customGroup) = if (rawBody.trimStart().startsWith("{")) {
            val dto = runCatching { jsonCodec.decodeFromString(ImportRequest.serializer(), rawBody) }.getOrNull()
            dto?.content.orEmpty() to dto?.group?.trim()?.ifBlank { null }
        } else {
            rawBody to null
        }
        if (textToImport.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "未检测到可导入内容"))
            return
        }
        val trimmedStart = textToImport.removePrefix("\uFEFF").trimStart()
        val detectedFormat = when {
            trimmedStart.startsWith("[") || trimmedStart.startsWith("{") -> "json"
            textToImport.contains("#EXTM3U", ignoreCase = true) ||
                textToImport.contains("#EXTINF", ignoreCase = true) -> "m3u"
            textToImport.contains(",#genre#", ignoreCase = true) -> "txt"
            else -> "tvauto"
        }
        val (importedChannels, importedSources) = repository.importMixedPlaylist(
            rawContent = textToImport,
            defaultGroup = customGroup ?: Repository.DEFAULT_WEB_GROUP,
            replaceExistingCustom = false
        )
        broadcastEvent("channels_updated")
        call.respondJson(
            HttpStatusCode.OK,
            mapOf(
                "ok" to (importedChannels > 0),
                "importedCount" to importedChannels,
                "channels" to importedChannels,
                "sources" to importedSources,
                "format" to detectedFormat
            )
        )
    }

    private suspend fun handlePostImportText(call: ApplicationCall) {
        val rawBody = call.receiveCappedText()
        if (rawBody.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "请求体不能为空"))
            return
        }
        val req = runCatching { jsonCodec.decodeFromString(ImportTextRequest.serializer(), rawBody) }.getOrNull()
        if (req == null) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "JSON 格式错误"))
            return
        }
        val content = req.content.orEmpty()
        if (content.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "导入内容不能为空"))
            return
        }
        val group = req.group?.trim()?.ifBlank { null } ?: Repository.GROUP_CUSTOM
        val replace = req.replace ?: false
        val (channels, sources) = repository.importMixedPlaylist(
            rawContent = content,
            defaultGroup = group,
            replaceExistingCustom = replace
        )
        broadcastEvent("channels_updated")
        call.respondJson(
            HttpStatusCode.OK,
            mapOf("ok" to (channels > 0), "channels" to channels, "sources" to sources)
        )
    }

    private suspend fun handlePostImportUrl(call: ApplicationCall) {
        val rawBody = call.receiveCappedText()
        if (rawBody.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "请求体不能为空"))
            return
        }
        val req = runCatching { jsonCodec.decodeFromString(ImportUrlRequest.serializer(), rawBody) }.getOrNull()
        if (req == null) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "JSON 格式错误"))
            return
        }
        val url = req.url?.trim().orEmpty()
        if (!isHttpUrl(url)) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "仅支持有效的 http/https 订阅链接"))
            return
        }
        val rawGroup = req.group?.trim().orEmpty()
        val group = rawGroup.ifBlank { Repository.GROUP_CUSTOM }
        val subscribe = req.subscribe ?: true

        if (YouTubeStreamResolver.isYouTubeUrl(url)) {
            val ytGroup = rawGroup.ifBlank { Repository.GROUP_YOUTUBE }
            val normalized = YouTubeStreamResolver.normalizeYouTubeUrl(url)
            val outcome = runCatching {
                val resolver = YouTubeStreamResolver()
                val title = resolver.fetchFriendlyTitle(normalized)
                    .ifBlank { YouTubeStreamResolver.deriveFallbackTitle(normalized) }
                val channelId = "yt_${Integer.toHexString(normalized.hashCode())}"
                val channel = Channel(
                    id = channelId,
                    name = title,
                    group = ytGroup,
                    logo = "",
                    sources = mutableListOf(
                        StreamSource(url = normalized, engine = EngineType.WEB, label = "YouTube")
                    ),
                    sourceType = SourceType.CUSTOM
                )
                repository.addOrUpdateCustomChannel(channel)
                if (subscribe) {
                    repository.updateConfig { cfg ->
                        cfg.copy(favoriteChannelIds = (cfg.favoriteChannelIds + channelId).distinct())
                    }
                }
                channel
            }
            outcome.fold(
                onSuccess = { ch ->
                    broadcastEvent("channels_updated")
                    call.respondJson(
                        HttpStatusCode.OK,
                        mapOf(
                            "ok" to true,
                            "channels" to 1,
                            "sources" to 1,
                            "name" to ch.name,
                            "group" to ch.group,
                            "youtube" to true
                        )
                    )
                },
                onFailure = { err ->
                    call.respondJson(
                        HttpStatusCode.BadRequest,
                        mapOf("ok" to false, "error" to (err.message ?: "YouTube 链接导入失败"))
                    )
                }
            )
            return
        }

        val outcome = runCatching {
            repository.importFromUrl(
                playlistUrl = url,
                defaultGroup = group,
                saveAsSubscription = subscribe
            )
        }
        outcome.fold(
            onSuccess = { (channels, sources) ->
                broadcastEvent("channels_updated")
                call.respondJson(
                    HttpStatusCode.OK,
                    mapOf("ok" to (channels > 0), "channels" to channels, "sources" to sources)
                )
            },
            onFailure = { err ->
                call.respondJson(
                    HttpStatusCode.BadRequest,
                    mapOf("ok" to false, "error" to (err.message ?: "远程链接导入失败"))
                )
            }
        )
    }

    private suspend fun handleExportTxt(call: ApplicationCall) {
        val onlyWeb = call.request.queryParameters["scope"]?.equals("web", ignoreCase = true) == true
        val txt = repository.exportTvAutoText(onlyWebOrCustom = onlyWeb)
        val fileName = "tiviauto_channels_${currentDateStamp()}.txt"
        call.response.header(
            HttpHeaders.ContentDisposition,
            ContentDisposition.Attachment.withParameter(ContentDisposition.Parameters.FileName, fileName).toString()
        )
        call.respondText(txt, ContentType.Text.Plain.withCharset(Charsets.UTF_8), HttpStatusCode.OK)
    }

    private suspend fun handleExportM3u(call: ApplicationCall) {
        val channels = repository.getChannelsSnapshot()
        val sb = StringBuilder("#EXTM3U\n")
        for (ch in channels) {
            for (src in ch.sources) {
                sb.append("#EXTINF:-1")
                if (ch.logo.isNotBlank()) sb.append(" tvg-logo=\"").append(sanitizeM3uAttr(ch.logo)).append("\"")
                sb.append(" group-title=\"").append(sanitizeM3uAttr(ch.group)).append("\"")
                if (src.userAgent.isNotBlank()) sb.append(" http-user-agent=\"").append(sanitizeM3uAttr(src.userAgent)).append("\"")
                if (src.referer.isNotBlank()) sb.append(" http-referrer=\"").append(sanitizeM3uAttr(src.referer)).append("\"")
                sb.append(",").append(sanitizeM3uValue(ch.name)).append('\n')
                sb.append(sanitizeM3uValue(src.url)).append('\n')
            }
        }
        val fileName = "tiviauto_channels_${currentDateStamp()}.m3u"
        call.response.header(
            HttpHeaders.ContentDisposition,
            ContentDisposition.Attachment.withParameter(ContentDisposition.Parameters.FileName, fileName).toString()
        )
        call.respondText(
            sb.toString(),
            ContentType.parse("audio/x-mpegurl; charset=utf-8"),
            HttpStatusCode.OK
        )
    }

    private suspend fun handleExportJsonBackup(call: ApplicationCall) {
        val channels = repository.getChannelsSnapshot()
        val scripts = repository.getScriptsSnapshot()
        val config = repository.getConfigSnapshot()
        val backup = mapOf(
            "schema" to "tiviauto-backup-v1",
            "exportedAt" to System.currentTimeMillis(),
            "customChannels" to channels.filter { it.sourceType == SourceType.CUSTOM },
            "channels" to channels,
            "scripts" to scripts,
            "subscriptions" to config.subscriptions,
            "autoRefreshMinutes" to config.autoRefreshMinutes,
            "favorites" to config.favoriteChannelIds
        )
        val fileName = "tiviauto_backup_${currentDateStamp()}.json"
        call.response.header(
            HttpHeaders.ContentDisposition,
            ContentDisposition.Attachment.withParameter(ContentDisposition.Parameters.FileName, fileName).toString()
        )
        call.respondText(
            JsonCodec.toJsonString(backup),
            ContentType.Application.Json.withCharset(Charsets.UTF_8),
            HttpStatusCode.OK
        )
    }

    private suspend fun handleRestoreJsonBackup(call: ApplicationCall) {
        val body = call.receiveCappedText()
        if (body.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "备份内容为空"))
            return
        }
        val req = runCatching { jsonCodec.decodeFromString(BackupRestoreRequest.serializer(), body) }.getOrNull()
        if (req == null) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "备份 JSON 格式错误"))
            return
        }
        var restoredChannels = 0
        var restoredScripts = 0
        val channelList = req.customChannels.takeIf { !it.isNullOrEmpty() } ?: req.channels.orEmpty()
        for (ch in channelList) {
            val cleanName = ch.name?.trim().orEmpty()
            val cleanSources = ch.sources.orEmpty().mapIndexedNotNull { idx, s ->
                val u = s.url?.trim().orEmpty()
                if (!isAllowedStreamOrWebUrl(u)) null else StreamSource(
                    url = u,
                    engine = parseEngineType(s.engine),
                    userAgent = s.userAgent?.trim().orEmpty(),
                    referer = s.referer?.trim().orEmpty(),
                    label = s.label?.trim()?.ifBlank { null } ?: "线路${idx + 1}"
                )
            }.toMutableList()
            if (cleanName.isNotBlank() && cleanSources.isNotEmpty()) {
                val safeLogo = ch.logo?.trim().orEmpty().takeIf { it.isEmpty() || isHttpUrl(it) }.orEmpty()
                repository.addOrUpdateCustomChannel(
                    Channel(
                        id = ch.id?.trim().orEmpty(),
                        name = cleanName,
                        group = ch.group?.trim()?.ifBlank { null } ?: Repository.GROUP_CUSTOM,
                        logo = safeLogo,
                        sources = cleanSources,
                        sourceType = SourceType.CUSTOM
                    )
                )
                restoredChannels++
            }
        }
        for (s in req.scripts.orEmpty()) {
            val name = s.name?.trim().orEmpty()
            val match = s.matchPattern?.trim().orEmpty()
            val code = s.jsCode.orEmpty()
            if (name.isNotBlank() && match.isNotBlank() && code.isNotBlank()) {
                repository.saveScript(
                    UserScript(
                        id = s.id?.trim().orEmpty(),
                        name = name,
                        matchPattern = match,
                        jsCode = code,
                        enabled = s.enabled ?: true
                    )
                )
                restoredScripts++
            }
        }
        val safeSubs = req.subscriptions?.map { it.trim() }?.filter { isHttpUrl(it) }
        val safeFavs = req.favorites?.map { it.trim() }?.filter { it.isNotBlank() }
        if (safeSubs != null || req.autoRefreshMinutes != null || safeFavs != null) {
            repository.updateConfig { cur ->
                cur.copy(
                    subscriptions = safeSubs ?: cur.subscriptions,
                    autoRefreshMinutes = req.autoRefreshMinutes?.coerceIn(0, 1440) ?: cur.autoRefreshMinutes,
                    favoriteChannelIds = safeFavs?.distinct() ?: cur.favoriteChannelIds
                )
            }
        }
        broadcastEvent("channels_updated")
        call.respondJson(
            HttpStatusCode.OK,
            mapOf("ok" to true, "restoredChannels" to restoredChannels, "restoredScripts" to restoredScripts)
        )
    }

    private suspend fun handleGetScripts(call: ApplicationCall) {
        val scripts = repository.getScriptsSnapshot()
        call.respondJson(HttpStatusCode.OK, mapOf("ok" to true, "scripts" to scripts))
    }

    private suspend fun handlePostScripts(call: ApplicationCall) {
        val body = call.receiveCappedText()
        if (body.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "请求体不能为空"))
            return
        }
        val req = runCatching { jsonCodec.decodeFromString(ScriptMutationRequest.serializer(), body) }.getOrNull()
        if (req == null) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "JSON 格式错误"))
            return
        }
        when (req.action?.lowercase(Locale.ROOT)?.trim().orEmpty()) {
            "delete" -> {
                val id = req.id?.trim().orEmpty()
                if (id.isBlank()) {
                    call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "缺少脚本 ID"))
                    return
                }
                call.respondJson(HttpStatusCode.OK, mapOf("ok" to repository.deleteScript(id)))
            }
            "toggle" -> {
                val id = req.id?.trim().orEmpty()
                if (id.isBlank()) {
                    call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "缺少脚本 ID"))
                    return
                }
                call.respondJson(HttpStatusCode.OK, mapOf("ok" to repository.toggleScript(id, req.enabled ?: true)))
            }
            else -> {
                val dto = req.script ?: req.toScriptPayload()
                val name = dto.name?.trim().orEmpty()
                val matchPattern = dto.matchPattern?.trim().orEmpty()
                val jsCode = dto.jsCode.orEmpty()
                if (name.isBlank() || matchPattern.isBlank() || jsCode.isBlank()) {
                    call.respondJson(
                        HttpStatusCode.BadRequest,
                        mapOf("ok" to false, "error" to "脚本名称、匹配规则和 JS 代码不能为空")
                    )
                    return
                }
                repository.saveScript(
                    UserScript(
                        id = dto.id?.trim().orEmpty(),
                        name = name,
                        matchPattern = matchPattern,
                        jsCode = jsCode,
                        enabled = dto.enabled ?: true
                    )
                )
                call.respondJson(HttpStatusCode.OK, mapOf("ok" to true))
            }
        }
    }

    private suspend fun handleGetSubscription(call: ApplicationCall) {
        val config = repository.getConfigSnapshot()
        call.respondJson(HttpStatusCode.OK, mapOf("ok" to true, "config" to config))
    }

    private suspend fun handlePostSubscriptionSync(call: ApplicationCall) {
        val body = call.receiveCappedText()
        val req = if (body.isNotBlank()) {
            runCatching { jsonCodec.decodeFromString(SubscriptionSyncRequest.serializer(), body) }.getOrNull()
        } else null
        if (req != null) {
            val rawUrls = when {
                req.subscriptions != null -> req.subscriptions
                !req.url.isNullOrBlank() -> listOf(req.url)
                else -> null
            }
            val safeUrls = rawUrls?.map { it.trim() }?.filter { isHttpUrl(it) }
            val refreshMins = req.autoRefreshMinutes?.coerceIn(0, 1440)
            if (safeUrls != null || refreshMins != null) {
                repository.updateConfig { current ->
                    current.copy(
                        subscriptions = safeUrls ?: current.subscriptions,
                        autoRefreshMinutes = refreshMins ?: current.autoRefreshMinutes
                    )
                }
            }
        }
        val syncResult = repository.syncSubscriptions()
        broadcastEvent("channels_updated")
        call.respondJson(HttpStatusCode.OK, mapOf("ok" to syncResult.success, "result" to syncResult))
    }

    private suspend fun handlePostSyncEpg(call: ApplicationCall) {
        val ok = runCatching { repository.syncEpg() }.isSuccess
        mainHandler.post { remoteListener.onRemoteSyncEpg() }
        broadcastStatus()
        call.respondJson(HttpStatusCode.OK, mapOf("ok" to ok))
    }

    private suspend fun handlePostRestoreBuiltin(call: ApplicationCall) {
        val rawBody = call.receiveCappedText()
        val syncRemote = if (rawBody.isBlank()) true else {
            runCatching { jsonCodec.decodeFromString(RestoreBuiltinRequest.serializer(), rawBody).syncRemote }.getOrNull() ?: true
        }
        val restored = repository.restoreBuiltinSources()
        val syncRes = if (syncRemote) runCatching { repository.syncSubscriptions() }.getOrNull() else null
        val totalAfter = repository.getChannelsSnapshot().size
        broadcastEvent("channels_updated")
        call.respondJson(
            HttpStatusCode.OK,
            mapOf(
                "ok" to true,
                "restoredChannels" to restored.restoredChannels,
                "restoredSources" to restored.restoredSources,
                "totalChannelCount" to totalAfter,
                "remoteSynced" to (syncRes?.success == true),
                "remoteError" to syncRes?.errorMessage.orEmpty()
            )
        )
    }

    private suspend fun handlePostSystemReset(call: ApplicationCall) {
        repository.resetToDefaults()
        broadcastEvent("channels_updated")
        call.respondJson(HttpStatusCode.OK, mapOf("ok" to true))
    }

    private suspend fun handlePostCast(call: ApplicationCall) {
        val body = call.receiveCappedText()
        if (body.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "请先粘贴或输入播放链接"))
            return
        }
        val req = runCatching { jsonCodec.decodeFromString(CastRequest.serializer(), body) }.getOrNull()
        if (req == null) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "JSON 格式错误"))
            return
        }
        val extractedUrl = extractFirstCastableUrl(req.url.orEmpty())
        if (extractedUrl.isBlank() || extractedUrl.length > MAX_CAST_URL_LEN || !isAllowedStreamOrWebUrl(extractedUrl)) {
            call.respondJson(
                HttpStatusCode.BadRequest,
                mapOf("ok" to false, "error" to "未识别到有效的直播或视频链接（支持 http/https/rtsp/rtmp）")
            )
            return
        }
        val cleanUa = sanitizeHeaderValue(req.userAgent.orEmpty(), MAX_HEADER_UA_LEN)
        val cleanReferer = sanitizeHeaderValue(req.referer.orEmpty(), MAX_HEADER_REF_LEN)
        if (cleanReferer.isNotEmpty() && !isHttpUrl(cleanReferer)) {
            call.respondJson(
                HttpStatusCode.BadRequest,
                mapOf("ok" to false, "error" to "Referer 仅支持有效的 http/https 地址")
            )
            return
        }
        val requestedEngine = parseEngineType(req.engine)
        val effectiveEngine = if (requestedEngine == EngineType.AUTO) {
            Repository.inferEngineType(extractedUrl)
        } else requestedEngine
        val hostLabel = runCatching { URI(extractedUrl).host?.removePrefix("www.").orEmpty() }.getOrDefault("")
        val cleanName = sanitizeHeaderValue(req.name.orEmpty(), MAX_CAST_NAME_LEN)
            .ifBlank { if (hostLabel.isNotBlank()) "投屏 · $hostLabel" else "手机投屏直播" }
        val saveFavorite = req.saveFavorite == true
        val stableId = if (saveFavorite) {
            "cast_${Integer.toHexString(extractedUrl.hashCode())}"
        } else {
            "temp_cast_${SystemClock.elapsedRealtime()}"
        }
        val castChannel = Channel(
            id = stableId,
            name = cleanName,
            group = CAST_GROUP_NAME,
            logo = "",
            sources = mutableListOf(
                StreamSource(
                    url = extractedUrl,
                    engine = effectiveEngine,
                    userAgent = cleanUa,
                    referer = cleanReferer,
                    label = if (effectiveEngine == EngineType.EXO) "投屏直连" else "投屏网页"
                )
            ),
            sourceType = SourceType.CUSTOM
        )
        if (saveFavorite) {
            repository.addOrUpdateCustomChannel(castChannel)
            repository.updateConfig { cur ->
                val nextFavs = if (castChannel.id in cur.favoriteChannelIds) cur.favoriteChannelIds
                else cur.favoriteChannelIds + castChannel.id
                cur.copy(favoriteChannelIds = nextFavs)
            }
            broadcastEvent("channels_updated")
        }
        mainHandler.post { remoteListener.onRemoteCast(castChannel, saveFavorite) }
        broadcastStatus()
        call.respondJson(
            HttpStatusCode.OK,
            mapOf(
                "ok" to true,
                "mode" to if (saveFavorite) "saved_favorite" else "temporary",
                "channelId" to castChannel.id,
                "channelName" to castChannel.name,
                "url" to extractedUrl,
                "engine" to effectiveEngine.name,
                "hasCustomHeaders" to (cleanUa.isNotEmpty() || cleanReferer.isNotEmpty())
            )
        )
    }

    private suspend fun handlePostRemote(call: ApplicationCall) {
        val body = call.receiveCappedText()
        if (body.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "指令不能为空"))
            return
        }
        val req = runCatching { jsonCodec.decodeFromString(RemoteCommandRequest.serializer(), body) }.getOrNull()
        if (req == null) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "JSON 格式错误"))
            return
        }
        val command = (req.command ?: req.cmd).orEmpty().trim().uppercase(Locale.ROOT)
        val (valid, errorMsg) = executeRemoteCommand(command, req.channelId?.trim().orEmpty(), req.value)
        if (valid) {
            broadcastStatus()
            call.respondJson(HttpStatusCode.OK, mapOf("ok" to true, "command" to command))
        } else {
            call.respondJson(
                HttpStatusCode.BadRequest,
                mapOf("ok" to false, "error" to (errorMsg ?: "无效遥控指令: $command"))
            )
        }
    }

    private fun executeRemoteCommand(
        command: String,
        channelId: String,
        numValue: Int?
    ): Pair<Boolean, String?> {
        return when (command) {
            "UP" -> { mainHandler.post { remoteListener.onRemoteUp() }; true to null }
            "DOWN" -> { mainHandler.post { remoteListener.onRemoteDown() }; true to null }
            "NEXT_SOURCE" -> { mainHandler.post { remoteListener.onRemoteNextSource() }; true to null }
            "RAW_MODE" -> { mainHandler.post { remoteListener.onRemoteToggleRawMode() }; true to null }
            "RELOAD" -> { mainHandler.post { remoteListener.onRemoteReload() }; true to null }
            "PLAY_PAUSE" -> { mainHandler.post { remoteListener.onRemoteTogglePlayPause() }; true to null }
            "MUTE" -> { mainHandler.post { remoteListener.onRemoteToggleMute() }; true to null }
            "CYCLE_RATIO" -> { mainHandler.post { remoteListener.onRemoteCycleResizeMode() }; true to null }
            "TOGGLE_DECODER" -> { mainHandler.post { remoteListener.onRemoteToggleDecoder() }; true to null }
            "RESET_HEALTH" -> { mainHandler.post { remoteListener.onRemoteResetSourceHealth() }; true to null }
            "SYNC_EPG" -> { mainHandler.post { remoteListener.onRemoteSyncEpg() }; true to null }
            "PIP" -> { mainHandler.post { remoteListener.onRemoteTogglePip() }; true to null }
            "SET_VOLUME" -> {
                val pct = numValue?.coerceIn(0, 100) ?: return false to "缺少音量参数"
                mainHandler.post { remoteListener.onRemoteSetVolume(pct) }
                true to null
            }
            "SET_BRIGHTNESS" -> {
                val pct = numValue?.coerceIn(0, 100) ?: return false to "缺少亮度参数"
                mainHandler.post { remoteListener.onRemoteSetBrightness(pct) }
                true to null
            }
            "SELECT_SOURCE" -> {
                val idx = numValue?.coerceAtLeast(0) ?: return false to "缺少线路索引"
                mainHandler.post { remoteListener.onRemoteSelectSource(idx) }
                true to null
            }
            "SET_SLEEP" -> {
                val mins = numValue?.coerceIn(0, 240) ?: 0
                mainHandler.post { remoteListener.onRemoteSetSleepTimer(mins) }
                true to null
            }
            "TOGGLE_FAVORITE" -> {
                if (channelId.isBlank()) false to "缺少频道 ID"
                else { mainHandler.post { remoteListener.onRemoteToggleFavorite(channelId) }; true to null }
            }
            "PLAY_ID" -> {
                if (channelId.isBlank()) false to "缺少频道 ID"
                else { mainHandler.post { remoteListener.onRemotePlayChannel(channelId) }; true to null }
            }
            "LAST_CHANNEL" -> { mainHandler.post { remoteListener.onRemoteLastChannel() }; true to null }
            "FAV_CURRENT" -> { mainHandler.post { remoteListener.onRemoteFavoriteCurrent() }; true to null }
            "TOGGLE_DRAWER" -> { mainHandler.post { remoteListener.onRemoteToggleDrawer() }; true to null }
            "OPEN_SOURCES" -> { mainHandler.post { remoteListener.onRemoteOpenSources() }; true to null }
            "TOGGLE_MANAGE" -> { mainHandler.post { remoteListener.onRemoteToggleManage() }; true to null }
            "VOL_UP" -> {
                val step = (numValue ?: 1).coerceIn(1, 5)
                mainHandler.post { remoteListener.onRemoteAdjustVolume(step) }
                true to null
            }
            "VOL_DOWN" -> {
                val step = (numValue ?: 1).coerceIn(1, 5)
                mainHandler.post { remoteListener.onRemoteAdjustVolume(-step) }
                true to null
            }
            "JUMP_NUMBER" -> {
                val targetNum = numValue?.takeIf { it in 1..9999 }
                    ?: return false to "缺少有效台号参数 (1-9999)"
                mainHandler.post { remoteListener.onRemoteJumpNumber(targetNum) }
                true to null
            }
            "RECORD_TOGGLE" -> { mainHandler.post { remoteListener.onRemoteToggleRecord() }; true to null }
            "DPAD_UP", "DPAD_DOWN", "DPAD_LEFT", "DPAD_RIGHT", "OK", "BACK", "MENU" -> {
                mainHandler.post { remoteListener.onRemoteKey(command) }
                true to null
            }
            else -> false to "无效遥控指令: $command"
        }
    }

    private suspend fun handleGetRecordings(call: ApplicationCall) {
        val status = runCatching { remoteListener.getStatusSnapshot() }.getOrDefault(PlayerStatusSnapshot())
        val items = runCatching { remoteListener.getRecordingsSnapshot() }.getOrDefault(emptyList())
        call.respondJson(
            HttpStatusCode.OK,
            mapOf(
                "ok" to true,
                "isRecording" to status.isRecording,
                "recordingChannelName" to status.recordingChannelName,
                "recordingDurationSec" to status.recordingDurationSec,
                "recordingBytes" to status.recordingBytes,
                "recordings" to items
            )
        )
    }

    private suspend fun handlePostRecordStart(call: ApplicationCall) {
        val body = call.receiveCappedText()
        val req = if (body.isNotBlank()) {
            runCatching { jsonCodec.decodeFromString(RecordStartRequest.serializer(), body) }.getOrNull()
        } else null
        val channelId = req?.channelId?.trim().orEmpty()
        val durationMinutes = (req?.durationMinutes ?: 0).coerceIn(0, 720)
        val started = runCatching { remoteListener.onRemoteStartRecord(channelId, durationMinutes) }.getOrDefault(false)
        broadcastEvent("recordings_updated")
        call.respondJson(
            if (started) HttpStatusCode.OK else HttpStatusCode.Conflict,
            mapOf("ok" to started, "channelId" to channelId, "durationMinutes" to durationMinutes)
        )
    }

    private suspend fun handlePostRecordStop(call: ApplicationCall) {
        val stopped = runCatching { remoteListener.onRemoteStopRecord() }.getOrDefault(false)
        broadcastEvent("recordings_updated")
        call.respondJson(HttpStatusCode.OK, mapOf("ok" to stopped))
    }

    private suspend fun handlePostRecordDelete(call: ApplicationCall) {
        val body = call.receiveCappedText()
        val req = runCatching { jsonCodec.decodeFromString(RecordDeleteRequest.serializer(), body) }.getOrNull()
        val recId = req?.id?.trim().orEmpty()
        if (recId.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "缺少录像 ID"))
            return
        }
        val deleted = runCatching { remoteListener.onRemoteDeleteRecording(recId) }.getOrDefault(false)
        broadcastEvent("recordings_updated")
        call.respondJson(HttpStatusCode.OK, mapOf("ok" to deleted, "id" to recId))
    }

    private suspend fun handlePostRecordExportMp4(call: ApplicationCall) {
        val body = call.receiveCappedText()
        val req = runCatching { jsonCodec.decodeFromString(RecordExportMp4Request.serializer(), body) }.getOrNull()
        val recId = req?.id?.trim().orEmpty()
        if (recId.isBlank()) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "缺少录像 ID"))
            return
        }
        val replaceOrig = req?.replaceOriginal ?: false
        val started = runCatching { remoteListener.onRemoteExportRecordingMp4(recId, replaceOrig) }.getOrDefault(false)
        broadcastEvent("recordings_updated")
        call.respondJson(
            if (started) HttpStatusCode.OK else HttpStatusCode.Conflict,
            mapOf("ok" to started, "id" to recId, "replaceOriginal" to replaceOrig)
        )
    }

    private suspend fun handleGetDvrSettings(call: ApplicationCall) {
        val settings = runCatching { remoteListener.getDvrSettingsSnapshot() }.getOrDefault(emptyMap())
        call.respondJson(HttpStatusCode.OK, mapOf("ok" to true, "settings" to settings))
    }

    private suspend fun handlePostDvrSettings(call: ApplicationCall) {
        val body = call.receiveCappedText()
        val req = runCatching { jsonCodec.decodeFromString(DvrSettingsUpdateRequest.serializer(), body) }.getOrNull()
        if (req == null) {
            call.respondJson(HttpStatusCode.BadRequest, mapOf("ok" to false, "error" to "JSON 格式错误"))
            return
        }
        val ok = runCatching {
            remoteListener.onRemoteUpdateDvrSettings(
                format = req.format,
                keepOriginal = req.keepOriginalAfterRemux,
                qualityPolicy = req.qualityPolicy,
                reconnectPolicy = req.reconnectPolicy,
                minFreeSpaceMb = req.minFreeSpaceMb
            )
        }.getOrDefault(false)
        val updated = runCatching { remoteListener.getDvrSettingsSnapshot() }.getOrDefault(emptyMap())
        broadcastStatus()
        call.respondJson(HttpStatusCode.OK, mapOf("ok" to ok, "settings" to updated))
    }

    private suspend fun ApplicationCall.receiveCappedText(): String {
        val raw = runCatching { receiveText() }.getOrDefault("")
        return if (raw.length > MAX_BODY_CHARS) raw.substring(0, MAX_BODY_CHARS) else raw
    }

    private suspend fun ApplicationCall.respondJson(status: HttpStatusCode, body: Any) {
        response.header(HttpHeaders.CacheControl, "no-store")
        respondText(
            text = JsonCodec.toJsonString(body),
            contentType = ContentType.Application.Json.withCharset(Charsets.UTF_8),
            status = status
        )
    }

    private fun extractFirstCastableUrl(raw: String): String {
        val cleaned = raw.trim()
        if (cleaned.isBlank()) return ""
        val lower = cleaned.lowercase(Locale.ROOT)
        if (lower.startsWith("http://") || lower.startsWith("https://") ||
            lower.startsWith("rtsp://") || lower.startsWith("rtmp://")
        ) {
            return cleaned.lineSequence().first().trim().substringBefore(' ')
        }
        val match = CAST_URL_EXTRACT_REGEX.find(cleaned)
        return match?.value?.trimEnd(')', '）', ']', '】', '>', '》', '"', '\'', '，', '。', ',', ';', '；').orEmpty()
    }

    private fun sanitizeHeaderValue(raw: String, maxLen: Int): String {
        val sb = StringBuilder()
        for (ch in raw.trim()) {
            if (ch == '\r' || ch == '\n' || ch.code < 0x20 || ch.code == 0x7F) continue
            sb.append(ch)
            if (sb.length >= maxLen) break
        }
        return sb.toString().trim()
    }

    private fun isTrustedLanOrigin(origin: String, hostHeader: String?): Boolean {
        return runCatching {
            val uri = URI(origin)
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            if (scheme != "http" && scheme != "https") return false
            val originHost = uri.host?.lowercase(Locale.ROOT).orEmpty()
            if (originHost.isBlank()) return false
            val reqHost = hostHeader?.substringBefore(':')?.lowercase(Locale.ROOT).orEmpty()
            if (reqHost.isNotBlank() && originHost == reqHost) return true
            originHost == "localhost" ||
                originHost == "127.0.0.1" ||
                originHost.startsWith("192.168.") ||
                originHost.startsWith("10.")
        }.getOrDefault(false)
    }

    private fun isHttpUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return false
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    private fun isAllowedStreamOrWebUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return false
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("file:")) return false
        return lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("rtsp://") ||
            lower.startsWith("rtmp://")
    }

    private fun sanitizeM3uAttr(value: String): String =
        value.replace("\r", " ").replace("\n", " ").replace("\"", "'").trim()

    private fun sanitizeM3uValue(value: String): String =
        value.replace("\r", " ").replace("\n", " ").trim()

    private fun parseEngineType(raw: String?): EngineType =
        when (raw?.trim()?.uppercase(Locale.ROOT)) {
            "EXO" -> EngineType.EXO
            "WEB" -> EngineType.WEB
            else -> EngineType.AUTO
        }

    private fun currentDateStamp(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    @Serializable
    private data class WsIncomingMessage(
        val type: String = "",
        val command: String? = null,
        val cmd: String? = null,
        val channelId: String? = null,
        val value: Int? = null,
        val ts: Long? = null
    )

    @Serializable
    private data class StreamSourcePayload(
        val url: String? = null,
        val engine: String? = null,
        val userAgent: String? = null,
        val referer: String? = null,
        val label: String? = null
    )

    @Serializable
    private data class ChannelPayload(
        val id: String? = null,
        val name: String? = null,
        val group: String? = null,
        val logo: String? = null,
        val sources: List<StreamSourcePayload>? = null
    )

    @Serializable
    private data class ChannelMutationRequest(
        val action: String? = null,
        val id: String? = null,
        val ids: List<String>? = null,
        val sourceIndex: Int? = null,
        val name: String? = null,
        val group: String? = null,
        val logo: String? = null,
        val sources: List<StreamSourcePayload>? = null,
        val channel: ChannelPayload? = null
    ) {
        fun toChannelPayload() = ChannelPayload(id, name, group, logo, sources)
    }

    @Serializable
    private data class RestoreBuiltinRequest(val syncRemote: Boolean? = true)

    @Serializable
    private data class FavoriteRequest(val channelId: String? = null)

    @Serializable
    private data class ImportRequest(val content: String? = null, val group: String? = null)

    @Serializable
    private data class ImportTextRequest(
        val content: String? = null,
        val group: String? = null,
        val replace: Boolean? = false
    )

    @Serializable
    private data class ImportUrlRequest(
        val url: String? = null,
        val group: String? = null,
        val subscribe: Boolean? = true
    )

    @Serializable
    private data class BackupRestoreRequest(
        val customChannels: List<ChannelPayload>? = null,
        val channels: List<ChannelPayload>? = null,
        val scripts: List<ScriptPayload>? = null,
        val subscriptions: List<String>? = null,
        val autoRefreshMinutes: Int? = null,
        val favorites: List<String>? = null
    )

    @Serializable
    private data class ScriptPayload(
        val id: String? = null,
        val name: String? = null,
        val matchPattern: String? = null,
        val jsCode: String? = null,
        val enabled: Boolean? = null
    )

    @Serializable
    private data class ScriptMutationRequest(
        val action: String? = null,
        val id: String? = null,
        val name: String? = null,
        val matchPattern: String? = null,
        val jsCode: String? = null,
        val enabled: Boolean? = null,
        val script: ScriptPayload? = null
    ) {
        fun toScriptPayload() = ScriptPayload(id, name, matchPattern, jsCode, enabled)
    }

    @Serializable
    private data class SubscriptionSyncRequest(
        val url: String? = null,
        val subscriptions: List<String>? = null,
        val autoRefreshMinutes: Int? = null
    )

    @Serializable
    private data class CastRequest(
        val url: String? = null,
        val name: String? = null,
        val saveFavorite: Boolean? = false,
        val userAgent: String? = null,
        val referer: String? = null,
        val engine: String? = null
    )

    @Serializable
    private data class RemoteCommandRequest(
        val command: String? = null,
        val cmd: String? = null,
        val channelId: String? = null,
        val value: Int? = null
    )

    @Serializable
    private data class RecordStartRequest(
        val channelId: String? = null,
        val durationMinutes: Int? = 0
    )

    @Serializable
    private data class RecordDeleteRequest(val id: String? = null)

    @Serializable
    private data class RecordExportMp4Request(
        val id: String? = null,
        val replaceOriginal: Boolean? = false
    )

    @Serializable
    private data class DvrSettingsUpdateRequest(
        val format: String? = null,
        val keepOriginalAfterRemux: Boolean? = null,
        val qualityPolicy: String? = null,
        val reconnectPolicy: String? = null,
        val minFreeSpaceMb: Int? = null
    )

    companion object {
        const val DEFAULT_PORT = 8080
        const val CAST_GROUP_NAME = "我的投屏"
        private const val MAX_PORT_ATTEMPTS = 25
        private const val MAX_BODY_CHARS = 10 * 1024 * 1024
        private const val MAX_BATCH_DELETE = 500
        private const val MAX_CAST_URL_LEN = 4096
        private const val MAX_CAST_NAME_LEN = 80
        private const val MAX_HEADER_UA_LEN = 512
        private const val MAX_HEADER_REF_LEN = 1024
        private const val CLIENT_ACTIVE_WINDOW_MS = 12_000L
        private const val WS_PUSH_INTERVAL_MS = 1_500L
        private const val WEB_ASSET_PATH = "web/index.html"
        private val CAST_URL_EXTRACT_REGEX =
            Regex("""(?:https?|rtsp|rtmp)://[^\s<>"'，。；！？）】》]+""", RegexOption.IGNORE_CASE)

        fun startAvailable(
            context: Context,
            repository: Repository,
            remoteListener: RemoteControlListener,
            preferredPort: Int = DEFAULT_PORT
        ): LocalWebServer {
            var lastException: Throwable? = null
            for (offset in 0 until MAX_PORT_ATTEMPTS) {
                val candidatePort = preferredPort + offset
                val server = LocalWebServer(context, repository, remoteListener, candidatePort)
                try {
                    server.start()
                    return server
                } catch (e: BindException) {
                    lastException = e
                    runCatching { server.stop() }
                } catch (e: IOException) {
                    lastException = e
                    runCatching { server.stop() }
                } catch (e: Throwable) {
                    if (e.cause is BindException || e.message?.contains("Address already in use", true) == true) {
                        lastException = e
                        runCatching { server.stop() }
                    } else {
                        runCatching { server.stop() }
                        throw e
                    }
                }
            }
            throw (lastException as? IOException)
                ?: IOException("Unable to bind Ktor CIO LocalWebServer starting at port $preferredPort", lastException)
        }
    }
}
