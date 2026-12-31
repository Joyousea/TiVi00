package com.example.ui.tv

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.core.graphics.drawable.toBitmap
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.example.ui.ChannelLogoDrawable

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TiviTvDrawer(
    state: TiviUiState,
    actions: TiviActions,
    modifier: Modifier = Modifier
) {
    val drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TiviColors.GlassScrim)
            .clickable(onClick = actions::onCloseOverlay)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(min = 340.dp, max = 600.dp)
                .fillMaxWidth(0.70f)
                .liquidGlass(shape = drawerShape, tier = GlassTier.Sheet)
                .clickable(enabled = false) {}
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("channel_drawer_panel")
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "频道",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    color = TiviColors.TextPrimary
                )
                TinyBadge("${state.totalChannels}", TiviColors.GlassCardElevated, TiviColors.TextSecondary)
                Spacer(modifier = Modifier.weight(1f))
                GlassActionButton(
                    onClick = actions::onToggleCardMode,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("drawer_view_mode_button"),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        imageVector = if (state.isCardMode) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = "切换卡片/列表视图",
                        modifier = Modifier.size(18.dp)
                    )
                }
                GlassActionButton(
                    onClick = actions::onCloseOverlay,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("drawer_close_button"),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "关闭频道列表",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Recessed Apple pill search bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(TiviColors.GlassRecessed)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "搜索",
                    tint = TiviColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                BasicTextField(
                    value = state.searchQuery,
                    onValueChange = actions::onSearchQueryChanged,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = TiviInterFamily,
                        fontSize = 13.5.sp,
                        color = TiviColors.TextPrimary
                    ),
                    cursorBrush = SolidColor(TiviColors.AccentBlueSoft),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drawer_search_input"),
                    decorationBox = { inner ->
                        if (state.searchQuery.isEmpty()) {
                            Text("搜索频道名称或分组…", fontSize = 13.sp, color = TiviColors.TextMuted)
                        }
                        inner()
                    }
                )
                if (state.searchQuery.isNotEmpty()) {
                    GlassActionButton(
                        onClick = { actions.onSearchQueryChanged("") },
                        modifier = Modifier.size(48.dp),
                        containerColor = Color.Transparent,
                        borderColor = Color.Transparent,
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Rounded.Close, "清空搜索", modifier = Modifier.size(15.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Two-Pane Browser: Sidebar Groups + Channels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .width(136.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    itemsIndexed(state.groups, key = { _, g -> g.name }) { idx, group ->
                        val selected = idx == state.selectedGroupIndex && state.searchQuery.isBlank()
                        Surface(
                            onClick = { actions.onSelectGroup(idx) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drawer_group_$idx"),
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (selected) TiviColors.AccentBlue.copy(alpha = 0.28f) else Color.Transparent,
                                focusedContainerColor = TiviColors.FocusSurface,
                                contentColor = if (selected) TiviColors.TextPrimary else TiviColors.TextSecondary,
                                focusedContentColor = TiviColors.TextOnFocus
                            ),
                            border = ClickableSurfaceDefaults.border(
                                border = if (selected) {
                                    Border(BorderStroke(0.6.dp, TiviColors.AccentBlueSoft.copy(alpha = 0.45f)))
                                } else Border.None,
                                focusedBorder = Border(BorderStroke(1.dp, TiviColors.GlassStrokeFocused))
                            ),
                            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.025f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 11.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.name,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = group.count.toString(),
                                    style = TextStyle(
                                        fontFamily = TiviInterFamily,
                                        fontSize = 11.sp,
                                        fontFeatureSettings = TABULAR_NUMS,
                                        color = TiviColors.TextMuted
                                    )
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .width(0.65.dp)
                        .fillMaxHeight()
                        .background(TiviColors.GlassDivider)
                )

                if (state.isCardMode) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 160.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(state.drawerChannels, key = { it.channel.id }) { item ->
                            ChannelCardTile(
                                item = item,
                                isPlaying = item.channel.id == state.currentChannel?.id,
                                isFavorite = item.channel.id in state.favoriteChannelIds,
                                epgPreview = actions.getEpgPreview(item.channel),
                                onClick = { actions.onClickChannel(item) },
                                onMore = { actions.onChannelOptions(item) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(state.drawerChannels, key = { it.channel.id }) { item ->
                            ChannelRowTile(
                                item = item,
                                isPlaying = item.channel.id == state.currentChannel?.id,
                                isFavorite = item.channel.id in state.favoriteChannelIds,
                                epgPreview = actions.getEpgPreview(item.channel),
                                onClick = { actions.onClickChannel(item) },
                                onMore = { actions.onChannelOptions(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ChannelCardTile(
    item: ChannelDisplayItem,
    isPlaying: Boolean,
    isFavorite: Boolean,
    epgPreview: Pair<String, Int>?,
    onClick: () -> Unit,
    onMore: () -> Unit
) {
    val logo = remember(item.channel.id, item.channel.name, item.channel.group) {
        ChannelLogoDrawable(ChannelLogoDrawable.resolveSpec(item.channel.name, item.channel.group))
            .toBitmap(width = 76, height = 76)
            .asImageBitmap()
    }
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("channel_card_${item.channel.id}"),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(16.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isPlaying) TiviColors.AccentBlue.copy(alpha = 0.24f) else TiviColors.GlassCard,
            focusedContainerColor = TiviColors.FocusSurface,
            contentColor = TiviColors.TextPrimary,
            focusedContentColor = TiviColors.TextOnFocus
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                BorderStroke(
                    0.65.dp,
                    if (isPlaying) TiviColors.AccentBlueSoft.copy(alpha = 0.6f) else TiviColors.GlassStroke
                )
            ),
            focusedBorder = Border(BorderStroke(1.dp, TiviColors.GlassStrokeFocused))
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    bitmap = logo,
                    contentDescription = item.channel.name,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isPlaying) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(TiviColors.AccentEmerald)
                            )
                        }
                        Text(
                            text = "${item.globalNumber.toString().padStart(2, '0')} · ${item.channel.sources.size} 线",
                            style = TextStyle(
                                fontFamily = TiviInterFamily,
                                fontSize = 10.5.sp,
                                color = TiviColors.AccentBlueSoft,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            maxLines = 1
                        )
                        if (isFavorite) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "已收藏",
                                tint = TiviColors.AccentAmber,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                    Text(
                        text = item.channel.name,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassActionButton(
                    onClick = onMore,
                    modifier = Modifier.size(48.dp),
                    containerColor = Color.Transparent,
                    borderColor = Color.Transparent,
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Rounded.MoreHoriz, "频道操作", modifier = Modifier.size(16.dp))
                }
            }
            if (epgPreview != null) {
                Text(
                    text = epgPreview.first,
                    fontSize = 11.sp,
                    color = TiviColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ChannelRowTile(
    item: ChannelDisplayItem,
    isPlaying: Boolean,
    isFavorite: Boolean,
    epgPreview: Pair<String, Int>?,
    onClick: () -> Unit,
    onMore: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("channel_row_${item.channel.id}"),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isPlaying) TiviColors.AccentBlue.copy(alpha = 0.24f) else TiviColors.GlassCard,
            focusedContainerColor = TiviColors.FocusSurface,
            contentColor = TiviColors.TextPrimary,
            focusedContentColor = TiviColors.TextOnFocus
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                BorderStroke(
                    0.65.dp,
                    if (isPlaying) TiviColors.AccentBlueSoft.copy(alpha = 0.55f) else Color.Transparent
                )
            ),
            focusedBorder = Border(BorderStroke(1.dp, TiviColors.GlassStrokeFocused))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = item.globalNumber.toString().padStart(2, '0'),
                style = TextStyle(
                    fontFamily = TiviInterFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TiviColors.AccentBlueSoft,
                    fontFeatureSettings = TABULAR_NUMS
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.channel.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = epgPreview?.first ?: "${item.channel.group} · ${item.channel.sources.size} 线",
                    fontSize = 11.sp,
                    color = TiviColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isFavorite) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "已收藏",
                    tint = TiviColors.AccentAmber,
                    modifier = Modifier.size(14.dp)
                )
            }
            GlassActionButton(
                onClick = onMore,
                modifier = Modifier.size(48.dp),
                containerColor = Color.Transparent,
                borderColor = Color.Transparent,
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Rounded.MoreHoriz, "频道操作", modifier = Modifier.size(16.dp))
            }
        }
    }
}
