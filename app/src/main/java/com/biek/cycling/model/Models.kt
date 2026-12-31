package com.biek.cycling.model

enum class RideStatus {
    IDLE,
    RIDING,
    PAUSED
}

enum class WeatherConditionLevel {
    IDEAL,
    CAUTION,
    WARNING
}

data class RoutePoint(
    val lat: Double,
    val lng: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val speedKmh: Double = 0.0
)

data class RideRecord(
    val id: Long = 0L,
    val title: String,
    val startTimeMillis: Long,
    val durationSeconds: Long,
    val stopSeconds: Long,
    val distanceKm: Double,
    val avgSpeedKmh: Double,
    val maxSpeedKmh: Double,
    val calories: Int,
    val waterSips: Int,
    val points: List<RoutePoint> = emptyList()
)

data class WeatherSlot(
    val hourLabel: String,
    val tempC: Int,
    val rainProbability: Int,
    val windKmh: Int,
    val weatherCode: Int
)

data class AfternoonWeather(
    val locationName: String = "Khu vực của Cha",
    val currentTempC: Int = 29,
    val feelsLikeC: Int = 30,
    val humidity: Int = 62,
    val windKmh: Int = 11,
    val rainProbability: Int = 15,
    val uvIndex: Double = 3.2,
    val conditionLabel: String = "Nắng nhẹ chiều mát",
    val adviceTitle: String = "Điều kiện tốt",
    val adviceDetail: String = "Trời chiều dịu mát, rất lý tưởng để đạp xe 30–45 phút.",
    val conditionLevel: WeatherConditionLevel = WeatherConditionLevel.IDEAL,
    val hourlyAfternoon: List<WeatherSlot> = listOf(
        WeatherSlot("15:00", 31, 15, 12, 1),
        WeatherSlot("16:00", 29, 15, 11, 1),
        WeatherSlot("17:00", 27, 20, 10, 2),
        WeatherSlot("18:00", 26, 20, 8, 2)
    ),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val isLive: Boolean = false
)

data class UserSettings(
    val riderName: String = "Lyang",
    val selectedBikeIndex: Int = 0, // 0 = Pinarello Novice, 1 = Maruishi R700 Airforce
    val bikeName: String = "Pinarello Novice",
    val bikeSubtitle: String = "Road Bike • Xe Đạp Của Cha",
    val emergencyContactName: String = "Con trai",
    val emergencyContactPhone: String = "",
    val dailyGoalKm: Double = 10.0,
    val riderWeightKg: Int = 65,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 16,
    val reminderMinute: Int = 30,
    val reminderDays: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7), // 1=T2 .. 7=CN
    val hydrationEnabled: Boolean = true,
    val hydrationIntervalMinutes: Int = 15,
    val githubRepo: String = "luongnghia6799/LyangBike",
    val githubBranch: String = "main",
    val themeMode: String = "light",      // "light" | "dark" | "system"
    val colorPalette: String = "sunset"   // "sunset" | "ocean" | "emerald" | "violet" | "crimson"
)

data class RideState(
    val status: RideStatus = RideStatus.IDLE,
    val isDemoMode: Boolean = false,
    val routeTitle: String = "Lộ Trình Buổi Chiều",
    val startTimeMillis: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val stopSeconds: Long = 0L,
    val distanceKm: Double = 0.0,
    val currentSpeedKmh: Double = 0.0,
    val avgSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val calories: Int = 0,
    val waterSips: Int = 0,
    val hydrationAlertDue: Boolean = false,
    val nextHydrationInSeconds: Long = 900L,
    val points: List<RoutePoint> = emptyList(),
    val lastKnownLat: Double = 10.7769,
    val lastKnownLng: Double = 106.7009
)
