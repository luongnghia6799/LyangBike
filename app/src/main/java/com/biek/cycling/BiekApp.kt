package com.biek.cycling

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.biek.cycling.data.PreferencesManager
import com.biek.cycling.data.RideDatabaseHelper
import com.biek.cycling.data.WeatherRepository
import com.biek.cycling.service.ReminderScheduler
import com.biek.cycling.service.RideTrackingManager
import org.maplibre.android.MapLibre

class BiekApp : Application() {

    lateinit var preferencesManager: PreferencesManager
        private set
    lateinit var rideDatabase: RideDatabaseHelper
        private set
    lateinit var weatherRepository: WeatherRepository
        private set
    lateinit var rideTrackingManager: RideTrackingManager
        private set

    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)

        createNotificationChannels()

        preferencesManager = PreferencesManager(this)
        rideDatabase = RideDatabaseHelper(this)
        weatherRepository = WeatherRepository()
        rideTrackingManager = RideTrackingManager(this, preferencesManager, rideDatabase)

        val s = preferencesManager.settings.value
        if (s.reminderEnabled) {
            ReminderScheduler.scheduleDailyReminder(this, s.reminderHour, s.reminderMinute)
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)

            val trackingChannel = NotificationChannel(
                CHANNEL_TRACKING,
                "Live Pill & Theo dõi chuyến đạp",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Hiển thị Live Pill, đồng hồ đếm trực tiếp và quãng đường trên thanh trạng thái & màn hình khóa"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDER,
                "Nhắc lịch đạp xe buổi chiều",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Thông báo hằng ngày nhắc Cha ra ngoài đạp xe buổi chiều"
            }

            val hydrationChannel = NotificationChannel(
                CHANNEL_HYDRATION,
                "Nhắc uống nước & nghỉ ngơi",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Nhắc Cha uống nước định kỳ trong lúc đạp xe"
            }

            nm.createNotificationChannels(listOf(trackingChannel, reminderChannel, hydrationChannel))
        }
    }

    companion object {
        const val CHANNEL_TRACKING = "biek_live_tracking_v3"
        const val CHANNEL_REMINDER = "biek_reminder"
        const val CHANNEL_HYDRATION = "biek_hydration"
    }
}
