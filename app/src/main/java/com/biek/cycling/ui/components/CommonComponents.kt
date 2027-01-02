package com.biek.cycling.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import com.biek.cycling.model.RideState
import com.biek.cycling.model.RideStatus
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.composed
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.biek.cycling.ui.theme.AppThemeState
import com.biek.cycling.ui.theme.BikeFrameSage
import com.biek.cycling.ui.theme.CardSurface
import com.biek.cycling.ui.theme.CardWhite
import com.biek.cycling.ui.theme.DividerSoft
import com.biek.cycling.ui.theme.InkBlack
import com.biek.cycling.ui.theme.InkDark
import com.biek.cycling.ui.theme.InkMuted
import com.biek.cycling.ui.theme.LimeGreen
import com.biek.cycling.ui.theme.SafetyRed
import com.biek.cycling.ui.theme.SkyPill
import com.biek.cycling.ui.theme.SunYellow
import com.biek.cycling.ui.theme.WarmSunMid
import com.biek.cycling.ui.theme.WarmSunTop
import java.util.Locale

enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Trang chủ", IconsaxIcons.Home),
    RIDE("Bản đồ", IconsaxIcons.Route),
    STATS("Thống kê", IconsaxIcons.ActivityGrid),
    SAFETY("An toàn", IconsaxIcons.Profile)
}

fun warmHeaderBrush(): Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFFF5F4F0), Color(0xFFF5F4F0))
)

/**
 * In-App Live Dynamic Island Pill:
 * - Appears smoothly at the top of the screen whenever a ride is active (RIDING or PAUSED)
 * - Compact mode: pulsing orange live dot + LIVE ticking timer (mm:ss) + distance + speed
 * - Tap to expand smoothly into a rich Live Island Card with Pause/Resume, Open Map & Finish!
 */
