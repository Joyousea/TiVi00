package com.example.ui.tv

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.example.dvr.StreamRecorderMath
import com.example.model.EngineType
import com.example.ui.ChannelLogoDrawable

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun GlassActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = TiviColors.GlassModule,
    focusedContainerColor: Color = Color.White,
    contentColor: Color = TiviColors.TextPrimary,
    focusedContentColor: Color = TiviColors.TextOnFocus,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    borderColor: Color = TiviColors.GlassStroke,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = containerColor,
            focusedContainerColor = focusedContainerColor,
            contentColor = contentColor,
            focusedContentColor = focusedContentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.4f),
            disabledContentColor = contentColor.copy(alpha = 0.4f)
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(0.75.dp, borderColor)),
            focusedBorder = Border(BorderStroke(1.5.dp, TiviColors.GlassStrokeFocused))
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f)
    ) {
        Box(
            modifier = Modifier.padding(PaddingValues(horizontal = 10.dp, vertical = 6.dp)),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun QuickBarCapsule(
    state: TiviUiState,
    actions: TiviActions,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(TiviColors.GlassPanel)
            .border(0.75.dp, TiviColors.GlassStroke, RoundedCornerShape(24.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        QuickIconBtn(Icons.AutoMirrored.Rounded.List, "频道列表", "quick_drawer_button", actions::onOpenDrawer)
        QuickIconBtn(Icons.Rounded.Tune, "切换线路", "quick_sources_button", actions::onOpenSources)
        QuickIconBtn(
            icon = Icons.Rounded.FiberManualRecord,
            desc = if (state.activeRecording != null) "录制管理" else "录像中心",
            tag = "quick_dvr_button",
            tint = if (state.activeRecording != null) TiviColors.AccentRose else TiviColors.TextPrimary,
            onClick = actions::onOpenDvr
        )
        QuickIconBtn(Icons.Rounded.Add, "导入源", "quick_import_button", actions::onOpenImport)
        QuickIconBtn(Icons.Rounded.PictureInPictureAlt, "画中画", "quick_pip_button", actions::onTogglePip)
        QuickIconBtn(Icons.Rounded.Refresh, "刷新当前台", "quick_reload_button", actions::onReload)
        QuickIconBtn(Icons.Rounded.Settings, "控制中心", "quick_manage_button", actions::onOpenControlCenter)
    }
}

@Composable
private fun QuickIconBtn(
    icon: ImageVector,
    desc: String,
    tag: String,
    onClick: () -> Unit,
    tint: Color = TiviColors.TextPrimary
) {
    GlassActionButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        containerColor = Color.Transparent,
        borderColor = Color.Transparent,
        contentColor = tint
    ) {
        Icon(imageVector = icon, contentDescription = desc, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun RecStatusPill(
    state: TiviUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state.activeRecording ?: return
    val dur = StreamRecorderMath.formatDuration(active.durationSec)
    val size = StreamRecorderMath.formatBytes(active.bytesWritten)
    GlassActionButton(
        onClick = onClick,
        modifier = modifier.testTag("rec_status_badge"),
        containerColor = Color(0xCC3B0F13),
        borderColor = TiviColors.AccentRose.copy(alpha = 0.7f),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(TiviColors.AccentRose)
            )
            Text(
                text = "REC $dur · $size",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun BottomLeftOsdCard(
    state: TiviUiState,
    actions: TiviActions,
    modifier: Modifier = Modifier
) {
    val channel = state.currentChannel ?: return
    val logoBitmap = remember(channel.id, channel.name, channel.group) {
        ChannelLogoDrawable(ChannelLogoDrawable.resolveSpec(channel.name, channel.group))
            .toBitmap(width = 96, height = 96)
            .asImageBitmap()
    }
    Row(
        modifier = modifier
            .widthIn(min = 264.dp, max = 380.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xE00C1528), Color(0xCC09101E))
                )
            )
            .border(0.75.dp, TiviColors.GlassStroke, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(
            bitmap = logoBitmap,
            contentDescription = channel.name,
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = state.currentChannelNumber.toString().padStart(2, '0'),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TiviColors.AccentBlueSoft
                )
                Text(
                    text = channel.name,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val engineLabel = when (state.currentEngineType) {
                    EngineType.EXO -> "高清直连"
                    EngineType.WEB -> "网页直播"
                    EngineType.AUTO -> "智能双核"
                }
                TinyBadge(engineLabel, TiviColors.AccentBlue.copy(alpha = 0.28f), TiviColors.AccentBlueSoft)
                TinyBadge(
                    state.networkTransportLabel,
                    if (state.networkTransportLabel.contains("QUIC")) TiviColors.AccentEmerald.copy(alpha = 0.24f) else Color(0x28FFFFFF),
                    if (state.networkTransportLabel.contains("QUIC")) TiviColors.AccentEmerald else TiviColors.TextSecondary
                )
                if (state.currentSourceLabel.isNotBlank()) {
                    Text(
                        text = state.currentSourceLabel,
                        fontSize = 10.sp,
                        color = TiviColors.TextMuted,
                        maxLines = 1
                    )
                }
            }
            if (state.epgCurrentTitle.isNotBlank() || state.osdNotice.isNotBlank()) {
                Text(
                    text = state.osdNotice.ifBlank { state.epgCurrentTitle },
                    fontSize = 11.sp,
                    color = if (state.osdNotice.isNotBlank()) TiviColors.AccentAmber else TiviColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (state.epgProgressPercent > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(state.epgProgressPercent.coerceIn(0, 100) / 100f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(TiviColors.AccentBlueSoft)
                    )
                }
            }
        }

        // Stacked Volume & Favorite buttons (compact card footprint per user design)
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassActionButton(
                onClick = actions::onToggleMute,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("osd_mute_button"),
                containerColor = if (state.isMuted) TiviColors.AccentRose.copy(alpha = 0.28f) else Color(0x22FFFFFF),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = if (state.isMuted || state.volumePercent <= 0) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "静音切换",
                    modifier = Modifier.size(18.dp)
                )
            }
            GlassActionButton(
                onClick = actions::onToggleFavoriteCurrent,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("osd_favorite_button"),
                containerColor = if (state.isFavorite) TiviColors.AccentAmber.copy(alpha = 0.25f) else Color(0x22FFFFFF),
                contentColor = if (state.isFavorite) TiviColors.AccentAmber else Color.White,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = if (state.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "收藏当前频道",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun MobileRightDock(
    state: TiviUiState,
    actions: TiviActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(TiviColors.GlassPanel)
            .border(0.75.dp, TiviColors.GlassStroke, RoundedCornerShape(22.dp))
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        QuickIconBtn(Icons.AutoMirrored.Rounded.VolumeUp, "音量加", "dock_vol_up", { actions.onAdjustVolume(1) })
        QuickIconBtn(Icons.AutoMirrored.Rounded.VolumeDown, "音量减", "dock_vol_down", { actions.onAdjustVolume(-1) })
        QuickIconBtn(
            icon = if (state.isTouchLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
            desc = "锁屏开关",
            tag = "dock_lock_button",
            tint = if (state.isTouchLocked) TiviColors.AccentAmber else Color.White,
            onClick = actions::onToggleTouchLock
        )
    }
}

@Composable
fun NumericJumpCard(buffer: String, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = buffer.isNotEmpty(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(TiviColors.GlassPanel)
                .border(1.dp, TiviColors.AccentBlueSoft.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            Text(
                text = buffer,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun FloatingPillBanner(text: String, modifier: Modifier = Modifier, testTag: String = "floating_banner") {
    AnimatedVisibility(
        visible = text.isNotBlank(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .testTag(testTag)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xE00B1324))
                .border(0.75.dp, TiviColors.GlassStroke, RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Text(
                text = text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TinyBadge(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 5.dp, vertical = 1.5.dp)
    ) {
        Text(text = text, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1)
    }
}
