package com.example.ui.tv

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.example.model.EngineType
import java.net.URI

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TiviTvSourcePicker(
    state: TiviUiState,
    actions: TiviActions,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TiviColors.GlassScrim)
            .clickable(onClick = actions::onCloseOverlay),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 320.dp, max = 460.dp)
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(22.dp))
                .background(TiviColors.GlassPanel)
                .border(0.85.dp, TiviColors.GlassStroke, RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(14.dp)
                .testTag("source_picker_panel"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("切换播放线路", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        state.currentChannel?.name.orEmpty(),
                        fontSize = 11.5.sp,
                        color = TiviColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassActionButton(
                    onClick = actions::onCloseOverlay,
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Close, "关闭线路选择", modifier = Modifier.size(18.dp))
                }
            }

            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(state.sourceEntries, key = { it.index }) { entry ->
                    val src = entry.source
                    val host = runCatching { URI(src.url.trim()).host.orEmpty().removePrefix("www.") }.getOrDefault("")
                    val engineText = when (src.engine) {
                        EngineType.EXO -> "高清直连"
                        EngineType.WEB -> "网页直播"
                        EngineType.AUTO -> "智能双核"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GlassActionButton(
                            onClick = { actions.onSelectSource(entry.index) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("source_item_${entry.index}"),
                            containerColor = if (entry.isActive) TiviColors.AccentBlue.copy(alpha = 0.34f) else TiviColors.GlassCard,
                            borderColor = if (entry.isActive) TiviColors.AccentBlueSoft else TiviColors.GlassStroke,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TinyBadge("L${entry.index + 1}", Color(0x28FFFFFF), TiviColors.AccentBlueSoft)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        src.label.ifBlank { "线路 ${entry.index + 1}" },
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        buildString {
                                            if (entry.isActive) append("当前播放 · ")
                                            append(host.ifBlank { "直播源" })
                                            if (entry.healthLabel.isNotBlank()) append(" · ${entry.healthLabel}")
                                        },
                                        fontSize = 10.sp,
                                        color = TiviColors.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TinyBadge(engineText, Color(0x22FFFFFF), TiviColors.TextSecondary)
                                if (entry.isActive) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "当前线路",
                                        tint = TiviColors.AccentEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        if (state.sourceEntries.size > 1) {
                            GlassActionButton(
                                onClick = { actions.onDeleteSource(entry.index) },
                                modifier = Modifier.size(48.dp),
                                containerColor = TiviColors.AccentRose.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, "删除该线路", tint = TiviColors.AccentRose, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TiviTvImportSheet(
    state: TiviUiState,
    actions: TiviActions,
    modifier: Modifier = Modifier
) {
    val importState = state.importState
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TiviColors.GlassScrim)
            .clickable(onClick = actions::onCloseOverlay),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 340.dp, max = 560.dp)
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(22.dp))
                .background(TiviColors.GlassPanel)
                .border(0.85.dp, TiviColors.GlassStroke, RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(16.dp)
                .testTag("native_import_panel"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("导入直播源 / YouTube 列表", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                GlassActionButton(
                    onClick = actions::onPickLocalImportFile,
                    modifier = Modifier.testTag("import_pick_file_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.FolderOpen, "选择本地文件", modifier = Modifier.size(16.dp))
                        Text("本地文件", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(modifier = Modifier.size(6.dp))
                GlassActionButton(
                    onClick = actions::onCloseOverlay,
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Close, "关闭导入窗口", modifier = Modifier.size(18.dp))
                }
            }

            // Group input
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TiviColors.GlassModule)
                    .border(0.75.dp, TiviColors.GlassStroke, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                BasicTextField(
                    value = importState.groupName,
                    onValueChange = actions::onImportGroupChanged,
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = TiviInterFamily, fontSize = 13.sp, color = Color.White),
                    cursorBrush = SolidColor(TiviColors.AccentBlueSoft),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_group_input"),
                    decorationBox = { inner ->
                        if (importState.groupName.isEmpty()) {
                            Text("分组名称（例如：我的频道）", fontSize = 12.5.sp, color = TiviColors.TextMuted)
                        }
                        inner()
                    }
                )
            }

            // Text / URL / YouTube share text box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TiviColors.GlassModule)
                    .border(0.75.dp, TiviColors.GlassStroke, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                BasicTextField(
                    value = importState.rawText,
                    onValueChange = actions::onImportTextChanged,
                    textStyle = TextStyle(fontFamily = TiviInterFamily, fontSize = 12.5.sp, color = Color.White),
                    cursorBrush = SolidColor(TiviColors.AccentBlueSoft),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("import_text_input"),
                    decorationBox = { inner ->
                        if (importState.rawText.isEmpty()) {
                            Text(
                                "粘贴 M3U/TXT 列表、直播流 URL，或 YouTube 作者主页/播放列表地址（支持网页版与 m.youtube.com 移动端链接）",
                                fontSize = 12.sp,
                                color = TiviColors.TextMuted
                            )
                        }
                        inner()
                    }
                )
            }

            Text(
                text = importState.previewSummary,
                fontSize = 11.5.sp,
                color = TiviColors.AccentBlueSoft,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                GlassActionButton(
                    onClick = actions::onCloseOverlay,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("取消", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.size(8.dp))
                GlassActionButton(
                    onClick = actions::onConfirmImport,
                    enabled = !importState.isBusy,
                    containerColor = TiviColors.AccentBlue,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("import_confirm_button")
                ) {
                    Text(
                        if (importState.isBusy) "正在解析导入…" else "确认导入",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TiviTvQrZoomOverlay(
    state: TiviUiState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xBB030916))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(TiviColors.GlassPanel)
                .border(1.dp, TiviColors.GlassStroke, RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .padding(horizontal = 28.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("手机扫码遥控与推送直播源", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            state.qrBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "放大的扫码遥控二维码",
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .padding(10.dp)
                )
            }
            Text(state.remoteUrl, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TiviColors.AccentBlueSoft)
            Text("确保手机与本机在同一 Wi-Fi / 热点下", fontSize = 11.sp, color = TiviColors.TextMuted)
            GlassActionButton(onClick = onClose, shape = RoundedCornerShape(12.dp)) {
                Text("关闭", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TiviTvDialogOverlay(
    dialog: TiviDialogState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TiviColors.GlassScrim)
            .clickable(onClick = {
                dialog.onDismiss?.invoke()
                onDismiss()
            }),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 300.dp, max = 500.dp)
                .fillMaxWidth(0.84f)
                .clip(RoundedCornerShape(22.dp))
                .background(TiviColors.GlassPanel)
                .border(0.85.dp, TiviColors.GlassStroke, RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(dialog.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            if (dialog.message.isNotBlank()) {
                Column(modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                    Text(dialog.message, fontSize = 12.5.sp, color = TiviColors.TextSecondary)
                }
            }
            if (dialog.options.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dialog.options.forEach { opt ->
                        GlassActionButton(
                            onClick = {
                                onDismiss()
                                opt.onSelect()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = if (opt.destructive) TiviColors.AccentRose.copy(alpha = 0.25f) else TiviColors.GlassModule,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                opt.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (opt.destructive) Color(0xFFFFD6D3) else Color.White
                            )
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                dialog.secondaryLabel?.let { label ->
                    GlassActionButton(
                        onClick = {
                            onDismiss()
                            dialog.onSecondary?.invoke()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                dialog.primaryLabel?.let { label ->
                    Spacer(modifier = Modifier.size(8.dp))
                    GlassActionButton(
                        onClick = {
                            onDismiss()
                            dialog.onPrimary?.invoke()
                        },
                        containerColor = if (dialog.primaryDestructive) TiviColors.AccentRose else TiviColors.AccentBlue,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}
