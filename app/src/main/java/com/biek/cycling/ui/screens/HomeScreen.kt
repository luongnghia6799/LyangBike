package com.biek.cycling.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.biek.cycling.R
import com.biek.cycling.model.AfternoonWeather
import com.biek.cycling.model.RideRecord
import com.biek.cycling.model.RideState
import com.biek.cycling.model.UserSettings
import com.biek.cycling.ui.components.GlassCard
import com.biek.cycling.ui.components.IconsaxIcons
import com.biek.cycling.ui.components.SafetyActions
import com.biek.cycling.ui.components.bounceClick
import com.biek.cycling.ui.theme.CardSurface
import com.biek.cycling.ui.theme.CardWhite
import com.biek.cycling.ui.theme.DividerSoft
import com.biek.cycling.ui.theme.InkBlack
import com.biek.cycling.ui.theme.InkMuted
import com.biek.cycling.ui.theme.RevoOrange
import com.biek.cycling.ui.theme.RevoOrangeSoft
import com.biek.cycling.ui.theme.SafetyRed
import com.biek.cycling.ui.theme.SafetyRedSoft
import com.biek.cycling.ui.theme.SurfaceCream
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Editorial Minimal Dashboard ("Tạp chí Thể thao"):
 * - Ultra-clean 1-row greeting & weather bar
 * - Prominent Pinarello Novice white gallery card
 * - Crisp 2x2 Bento Grid (Start Ride | Today's Goal | Afternoon Weather | Family SOS)
 * Fits cleanly in ~1 viewport with 120fps zero-lag scrolling!
 */
@Composable
fun HomeScreen(
    settings: UserSettings,
    weather: AfternoonWeather,
    isWeatherLoading: Boolean,
    rides: List<RideRecord>,
    rideState: RideState,
    onStartRideClick: () -> Unit,
    onOpenRemindersClick: () -> Unit,
    onRefreshWeather: () -> Unit
) {
    val context = LocalContext.current

    val todayCal = Calendar.getInstance()
    val todayKm = rides.filter { isSameDay(it.startTimeMillis, todayCal) }.sumOf { it.distanceKm }
    val goalRatio = (todayKm / settings.dailyGoalKm.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
    val goalPct = (goalRatio * 100f).roundToInt()

    var entered by remember { mutableStateOf(false) }
    var artisticHalfMode by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val bikeAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(380, easing = FastOutSlowInEasing),
        label = "editorialBikeAlpha"
    )
    val bikeSlideX by animateFloatAsState(
        targetValue = if (entered) 0f else 28f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "editorialBikeSlide"
    )
    val animatedGoal by animateFloatAsState(
        targetValue = goalRatio,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "editorialGoal"
    )
    var spinTarget by remember { mutableFloatStateOf(0f) }
    val refreshAngle by animateFloatAsState(
        targetValue = spinTarget,
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "editorialSpin"
    )

    val primeSlot = weather.hourlyAfternoon.firstOrNull { it.hourLabel == "16:00" }
        ?: weather.hourlyAfternoon.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceCream)
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Minimal Editorial Top Row
        item(key = "top_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "Avatar xe đạp",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, RevoOrangeSoft, CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Chào ${settings.riderName}",
                            color = InkBlack,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${weather.currentTempC}°C • ${weather.conditionLabel}",
                            color = InkMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassCard(
                        cornerRadius = 20.dp,
                        onClick = {
                            spinTarget += 360f
                            onRefreshWeather()
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Cập nhật thời tiết",
                                tint = InkBlack,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = refreshAngle }
                            )
                        }
                    }
                    GlassCard(
                        cornerRadius = 20.dp,
                        onClick = onOpenRemindersClick,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = IconsaxIcons.Bell,
                                contentDescription = "Lịch nhắc",
                                tint = InkBlack,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Frameless Open-Air Garage Showcase (Shows active bike from Settings + Icon-Only View Toggle)
        item(key = "gallery_bike") {
            val isMaruishi = settings.selectedBikeIndex == 1
            val activeBikeTitle = if (isMaruishi) "MARUISHI R700 AIRFORCE" else settings.bikeName.uppercase()
            val fullRes = if (isMaruishi) R.drawable.maruishi_bike else R.drawable.dad_bike
            val frontRes = if (isMaruishi) R.drawable.maruishi_bike_front else R.drawable.dad_bike_front

            Column(modifier = Modifier.fillMaxWidth()) {
                // Bike name + Icon-only Full/Half view toggle (bike switching is in Settings)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeBikeTitle,
                            color = InkBlack,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$goalPct% mục tiêu hôm nay • ${rides.size} chuyến",
                            color = InkMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Compact Icon-Only Toggle: Full Bike vs Artistic Half Bike (zero text!)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(15.dp))
                            .background(CardSurface)
                            .border(1.dp, DividerSoft, RoundedCornerShape(15.dp))
                            .padding(3.dp)
                    ) {
                        BikeViewIconPill(Icons.Outlined.CropFree, "Toàn xe", !artisticHalfMode) {
                            artisticHalfMode = false
                        }
                        BikeViewIconPill(Icons.Outlined.ZoomIn, "Nửa xe", artisticHalfMode) {
                            artisticHalfMode = true
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Frameless Bike Stage animating smoothly on both bike switch & view switch!
                AnimatedContent(
                    targetState = Pair(settings.selectedBikeIndex, artisticHalfMode),
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 8 })
                            .togetherWith(fadeOut(tween(150)))
                    },
                    label = "bikeGarageSwitch"
                ) { (_, isHalf) ->
                    if (!isHalf) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(225.dp)
                                .padding(horizontal = 8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = fullRes),
                                contentDescription = activeBikeTitle,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(218.dp)
                                    .graphicsLayer {
                                        alpha = bikeAlpha
                                        translationX = bikeSlideX
                                    }
                            )
                        }
                    } else {
                        // Artistic Half-Bike: Pinarello bleeds right (faces left), Maruishi bleeds left (faces right)!
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(255.dp)
                        ) {
                            Image(
                                painter = painterResource(id = frontRes),
                                contentDescription = activeBikeTitle,
                                contentScale = ContentScale.Fit,
                                alignment = if (isMaruishi) Alignment.BottomStart else Alignment.BottomEnd,
                                modifier = Modifier
                                    .fillMaxWidth(0.80f)
                                    .height(250.dp)
                                    .align(if (isMaruishi) Alignment.BottomStart else Alignment.BottomEnd)
                            )
                            Column(
                                horizontalAlignment = if (isMaruishi) Alignment.End else Alignment.Start,
                                modifier = Modifier
                                    .align(if (isMaruishi) Alignment.TopEnd else Alignment.TopStart)
                                    .padding(
                                        start = if (isMaruishi) 0.dp else 16.dp,
                                        end = if (isMaruishi) 16.dp else 0.dp,
                                        top = 16.dp
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(RevoOrange)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "$goalPct%",
                                        color = CardWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "${rides.size}",
                                    color = InkBlack,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "chuyến đạp",
                                    color = InkMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. 2x2 Editorial Bento Grid — Row 1: Start Ride (Orange) + Today's Goal (White)
        item(key = "bento_row_1") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tile 1: Vibrant Sunset Orange Start Ride Square
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1.06f)
                        .bounceClick(onClick = onStartRideClick)
                        .clip(RoundedCornerShape(26.dp))
                        .background(RevoOrange)
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x33FFFFFF))
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.DirectionsBike,
                                    contentDescription = null,
                                    tint = CardWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.NorthEast,
                                contentDescription = null,
                                tint = CardWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Bắt đầu\nđạp xe",
                                color = CardWhite,
                                fontSize = 20.sp,
                                lineHeight = 23.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Mở GPS trực tiếp",
                                color = Color(0xE6FFFFFF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Tile 2: Today's Distance & Goal Progress Square
                GlassCard(
                    cornerRadius = 26.dp,
                    onClick = onStartRideClick,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1.06f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Hôm nay",
                                color = InkMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${rides.size} chuyến",
                                color = InkBlack,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column {
                            Text(
                                text = String.format(Locale.US, "%.1f", todayKm),
                                color = InkBlack,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.8).sp
                            )
                            Text(
                                text = "/ ${settings.dailyGoalKm.toInt()} km mục tiêu",
                                color = InkMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                        ) {
                            drawRoundRect(
                                color = SurfaceCream,
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                size = size
                            )
                            if (animatedGoal > 0.005f) {
                                drawRoundRect(
                                    color = RevoOrange,
                                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                    size = Size(size.width * animatedGoal, size.height)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. 2x2 Editorial Bento Grid — Row 2: Afternoon 16:00 Weather + Family Safety
        item(key = "bento_row_2") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tile 3: Afternoon Weather Snapshot
                GlassCard(
                    cornerRadius = 26.dp,
                    onClick = {
                        spinTarget += 360f
                        onRefreshWeather()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1.06f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(RevoOrangeSoft)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WbSunny,
                                    contentDescription = null,
                                    tint = RevoOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = primeSlot?.hourLabel ?: "16:00",
                                color = RevoOrange,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Column {
                            Text(
                                text = "${primeSlot?.tempC ?: weather.currentTempC}°C",
                                color = InkBlack,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.WaterDrop,
                                    contentDescription = null,
                                    tint = RevoOrange,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Mưa ${primeSlot?.rainProbability ?: weather.rainProbability}% • Gió ${weather.windKmh}km/h",
                                    color = InkMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }

                        Text(
                            text = if (isWeatherLoading) "Đang tải..." else weather.adviceTitle,
                            color = InkBlack,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Tile 4: Family Safety & Quick SOS Hub
                GlassCard(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1.06f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(SafetyRedSoft)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = SafetyRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "An toàn",
                                color = SafetyRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Column {
                            Text(
                                text = settings.emergencyContactName.ifBlank { "Người thân" },
                                color = InkBlack,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Gọi • Vị trí • Về nhà",
                                color = InkMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .bounceClick {
                                        SafetyActions.dialEmergencyContact(context, settings.emergencyContactPhone)
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SafetyRed)
                            ) {
                                Icon(Icons.Outlined.Call, contentDescription = "Gọi", tint = CardWhite, modifier = Modifier.size(16.dp))
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .bounceClick {
                                        SafetyActions.shareLocationMessage(
                                            context,
                                            settings.emergencyContactPhone,
                                            rideState.lastKnownLat,
                                            rideState.lastKnownLng,
                                            todayKm,
                                            isSos = false
                                        )
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RevoOrangeSoft)
                            ) {
                                Icon(Icons.Outlined.MyLocation, contentDescription = "Vị trí", tint = RevoOrange, modifier = Modifier.size(16.dp))
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .bounceClick {
                                        SafetyActions.notifyArrivedHomeSafe(context, settings.emergencyContactPhone, todayKm)
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SurfaceCream)
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = "Về nhà", tint = InkBlack, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BikeViewIconPill(
    icon: ImageVector,
    contentDesc: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) RevoOrange else Color.Transparent,
        animationSpec = tween(150),
        label = "bikeToggleBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) CardWhite else InkMuted,
        animationSpec = tween(150),
        label = "bikeToggleFg"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(28.dp)
            .bounceClick(scaleDown = 0.90f, onClick = onClick)
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
    ) {
        Icon(imageVector = icon, contentDescription = contentDesc, tint = fg, modifier = Modifier.size(16.dp))
    }
}

private fun isSameDay(millis: Long, target: Calendar): Boolean {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return cal.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        cal.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
}
