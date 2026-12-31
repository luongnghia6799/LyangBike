package com.biek.cycling.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.biek.cycling.BiekApp
import com.biek.cycling.MainActivity
import com.biek.cycling.R
import java.util.Locale

class RideForegroundService : Service() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val elapsedSec = intent?.getLongExtra(EXTRA_ELAPSED_SEC, 0L) ?: 0L
        val distanceKm = intent?.getDoubleExtra(EXTRA_DISTANCE_KM, 0.0) ?: 0.0
        val speedKmh = intent?.getDoubleExtra(EXTRA_SPEED_KMH, 0.0) ?: 0.0
        val isPaused = intent?.getBooleanExtra(EXTRA_IS_PAUSED, false) ?: false

        val notification = buildLiveRideNotification(this, elapsedSec, distanceKm, speedKmh, isPaused)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
            postLiveNotification(this, elapsedSec, distanceKm, speedKmh, isPaused)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        cancelLiveNotification(this)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "DapChieuLivePill"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_ELAPSED_SEC = "extra_elapsed_sec"
        const val EXTRA_DISTANCE_KM = "extra_distance_km"
        const val EXTRA_SPEED_KMH = "extra_speed_kmh"
        const val EXTRA_IS_PAUSED = "extra_is_paused"

        fun buildLiveRideNotification(
            context: Context,
            elapsedSec: Long,
            distanceKm: Double,
            speedKmh: Double,
            isPaused: Boolean
        ): Notification {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val statusLabel = if (isPaused) "LyangBike • Tạm dừng" else "LyangBike • Đang đạp xe"
            val metricsLine = String.format(
                Locale.US,
                "%.2f km  •  %.1f km/h",
                distanceKm,
                speedKmh
            )
            // Keep shortCriticalText <= 7 chars so Dynamic Island / Fluid Cloud / status bar chip always displays it
            val shortChipText = String.format(Locale.US, "%.1fkm", distanceKm)
            val chronometerBase = System.currentTimeMillis() - elapsedSec * 1000L

            // Android 16 (API 36+): Official Promoted Ongoing / Live Updates API (ProgressStyle + NO setColorized!)
            if (Build.VERSION.SDK_INT >= 36) {
                val kmProgress = (((distanceKm % 1.0) * 100.0).toInt()).coerceIn(
                    if (elapsedSec > 0L) 5 else 0,
                    100
                )
                val progressStyle = Notification.ProgressStyle()
                    .setStyledByProgress(true)
                    .addProgressSegment(
                        Notification.ProgressStyle.Segment(100)
                            .setColor(0xFFF15A1C.toInt())
                    )
                    .setProgress(kmProgress)
                    .setProgressTrackerIcon(Icon.createWithResource(context, R.drawable.ic_stat_bike))

                val extras = Bundle().apply {
                    putBoolean("android.requestPromotedOngoing", true)
                }

                val builder = Notification.Builder(context, BiekApp.CHANNEL_TRACKING)
                    .setSmallIcon(R.drawable.ic_stat_bike)
                    .setContentTitle(statusLabel)
                    .setContentText(metricsLine)
                    .setShortCriticalText(shortChipText)
                    .setStyle(progressStyle)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setCategory(Notification.CATEGORY_WORKOUT)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setColor(0xFFF15A1C.toInt())
                    // IMPORTANT: Do NOT call setColorized(true) — Android 16 rejects colorized notifications from Live Updates!
                    .setContentIntent(pendingIntent)
                    .addExtras(extras)

                if (!isPaused) {
                    builder
                        .setShowWhen(true)
                        .setUsesChronometer(true)
                        .setWhen(chronometerBase)
                } else {
                    builder
                        .setShowWhen(false)
                        .setUsesChronometer(false)
                }

                val notification = builder.build()
                try {
                    val nm = context.getSystemService(NotificationManager::class.java)
                    Log.d(
                        TAG,
                        "API36 LiveUpdate: hasPromotable=${notification.hasPromotableCharacteristics()}, canPost=${nm?.canPostPromotedNotifications()}"
                    )
                } catch (_: Exception) {
                }
                return notification
            }

            // Android 8 - 15 fallback (Lockscreen Live Chronometer + Ongoing Workout Notification)
            val builder = NotificationCompat.Builder(context, BiekApp.CHANNEL_TRACKING)
                .setSmallIcon(R.drawable.ic_stat_bike)
                .setContentTitle(statusLabel)
                .setContentText(metricsLine)
                .setSubText(shortChipText)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_WORKOUT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setColor(0xFFF15A1C.toInt())
                .setContentIntent(pendingIntent)

            if (!isPaused) {
                builder
                    .setShowWhen(true)
                    .setUsesChronometer(true)
                    .setWhen(chronometerBase)
            } else {
                builder
                    .setShowWhen(false)
                    .setUsesChronometer(false)
            }

            return builder.build()
        }

        @SuppressLint("MissingPermission")
        fun postLiveNotification(
            context: Context,
            elapsedSec: Long,
            distanceKm: Double,
            speedKmh: Double,
            isPaused: Boolean
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val notification = buildLiveRideNotification(context, elapsedSec, distanceKm, speedKmh, isPaused)
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }

        fun cancelLiveNotification(context: Context) {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}
