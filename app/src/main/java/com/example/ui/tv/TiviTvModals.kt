package com.example.ui.tv

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
            .clickable(onClick = actions::onCloseOverlay)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 340.dp, max = 480.dp)
                .fillMaxWidth(0.86f)
                .liquidGlass(shape = RoundedCornerShape(28.dp), tier = GlassTier.Sheet)
                .clickable(enabled = false) {}
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .testTag("source_picker_panel"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "切换播放线路",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        color = TiviColors.TextPrimary
                    )
                    Text(
                        state.currentChannel?.name.orEmpty(),
                        fontSize = 12.sp,
                        color = TiviColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassActionButton(
                    onClick = actions::onCloseOverlay,
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Rounded.Close, "关闭线路选择", modifier = Modifier.size(18.dp))
                }
            }

            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GlassActionButton(
                            onClick = { actions.onSelectSource(entry.index) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("source_item_${entry.index}"),
                            containerColor = if (entry.isActive) TiviColors.AccentBlue.copy(alpha = 0.28f) else TiviColors.GlassCard,
                            borderColor = if (entry.isActive) TiviColors.AccentBlueSoft.copy(alpha = 0.6f) else TiviColors.GlassStroke,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TinyBadge("L${entry.index + 1}", Color(0x22FFFFFF), TiviColors.AccentBlueSoft)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        src.label.ifBlank { "线路 ${entry.index + 1}" },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        buildString {
                                            if (entry.isActive) append("当前播放 · ")
                                            append(host.ifBlank { "直播源" })
                                            if (entry.healthLabel.isNotBlank()) append(" · ${entry.healthLabel}")
                                        },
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
                                TinyBadge(engineText, Color(0x1CFFFFFF), TiviColors.TextSecondary)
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
                                containerColor = TiviColors.AccentRose.copy(alpha = 0.16f),
                                borderColor = TiviColors.AccentRose.copy(alpha = 0.35f),
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp)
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
            .clickable(onClick = actions::onCloseOverlay)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 360.dp, max = 580.dp)
                .fillMaxWidth(0.9f)
                .liquidGlass(shape = RoundedCornerShape(28.dp), tier = GlassTier.Sheet)
                .clickable(enabled = false) {}
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .testTag("native_import_panel"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "导入直播源",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    color = TiviColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                GlassActionButton(
                    onClick = actions::onPickLocalImportFile,
                    modifier = Modifier.testTag("import_pick_file_button"),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.FolderOpen, "选择本地文件", modifier = Modifier.size(15.dp))
                        Text("本地文件", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(modifier = Modifier.size(6.dp))
                GlassActionButton(
                    onClick = actions::onCloseOverlay,
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Rounded.Close, "关闭导入窗口", modifier = Modifier.size(18.dp))
                }
            }

            // Recessed Apple pill group input
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(TiviColors.GlassRecessed)
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                BasicTextField(
                    value = importState.groupName,
                    onValueChange = actions::onImportGroupChanged,
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = TiviInterFamily, fontSize = 13.5.sp, color = TiviColors.TextPrimary),
                    cursorBrush = SolidColor(TiviColors.AccentBlueSoft),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_group_input"),
                    decorationBox = { inner ->
                        if (importState.groupName.isEmpty()) {
                            Text("分组名称（例如：我的频道）", fontSize = 13.sp, color = TiviColors.TextMuted)
                        }
                        inner()
                    }
                )
            }

            // Recessed text area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(TiviColors.GlassRecessed)
                    .padding(14.dp)
            ) {
                BasicTextField(
                    value = importState.rawText,
                    onValueChange = actions::onImportTextChanged,
                    textStyle = TextStyle(fontFamily = TiviInterFamily, fontSize = 13.sp, color = TiviColors.TextPrimary),
                    cursorBrush = SolidColor(TiviColors.AccentBlueSoft),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("import_text_input"),
                    decorationBox = { inner ->
                        if (importState.rawText.isEmpty()) {
                            Text(
                                "粘贴 M3U/TXT 列表、直播流 URL，或 YouTube 频道/播放列表链接（支持网页版与移动端链接）",
                                fontSize = 12.5.sp,
                                color = TiviColors.TextMuted
                            )
                        }
                        inner()
                    }
                )
            }

            Text(
                text = importState.previewSummary,
                fontSize = 12.sp,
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
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text("取消", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(modifier = Modifier.size(8.dp))
                GlassActionButton(
                    onClick = actions::onConfirmImport,
                    enabled = !importState.isBusy,
                    containerColor = TiviColors.AccentBlue,
                    borderColor = Color.White.copy(alpha = 0.25f),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("import_confirm_button")
                ) {
                    Text(
                        if (importState.isBusy) "正在解析导入…" else "确认导入",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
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
            .background(Color(0xAD020408))
            .clickable(onClick = onClose)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .liquidGlass(shape = RoundedCornerShape(30.dp), tier = GlassTier.Sheet)
                .clickable(enabled = false) {}
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "手机扫码遥控",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                color = TiviColors.TextPrimary
            )
            state.qrBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "放大的扫码遥控二维码",
                    modifier = Modifier
                        .size(224.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .padding(12.dp)
                )
            }
            Text(
                state.remoteUrl,
                style = TextStyle(
                    fontFamily = TiviInterFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TiviColors.AccentBlueSoft,
                    fontFeatureSettings = TABULAR_NUMS
                )
            )
            Text("请确保手机与电视处于同一 Wi-Fi 网络", fontSize = 12.sp, color = TiviColors.TextMuted)
            GlassActionButton(
                onClick = onClose,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
            ) {
                Text("关闭", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
            })
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 320.dp, max = 500.dp)
                .fillMaxWidth(0.84f)
                .liquidGlass(shape = RoundedCornerShape(28.dp), tier = GlassTier.Sheet)
                .clickable(enabled = false) {}
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                dialog.title,
                fontSize = 17.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                color = TiviColors.TextPrimary
            )
            if (dialog.message.isNotBlank()) {
                Column(modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                    Text(dialog.message, fontSize = 13.sp, color = TiviColors.TextSecondary)
                }
            }
            if (dialog.options.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    dialog.options.forEach { opt ->
                        GlassActionButton(
                            onClick = {
                                onDismiss()
                                opt.onSelect()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = if (opt.destructive) TiviColors.AccentRose.copy(alpha = 0.20f) else TiviColors.GlassCard,
                            borderColor = if (opt.destructive) TiviColors.AccentRose.copy(alpha = 0.42f) else TiviColors.GlassStroke,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Text(
                                opt.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (opt.destructive) Color(0xFFFFD6D3) else TiviColors.TextPrimary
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
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
                        borderColor = Color.White.copy(alpha = 0.25f),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }
}
