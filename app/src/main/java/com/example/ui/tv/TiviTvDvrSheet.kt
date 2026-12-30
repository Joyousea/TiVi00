package com.example.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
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
    val filtered = state.recordings.filter { item ->
        when (state.dvrFilter) {
            DvrRecordingFilter.ALL -> true
            DvrRecordingFilter.COMPLETED -> item.status == RecordingStatus.COMPLETED
            DvrRecordingFilter.CONVERTIBLE_TS -> !item.isMp4Container() && item.canExportToMp4()
            DvrRecordingFilter.PARTIAL -> item.status == RecordingStatus.PARTIAL
        }
    }
    val dateFmt = SimpleDateFormat("MM-dd HH:mm", Locale.US)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TiviColors.GlassScrim)
            .clickable(onClick = actions::onCloseOverlay),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 360.dp, max = 680.dp)
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(22.dp))
                .background(TiviColors.GlassPanel)
                .border(0.85.dp, TiviColors.GlassStroke, RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(14.dp)
                .testTag("dvr_sheet_panel"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header + Record Start/Stop
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("录像中心（DVR）", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        if (active != null) {
                            "正在录制：${active.channelName} · ${StreamRecorderMath.formatDuration(active.durationSec)} · ${StreamRecorderMath.formatBytes(active.bytesWritten)}"
                        } else {
                            "共 ${state.recordings.size} 段录像 · 元数据已迁移至 Room"
                        },
                        fontSize = 11.sp,
                        color = if (active != null) TiviColors.AccentRose else TiviColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassActionButton(
                    onClick = actions::onToggleRecordCurrent,
                    containerColor = if (active != null) TiviColors.AccentRose else TiviColors.AccentBlue,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("dvr_record_toggle_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            if (active != null) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                            contentDescription = if (active != null) "停止录制" else "开始录制",
                            modifier = Modifier.size(16.dp)
                        )
                        Text(if (active != null) "停止" else "录制当前台", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                GlassActionButton(
                    onClick = actions::onCloseOverlay,
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Close, "关闭录像中心", modifier = Modifier.size(18.dp))
                }
            }

            // Compact Policy Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlassActionButton(onClick = actions::onCycleDvrFormat, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                    Text("格式：${state.dvrSettings.format.shortBadge}", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                GlassActionButton(onClick = actions::onCycleDvrQuality, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                    Text("画质：${if (state.dvrSettings.qualityPolicy.name == "BEST") "最高" else "均衡"}", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                GlassActionButton(onClick = actions::onCycleDvrReconnect, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                    Text("续录：${state.dvrSettings.reconnectPolicy.displayName.take(4)}", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                GlassActionButton(onClick = actions::onPickSafFolder, shape = RoundedCornerShape(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Rounded.FolderOpen, "选择保存目录", modifier = Modifier.size(14.dp))
                        Text("目录", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Filter Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DvrRecordingFilter.entries.forEach { f ->
                    val selected = state.dvrFilter == f
                    GlassActionButton(
                        onClick = { actions.onSetDvrFilter(f) },
                        containerColor = if (selected) TiviColors.AccentBlue else Color(0x22FFFFFF),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(f.label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                    Text("当前筛选条件下暂无录像", fontSize = 12.5.sp, color = TiviColors.TextMuted)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
        remuxPct != null -> "转MP4 ${remuxPct}%"
        item.status == RecordingStatus.RECORDING -> "录制中"
        item.status == RecordingStatus.RECONNECTING -> "续录中"
        item.status == RecordingStatus.COMPLETED -> "已完成"
        item.status == RecordingStatus.PARTIAL -> "已保留"
        else -> "已中断"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TiviColors.GlassCard)
            .border(0.75.dp, TiviColors.GlassStroke, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (item.programTitle.isNotBlank()) "${item.channelName} · ${item.programTitle}" else item.channelName,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                TinyBadge(item.displayFormatTag(), TiviColors.AccentRose.copy(alpha = 0.35f), Color.White)
                TinyBadge(statusText, TiviColors.AccentBlue.copy(alpha = 0.25f), TiviColors.AccentBlueSoft)
            }
            Text(
                listOf(
                    dateText,
                    StreamRecorderMath.formatDuration(item.durationSec),
                    StreamRecorderMath.formatBytes(item.bytesWritten),
                    item.storageLabel
                ).filter { it.isNotBlank() }.joinToString(" · "),
                fontSize = 10.5.sp,
                color = TiviColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        GlassActionButton(onClick = onExport, enabled = canOperate, shape = RoundedCornerShape(10.dp)) {
            Text(if (remuxPct != null) "${remuxPct}%" else if (item.isMp4Container()) "导出" else "转MP4", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        GlassActionButton(
            onClick = onPlay,
            enabled = canOperate,
            containerColor = TiviColors.AccentBlue,
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Rounded.PlayArrow, "回放录像", modifier = Modifier.size(18.dp))
        }
        GlassActionButton(
            onClick = onDelete,
            enabled = !isActive && remuxPct == null,
            modifier = Modifier.size(48.dp),
            containerColor = TiviColors.AccentRose.copy(alpha = 0.2f),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Rounded.Delete, "删除录像", tint = TiviColors.AccentRose, modifier = Modifier.size(16.dp))
        }
    }
}
