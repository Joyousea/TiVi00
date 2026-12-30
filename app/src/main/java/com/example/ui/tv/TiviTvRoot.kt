package com.example.ui.tv

import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text

/**
 * Root Jetpack Compose for TV shell replacing legacy activity_main.xml and ViewBinding completely.
 * Hosts the dual-engine Media3 PlayerView + WebView surfaces underneath adaptive TV/mobile Liquid Glass overlays.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TiviTvRoot(
    state: TiviUiState,
    actions: TiviActions,
    playerView: PlayerView,
    webView: WebView
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TiviColors.BgDark)
            .testTag("tivi_tv_root")
    ) {
        // Dual-Engine Video Layer (Media3 ExoPlayer + Cronet QUIC / WebView fallback)
        AndroidView(
            factory = { ctx ->
                android.widget.FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    (playerView.parent as? ViewGroup)?.removeView(playerView)
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    playerView.layoutParams = android.widget.FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    webView.layoutParams = android.widget.FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    playerView.visibility = View.GONE
                    webView.visibility = View.GONE
                    addView(playerView)
                    addView(webView)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Subtle scrims + video gesture layer when no modal overlay is covering the screen
        if (!state.isInPip && state.overlay == OverlayMode.None) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(state.isTouchLocked) {
                        detectTapGestures(
                            onTap = {
                                if (state.isTouchLocked) actions.onShowHud()
                                else actions.onShowHud()
                            },
                            onDoubleTap = {
                                if (!state.isTouchLocked) actions.onDoubleTapVideo()
                            }
                        )
                    }
                    .pointerInput(state.isTouchLocked) {
                        if (state.isTouchLocked) return@pointerInput
                        var dragAccum = 0f
                        var isLeftSide = true
                        detectVerticalDragGestures(
                            onDragStart = { offset ->
                                dragAccum = 0f
                                isLeftSide = offset.x < size.width / 2f
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                dragAccum += -dragAmount
                                val stepPx = (size.height / 36f).coerceAtLeast(10f)
                                if (kotlin.math.abs(dragAccum) >= stepPx) {
                                    val delta = (dragAccum / stepPx).toInt()
                                    dragAccum -= delta * stepPx
                                    if (isLeftSide) actions.onBrightnessDelta(delta * 3)
                                    else actions.onVolumeDelta(delta * 3)
                                }
                            },
                            onDragEnd = { actions.onGestureEnd() },
                            onDragCancel = { actions.onGestureEnd() }
                        )
                    }
            )
        }

        // Loading indicator pill (non-blocking)
        AnimatedVisibility(
            visible = state.isLoading && !state.isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xD9070F1F))
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = state.loadingChannelName.ifBlank { state.currentChannel?.name.orEmpty() },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${state.loadingStatus} · ${state.networkTransportLabel}",
                    fontSize = 11.5.sp,
                    color = TiviColors.AccentBlueSoft
                )
            }
        }

        // HUD Overlays (hidden during PiP or Raw Mode)
        if (!state.isInPip && !state.isRawMode && state.overlay == OverlayMode.None) {
            AnimatedVisibility(
                visible = state.isHudVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x66000000),
                                0.22f to Color.Transparent,
                                0.72f to Color.Transparent,
                                1.0f to Color(0x7A000000)
                            )
                        )
                        .safeDrawingPadding()
                        .padding(14.dp)
                ) {
                    RecStatusPill(
                        state = state,
                        onClick = actions::onOpenDvr,
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                    QuickBarCapsule(
                        state = state,
                        actions = actions,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                    BottomLeftOsdCard(
                        state = state,
                        actions = actions,
                        modifier = Modifier.align(Alignment.BottomStart)
                    )
                    MobileRightDock(
                        state = state,
                        actions = actions,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            }
        }

        // Raw-mode unlock / exit pill
        if (!state.isInPip && (state.isRawMode || state.isTouchLocked) && state.overlay == OverlayMode.None) {
            GlassActionButton(
                onClick = {
                    if (state.isTouchLocked) actions.onToggleTouchLock()
                    else actions.onToggleRawMode()
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .safeDrawingPadding()
                    .padding(14.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(
                    if (state.isTouchLocked) "轻触解锁触控" else "退出纯净观影",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Numeric Jump & Gesture HUD
        NumericJumpCard(
            buffer = state.numericBuffer,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(top = 72.dp, end = 20.dp)
        )
        FloatingPillBanner(
            text = state.gestureHudText,
            testTag = "gesture_hud_banner",
            modifier = Modifier.align(Alignment.Center)
        )

        // Modal Sheets & Overlays
        if (!state.isInPip) {
            when (state.overlay) {
                OverlayMode.Drawer -> TiviTvDrawer(state = state, actions = actions)
                OverlayMode.ControlCenter -> TiviTvControlCenter(state = state, actions = actions)
                OverlayMode.SourcePicker -> TiviTvSourcePicker(state = state, actions = actions)
                OverlayMode.NativeImport -> TiviTvImportSheet(state = state, actions = actions)
                OverlayMode.Dvr -> TiviTvDvrSheet(state = state, actions = actions)
                OverlayMode.QrZoom -> TiviTvQrZoomOverlay(state = state, onClose = actions::onCloseOverlay)
                OverlayMode.None -> Unit
            }
        }

        // Modal Dialog
        state.dialog?.let { dlg ->
            TiviTvDialogOverlay(dialog = dlg, onDismiss = actions::onDismissDialog)
        }

        // Toast Banner
        FloatingPillBanner(
            text = state.toastText,
            testTag = "toast_banner",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 26.dp)
        )
    }
}
