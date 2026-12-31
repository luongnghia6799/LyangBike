package com.biek.cycling.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import com.biek.cycling.ui.components.bounceClick
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.biek.cycling.model.RideRecord
import com.biek.cycling.model.RideState
import com.biek.cycling.model.RideStatus
import com.biek.cycling.model.UserSettings
import com.biek.cycling.ui.components.GlassCard
import com.biek.cycling.ui.components.OsmRideMap
import com.biek.cycling.ui.components.SafetyActions
import com.biek.cycling.ui.components.formatDuration
import com.biek.cycling.ui.components.formatTimer
import com.biek.cycling.ui.theme.CardSurface
import com.biek.cycling.ui.theme.CardWhite
import com.biek.cycling.ui.theme.DividerSoft
import com.biek.cycling.ui.theme.InkBlack
import com.biek.cycling.ui.theme.InkMuted
import com.biek.cycling.ui.theme.RevoOrange
import com.biek.cycling.ui.theme.RevoOrangeBright
import com.biek.cycling.ui.theme.RevoOrangeSoft
import com.biek.cycling.ui.theme.SafetyRed
import com.biek.cycling.ui.theme.SurfaceCream
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private data class QuickRideGoal(
    val label: String,
    val km: Double,
    val estText: String
)

private val QuickGoalPresets = listOf(
    QuickRideGoal("Tự do", 0.0, "Không giới hạn"),
    QuickRideGoal("Nhẹ", 5.0, "~20 phút"),
    QuickRideGoal("Vòng chiều", 10.0, "~35 phút"),
    QuickRideGoal("Thử thách", 15.0, "~50 phút")
)

