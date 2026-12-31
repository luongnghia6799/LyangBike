package com.biek.cycling.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.biek.cycling.BuildConfig
import com.biek.cycling.R
import com.biek.cycling.data.UpdateCheckResult
import com.biek.cycling.data.UpdateChecker
import com.biek.cycling.model.RideRecord
import com.biek.cycling.model.RideState
import com.biek.cycling.model.UserSettings
import com.biek.cycling.service.ReminderScheduler
import com.biek.cycling.ui.components.GlassCard
import com.biek.cycling.ui.components.SafetyActions
import com.biek.cycling.ui.components.bounceClick
import com.biek.cycling.ui.theme.AppColorPalettes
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
import com.biek.cycling.ui.theme.findPalette
import java.util.Locale
import kotlinx.coroutines.launch

private enum class ProfileDialogSection {
    EMERGENCY,
    REMINDER,
    HYDRATION,
    BIKE_PROFILE,
    APPEARANCE,
    UPDATE_CHECK
}

@Composable
fun SafetySettingsScreen(
    settings: UserSettings,
    rideState: RideState,
    rides: List<RideRecord>,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit
) {
    val context = LocalContext.current

    var activeDialog by remember { mutableStateOf<ProfileDialogSection?>(null) }
    var riderName by remember(settings.riderName) { mutableStateOf(settings.riderName) }
    var contactName by remember(settings.emergencyContactName) { mutableStateOf(settings.emergencyContactName) }
    var contactPhone by remember(settings.emergencyContactPhone) { mutableStateOf(settings.emergencyContactPhone) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    val scope = rememberCoroutineScope()

    // Automatically check GitHub SHA in background when Settings opens
    LaunchedEffect(Unit) {
        if (updateResult == null && !isCheckingUpdate) {
            isCheckingUpdate = true
            updateResult = UpdateChecker.checkGitHubSha()
            isCheckingUpdate = false
        }
    }

    val totalKm = rides.sumOf { it.distanceKm }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RevoOrange,
        unfocusedBorderColor = DividerSoft,
        focusedContainerColor = CardSurface,
        unfocusedContainerColor = SurfaceCream,
        focusedLabelColor = RevoOrange,
        unfocusedLabelColor = InkMuted,
        cursorColor = RevoOrange,
        focusedTextColor = InkBlack,
        unfocusedTextColor = InkBlack
    )

    val orangeSwitchColors = SwitchDefaults.colors(
        checkedThumbColor = CardWhite,
        checkedTrackColor = RevoOrange,
        uncheckedThumbColor = CardWhite,
        uncheckedTrackColor = DividerSoft,
        uncheckedBorderColor = Color.Transparent
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceCream)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Light, Airy Hero Profile Card (crisp white + soft warm orange accents — zero dark block!)
        item(key = "profile_hero") {
            GlassCard(
                cornerRadius = 28.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo),
                            contentDescription = "Avatar xe đạp",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .border(2.dp, RevoOrangeSoft, CircleShape)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.riderName,
                                color = InkBlack,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.DirectionsBike,
                                    contentDescription = null,
                                    tint = RevoOrange,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = settings.bikeName,
                                    color = InkMuted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // 3 Light Crisp Stat Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileLightStatTile(
                            value = String.format(Locale.US, "%.1f km", totalKm),
                            label = "Tổng km",
                            bg = RevoOrangeSoft,
                            valueColor = RevoOrange,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileLightStatTile(
                            value = "${rides.size}",
                            label = "Chuyến đạp",
                            bg = SurfaceCream,
                            valueColor = InkBlack,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileLightStatTile(
                            value = "${settings.dailyGoalKm.toInt()} km",
                            label = "Mục tiêu",
                            bg = SurfaceCream,
                            valueColor = InkBlack,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. Quick 1-Tap SOS Family Strip
        item(key = "sos_strip") {
            GlassCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SafetyRedSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = SafetyRed,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = settings.emergencyContactName.ifBlank { "Người thân (SOS)" },
                                color = InkBlack,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = settings.emergencyContactPhone.ifBlank { "Chưa thêm số điện thoại" },
                                color = InkMuted,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .bounceClick {
                                    SafetyActions.dialEmergencyContact(context, settings.emergencyContactPhone)
                                }
                                .clip(CircleShape)
                                .background(SafetyRed)
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = "Gọi ngay", tint = CardWhite, modifier = Modifier.size(18.dp))
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .bounceClick {
                                    SafetyActions.shareLocationMessage(
                                        context,
                                        settings.emergencyContactPhone,
                                        rideState.lastKnownLat,
                                        rideState.lastKnownLng,
                                        rideState.distanceKm,
                                        isSos = true
                                    )
                                }
                                .clip(CircleShape)
                                .background(RevoOrangeSoft)
                        ) {
                            Icon(Icons.Outlined.MyLocation, contentDescription = "Gửi vị trí SOS", tint = RevoOrange, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // 3. Zero-Lag Grouped Settings Rows (tapping opens a crisp instant Dialog — zero LazyColumn remeasure lag!)
        item(key = "settings_list") {
            GlassCard(
                cornerRadius = 26.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsMenuRow(
                        icon = Icons.Outlined.Shield,
                        iconBg = SafetyRedSoft,
                        iconTint = SafetyRed,
                        title = "Liên hệ khẩn cấp",
                        valuePreview = settings.emergencyContactPhone.ifBlank { "Chưa cài đặt" },
                        onClick = { activeDialog = ProfileDialogSection.EMERGENCY }
                    )

                    HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(horizontal = 16.dp))

                    SettingsMenuRow(
                        icon = Icons.Outlined.NotificationsActive,
                        iconBg = RevoOrangeSoft,
                        iconTint = RevoOrange,
                        title = "Nhắc lịch buổi chiều",
                        valuePreview = if (settings.reminderEnabled) {
                            String.format(Locale.US, "%02d:%02d", settings.reminderHour, settings.reminderMinute)
                        } else {
                            "Đang tắt"
                        },
                        valueAccent = settings.reminderEnabled,
                        onClick = { activeDialog = ProfileDialogSection.REMINDER }
                    )

                    HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(horizontal = 16.dp))

                    SettingsMenuRow(
                        icon = Icons.Outlined.WaterDrop,
                        iconBg = RevoOrangeSoft,
                        iconTint = RevoOrange,
                        title = "Nhắc uống nước",
                        valuePreview = if (settings.hydrationEnabled) "Mỗi ${settings.hydrationIntervalMinutes}p" else "Đang tắt",
                        valueAccent = settings.hydrationEnabled,
                        onClick = { activeDialog = ProfileDialogSection.HYDRATION }
                    )

                    HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(horizontal = 16.dp))

                    SettingsMenuRow(
                        icon = Icons.AutoMirrored.Outlined.DirectionsBike,
                        iconBg = SurfaceCream,
                        iconTint = InkBlack,
                        title = "Xe đạp & Hồ sơ",
                        valuePreview = if (settings.selectedBikeIndex == 1) "Maruishi R700" else "Pinarello Novice",
                        onClick = { activeDialog = ProfileDialogSection.BIKE_PROFILE }
                    )

                    HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(horizontal = 16.dp))

                    SettingsMenuRow(
                        icon = Icons.Outlined.Palette,
                        iconBg = RevoOrangeSoft,
                        iconTint = RevoOrange,
                        title = "Giao diện & Bảng màu",
                        valuePreview = buildString {
                            append(
                                when (settings.themeMode) {
                                    "dark" -> "Tối"
                                    "system" -> "Hệ thống"
                                    else -> "Sáng"
                                }
                            )
                            append(" • ")
                            append(findPalette(settings.colorPalette).label.split(" ").first())
                        },
                        valueAccent = true,
                        onClick = { activeDialog = ProfileDialogSection.APPEARANCE }
                    )

                    HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(horizontal = 16.dp))

                    SettingsMenuRow(
                        icon = Icons.Outlined.SystemUpdateAlt,
                        iconBg = RevoOrangeSoft,
                        iconTint = RevoOrange,
                        title = "Kiểm tra cập nhật",
                        valuePreview = when {
                            isCheckingUpdate -> "Đang kiểm tra..."
                            updateResult is UpdateCheckResult.UpdateAvailable -> "Có bản mới!"
                            else -> "v${BuildConfig.VERSION_NAME} • ${BuildConfig.GIT_SHA}"
                        },
                        valueAccent = updateResult is UpdateCheckResult.UpdateAvailable,
                        onClick = {
                            activeDialog = ProfileDialogSection.UPDATE_CHECK
                            if (!isCheckingUpdate) {
                                isCheckingUpdate = true
                                scope.launch {
                                    updateResult = UpdateChecker.checkGitHubSha()
                                    isCheckingUpdate = false
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    // Crisp 120fps Instant Edit Dialogs (replaces laggy inline accordion!)
    when (activeDialog) {
        ProfileDialogSection.EMERGENCY -> {
            SettingsEditDialog(
                title = "Liên hệ khẩn cấp (SOS)",
                onDismiss = { activeDialog = null }
            ) {
                OutlinedTextField(
                    value = contactName,
                    onValueChange = {
                        contactName = it
                        onUpdateSettings { s -> s.copy(emergencyContactName = it) }
                    },
                    label = { Text("Tên người thân (VD: Con trai)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = {
                        contactPhone = it
                        onUpdateSettings { s -> s.copy(emergencyContactPhone = it) }
                    },
                    label = { Text("Số điện thoại người thân") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        ProfileDialogSection.REMINDER -> {
            SettingsEditDialog(
                title = "Nhắc lịch buổi chiều",
                onDismiss = { activeDialog = null }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bật thông báo hằng ngày", color = InkBlack, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = settings.reminderEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(reminderEnabled = enabled) }
                            if (enabled) {
                                ReminderScheduler.scheduleDailyReminder(context, settings.reminderHour, settings.reminderMinute)
                            } else {
                                ReminderScheduler.cancelDailyReminder(context)
                            }
                        },
                        colors = orangeSwitchColors
                    )
                }

                Text("Chọn khung giờ chiều", color = InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                val presets = listOf(16 to 0, 16 to 30, 17 to 0, 17 to 30)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { (h, m) ->
                        SelectableOrangePill(
                            text = String.format(Locale.US, "%02d:%02d", h, m),
                            selected = settings.reminderHour == h && settings.reminderMinute == m,
                            modifier = Modifier.weight(1f)
                        ) {
                            onUpdateSettings { it.copy(reminderHour = h, reminderMinute = m, reminderEnabled = true) }
                            ReminderScheduler.scheduleDailyReminder(context, h, m)
                        }
                    }
                }

                Text("Lặp lại vào các ngày", color = InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                val dayLabels = listOf(1 to "T2", 2 to "T3", 3 to "T4", 4 to "T5", 5 to "T6", 6 to "T7", 7 to "CN")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dayLabels.forEach { (dayId, label) ->
                        val active = dayId in settings.reminderDays
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .bounceClick(scaleDown = 0.90f) {
                                    val next = if (active && settings.reminderDays.size > 1) {
                                        settings.reminderDays - dayId
                                    } else {
                                        settings.reminderDays + dayId
                                    }
                                    onUpdateSettings { it.copy(reminderDays = next) }
                                }
                                .clip(CircleShape)
                                .background(if (active) RevoOrange else SurfaceCream)
                        ) {
                            Text(
                                text = label,
                                color = if (active) CardWhite else InkMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .bounceClick {
                            ReminderScheduler.showAfternoonNotification(context, isTest = true)
                            Toast.makeText(context, "Đã gửi thông báo thử!", Toast.LENGTH_SHORT).show()
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .background(SurfaceCream)
                        .border(1.dp, DividerSoft, RoundedCornerShape(22.dp))
                ) {
                    Text("Gửi thông báo thử ngay", color = InkBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        ProfileDialogSection.HYDRATION -> {
            SettingsEditDialog(
                title = "Nhắc uống nước & nghỉ nhẹ",
                onDismiss = { activeDialog = null }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Rung nhẹ nhắc uống nước", color = InkBlack, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = settings.hydrationEnabled,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(hydrationEnabled = it) } },
                        colors = orangeSwitchColors
                    )
                }

                Text("Chu kỳ nhắc nhở", color = InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                val intervals = listOf(10, 15, 20, 30)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    intervals.forEach { mins ->
                        SelectableOrangePill(
                            text = "$mins phút",
                            selected = settings.hydrationIntervalMinutes == mins,
                            modifier = Modifier.weight(1f)
                        ) {
                            onUpdateSettings { s -> s.copy(hydrationIntervalMinutes = mins) }
                        }
                    }
                }
            }
        }

        ProfileDialogSection.BIKE_PROFILE -> {
            SettingsEditDialog(
                title = "Xe đạp & Hồ sơ của Cha",
                onDismiss = { activeDialog = null }
            ) {
                Text("Chọn xe đang đạp", color = InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BikeSelectCard(
                        name = "Pinarello Novice",
                        imageRes = R.drawable.dad_bike,
                        selected = settings.selectedBikeIndex == 0,
                        modifier = Modifier.weight(1f)
                    ) {
                        onUpdateSettings { s ->
                            s.copy(selectedBikeIndex = 0, bikeName = "Pinarello Novice")
                        }
                    }
                    BikeSelectCard(
                        name = "Maruishi R700",
                        imageRes = R.drawable.maruishi_bike,
                        selected = settings.selectedBikeIndex == 1,
                        modifier = Modifier.weight(1f)
                    ) {
                        onUpdateSettings { s ->
                            s.copy(selectedBikeIndex = 1, bikeName = "Maruishi R700 Airforce")
                        }
                    }
                }

                OutlinedTextField(
                    value = riderName,
                    onValueChange = {
                        riderName = it
                        onUpdateSettings { s -> s.copy(riderName = it.ifBlank { "Lyang" }) }
                    },
                    label = { Text("Tên hiển thị") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Mục tiêu mỗi ngày", color = InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                val goals = listOf(5.0, 8.0, 10.0, 15.0)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    goals.forEach { km ->
                        SelectableOrangePill(
                            text = "${km.toInt()} km",
                            selected = settings.dailyGoalKm == km,
                            modifier = Modifier.weight(1f)
                        ) {
                            onUpdateSettings { s -> s.copy(dailyGoalKm = km) }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceCream)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Cân nặng tính calo", color = InkBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("${settings.riderWeightKg} kg", color = RevoOrange, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .bounceClick(scaleDown = 0.90f) {
                                    if (settings.riderWeightKg > 40) {
                                        onUpdateSettings { s -> s.copy(riderWeightKg = s.riderWeightKg - 1) }
                                    }
                                }
                                .clip(CircleShape)
                                .background(CardSurface)
                        ) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Giảm", tint = InkBlack, modifier = Modifier.size(18.dp))
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .bounceClick(scaleDown = 0.90f) {
                                    if (settings.riderWeightKg < 130) {
                                        onUpdateSettings { s -> s.copy(riderWeightKg = s.riderWeightKg + 1) }
                                    }
                                }
                                .clip(CircleShape)
                                .background(RevoOrange)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Tăng", tint = CardWhite, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        ProfileDialogSection.APPEARANCE -> {
            SettingsEditDialog(
                title = "Giao diện & Bảng màu",
                onDismiss = { activeDialog = null }
            ) {
                Text("Chế độ hiển thị", color = InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modes = listOf("light" to "Sáng", "dark" to "Tối", "system" to "Hệ thống")
                    modes.forEach { (id, label) ->
                        SelectableOrangePill(
                            text = label,
                            selected = settings.themeMode == id,
                            modifier = Modifier.weight(1f)
                        ) {
                            onUpdateSettings { s -> s.copy(themeMode = id) }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text("Bảng màu chủ đạo", color = InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppColorPalettes.forEach { pal ->
                        val selected = settings.colorPalette == pal.id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .bounceClick(scaleDown = 0.90f) {
                                    onUpdateSettings { s -> s.copy(colorPalette = pal.id) }
                                }
                                .clip(CircleShape)
                                .background(pal.primary)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) InkBlack else DividerSoft,
                                    shape = CircleShape
                                )
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = pal.label,
                                    tint = CardWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                val currentPal = findPalette(settings.colorPalette)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RevoOrangeSoft)
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = "Đang dùng: ${currentPal.label}",
                        color = RevoOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        ProfileDialogSection.UPDATE_CHECK -> {
            SettingsEditDialog(
                title = "Cập nhật LyangBike",
                onDismiss = { activeDialog = null }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceCream)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Phiên bản hiện tại", color = InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} • ${BuildConfig.GIT_SHA}",
                        color = InkBlack,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                when (val res = updateResult) {
                    null -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceCream)
                                .padding(vertical = 14.dp)
                        ) {
                            Text(
                                text = if (isCheckingUpdate) "Đang tự động kiểm tra bản mới..." else "Chạm Kiểm tra lại để cập nhật",
                                color = InkMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    is UpdateCheckResult.UpToDate -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFFECFDF5))
                                .border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "Đã là bản mới nhất (${res.remoteSha})",
                                color = Color(0xFF047857),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = res.commitMessage,
                                color = Color(0xFF065F46),
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    is UpdateCheckResult.UpdateAvailable -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(RevoOrangeSoft)
                                .border(1.dp, RevoOrange, RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "Có bản cập nhật mới! (${res.localSha} → ${res.remoteSha})",
                                color = RevoOrange,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = res.commitMessage,
                                color = InkBlack,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(10.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .bounceClick(scaleDown = 0.96f) {
                                        try {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(res.downloadUrl))
                                            )
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "Không mở được trình duyệt", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .clip(RoundedCornerShape(21.dp))
                                    .background(RevoOrange)
                            ) {
                                Text(
                                    text = if (res.releaseTag != null) "Tải ngay bản ${res.releaseTag}" else "Tải bản mới trên GitHub",
                                    color = CardWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    is UpdateCheckResult.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SafetyRedSoft)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = res.message,
                                color = SafetyRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .bounceClick(scaleDown = 0.96f) {
                            if (!isCheckingUpdate) {
                                isCheckingUpdate = true
                                scope.launch {
                                    updateResult = UpdateChecker.checkGitHubSha()
                                    isCheckingUpdate = false
                                }
                            }
                        }
                        .clip(RoundedCornerShape(21.dp))
                        .background(SurfaceCream)
                        .border(1.dp, DividerSoft, RoundedCornerShape(21.dp))
                ) {
                    Text(
                        text = if (isCheckingUpdate) "Đang kiểm tra..." else "Kiểm tra lại",
                        color = InkBlack,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        null -> Unit
    }
}

@Composable
private fun ProfileLightStatTile(
    value: String,
    label: String,
    bg: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Text(
            text = value,
            color = valueColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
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
private fun SettingsMenuRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    valuePreview: String,
    valueAccent: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(scaleDown = 0.98f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg)
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                color = InkBlack,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = valuePreview,
                color = if (valueAccent) RevoOrange else InkMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = InkMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsEditDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            cornerRadius = 26.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = title,
                    color = InkBlack,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                content()
                Spacer(Modifier.height(2.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .bounceClick(onClick = onDismiss)
                        .clip(RoundedCornerShape(23.dp))
                        .background(RevoOrange)
                ) {
                    Text("Xong", color = CardWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SelectableOrangePill(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) RevoOrange else SurfaceCream,
        animationSpec = tween(150),
        label = "pillBg"
    )
    val txtColor by animateColorAsState(
        targetValue = if (selected) CardWhite else InkBlack,
        animationSpec = tween(150),
        label = "pillTxt"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .bounceClick(scaleDown = 0.94f, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .padding(vertical = 10.dp)
    ) {
        Text(
            text = text,
            color = txtColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun BikeSelectCard(
    name: String,
    imageRes: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) RevoOrange else DividerSoft,
        animationSpec = tween(150),
        label = "bikeCardBorder"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) RevoOrangeSoft else SurfaceCream,
        animationSpec = tween(150),
        label = "bikeCardBg"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .bounceClick(scaleDown = 0.95f, onClick = onClick)
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = name,
            color = if (selected) RevoOrange else InkBlack,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