@Composable
fun LiveDynamicIslandPill(
    rideState: RideState,
    onOpenMap: () -> Unit,
    onTogglePause: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVisible = rideState.status != RideStatus.IDLE
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(isVisible) {
        if (!isVisible) expanded = false
    }

    val pulse = rememberInfiniteTransition(label = "islandPulse")
    val dotScale by pulse.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "islandDotScale"
    )
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "islandDotAlpha"
    )

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(200)),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(180)),
        modifier = modifier
    ) {
        val shape = RoundedCornerShape(if (expanded) 26.dp else 50.dp)
        Box(
            modifier = Modifier
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                .shadow(10.dp, shape, spotColor = Color(0x40000000))
                .clip(shape)
                .background(Color(0xFF141518))
                .border(1.dp, Color(0xFF2B2D35), shape)
                .clickable { expanded = !expanded }
        ) {
            if (!expanded) {
                // Compact Dynamic Island Live Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .graphicsLayer {
                                if (rideState.status == RideStatus.RIDING) {
                                    scaleX = dotScale
                                    scaleY = dotScale
                                    alpha = dotAlpha
                                }
                            }
                            .clip(CircleShape)
                            .background(
                                if (rideState.status == RideStatus.RIDING) {
                                    com.biek.cycling.ui.theme.RevoOrange
                                } else {
                                    Color(0xFFF59E0B)
                                }
                            )
                    )
                    Text(
                        text = formatTimer(rideState.elapsedSeconds),
                        color = CardWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(12.dp)
                            .background(Color(0xFF343741))
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f km", rideState.distanceKm),
                        color = com.biek.cycling.ui.theme.RevoOrange,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f km/h", rideState.currentSpeedKmh),
                        color = Color(0xFFB5B8C2),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                // Expanded Dynamic Island Live Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (rideState.status == RideStatus.RIDING) {
                                            com.biek.cycling.ui.theme.RevoOrange
                                        } else {
                                            Color(0xFFF59E0B)
                                        }
                                    )
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = if (rideState.status == RideStatus.RIDING) "Đang đạp xe trực tiếp" else "Đang tạm dừng",
                                color = Color(0xFFB5B8C2),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "${rideState.calories} kcal",
                            color = com.biek.cycling.ui.theme.RevoOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text("Thời gian", color = Color(0xFF8C909A), fontSize = 10.sp)
                            Text(
                                text = formatTimer(rideState.elapsedSeconds),
                                color = CardWhite,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Quãng đường", color = Color(0xFF8C909A), fontSize = 10.sp)
                            Text(
                                text = String.format(Locale.US, "%.2f km", rideState.distanceKm),
                                color = com.biek.cycling.ui.theme.RevoOrange,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Tốc độ", color = Color(0xFF8C909A), fontSize = 10.sp)
                            Text(
                                text = String.format(Locale.US, "%.1f", rideState.currentSpeedKmh),
                                color = CardWhite,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .bounceClick {
                                    expanded = false
                                    onOpenMap()
                                }
                                .clip(RoundedCornerShape(19.dp))
                                .background(Color(0xFF262830))
                        ) {
                            Text("Mở bản đồ", color = CardWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .bounceClick(onClick = onTogglePause)
                                .clip(CircleShape)
                                .background(com.biek.cycling.ui.theme.RevoOrange)
                        ) {
                            Icon(
                                imageVector = if (rideState.status == RideStatus.RIDING) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = "Tạm dừng / Tiếp tục",
                                tint = CardWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .bounceClick {
                                    expanded = false
                                    onFinish()
                                }
                                .clip(CircleShape)
                                .background(SafetyRed)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Stop,
                                contentDescription = "Kết thúc",
                                tint = CardWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pure-GPU tactile press/hover feedback (smooth 0.95f spring press + subtle 0.86f alpha response,
 * zero ugly square ripple bleed outside rounded corners, 120fps safe everywhere!).
 */
fun Modifier.bounceClick(
    scaleDown: Float = 0.95f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bounceScale"
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.84f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "bounceAlpha"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = pressAlpha
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * Ultra-fast 2D Flat Editorial Card:
 * Pure opaque surface + crisp 1dp hairline border, optional onClick clipped cleanly inside shape.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tintColor: Color = Color.White,
    alphaTop: Float = 1f,
    alphaBottom: Float = 1f,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val solidBg = if (tintColor == Color.White) CardSurface else tintColor
    Box(
        modifier = modifier
            .then(if (onClick != null) Modifier.bounceClick(onClick = onClick) else Modifier)
            .clip(shape)
            .background(solidBg)
            .border(1.dp, DividerSoft, shape),
        content = content
    )
}

/**
 * No-op backdrop — eliminated full-screen radial gradient Canvas overdraw for silky-smooth scrolling.
 */
@Composable
fun GlassAmbientBackdrop(modifier: Modifier = Modifier) {
    // Intentionally empty: clean solid warm-alabaster background with zero GPU overdraw
}

@Composable
fun ReferenceTopBar(
    riderName: String,
    badgeCount: Int,
    onBellClick: () -> Unit,
    modifier: Modifier = Modifier,
    centerContent: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Circular rider avatar matching reference top-left
        Surface(
            shape = CircleShape,
            color = CardWhite,
            shadowElevation = 6.dp,
            modifier = Modifier.size(48.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF4A5D4E), Color(0xFF8AA882))
                        )
                    )
            ) {
                Text(
                    text = riderName.take(1).uppercase(),
                    color = CardWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        }

        if (centerContent != null) {
            centerContent()
        } else {
            Spacer(Modifier.width(8.dp))
        }

        // Floating notification bell with black counter pill matching reference top-right
        Box {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CardWhite,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onBellClick)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Thông báo",
                        tint = InkBlack,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            if (badgeCount > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-6).dp, y = 4.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(InkBlack)
                ) {
                    Text(
                        text = badgeCount.toString(),
                        color = CardWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Split Floating Dock Navbar (Style 3):
 * - Left: Sleek Obsidian Dark 3-tab pill (Home / Stats / Safety) with smooth Tap + Hold-and-Drag scrubbing
 * - Right: Detached Sunset Orange circular Ride/Map button (58dp) that always stands out
 * - Pure 2D flat GPU transforms -> 120fps smooth, zero overdraw, zero lag!
 */
@Composable
fun FloatingPillBottomNav(
    selectedTab: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val pillTabs = remember { listOf(AppTab.HOME, AppTab.STATS, AppTab.SAFETY) }
    val selectedPillIdx = pillTabs.indexOf(selectedTab) // -1 when RIDE is active
    val isRideActive = selectedTab == AppTab.RIDE

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var barWidthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var hoveredIndex by remember { mutableStateOf<Int?>(null) }

    val pillPos = remember { Animatable(selectedPillIdx.coerceAtLeast(0).toFloat()) }

    LaunchedEffect(selectedPillIdx) {
        if (!isDragging && selectedPillIdx >= 0) {
            pillPos.animateTo(
                targetValue = selectedPillIdx.toFloat(),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 480f
                )
            )
        }
    }

    val activePillAlpha by animateFloatAsState(
        targetValue = if (selectedPillIdx >= 0 || isDragging) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "pillVisibleAlpha"
    )
    val pillScale by animateFloatAsState(
        targetValue = if (isDragging) 1.07f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "navPillScale"
    )
    val rideBtnScale by animateFloatAsState(
        targetValue = if (isRideActive) 1.06f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "rideBtnScale"
    )

    val activeSlotIdx = if (isDragging) {
        pillPos.value.roundToInt().coerceIn(0, pillTabs.size - 1)
    } else {
        selectedPillIdx
    }

    val dockShape = RoundedCornerShape(29.dp)
    val innerPadPx = with(density) { 6.dp.toPx() }
    val slotWidthPx = if (barWidthPx > 0f) (barWidthPx - innerPadPx * 2) / pillTabs.size else 0f

    val isDark = AppThemeState.isDark
    val dockBg = if (isDark) Color(0xFF1F222C) else Color(0xFF16171B)
    val dockBorder = if (isDark) Color(0xFF343948) else Color(0xFF2B2D35)
    val hoverBg = if (isDark) Color(0xFF2F3444) else Color(0xFF2B2D35)
    val activeIconInk = Color(0xFF141518) // Always crisp dark ink on CardWhite sliding capsule!
    val inactiveIconInk = if (isDark) Color(0xFFB4B9C7) else Color(0xFF9EA2AD)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // LEFT: 3-Tab Obsidian Dark Pill (Home • Stats • Safety)
        Box(
            modifier = Modifier
                .width(204.dp)
                .height(58.dp)
                .shadow(8.dp, dockShape, spotColor = Color(0x33000000))
                .clip(dockShape)
                .background(dockBg)
                .border(1.dp, dockBorder, dockShape)
                .onSizeChanged { barWidthPx = it.width.toFloat() }
                .pointerInput(pillTabs, selectedTab) {
                    val dragThresholdPx = with(density) { 8.dp.toPx() }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startX = down.position.x
                        if (slotWidthPx <= 0f) return@awaitEachGesture

                        fun posToIdx(x: Float): Int =
                            ((x - innerPadPx) / slotWidthPx).toInt().coerceIn(0, pillTabs.size - 1)

                        fun posToFraction(x: Float): Float =
                            ((x - innerPadPx) / slotWidthPx - 0.5f).coerceIn(0f, (pillTabs.size - 1).toFloat())

                        val downIdx = posToIdx(startX)
                        hoveredIndex = downIdx
                        var dragged = false
                        var lastHapticIdx = downIdx

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    val finalIdx = if (dragged) {
                                        pillPos.value.roundToInt().coerceIn(0, pillTabs.size - 1)
                                    } else {
                                        downIdx
                                    }
                                    isDragging = false
                                    hoveredIndex = null
                                    if (pillTabs[finalIdx] != selectedTab) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(pillTabs[finalIdx])
                                    }
                                    scope.launch {
                                        pillPos.animateTo(
                                            targetValue = finalIdx.toFloat(),
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = 520f
                                            )
                                        )
                                    }
                                    break
                                }

                                val curX = change.position.x
                                if (!dragged && kotlin.math.abs(curX - startX) > dragThresholdPx) {
                                    dragged = true
                                    isDragging = true
                                    val frac = posToFraction(curX)
                                    scope.launch { pillPos.snapTo(frac) }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }

                                if (dragged) {
                                    change.consume()
                                    val frac = posToFraction(curX)
                                    scope.launch { pillPos.snapTo(frac) }
                                    val idx = frac.roundToInt().coerceIn(0, pillTabs.size - 1)
                                    hoveredIndex = idx
                                    if (idx != lastHapticIdx) {
                                        lastHapticIdx = idx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                } else {
                                    hoveredIndex = posToIdx(curX)
                                }
                            }
                        } finally {
                            isDragging = false
                            hoveredIndex = null
                        }
                    }
                }
        ) {
            // 1. Hover preview smoky circle
            val hoverIdx = hoveredIndex
            if (slotWidthPx > 0f && hoverIdx != null && hoverIdx != activeSlotIdx) {
                val hoverWidthPx = (slotWidthPx * 0.84f).coerceAtLeast(1f)
                val hoverOffsetX = innerPadPx + hoverIdx * slotWidthPx + (slotWidthPx - hoverWidthPx) / 2f
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(with(density) { hoverWidthPx.toDp() })
                        .height(44.dp)
                        .graphicsLayer { translationX = hoverOffsetX }
                        .clip(RoundedCornerShape(22.dp))
                        .background(hoverBg)
                )
            }

            // 2. Active White Sliding Capsule inside the Obsidian Dock
            if (slotWidthPx > 0f && activePillAlpha > 0.01f) {
                val pillWidthPx = (slotWidthPx * 0.86f).coerceAtLeast(1f)
                val pillOffsetX = innerPadPx + pillPos.value * slotWidthPx + (slotWidthPx - pillWidthPx) / 2f

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(with(density) { pillWidthPx.toDp() })
                        .height(44.dp)
                        .graphicsLayer {
                            translationX = pillOffsetX
                            scaleX = pillScale
                            scaleY = pillScale
                            alpha = activePillAlpha
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .background(CardWhite)
                )
            }

            // 3. 3 Crisp Iconsax Icons (Home, Stats, Safety)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                pillTabs.forEachIndexed { idx, tab ->
                    val isActive = idx == activeSlotIdx
                    val isHovered = idx == hoveredIndex && !isActive

                    val iconTint by animateColorAsState(
                        targetValue = when {
                            isActive -> activeIconInk
                            isHovered -> CardWhite
                            else -> inactiveIconInk
                        },
                        animationSpec = tween(durationMillis = 130),
                        label = "splitNavTint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = when {
                            isActive -> 1.08f
                            isHovered -> 1.12f
                            else -> 1.0f
                        },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "splitNavScale"
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = iconTint,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                    }
                }
            }
        }

        // RIGHT: Detached Sunset Orange Ride/Map Action Circle (always stands out!)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(58.dp)
                .graphicsLayer {
                    scaleX = rideBtnScale
                    scaleY = rideBtnScale
                }
                .bounceClick(scaleDown = 0.92f) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(AppTab.RIDE)
                }
                .shadow(8.dp, CircleShape, spotColor = com.biek.cycling.ui.theme.RevoOrange.copy(alpha = 0.55f))
                .clip(CircleShape)
                .background(com.biek.cycling.ui.theme.RevoOrange)
                .then(
                    if (isRideActive) {
                        Modifier.border(2.5.dp, CardWhite, CircleShape)
                    } else {
                        Modifier
                    }
                )
        ) {
            Icon(
                imageVector = IconsaxIcons.Route,
                contentDescription = AppTab.RIDE.label,
                tint = CardWhite,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun StatusPillBadge(
    text: String,
    backgroundColor: Color,
    textColor: Color = InkBlack,
    showDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(textColor)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MetricColumnWithIcon(
    value: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Text(
            text = value,
            color = InkBlack,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = InkMuted,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                color = InkMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

/**
 * Clean modern sage-green & matte-black athletic bicycle illustration
 * echoing the hero bike visual in the reference design.
 */
@Composable
fun HeroBikeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val wheelRadius = minOf(w * 0.21f, h * 0.34f)
        val wheelY = h * 0.66f
        val rearX = w * 0.25f
        val frontX = w * 0.76f

        val bbX = w * 0.46f
        val bbY = wheelY + wheelRadius * 0.04f
        val seatTubeTopX = w * 0.39f
        val seatTubeTopY = h * 0.31f
        val headTubeTopX = w * 0.65f
        val headTubeTopY = h * 0.28f
        val headTubeBotX = w * 0.675f
        val headTubeBotY = h * 0.38f

        // Ground shadow
        drawOval(
            color = Color(0x16000000),
            topLeft = Offset(rearX - wheelRadius * 0.9f, wheelY + wheelRadius * 0.88f),
            size = androidx.compose.ui.geometry.Size((frontX - rearX) + wheelRadius * 1.8f, 14f)
        )

        // Wheels (tires, rims, hubs, subtle spokes)
        listOf(rearX, frontX).forEach { cx ->
            val center = Offset(cx, wheelY)
            // Spokes
            for (angleDeg in 0 until 360 step 30) {
                val rad = Math.toRadians(angleDeg.toDouble())
                drawLine(
                    color = Color(0x3314161A),
                    start = center,
                    end = Offset(
                        cx + (wheelRadius * 0.84f * kotlin.math.cos(rad)).toFloat(),
                        wheelY + (wheelRadius * 0.84f * kotlin.math.sin(rad)).toFloat()
                    ),
                    strokeWidth = 1.6f
                )
            }
            // Inner metallic rim
            drawCircle(
                color = Color(0xFF343840),
                radius = wheelRadius * 0.86f,
                center = center,
                style = Stroke(width = 4f)
            )
            // Outer matte tire
            drawCircle(
                color = InkBlack,
                radius = wheelRadius,
                center = center,
                style = Stroke(width = 11f)
            )
            // Brake disc
            drawCircle(
                color = Color(0xFFB5BAC4),
                radius = wheelRadius * 0.26f,
                center = center,
                style = Stroke(width = 3f)
            )
            // Hub
            drawCircle(color = InkBlack, radius = 7f, center = center)
        }

        // Front fork (matte black suspension fork)
        drawLine(
            color = InkBlack,
            start = Offset(headTubeBotX, headTubeBotY),
            end = Offset(frontX, wheelY),
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )

        // Sage-green frame tubes (matching Trek E-MTB olive/sage aesthetic)
        val framePath = Path().apply {
            moveTo(rearX, wheelY)
            lineTo(bbX, bbY)
            lineTo(headTubeBotX, headTubeBotY)
            lineTo(headTubeTopX, headTubeTopY)
            lineTo(seatTubeTopX, seatTubeTopY)
            lineTo(rearX, wheelY)
        }
        drawPath(
            path = framePath,
            color = BikeFrameSage,
            style = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Chunky down tube highlight
        drawLine(
            color = BikeFrameSage,
            start = Offset(bbX, bbY),
            end = Offset(headTubeBotX, headTubeBotY),
            strokeWidth = 16f,
            cap = StrokeCap.Round
        )
        // Seat tube
        drawLine(
            color = BikeFrameSage,
            start = Offset(bbX, bbY),
            end = Offset(seatTubeTopX, seatTubeTopY),
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )

        // Seatpost & sporty saddle
        val seatPostTop = Offset(seatTubeTopX - w * 0.025f, seatTubeTopY - h * 0.09f)
        drawLine(
            color = InkBlack,
            start = Offset(seatTubeTopX, seatTubeTopY),
            end = seatPostTop,
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = InkBlack,
            start = Offset(seatPostTop.x - 24f, seatPostTop.y),
            end = Offset(seatPostTop.x + 20f, seatPostTop.y + 2f),
            strokeWidth = 9f,
            cap = StrokeCap.Round
        )

        // Stem & Handlebar
        val stemTop = Offset(headTubeTopX - w * 0.015f, headTubeTopY - h * 0.09f)
        drawLine(
            color = InkBlack,
            start = Offset(headTubeTopX, headTubeTopY),
            end = stemTop,
            strokeWidth = 7f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = InkBlack,
            start = Offset(stemTop.x - 16f, stemTop.y - 2f),
            end = Offset(stemTop.x + 24f, stemTop.y + 3f),
            strokeWidth = 8f,
            cap = StrokeCap.Round
        )

        // Crankset & pedal
        drawCircle(color = InkBlack, radius = 14f, center = Offset(bbX, bbY))
        drawCircle(color = BikeFrameSage, radius = 6f, center = Offset(bbX, bbY))
        drawLine(
            color = InkBlack,
            start = Offset(bbX, bbY),
            end = Offset(bbX + 18f, bbY + 26f),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Signature white action pill with warm yellow icon box on left and >>> chevrons on right.
 */
@Composable
fun SignatureActionPill(
    label: String,
    icon: ImageVector = Icons.Outlined.DirectionsBike,
    accentColor: Color = SunYellow,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CardWhite,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(accentColor)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = InkBlack,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = label,
                color = InkBlack,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "›››",
                color = InkMuted,
                fontSize = 20.sp,
                fontWeight = FontWeight.Light,
                modifier = Modifier.padding(end = 12.dp)
            )
        }
    }
}

// Formatting helpers
fun formatDuration(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%dh %02dp", hrs, mins)
    } else if (mins > 0) {
        String.format(Locale.US, "%d phút", mins)
    } else {
        String.format(Locale.US, "%d giây", secs)
    }
}

fun formatTimer(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

// Safety & Family helpers
object SafetyActions {
    fun dialEmergencyContact(context: Context, phone: String) {
        val clean = phone.trim()
        if (clean.isEmpty()) {
            Toast.makeText(context, "Hãy thêm số điện thoại người thân ở mục An toàn trước nhé.", Toast.LENGTH_LONG).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        context.startActivity(intent)
    }

    fun shareLocationMessage(
        context: Context,
        phone: String,
        lat: Double,
        lng: Double,
        distanceKm: Double,
        isSos: Boolean
    ) {
        val mapsLink = String.format(Locale.US, "https://maps.google.com/?q=%.5f,%.5f", lat, lng)
        val message = if (isSos) {
            "KHẨN CẤP (SOS) — Cha cần hỗ trợ khi đang đạp xe! Vị trí hiện tại: $mapsLink (đã đạp ${String.format(Locale.US, "%.2f", distanceKm)} km)."
        } else {
            "Cha đang đạp xe buổi chiều (đã đi ${String.format(Locale.US, "%.2f", distanceKm)} km). Xem vị trí của Cha tại đây: $mapsLink"
        }

        val cleanPhone = phone.trim()
        if (isSos && cleanPhone.isNotEmpty()) {
            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleanPhone")).apply {
                putExtra("sms_body", message)
            }
            context.startActivity(smsIntent)
        } else {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ vị trí cho người thân"))
        }
    }

    fun notifyArrivedHomeSafe(context: Context, phone: String, distanceKm: Double) {
        val message = "Cha đã đạp xe xong (${String.format(Locale.US, "%.2f", distanceKm)} km) và về nhà an toàn rồi nhé!"
        val cleanPhone = phone.trim()
        if (cleanPhone.isNotEmpty()) {
            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleanPhone")).apply {
                putExtra("sms_body", message)
            }
            context.startActivity(smsIntent)
        } else {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Báo đã về nhà an toàn"))
        }
    }
}
