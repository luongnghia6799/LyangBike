package com.biek.cycling.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.biek.cycling.ui.theme.DividerSoft
import com.biek.cycling.ui.theme.InkBlack
import com.biek.cycling.ui.theme.InkDark
import com.biek.cycling.ui.theme.InkMuted
import com.biek.cycling.ui.theme.RevoOrange
import com.biek.cycling.ui.theme.RevoOrangeBright
import kotlin.math.max

data class BarChartEntry(
    val label: String,
    val valueKm: Double,
    val isHighlighted: Boolean = false
)

@Composable
fun DistanceBarChart(
    entries: List<BarChartEntry>,
    goalKm: Double,
    modifier: Modifier = Modifier
) {
    val maxVal = max(goalKm * 1.15, (entries.maxOfOrNull { it.valueKm } ?: 1.0) * 1.15)
    var animated by remember(entries) { mutableStateOf(false) }
    LaunchedEffect(entries) { animated = true }
    val growth by animateFloatAsState(
        targetValue = if (animated) 1f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "barGrowth"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
        ) {
            val w = size.width
            val h = size.height
            val topPad = 12f
            val chartH = h - topPad

            // Dashed daily/weekly goal reference line
            val goalY = topPad + chartH * (1f - (goalKm / maxVal).toFloat()).coerceIn(0f, 1f)
            drawLine(
                color = RevoOrange.copy(alpha = 0.35f),
                start = Offset(0f, goalY),
                end = Offset(w, goalY),
                strokeWidth = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )

            if (entries.isEmpty()) return@Canvas
            val slotW = w / entries.size
            val barW = (slotW * 0.44f).coerceIn(14f, 40f)

            entries.forEachIndexed { idx, entry ->
                val cx = slotW * idx + slotW / 2f
                val left = cx - barW / 2f

                drawRoundRect(
                    color = Color(0x20141518),
                    topLeft = Offset(left, topPad),
                    size = Size(barW, chartH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )

                val ratio = ((entry.valueKm / maxVal).toFloat().coerceIn(0f, 1f)) * growth
                val barH = max(if (entry.valueKm > 0 && growth > 0.05f) 14f else 0f, chartH * ratio)
                if (barH > 0f) {
                    val brush = if (entry.isHighlighted || entry.valueKm >= goalKm) {
                        Brush.verticalGradient(listOf(RevoOrangeBright, RevoOrange))
                    } else {
                        Brush.verticalGradient(listOf(InkDark, InkBlack))
                    }
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(left, h - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            entries.forEach { entry ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (entry.valueKm > 0) String.format("%.1f", entry.valueKm) else "-",
                        color = if (entry.isHighlighted) RevoOrange else InkMuted,
                        fontSize = 11.sp,
                        fontWeight = if (entry.isHighlighted) FontWeight.Bold else FontWeight.Medium
                    )
                    Text(
                        text = entry.label,
                        color = if (entry.isHighlighted) InkBlack else InkMuted,
                        fontSize = 11.sp,
                        fontWeight = if (entry.isHighlighted) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
fun GoalProgressRing(
    progress: Float,
    centerTitle: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "goalRingSweep"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(100.dp)
    ) {
        Canvas(modifier = Modifier.size(100.dp)) {
            val stroke = 10.dp.toPx()
            drawArc(
                color = DividerSoft,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (animatedSweep > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(RevoOrangeBright, RevoOrange, RevoOrangeBright)),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedSweep,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                color = InkBlack,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = centerSubtitle,
                color = InkMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