@Composable
fun RideScreen(
    rideState: RideState,
    settings: UserSettings,
    onStartRide: () -> Unit,
    onPauseRide: () -> Unit,
    onResumeRide: () -> Unit,
    onFinishRide: () -> RideRecord?,
    onToggleDemoMode: (Boolean) -> Unit,
    onAcknowledgeHydration: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    var finishedRide by remember { mutableStateOf<RideRecord?>(null) }
    var showSosDialog by remember { mutableStateOf(false) }
    var selectedGoalKm by remember(settings.dailyGoalKm) { mutableDoubleStateOf(settings.dailyGoalKm) }
    var dockExpanded by remember { mutableStateOf(true) }
    var bottomOverlayHeightPx by remember { mutableIntStateOf(0) }

    val mapControlsBottomPad = if (bottomOverlayHeightPx > 0) {
        with(density) { bottomOverlayHeightPx.toDp() } + 12.dp
    } else {
        260.dp
    }

    val isFreeRide = selectedGoalKm <= 0.0
    val progressRatio = if (isFreeRide) {
        0f
    } else {
        (rideState.distanceKm / selectedGoalKm.coerceAtLeast(1.0))
            .toFloat()
            .coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressRatio,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "rideGoalProgress"
    )
    val pulseTransition = rememberInfiniteTransition(label = "gpsPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "gpsPulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "gpsPulseAlpha"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-bleed OpenFreeMap / Satellite (~75-80% open map!)
        OsmRideMap(
            points = rideState.points,
            centerLat = rideState.lastKnownLat,
            centerLng = rideState.lastKnownLng,
            distanceKm = rideState.distanceKm,
            bottomControlsPadding = mapControlsBottomPad,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle top fade so floating glass pills stay crisp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(SurfaceCream.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
        )

        // 2. Top Floating Liquid Glass Bar (Status | Demo / Live Kcal | SOS)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (statusText, dotColor) = when (rideState.status) {
                RideStatus.IDLE -> "Sẵn sàng" to Color(0xFF22C55E)
                RideStatus.RIDING -> "Đang đạp" to RevoOrange
                RideStatus.PAUSED -> "Tạm dừng" to Color(0xFFF59E0B)
            }
            GlassCard(
                cornerRadius = 20.dp,
                alphaTop = 0.82f,
                alphaBottom = 0.58f
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .graphicsLayer {
                                if (rideState.status == RideStatus.RIDING) {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                    alpha = pulseAlpha
                                }
                            }
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        color = InkBlack,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (rideState.status == RideStatus.IDLE) {
                GlassCard(
                    cornerRadius = 20.dp,
                    tintColor = if (rideState.isDemoMode) RevoOrange else CardWhite,
                    onClick = { onToggleDemoMode(!rideState.isDemoMode) }
                ) {
                    Text(
                        text = if (rideState.isDemoMode) "Mô phỏng: BẬT" else "Mô phỏng",
                        color = if (rideState.isDemoMode) CardWhite else InkBlack,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            } else {
                GlassCard(
                    cornerRadius = 20.dp
                ) {
                    Text(
                        text = if (isFreeRide) {
                            "Tự do • ${rideState.calories} kcal"
                        } else {
                            "${(progressRatio * 100f).roundToInt()}% • ${rideState.calories} kcal"
                        },
                        color = InkBlack,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .bounceClick { showSosDialog = true }
                    .clip(CircleShape)
                    .background(SafetyRed)
            ) {
                Text(text = "SOS", color = CardWhite, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // 3. Bottom Floating Liquid Glass Dock (Hovers cleanly above the Liquid Glass Navbar!)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { bottomOverlayHeightPx = it.height }
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 14.dp, bottom = 82.dp)
        ) {
            GlassCard(
                cornerRadius = 28.dp,
                alphaTop = 0.86f,
                alphaBottom = 0.68f,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    // Hydration reminder banner when due
                    AnimatedVisibility(visible = rideState.hydrationAlertDue) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(RevoOrangeSoft)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = RevoOrange, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Cha nhớ uống ngụm nước nhé!", color = InkBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .bounceClick(scaleDown = 0.94f, onClick = onAcknowledgeHydration)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RevoOrange)
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text("Đã uống ✓", color = CardWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (rideState.status == RideStatus.IDLE) {
                        // STATE A (Hướng 3): Quick Goal Picker before Start
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Chọn mục tiêu chiều nay",
                                    color = InkBlack,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Chạm 1 mục tiêu rồi bấm Xuất phát",
                                    color = InkMuted,
                                    fontSize = 11.sp
                                )
                            }
                            GlassCard(
                                cornerRadius = 15.dp,
                                onClick = {
                                    SafetyActions.shareLocationMessage(
                                        context,
                                        settings.emergencyContactPhone,
                                        rideState.lastKnownLat,
                                        rideState.lastKnownLng,
                                        0.0,
                                        isSos = false
                                    )
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(Icons.Outlined.MyLocation, contentDescription = "Chia sẻ vị trí", tint = InkBlack, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // 3 Quick Goal Selection Pills (5 km / 10 km / 15 km)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickGoalPresets.forEach { preset ->
                                val selected = abs(selectedGoalKm - preset.km) < 0.1
                                val pillBg by animateColorAsState(
                                    targetValue = if (selected) RevoOrangeSoft else SurfaceCream,
                                    animationSpec = tween(160),
                                    label = "goalPillBg"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .bounceClick { selectedGoalKm = preset.km }
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(pillBg)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) RevoOrange else DividerSoft,
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        .padding(vertical = 8.dp, horizontal = 6.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (preset.km <= 0.0) "∞" else "${preset.km.toInt()} km",
                                            color = if (selected) RevoOrange else InkBlack,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = preset.label,
                                            color = if (selected) InkBlack else InkMuted,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Sunset Orange Launch Pill
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .bounceClick {
                                    dockExpanded = true
                                    onStartRide()
                                }
                                .clip(RoundedCornerShape(24.dp))
                                .background(RevoOrange)
                                .padding(horizontal = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.24f))
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.DirectionsBike,
                                        contentDescription = null,
                                        tint = CardWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = if (isFreeRide) {
                                        "Xuất phát tự do"
                                    } else {
                                        "Xuất phát (${selectedGoalKm.toInt()} km)"
                                    },
                                    color = CardWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "›››",
                                    color = CardWhite.copy(alpha = 0.85f),
                                    fontSize = 18.sp,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                        }
                    } else {
                        // STATE B (Hướng 1): Ultra-Compact Floating Glass Dock (~78% Map Visible!)
                        // Thin Sunset Orange goal progress bar at top of dock (hidden in Free Ride mode)
                        if (!isFreeRide) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                            ) {
                                drawRoundRect(
                                    color = Color(0x22141518),
                                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                    size = size
                                )
                                if (animatedProgress > 0.005f) {
                                    drawRoundRect(
                                        brush = Brush.horizontalGradient(listOf(RevoOrangeBright, RevoOrange)),
                                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                        size = Size(size.width * animatedProgress, size.height)
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                        }

                        // Main Compact Telemetry Row + Play/Pause Orange Circle + Expand Toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick(scaleDown = 0.99f) { dockExpanded = !dockExpanded },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // 3 bold readable metrics
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                CompactDockMetric(
                                    value = String.format(Locale.US, "%.2f", rideState.distanceKm),
                                    label = "km",
                                    accent = true
                                )
                                CompactDockMetric(
                                    value = String.format(
                                        Locale.US,
                                        "%.1f",
                                        if (rideState.status == RideStatus.RIDING) rideState.currentSpeedKmh else rideState.avgSpeedKmh
                                    ),
                                    label = "km/h",
                                    accent = false
                                )
                                CompactDockMetric(
                                    value = formatTimer(rideState.elapsedSeconds),
                                    label = "thời gian",
                                    accent = false
                                )
                            }

                            Spacer(Modifier.width(10.dp))

                            // Expand/Collapse chevron button
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .bounceClick(scaleDown = 0.90f) { dockExpanded = !dockExpanded }
                                    .clip(CircleShape)
                                    .background(SurfaceCream)
                            ) {
                                Icon(
                                    imageVector = if (dockExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowUp,
                                    contentDescription = "Thu gọn / Mở rộng",
                                    tint = InkBlack,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            // Crisp 2D Sunset Orange Play / Pause circle
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .bounceClick(scaleDown = 0.92f) {
                                        if (rideState.status == RideStatus.RIDING) onPauseRide() else onResumeRide()
                                    }
                                    .clip(CircleShape)
                                    .background(RevoOrange)
                            ) {
                                Icon(
                                    imageVector = if (rideState.status == RideStatus.RIDING) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = "Tạm dừng / Tiếp tục",
                                    tint = CardWhite,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        // Expandable Drawer (open by default when riding): Waveform + Water + Share + Finish & Save
                        AnimatedVisibility(visible = dockExpanded) {
                            Column(modifier = Modifier.padding(top = 12.dp)) {
                                SpeedWaveformBars(
                                    speedKmh = rideState.currentSpeedKmh,
                                    tick = rideState.elapsedSeconds,
                                    isActive = rideState.status == RideStatus.RIDING,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(30.dp)
                                )

                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Water sip pill
                                    GlassCard(
                                        cornerRadius = 18.dp,
                                        onClick = onAcknowledgeHydration,
                                        modifier = Modifier.height(42.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = RevoOrange, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("${rideState.waterSips}", color = InkBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    // Share live GPS circle
                                    GlassCard(
                                        cornerRadius = 18.dp,
                                        onClick = {
                                            SafetyActions.shareLocationMessage(
                                                context,
                                                settings.emergencyContactPhone,
                                                rideState.lastKnownLat,
                                                rideState.lastKnownLng,
                                                rideState.distanceKm,
                                                isSos = false
                                            )
                                        },
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(Icons.Outlined.MyLocation, contentDescription = "Chia sẻ", tint = InkBlack, modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    // Finish & Save Dark Pill
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .bounceClick(scaleDown = 0.96f) {
                                                dockExpanded = true
                                                finishedRide = onFinishRide()
                                            }
                                            .clip(RoundedCornerShape(21.dp))
                                            .background(Color(0xFF16171B))
                                            .border(1.dp, DividerSoft, RoundedCornerShape(21.dp))
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.Stop, contentDescription = null, tint = CardWhite, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Kết thúc & Lưu", color = CardWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Crisp 2D SOS Confirmation Dialog
    if (showSosDialog) {
        Dialog(onDismissRequest = { showSosDialog = false }) {
            GlassCard(
                cornerRadius = 28.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(SafetyRed)
                    ) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = CardWhite, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Hỗ trợ khẩn cấp (SOS)", color = InkBlack, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Gọi ngay cho ${settings.emergencyContactName.ifBlank { "người thân" }} hoặc gửi tin nhắn kèm vị trí GPS hiện tại.",
                        color = InkMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .bounceClick(scaleDown = 0.96f) {
                                    showSosDialog = false
                                    SafetyActions.shareLocationMessage(
                                        context,
                                        settings.emergencyContactPhone,
                                        rideState.lastKnownLat,
                                        rideState.lastKnownLng,
                                        rideState.distanceKm,
                                        isSos = true
                                    )
                                }
                                .clip(RoundedCornerShape(23.dp))
                                .background(SurfaceCream)
                                .border(1.dp, DividerSoft, RoundedCornerShape(23.dp))
                        ) {
                            Text("Gửi vị trí", color = InkBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .bounceClick(scaleDown = 0.96f) {
                                    showSosDialog = false
                                    SafetyActions.dialEmergencyContact(context, settings.emergencyContactPhone)
                                }
                                .clip(RoundedCornerShape(23.dp))
                                .background(SafetyRed)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Call, contentDescription = null, tint = CardWhite, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Gọi ngay", color = CardWhite, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Editorial Minimal 2D Ride Completed Dialog
    finishedRide?.let { ride ->
        Dialog(onDismissRequest = { finishedRide = null }) {
            GlassCard(
                cornerRadius = 28.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    // Clean Celebration Badge Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(RevoOrangeSoft)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = RevoOrange,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "HOÀN THÀNH CHUYẾN ĐẠP",
                            color = RevoOrange,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Tuyệt vời, ${settings.riderName}!",
                        color = InkBlack,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Hành trình đã được lưu vào nhật ký",
                        color = InkMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(16.dp))

                    // Hero Distance Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(SurfaceCream)
                            .border(1.dp, DividerSoft, RoundedCornerShape(20.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "QUÃNG ĐƯỜNG",
                                color = InkMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = String.format(Locale.US, "%.2f", ride.distanceKm),
                                    color = RevoOrange,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "km",
                                    color = RevoOrange,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(CardSurface)
                                .border(1.dp, DividerSoft, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.DirectionsBike,
                                    contentDescription = null,
                                    tint = InkBlack,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (settings.selectedBikeIndex == 1) "Maruishi" else "Pinarello",
                                    color = InkBlack,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // 3 Crisp Flat Stat Tiles (Time | Avg Speed | Calories)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryGlassTile(formatDuration(ride.durationSeconds), "", "Thời gian", false, Modifier.weight(1f))
                        SummaryGlassTile(String.format(Locale.US, "%.1f", ride.avgSpeedKmh), "km/h", "Tốc độ TB", false, Modifier.weight(1f))
                        SummaryGlassTile("${ride.calories}", "kcal", "Calo", false, Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(18.dp))

                    // Primary Sunset Orange CTA
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .bounceClick(scaleDown = 0.96f) {
                                val dist = ride.distanceKm
                                finishedRide = null
                                SafetyActions.notifyArrivedHomeSafe(context, settings.emergencyContactPhone, dist)
                            }
                            .clip(RoundedCornerShape(24.dp))
                            .background(RevoOrange)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = CardWhite, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Báo đã về nhà an toàn", color = CardWhite, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Secondary Soft Close Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .bounceClick(scaleDown = 0.96f) { finishedRide = null }
                            .clip(RoundedCornerShape(22.dp))
                            .background(SurfaceCream)
                            .border(1.dp, DividerSoft, RoundedCornerShape(22.dp))
                    ) {
                        Text("Đóng", color = InkBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactDockMetric(
    value: String,
    label: String,
    accent: Boolean
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = value,
            color = if (accent) RevoOrange else InkBlack,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Text(
            text = label,
            color = InkMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun SummaryGlassTile(
    value: String,
    unit: String,
    label: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    GlassCard(
        cornerRadius = 18.dp,
        tintColor = if (highlight) RevoOrangeSoft else Color.White,
        alphaTop = if (highlight) 0.88f else 0.82f,
        alphaBottom = if (highlight) 0.65f else 0.58f,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    color = if (highlight) RevoOrange else InkBlack,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                if (unit.isNotEmpty()) {
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = unit,
                        color = if (highlight) RevoOrange else InkMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 1.dp)
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(text = label, color = InkMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun SpeedWaveformBars(
    speedKmh: Double,
    tick: Long,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barCount = 30
        val step = size.width / barCount
        val intensity = (speedKmh / 28.0).toFloat().coerceIn(0.22f, 1f)
        val activeCutoff = if (isActive) ((barCount * intensity).toInt()).coerceIn(6, barCount) else 12

        for (i in 0 until barCount) {
            val phase = i * 0.42 + (if (isActive) tick * 0.65 else 0.0)
            val wave = 0.25f + 0.75f * abs(sin(phase)).toFloat()
            val taper = 1f - (i.toFloat() / barCount) * 0.30f
            val hRatio = (wave * taper * (if (isActive) intensity else 0.55f)).coerceIn(0.16f, 1f)
            val barH = size.height * hRatio
            val x = i * step + step / 2f

            drawLine(
                color = if (i < activeCutoff) {
                    if (isActive && i >= activeCutoff - 5) RevoOrange else InkBlack
                } else {
                    DividerSoft
                },
                start = Offset(x, size.height),
                end = Offset(x, size.height - barH),
                strokeWidth = 2.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
