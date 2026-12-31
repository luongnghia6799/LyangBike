package com.biek.cycling.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.biek.cycling.model.RideRecord
import com.biek.cycling.model.UserSettings
import com.biek.cycling.ui.components.BarChartEntry
import com.biek.cycling.ui.components.DistanceBarChart
import com.biek.cycling.ui.components.GlassCard
import com.biek.cycling.ui.components.MiniRoutePreview
import com.biek.cycling.ui.components.bounceClick
import com.biek.cycling.ui.components.formatDuration
import com.biek.cycling.ui.theme.CardWhite
import com.biek.cycling.ui.theme.DividerSoft
import com.biek.cycling.ui.theme.InkBlack
import com.biek.cycling.ui.theme.InkMuted
import com.biek.cycling.ui.theme.RevoOrange
import com.biek.cycling.ui.theme.RevoOrangeSoft
import com.biek.cycling.ui.theme.SafetyRed
import com.biek.cycling.ui.theme.SafetyRedSoft
import com.biek.cycling.ui.theme.SurfaceCream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class CalendarDayCell(
    val dayLabel: String,
    val dayOfMonth: Int,
    val year: Int,
    val dayOfYear: Int,
    val isToday: Boolean,
    val hasRides: Boolean
)

/**
 * Strava / Apple Fitness Timeline Stats Screen:
 * - Interactive 7-day calendar strip (dots under active cycling days, tap to filter!)
 * - Unified Chart + Summary card (eliminates redundant cards)
 * - Clean date-grouped Timeline ride list with pagination
 */
