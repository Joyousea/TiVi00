package com.example.ui.tv

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TiviTvControlCenter(
    state: TiviUiState,
    actions: TiviActions,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TiviColors.GlassScrim)
            .clickable(onClick = actions::onCloseOverlay)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 360.dp, max = 860.dp)
                .fillMaxWidth(0.94f)
                .liquidGlass(shape = RoundedCornerShape(28.dp), tier = GlassTier.Sheet)
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .testTag("control_center_panel"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + clean user-facing diagnostics
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "控制中心",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    color = TiviColors.TextPrimary
                )
                val isQuic = state.networkTransportLabel.contains("QUIC")
                TinyBadge(
                    state.networkTransportLabel,
                    if (isQuic) TiviColors.AccentEmerald.copy(alpha = 0.20f) else TiviColors.AccentBlue.copy(alpha = 0.20f),
                    if (isQuic) TiviColors.AccentEmerald else TiviColors.AccentBlueSoft
                )
                TinyBadge(state.decoderLabel, Color(0x1CFFFFFF), TiviColors.TextSecondary)
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = state.currentChannel?.name.orEmpty(),
                    fontSize = 12.sp,
                    color = TiviColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 200.dp)
                )
                GlassActionButton(
                    onClick = actions::onCloseOverlay,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("cc_close_button"),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Rounded.Close, "关闭控制中心", modifier = Modifier.size(18.dp))
                }
            }

            // Concentric 3-column Apple Liquid Glass Control Center layout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Column 1: Playback, Engine & Capsule Sliders
                Column(
                    modifier = Modifier
                        .weight(1.38f)
                        .liquidGlass(shape = RoundedCornerShape(20.dp), tier = GlassTier.Module)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "播放与画质",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TiviColors.TextMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        CcTile(
                            title = if (state.isPaused) "继续播放" else "暂停",
                            subtitle = if (state.isPaused) "已暂停" else "播放中",
                            active = state.isPaused,
                            modifier = Modifier.weight(1f).testTag("cc_play_pause")
                        ) { actions.onTogglePlayPause() }
                        CcTile(
                            title = "静音",
                            subtitle = if (state.isMuted) "已静音" else "${state.volumePercent}%",
                            active = state.isMuted,
                            modifier = Modifier.weight(1f).testTag("cc_mute")
                        ) { actions.onToggleMute() }
                        CcTile(
                            title = "画面比例",
                            subtitle = state.resizeModeLabel,
                            active = false,
                            modifier = Modifier.weight(1f).testTag("cc_resize")
                        ) { actions.onCycleResizeMode() }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        CcTile(
                            title = "解码模式",
                            subtitle = state.decoderLabel,
                            active = false,
                            modifier = Modifier.weight(1f).testTag("cc_decoder")
                        ) { actions.onToggleDecoderMode() }
                        CcTile(
                            title = "网页内核",
                            subtitle = state.webRenderLabel,
                            active = false,
                            modifier = Modifier.weight(1f).testTag("cc_web_render")
                        ) { actions.onToggleWebRenderMode() }
                        CcTile(
                            title = "YT 画质",
                            subtitle = state.youtubeQualityLabel,
                            active = false,
                            modifier = Modifier.weight(1f).testTag("cc_yt_quality")
                        ) { actions.onCycleYouTubeQuality() }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        CcTile(
                            title = "自动接管",
                            subtitle = if (state.autoTakeoverEnabled) "开启" else "关闭",
                            active = state.autoTakeoverEnabled,
                            modifier = Modifier.weight(1f).testTag("cc_auto_takeover")
                        ) { actions.onToggleAutoTakeover() }
                        CcTile(
                            title = "纯净观影",
                            subtitle = if (state.isRawMode) "开启" else "关闭",
                            active = state.isRawMode,
                            modifier = Modifier.weight(1f).testTag("cc_raw_mode")
                        ) { actions.onToggleRawMode() }
                        CcTile(
                            title = "画中画",
                            subtitle = "PiP",
                            active = false,
                            modifier = Modifier.weight(1f).testTag("cc_pip")
                        ) { actions.onTogglePip() }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        GlassSlider(
                            label = "音量",
                            percent = state.volumePercent,
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            onChange = actions::onSetVolumePercent,
                            modifier = Modifier.weight(1f)
                        )
                        GlassSlider(
                            label = "亮度",
                            percent = state.brightnessPercent,
                            icon = Icons.Rounded.BrightnessMedium,
                            onChange = actions::onSetBrightnessPercent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Column 2: Sources, Maintenance & Segmented Sleep Timer
                Column(
                    modifier = Modifier
                        .weight(1.02f)
                        .liquidGlass(shape = RoundedCornerShape(20.dp), tier = GlassTier.Module)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "片源与维护 · ${state.lastSyncLabel}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TiviColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        CcTile("导入源", "M3U / YT", false, Modifier.weight(1f).testTag("cc_import")) { actions.onOpenImport() }
                        CcTile(
                            "录像中心",
                            if (state.activeRecording != null) "录制中" else "${state.recordings.size} 段",
                            state.activeRecording != null,
                            Modifier.weight(1f).testTag("cc_dvr"),
                            accentColor = TiviColors.AccentRose
                        ) { actions.onOpenDvr() }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        CcTile("同步订阅", "${state.subscriptionCount} 个", false, Modifier.weight(1f).testTag("cc_sync_sub")) { actions.onSyncSubscriptions() }
                        CcTile("同步 EPG", "节目单", false, Modifier.weight(1f).testTag("cc_sync_epg")) { actions.onSyncEpg() }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        CcTile("重置测速", "清除缓存", false, Modifier.weight(1f).testTag("cc_reset_health")) { actions.onResetSourceHealth() }
                        CcTile("恢复内置源", "补全官方", false, Modifier.weight(1f).testTag("cc_restore_builtin")) { actions.onRestoreBuiltinSources() }
                    }
                    Text(
                        "定时休眠",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = TiviColors.TextMuted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    val timers = listOf(0, 15, 30, 60, 90, 120)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(TiviColors.GlassRecessed)
                            .padding(3.dp)
                    ) {
                        timers.forEach { mins ->
                            val active = state.sleepTimerMinutes == mins
                            GlassActionButton(
                                onClick = { actions.onSetSleepTimer(mins) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                containerColor = if (active) TiviColors.AccentBlue else Color.Transparent,
                                borderColor = Color.Transparent,
                                shape = RoundedCornerShape(11.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = if (mins == 0) "关" else "${mins}m",
                                    style = TextStyle(
                                        fontFamily = TiviInterFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (state.hasCrashReport) {
                        GlassActionButton(
                            onClick = actions::onShowCrashReport,
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = TiviColors.AccentRose.copy(alpha = 0.22f),
                            borderColor = TiviColors.AccentRose.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("查看上次异常崩溃日志", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TiviColors.TextPrimary)
                        }
                    }
                }

                // Column 3: LAN Remote QR Card
                Column(
                    modifier = Modifier
                        .width(168.dp)
                        .liquidGlass(shape = RoundedCornerShape(20.dp), tier = GlassTier.Module)
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "手机扫码遥控",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TiviColors.TextPrimary
                    )
                    GlassActionButton(
                        onClick = actions::onOpenQrZoom,
                        modifier = Modifier
                            .size(128.dp)
                            .testTag("cc_qr_zoom"),
                        containerColor = Color.White,
                        borderColor = Color.Transparent,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(6.dp)
                    ) {
                        val bmp = state.qrBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "手机扫码遥控二维码",
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                Icons.Rounded.QrCode2,
                                contentDescription = "二维码加载中",
                                tint = Color(0xFF111827),
                                modifier = Modifier.size(64.dp)
                            )
                        }
                    }
                    Text(
                        text = state.remoteUrl.ifBlank { "等待局域网连接" },
                        style = TextStyle(
                            fontFamily = TiviInterFamily,
                            fontSize = 10.5.sp,
                            color = TiviColors.AccentBlueSoft,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (state.remoteClientCount > 0) "已连接 ${state.remoteClientCount} 台" else "轻触放大扫码",
                        fontSize = 10.5.sp,
                        color = if (state.remoteClientCount > 0) TiviColors.AccentEmerald else TiviColors.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun CcTile(
    title: String,
    subtitle: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    accentColor: Color = TiviColors.AccentBlue,
    onClick: () -> Unit
) {
    GlassActionButton(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        containerColor = if (active) accentColor.copy(alpha = 0.88f) else TiviColors.GlassCard,
        borderColor = if (active) Color.White.copy(alpha = 0.38f) else TiviColors.GlassStroke,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = TextStyle(
                    fontFamily = TiviInterFamily,
                    fontSize = 10.5.sp,
                    color = if (active) Color(0xE6FFFFFF) else TiviColors.TextMuted,
                    fontFeatureSettings = TABULAR_NUMS
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GlassSlider(
    label: String,
    percent: Int,
    icon: ImageVector,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(icon, label, tint = TiviColors.TextSecondary, modifier = Modifier.size(14.dp))
            Text(label, fontSize = 11.sp, color = TiviColors.TextSecondary)
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${percent.coerceIn(0, 100)}%",
                style = TextStyle(
                    fontFamily = TiviInterFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TiviColors.TextPrimary,
                    fontFeatureSettings = TABULAR_NUMS
                )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(CircleShape)
                .background(TiviColors.GlassRecessed)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onChange((ratio * 100f).toInt())
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onChange((ratio * 100f).toInt())
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(percent.coerceIn(0, 100) / 100f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Color(0xEBFFFFFF))
            )
        }
    }
}
