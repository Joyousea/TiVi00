package com.example.ui.tv

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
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
    containerColor: Color = TiviColors.GlassCardElevated,
    focusedContainerColor: Color = TiviColors.FocusSurface,
    contentColor: Color = TiviColors.TextPrimary,
    focusedContentColor: Color = TiviColors.TextOnFocus,
    shape: Shape = RoundedCornerShape(14.dp),
    borderColor: Color = TiviColors.GlassStroke,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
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
            disabledContainerColor = containerColor.copy(alpha = 0.35f),
            disabledContentColor = contentColor.copy(alpha = 0.38f)
        ),
        border = ClickableSurfaceDefaults.border(
            border = if (borderColor == Color.Transparent) {
                Border.None
            } else {
                Border(BorderStroke(0.6.dp, borderColor))
            },
            focusedBorder = Border(BorderStroke(1.dp, TiviColors.GlassStrokeFocused))
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.045f)
    ) {
        Box(
            modifier = Modifier.padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

/**
 * Top-right Liquid Glass capsule toolbar.
 * The record/DVR control has been moved into the right vertical rail (MobileRightDock)
 * so this capsule stays clean, balanced, and focused on navigation & player utilities.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun QuickBarCapsule(
    state: TiviUiState,
    actions: TiviActions,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .liquidGlass(shape = CircleShape, tier = GlassTier.Chrome)
            .padding(horizontal = 5.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        QuickIconBtn(Icons.AutoMirrored.Rounded.List, "频道列表", "quick_drawer_button", actions::onOpenDrawer)
        QuickIconBtn(Icons.Rounded.Tune, "切换线路", "quick_sources_button", actions::onOpenSources)
        QuickIconBtn(Icons.Rounded.Add, "导入直播源", "quick_import_button", actions::onOpenImport)
        QuickIconBtn(Icons.Rounded.PictureInPictureAlt, "画中画", "quick_pip_button", actions::onTogglePip)
        QuickIconBtn(Icons.Rounded.Refresh, "刷新当前台", "quick_reload_button", actions::onReload)
        QuickIconBtn(Icons.Rounded.Widgets, "控制中心", "quick_manage_button", actions::onOpenControlCenter)
    }
}

@Composable
private fun QuickIconBtn(
    icon: ImageVector,
    desc: String,
    tag: String,
    onClick: () -> Unit,
    tint: Color = TiviColors.TextPrimary,
    containerColor: Color = Color.Transparent,
    borderColor: Color = Color.Transparent
) {
    GlassActionButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .testTag(tag),
        shape = CircleShape,
        containerColor = containerColor,
        borderColor = borderColor,
        contentColor = tint,
        contentPadding = PaddingValues(0.dp)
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
    val pulse = rememberInfiniteTransition(label = "rec_pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rec_dot_alpha"
    )
    GlassActionButton(
        onClick = onClick,
        modifier = modifier.testTag("rec_status_badge"),
        containerColor = Color(0xBA2A0D10),
        borderColor = TiviColors.AccentRose.copy(alpha = 0.55f),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(TiviColors.AccentRose)
            )
            Text(
                text = "REC $dur · $size",
                style = TextStyle(
                    fontFamily = TiviInterFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TiviColors.TextPrimary,
                    fontFeatureSettings = TABULAR_NUMS
                ),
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
            .toBitmap(width = 104, height = 104)
            .asImageBitmap()
    }
    Row(
        modifier = modifier
            .widthIn(min = 280.dp, max = 410.dp)
            .liquidGlass(shape = RoundedCornerShape(24.dp), tier = GlassTier.Chrome)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            bitmap = logoBitmap,
            contentDescription = channel.name,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = state.currentChannelNumber.toString().padStart(2, '0'),
                    style = TextStyle(
                        fontFamily = TiviInterFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TiviColors.AccentBlueSoft,
                        fontFeatureSettings = TABULAR_NUMS
                    )
                )
                Text(
                    text = channel.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp,
                    color = TiviColors.TextPrimary,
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
                TinyBadge(engineLabel, TiviColors.AccentBlue.copy(alpha = 0.22f), TiviColors.AccentBlueSoft)
                val isQuic = state.networkTransportLabel.contains("QUIC")
                TinyBadge(
                    state.networkTransportLabel,
                    if (isQuic) TiviColors.AccentEmerald.copy(alpha = 0.20f) else Color(0x1FFFFFFF),
                    if (isQuic) TiviColors.AccentEmerald else TiviColors.TextSecondary
                )
                if (state.currentSourceLabel.isNotBlank()) {
                    Text(
                        text = state.currentSourceLabel,
                        fontSize = 11.sp,
                        color = TiviColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (state.epgCurrentTitle.isNotBlank() || state.osdNotice.isNotBlank()) {
                Text(
                    text = state.osdNotice.ifBlank { state.epgCurrentTitle },
                    fontSize = 11.5.sp,
                    color = if (state.osdNotice.isNotBlank()) TiviColors.AccentAmber else TiviColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (state.epgProgressPercent > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 1.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color(0x28FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(state.epgProgressPercent.coerceIn(0, 100) / 100f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.85f))
                    )
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassActionButton(
                onClick = actions::onToggleMute,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("osd_mute_button"),
                containerColor = if (state.isMuted) TiviColors.AccentRose.copy(alpha = 0.24f) else Color(0x1AFFFFFF),
                borderColor = if (state.isMuted) TiviColors.AccentRose.copy(alpha = 0.5f) else Color.Transparent,
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = if (state.isMuted || state.volumePercent <= 0) {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = "静音切换",
                    modifier = Modifier.size(18.dp)
                )
            }
            GlassActionButton(
                onClick = actions::onToggleFavoriteCurrent,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("osd_favorite_button"),
                containerColor = if (state.isFavorite) TiviColors.AccentAmber.copy(alpha = 0.22f) else Color(0x1AFFFFFF),
                borderColor = if (state.isFavorite) TiviColors.AccentAmber.copy(alpha = 0.45f) else Color.Transparent,
                contentColor = if (state.isFavorite) TiviColors.AccentAmber else TiviColors.TextPrimary,
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp)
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

/**
 * Right vertical Liquid Glass dock housing the relocated Record/DVR button,
 * Volume +/- steppers, and Touch Lock toggle.
 */
@Composable
fun MobileRightDock(
    state: TiviUiState,
    actions: TiviActions,
    modifier: Modifier = Modifier
) {
    val isRec = state.activeRecording != null
    val pulse = rememberInfiniteTransition(label = "dock_rec_pulse")
    val recAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dock_rec_alpha"
    )
    Column(
        modifier = modifier
            .liquidGlass(shape = CircleShape, tier = GlassTier.Chrome)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Relocated Record / DVR button at top of right vertical rail
        QuickIconBtn(
            icon = Icons.Rounded.FiberManualRecord,
            desc = if (isRec) "录制中，打开录像中心" else "录像中心",
            tag = "dock_dvr_button",
            tint = if (isRec) TiviColors.AccentRose.copy(alpha = recAlpha) else TiviColors.AccentRose,
            containerColor = if (isRec) TiviColors.AccentRose.copy(alpha = 0.22f) else Color.Transparent,
            borderColor = if (isRec) TiviColors.AccentRose.copy(alpha = 0.55f) else Color.Transparent,
            onClick = actions::onOpenDvr
        )
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(0.75.dp)
                .background(TiviColors.GlassDivider)
        )
        QuickIconBtn(Icons.AutoMirrored.Rounded.VolumeUp, "音量加", "dock_vol_up", { actions.onAdjustVolume(1) })
        QuickIconBtn(Icons.AutoMirrored.Rounded.VolumeDown, "音量减", "dock_vol_down", { actions.onAdjustVolume(-1) })
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(0.75.dp)
                .background(TiviColors.GlassDivider)
        )
        QuickIconBtn(
            icon = if (state.isTouchLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
            desc = "锁屏开关",
            tag = "dock_lock_button",
            tint = if (state.isTouchLocked) TiviColors.AccentAmber else TiviColors.TextPrimary,
            containerColor = if (state.isTouchLocked) TiviColors.AccentAmber.copy(alpha = 0.20f) else Color.Transparent,
            borderColor = if (state.isTouchLocked) TiviColors.AccentAmber.copy(alpha = 0.45f) else Color.Transparent,
            onClick = actions::onToggleTouchLock
        )
    }
}

