package com.example.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.example.dvr.DvrRecordingFilter
import com.example.dvr.RecordingItem
import com.example.dvr.RecordingStatus
import com.example.dvr.StreamRecorderMath
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TiviTvDvrSheet(
    state: TiviUiState,
    actions: TiviActions,
    modifier: Modifier = Modifier
) {
    val active = state.activeRecording
    val filtered = remember(state.recordings, state.dvrFilter) {
        state.recordings.filter { item ->
            when (state.dvrFilter) {
                DvrRecordingFilter.ALL -> true
                DvrRecordingFilter.COMPLETED -> item.status == RecordingStatus.COMPLETED
                DvrRecordingFilter.CONVERTIBLE_TS -> !item.isMp4Container() && item.canExportToMp4()
                DvrRecordingFilter.PARTIAL -> item.status == RecordingStatus.PARTIAL
            }
        }
    }
    val dateFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.US) }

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
                .widthIn(min = 380.dp, max = 720.dp)
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f)
                .liquidGlass(shape = RoundedCornerShape(28.dp), tier = GlassTier.Sheet)
                .clickable(enabled = false) {}
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .testTag("dvr_sheet_panel"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Record Start/Stop
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "录像中心",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        color = TiviColors.TextPrimary
                    )
                    Text(
                        if (active != null) {
                            "正在录制：${active.channelName} · ${StreamRecorderMath.formatDuration(active.durationSec)} · ${StreamRecorderMath.formatBytes(active.bytesWritten)}"
                        } else {
                            "共 ${state.recordings.size} 段录像 · 本地安全存储"
                        },
                        style = TextStyle(
                            fontFamily = TiviInterFamily,
                            fontSize = 11.5.sp,
                            color = if (active != null) TiviColors.AccentRose else TiviColors.TextMuted,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassActionButton(
                    onClick = actions::onToggleRecordCurrent,
                    containerColor = if (active != null) TiviColors.AccentRose else TiviColors.AccentBlue,
                    borderColor = Color.White.copy(alpha = 0.25f),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("dvr_record_toggle_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            if (active != null) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                            contentDescription = if (active != null) "停止录制" else "开始录制",
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            if (active != null) "停止录制" else "录制当前台",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
                GlassActionButton(
                    onClick = actions::onCloseOverlay,
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Rounded.Close, "关闭录像中心", modifier = Modifier.size(18.dp))
                }
            }

            // Policy Capsule Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassActionButton(
                    onClick = actions::onCycleDvrFormat,
                    modifier = Modifier.weight(1f),
                    containerColor = TiviColors.GlassCard,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("格式 · ${state.dvrSettings.format.shortBadge}", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                }
                GlassActionButton(
                    onClick = actions::onCycleDvrQuality,
                    modifier = Modifier.weight(1f),
                    containerColor = TiviColors.GlassCard,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("画质 · ${if (state.dvrSettings.qualityPolicy.name == "BEST") "最高" else "均衡"}", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                }
                GlassActionButton(
                    onClick = actions::onCycleDvrReconnect,
                    modifier = Modifier.weight(1f),
                    containerColor = TiviColors.GlassCard,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("续录 · ${state.dvrSettings.reconnectPolicy.displayName.take(4)}", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                }
                GlassActionButton(
                    onClick = actions::onPickSafFolder,
                    containerColor = TiviColors.GlassCard,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.FolderOpen, "选择保存目录", modifier = Modifier.size(15.dp))
                        Text("目录", fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Apple Segmented Filter Control
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(TiviColors.GlassRecessed)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DvrRecordingFilter.entries.forEach { f ->
                    val selected = state.dvrFilter == f
                    GlassActionButton(
                        onClick = { actions.onSetDvrFilter(f) },
                        modifier = Modifier.weight(1f),
                        containerColor = if (selected) TiviColors.GlassCardElevated else Color.Transparent,
                        borderColor = if (selected) TiviColors.GlassStrokeStrong else Color.Transparent,
                        shape = CircleShape,
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text(
                            f.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            // Recordings List
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.FiberManualRecord,
                            contentDescription = null,
                            tint = TiviColors.TextMuted.copy(alpha = 0.5f),
                            modifier = Modifier.size(32.dp)
                        )
                        Text("当前筛选条件下暂无录像", fontSize = 13.sp, color = TiviColors.TextMuted)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        DvrRowCard(
                            item = item,
                            remuxPct = state.remuxProgressMap[item.id],
                            dateText = if (item.startedAtMs > 0L) dateFmt.format(Date(item.startedAtMs)) else "",
                            onPlay = { actions.onPlayRecording(item) },
                            onExport = { actions.onExportRecordingMp4(item) },
                            onDelete = { actions.onDeleteRecording(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DvrRowCard(
    item: RecordingItem,
    remuxPct: Int?,
    dateText: String,
    onPlay: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val isActive = item.status == RecordingStatus.RECORDING || item.status == RecordingStatus.RECONNECTING
    val canOperate = !isActive && remuxPct == null && item.bytesWritten > 0L
    val statusText = when {
        remuxPct != null -> "转MP4 $remuxPct%"
        item.status == RecordingStatus.RECORDING -> "录制中"
        item.status == RecordingStatus.RECONNECTING -> "续录中"
        item.status == RecordingStatus.COMPLETED -> "已完成"
        item.status == RecordingStatus.PARTIAL -> "已保留"
        else -> "已中断"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(shape = RoundedCornerShape(16.dp), tier = GlassTier.Card)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (item.programTitle.isNotBlank()) "${item.channelName} · ${item.programTitle}" else item.channelName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TiviColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                TinyBadge(item.displayFormatTag(), TiviColors.AccentRose.copy(alpha = 0.28f), TiviColors.TextPrimary)
                TinyBadge(statusText, TiviColors.AccentBlue.copy(alpha = 0.20f), TiviColors.AccentBlueSoft)
            }
            Text(
                listOf(
                    dateText,
                    StreamRecorderMath.formatDuration(item.durationSec),
                    StreamRecorderMath.formatBytes(item.bytesWritten),
                    item.storageLabel
                ).filter { it.isNotBlank() }.joinToString(" · "),
                style = TextStyle(
                    fontFamily = TiviInterFamily,
                    fontSize = 11.sp,
                    color = TiviColors.TextMuted,
                    fontFeatureSettings = TABULAR_NUMS
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        GlassActionButton(
            onClick = onExport,
            enabled = canOperate,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                if (remuxPct != null) "$remuxPct%" else if (item.isMp4Container()) "导出" else "转MP4",
                style = TextStyle(
                    fontFamily = TiviInterFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = TABULAR_NUMS
                )
            )
        }
        GlassActionButton(
            onClick = onPlay,
            enabled = canOperate,
            containerColor = TiviColors.AccentBlue,
            borderColor = Color.Transparent,
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(Icons.Rounded.PlayArrow, "回放录像", modifier = Modifier.size(20.dp))
        }
        GlassActionButton(
            onClick = onDelete,
            enabled = !isActive && remuxPct == null,
            modifier = Modifier.size(48.dp),
            containerColor = TiviColors.AccentRose.copy(alpha = 0.16f),
            borderColor = TiviColors.AccentRose.copy(alpha = 0.35f),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(Icons.Rounded.Delete, "删除录像", tint = TiviColors.AccentRose, modifier = Modifier.size(17.dp))
        }
    }
}