@Composable
fun StatsScreen(
    rides: List<RideRecord>,
    settings: UserSettings,
    onDeleteRide: (Long) -> Unit
) {
    var showMonthly by remember { mutableStateOf(false) }
    var selectedRide by remember { mutableStateOf<RideRecord?>(null) }
    var selectedDayFilter by remember { mutableStateOf<Pair<Int, Int>?>(null) } // (year, dayOfYear)
    var visibleCount by remember { mutableIntStateOf(5) }

    val weekDays = remember(rides) { buildCurrentWeekDays(rides) }

    val filteredRides = remember(rides, selectedDayFilter) {
        val f = selectedDayFilter ?: return@remember rides
        rides.filter { ride ->
            val c = Calendar.getInstance().apply { timeInMillis = ride.startTimeMillis }
            c.get(Calendar.YEAR) == f.first && c.get(Calendar.DAY_OF_YEAR) == f.second
        }
    }
    val visibleRides = remember(filteredRides, visibleCount) { filteredRides.take(visibleCount) }

    val totalKm = filteredRides.sumOf { it.distanceKm }
    val totalDurationSec = filteredRides.sumOf { it.durationSeconds }
    val totalCalories = filteredRides.sumOf { it.calories }
    val avgSpeed = if (filteredRides.isNotEmpty()) filteredRides.map { it.avgSpeedKmh }.average() else 0.0

    val chartEntries = remember(rides, showMonthly) {
        if (!showMonthly) buildWeeklyEntries(rides) else buildMonthlyEntries(rides)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceCream)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Interactive 7-Day Fitness Calendar Strip (T2 - CN)
        item(key = "calendar_strip") {
            GlassCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDays.forEach { day ->
                            val key = day.year to day.dayOfYear
                            val isSelected = selectedDayFilter == key
                            val bgColor by animateColorAsState(
                                targetValue = when {
                                    isSelected -> RevoOrange
                                    day.isToday -> RevoOrangeSoft
                                    else -> Color.Transparent
                                },
                                animationSpec = tween(160),
                                label = "calBg"
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .bounceClick(scaleDown = 0.92f) {
                                        selectedDayFilter = if (isSelected) null else key
                                        visibleCount = 5
                                    }
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bgColor)
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = day.dayLabel,
                                    color = when {
                                        isSelected -> Color(0xE6FFFFFF)
                                        day.isToday -> RevoOrange
                                        else -> InkMuted
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    color = when {
                                        isSelected -> CardWhite
                                        day.isToday -> RevoOrange
                                        else -> InkBlack
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                day.hasRides && isSelected -> CardWhite
                                                day.hasRides -> RevoOrange
                                                else -> Color.Transparent
                                            }
                                        )
                                )
                            }
                        }
                    }

                    if (selectedDayFilter != null) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Đang lọc theo ngày đã chọn (${filteredRides.size} chuyến)",
                                color = InkMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Xem tất cả",
                                color = RevoOrange,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.bounceClick { selectedDayFilter = null }
                            )
                        }
                    }
                }
            }
        }

        // 2. Unified Chart & Performance Summary Card (no duplicate ring card!)
        item(key = "unified_chart") {
            GlassCard(
                cornerRadius = 26.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = if (selectedDayFilter != null) "Quãng đường ngày chọn" else "Tổng quãng đường",
                                color = InkMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f km", totalKm),
                                color = InkBlack,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(SurfaceCream)
                                .padding(3.dp)
                        ) {
                            SegmentPill("Tuần", !showMonthly) { showMonthly = false }
                            SegmentPill("Tháng", showMonthly) { showMonthly = true }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Inline 3-metric bar (Time | Avg Speed | Calories)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceCream)
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        InlineMetric("Thời gian", formatDuration(totalDurationSec), true)
                        InlineMetric("Tốc độ TB", String.format(Locale.US, "%.1f km/h", avgSpeed), false)
                        InlineMetric("Tiêu hao", "$totalCalories kcal", false)
                    }

                    Spacer(Modifier.height(16.dp))

                    DistanceBarChart(
                        entries = chartEntries,
                        goalKm = if (showMonthly) settings.dailyGoalKm * 4 else settings.dailyGoalKm
                    )
                }
            }
        }

        // 3. Timeline Section Header
        item(key = "timeline_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Nhật ký lộ trình",
                    color = InkBlack,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${filteredRides.size} chuyến",
                    color = InkMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (visibleRides.isEmpty()) {
            item(key = "empty_timeline") {
                GlassCard(
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 26.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(RevoOrangeSoft)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.DirectionsBike,
                                contentDescription = null,
                                tint = RevoOrange,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (selectedDayFilter != null) "Ngày này chưa có chuyến đạp" else "Chưa có chuyến đạp nào",
                            color = InkBlack,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (selectedDayFilter != null) {
                                "Bấm 'Xem tất cả' ở lịch phía trên để xem các ngày khác."
                            } else {
                                "Bấm nút Cam ở góc dưới phải để bắt đầu buổi đạp chiều đầu tiên nhé!"
                            },
                            color = InkMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(visibleRides, key = { it.id }) { ride ->
                TimelineRideRow(ride = ride, onClick = { selectedRide = ride })
            }

            if (filteredRides.size > visibleCount || visibleCount > 5) {
                item(key = "pagination") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (filteredRides.size > visibleCount) {
                            val remaining = filteredRides.size - visibleCount
                            GlassCard(
                                cornerRadius = 20.dp,
                                tintColor = RevoOrangeSoft,
                                onClick = { visibleCount += 10 },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Text(
                                        text = "Xem thêm (còn $remaining chuyến)",
                                        color = RevoOrange,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (visibleCount > 5) {
                            GlassCard(
                                cornerRadius = 20.dp,
                                onClick = { visibleCount = 5 },
                                modifier = Modifier.height(44.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Text("Thu gọn", color = InkBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Redesigned 2D Editorial Ride Detail Dialog
    selectedRide?.let { ride ->
        val dateStr = remember(ride.startTimeMillis) {
            SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.getDefault()).format(Date(ride.startTimeMillis))
        }
        Dialog(onDismissRequest = { selectedRide = null }) {
            GlassCard(
                cornerRadius = 28.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ride.title, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = InkBlack)
                            Spacer(Modifier.height(2.dp))
                            Text(dateStr, fontSize = 12.sp, color = InkMuted, fontWeight = FontWeight.Medium)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(RevoOrangeSoft)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.2f km", ride.distanceKm),
                                color = RevoOrange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    MiniRoutePreview(
                        points = ride.points,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .border(1.dp, DividerSoft, RoundedCornerShape(16.dp))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetailMetricBox("Thời gian", formatDuration(ride.durationSeconds), true, Modifier.weight(1f))
                        DetailMetricBox("TB km/h", String.format(Locale.US, "%.1f", ride.avgSpeedKmh), false, Modifier.weight(1f))
                        DetailMetricBox("Calo", "${ride.calories} kcal", false, Modifier.weight(1f))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceCream)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tốc độ đỉnh: ${String.format(Locale.US, "%.1f", ride.maxSpeedKmh)} km/h",
                            color = InkBlack,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Uống nước: ${ride.waterSips} lần",
                            color = RevoOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(0.9f)
                                .height(46.dp)
                                .bounceClick {
                                    onDeleteRide(ride.id)
                                    selectedRide = null
                                }
                                .clip(RoundedCornerShape(23.dp))
                                .background(SafetyRedSoft)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = SafetyRed, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Xóa", color = SafetyRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(46.dp)
                                .bounceClick { selectedRide = null }
                                .clip(RoundedCornerShape(23.dp))
                                .background(RevoOrange)
                        ) {
                            Text("Đóng", color = CardWhite, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineMetric(label: String, value: String, accent: Boolean) {
    Column {
        Text(text = label, color = InkMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Text(
            text = value,
            color = if (accent) RevoOrange else InkBlack,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun DetailMetricBox(
    label: String,
    value: String,
    accent: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (accent) RevoOrangeSoft else SurfaceCream)
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Text(
            text = value,
            color = if (accent) RevoOrange else InkBlack,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(text = label, color = InkMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun SegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) RevoOrange else Color.Transparent,
        animationSpec = tween(160),
        label = "segBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) CardWhite else InkMuted,
        animationSpec = tween(160),
        label = "segText"
    )
    Box(
        modifier = Modifier
            .bounceClick(scaleDown = 0.94f, onClick = onClick)
            .clip(RoundedCornerShape(13.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(text = label, color = textColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TimelineRideRow(
    ride: RideRecord,
    onClick: () -> Unit
) {
    val dateLabel = remember(ride.startTimeMillis) {
        SimpleDateFormat("dd/MM • HH:mm", Locale.getDefault()).format(Date(ride.startTimeMillis))
    }

    GlassCard(
        cornerRadius = 22.dp,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left orange timeline accent bar + mini route preview
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(RevoOrange)
            )
            Spacer(Modifier.width(10.dp))
            MiniRoutePreview(
                points = ride.points,
                modifier = Modifier
                    .size(56.dp)
                    .border(1.dp, DividerSoft, RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ride.title,
                        color = InkBlack,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f km", ride.distanceKm),
                        color = RevoOrange,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(text = dateLabel, color = InkMuted, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniStatChip(Icons.Outlined.AccessTime, formatDuration(ride.durationSeconds))
                    MiniStatChip(Icons.Outlined.Speed, String.format(Locale.US, "%.1f km/h", ride.avgSpeedKmh))
                    MiniStatChip(Icons.Outlined.LocalFireDepartment, "${ride.calories}")
                }
            }
        }
    }
}

@Composable
private fun MiniStatChip(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = InkMuted, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(3.dp))
        Text(text = text, color = InkBlack, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun buildCurrentWeekDays(rides: List<RideRecord>): List<CalendarDayCell> {
    val labels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
    val today = Calendar.getInstance()
    val todayYear = today.get(Calendar.YEAR)
    val todayDoy = today.get(Calendar.DAY_OF_YEAR)
    val todayDow = when (today.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        else -> 6
    }

    val activeDays = rides.map { r ->
        val c = Calendar.getInstance().apply { timeInMillis = r.startTimeMillis }
        c.get(Calendar.YEAR) to c.get(Calendar.DAY_OF_YEAR)
    }.toSet()

    val startOfWeek = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -todayDow) }

    return (0..6).map { i ->
        val c = (startOfWeek.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
        val y = c.get(Calendar.YEAR)
        val doy = c.get(Calendar.DAY_OF_YEAR)
        CalendarDayCell(
            dayLabel = labels[i],
            dayOfMonth = c.get(Calendar.DAY_OF_MONTH),
            year = y,
            dayOfYear = doy,
            isToday = y == todayYear && doy == todayDoy,
            hasRides = (y to doy) in activeDays
        )
    }
}

private fun buildWeeklyEntries(rides: List<RideRecord>): List<BarChartEntry> {
    val labels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
    val cal = Calendar.getInstance()
    val todayDow = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        else -> 6
    }

    val startOfWeek = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -todayDow)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    val totals = DoubleArray(7)
    rides.forEach { ride ->
        if (ride.startTimeMillis >= startOfWeek.timeInMillis) {
            val c = Calendar.getInstance().apply { timeInMillis = ride.startTimeMillis }
            val idx = when (c.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> 6
            }
            totals[idx] += ride.distanceKm
        }
    }

    return labels.mapIndexed { i, label ->
        BarChartEntry(label = label, valueKm = totals[i], isHighlighted = i == todayDow)
    }
}

private fun buildMonthlyEntries(rides: List<RideRecord>): List<BarChartEntry> {
    val now = System.currentTimeMillis()
    val weekMs = 7L * 24 * 60 * 60 * 1000
    val labels = listOf("Tuần 1", "Tuần 2", "Tuần 3", "Tuần này")
    val totals = DoubleArray(4)

    rides.forEach { ride ->
        val age = now - ride.startTimeMillis
        if (age in 0 until (weekMs * 4)) {
            val bucket = 3 - (age / weekMs).toInt().coerceIn(0, 3)
            totals[bucket] += ride.distanceKm
        }
    }

    return labels.mapIndexed { i, label ->
        BarChartEntry(label = label, valueKm = totals[i], isHighlighted = i == 3)
    }
}