@Composable
fun NumericJumpCard(buffer: String, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = buffer.isNotEmpty(),
        enter = fadeIn(tween(150)) + scaleIn(spring(stiffness = Spring.StiffnessMediumLow), initialScale = 0.92f),
        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .liquidGlass(
                    shape = RoundedCornerShape(22.dp),
                    tier = GlassTier.Chrome,
                    accentRim = TiviColors.AccentBlueSoft.copy(alpha = 0.55f)
                )
                .padding(horizontal = 26.dp, vertical = 14.dp)
        ) {
            Text(
                text = buffer,
                style = TextStyle(
                    fontFamily = TiviInterFamily,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color = TiviColors.TextPrimary,
                    fontFeatureSettings = TABULAR_NUMS,
                    letterSpacing = 1.sp
                )
            )
        }
    }
}

@Composable
fun FloatingPillBanner(text: String, modifier: Modifier = Modifier, testTag: String = "floating_banner") {
    AnimatedVisibility(
        visible = text.isNotBlank(),
        enter = fadeIn(tween(160)) + scaleIn(spring(stiffness = Spring.StiffnessMediumLow), initialScale = 0.92f),
        exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.94f),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .testTag(testTag)
                .liquidGlass(shape = CircleShape, tier = GlassTier.Chrome)
                .padding(horizontal = 18.dp, vertical = 9.dp)
        ) {
            Text(
                text = text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = TiviColors.TextPrimary,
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
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = TiviInterFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                fontFeatureSettings = TABULAR_NUMS
            ),
            maxLines = 1
        )
    }
}
