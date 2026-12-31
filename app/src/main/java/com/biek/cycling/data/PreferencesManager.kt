package com.biek.cycling.data

import android.content.Context
import com.biek.cycling.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PreferencesManager(context: Context) {

    private val prefs = context.getSharedPreferences("dap_chieu_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private fun loadSettings(): UserSettings {
        val daysRaw = prefs.getString("reminder_days", "1,2,3,4,5,6,7") ?: "1,2,3,4,5,6,7"
        val days = daysRaw.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet().ifEmpty {
            setOf(1, 2, 3, 4, 5, 6, 7)
        }
        val savedBikeName = prefs.getString("bike_name", "Pinarello Novice") ?: "Pinarello Novice"
        val resolvedBikeName = if (savedBikeName == "Xe Đạp Chiều") "Pinarello Novice" else savedBikeName
        val rawRiderName = prefs.getString("rider_name", "Lyang") ?: "Lyang"
        val resolvedRiderName = if (!prefs.getBoolean("migrated_lyang_v1", false) && rawRiderName == "Cha") {
            prefs.edit()
                .putString("rider_name", "Lyang")
                .putBoolean("migrated_lyang_v1", true)
                .apply()
            "Lyang"
        } else {
            rawRiderName
        }
        return UserSettings(
            riderName = resolvedRiderName,
            selectedBikeIndex = prefs.getInt("selected_bike_index", 0),
            bikeName = resolvedBikeName,
            bikeSubtitle = prefs.getString("bike_subtitle", "Road Bike • Xe Đạp Của Cha") ?: "Road Bike • Xe Đạp Của Cha",
            emergencyContactName = prefs.getString("emergency_name", "Con trai") ?: "Con trai",
            emergencyContactPhone = prefs.getString("emergency_phone", "") ?: "",
            dailyGoalKm = prefs.getFloat("daily_goal_km", 10.0f).toDouble(),
            riderWeightKg = prefs.getInt("rider_weight_kg", 65),
            reminderEnabled = prefs.getBoolean("reminder_enabled", true),
            reminderHour = prefs.getInt("reminder_hour", 16),
            reminderMinute = prefs.getInt("reminder_minute", 30),
            reminderDays = days,
            hydrationEnabled = prefs.getBoolean("hydration_enabled", true),
            hydrationIntervalMinutes = prefs.getInt("hydration_interval", 15),
            githubRepo = prefs.getString("github_repo", "luongnghia6799/LyangBike")
                ?.ifBlank { "luongnghia6799/LyangBike" } ?: "luongnghia6799/LyangBike",
            githubBranch = prefs.getString("github_branch", "main") ?: "main",
            themeMode = prefs.getString("theme_mode", "light") ?: "light",
            colorPalette = prefs.getString("color_palette", "sunset") ?: "sunset"
        )
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs.edit()
            .putString("rider_name", updated.riderName)
            .putInt("selected_bike_index", updated.selectedBikeIndex)
            .putString("bike_name", updated.bikeName)
            .putString("bike_subtitle", updated.bikeSubtitle)
            .putString("emergency_name", updated.emergencyContactName)
            .putString("emergency_phone", updated.emergencyContactPhone)
            .putFloat("daily_goal_km", updated.dailyGoalKm.toFloat())
            .putInt("rider_weight_kg", updated.riderWeightKg)
            .putBoolean("reminder_enabled", updated.reminderEnabled)
            .putInt("reminder_hour", updated.reminderHour)
            .putInt("reminder_minute", updated.reminderMinute)
            .putString("reminder_days", updated.reminderDays.sorted().joinToString(","))
            .putBoolean("hydration_enabled", updated.hydrationEnabled)
            .putInt("hydration_interval", updated.hydrationIntervalMinutes)
            .putString("github_repo", updated.githubRepo)
            .putString("github_branch", updated.githubBranch)
            .putString("theme_mode", updated.themeMode)
            .putString("color_palette", updated.colorPalette)
            .apply()
    }
}
