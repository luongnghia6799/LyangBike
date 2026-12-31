package com.biek.cycling.service

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import java.util.Locale
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.biek.cycling.BiekApp
import com.biek.cycling.R
import com.biek.cycling.data.PreferencesManager
import com.biek.cycling.data.RideDatabaseHelper
import com.biek.cycling.model.RideRecord
import com.biek.cycling.model.RideState
import com.biek.cycling.model.RideStatus
import com.biek.cycling.model.RoutePoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

class RideTrackingManager(
    private val context: Context,
    private val prefs: PreferencesManager,
    private val db: RideDatabaseHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val _state = MutableStateFlow(RideState())
    val state: StateFlow<RideState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var lastLocation: Location? = null
    private var secondsSinceLastHydration: Long = 0L
    private var lastAnnouncedKm: Int = 0
    private var demoStep: Int = 0
    private var demoLat: Double = 10.7769
    private var demoLng: Double = 106.7009

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private val edgeTtsSpeaker = EdgeTtsSpeaker(context)

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (_state.value.isDemoMode) return
            onRealLocationUpdate(location)
        }

        @Deprecated("Deprecated in Android API")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    init {
        fetchLastKnownLocation()
        initVoiceCoach()
    }

    private fun initVoiceCoach() {
        try {
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val res = tts?.setLanguage(Locale("vi", "VN"))
                    ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                    tts?.setSpeechRate(0.95f)
                }
            }
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    private fun checkAndAnnounceKmMilestone(distanceKm: Double, avgSpeedKmh: Double) {
        val currentWholeKm = distanceKm.toInt()
        if (currentWholeKm > lastAnnouncedKm) {
            lastAnnouncedKm = currentWholeKm
            playMilestoneChimeAndVoice(currentWholeKm, avgSpeedKmh)
        }
    }

    private fun playMilestoneChimeAndVoice(km: Int, avgSpeedKmh: Double) {
        // Gentle pleasant chime tone
        try {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
        } catch (_: Exception) {
        }

        val speedStr = String.format(Locale("vi", "VN"), "%.1f", avgSpeedKmh).replace('.', ',')
        val phrase = "Bạn đã đạp được $km ki lô mét, tốc độ trung bình $speedStr ki lô mét trên giờ."

        // Natural Microsoft Edge Neural TTS (vi-VN-HoaiMyNeural) with offline Android TTS fallback
        scope.launch {
            val ok = edgeTtsSpeaker.speak(phrase)
            if (!ok && ttsReady) {
                try {
                    tts?.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "km_$km")
                } catch (_: Exception) {
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchLastKnownLocation() {
        if (!hasLocationPermission()) return
        try {
            val gps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val net = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            val best = when {
                gps != null && net != null -> if (gps.time >= net.time) gps else net
                gps != null -> gps
                else -> net
            }
            if (best != null) {
                _state.update { it.copy(lastKnownLat = best.latitude, lastKnownLng = best.longitude) }
            }
        } catch (_: Exception) {
        }
    }

    fun setDemoMode(enabled: Boolean) {
        if (_state.value.status == RideStatus.IDLE) {
            _state.update { it.copy(isDemoMode = enabled) }
        }
    }

    fun startRide(title: String = "Lộ Trình Buổi Chiều") {
        if (_state.value.status != RideStatus.IDLE) return

        val settings = prefs.settings.value
        val intervalSec = settings.hydrationIntervalMinutes * 60L
        secondsSinceLastHydration = 0L
        lastAnnouncedKm = 0
        lastLocation = null
        demoStep = 0
        demoLat = _state.value.lastKnownLat
        demoLng = _state.value.lastKnownLng

        _state.update {
            it.copy(
                status = RideStatus.RIDING,
                routeTitle = title,
                startTimeMillis = System.currentTimeMillis(),
                elapsedSeconds = 0L,
                stopSeconds = 0L,
                distanceKm = 0.0,
                currentSpeedKmh = 0.0,
                avgSpeedKmh = 0.0,
                maxSpeedKmh = 0.0,
                calories = 0,
                waterSips = 0,
                hydrationAlertDue = false,
                nextHydrationInSeconds = intervalSec,
                points = listOf(RoutePoint(demoLat, demoLng))
            )
        }

        if (!_state.value.isDemoMode) {
            startLocationUpdates()
            startForegroundTrackingService()
        } else {
            // Also post system Live Timer Pill notification in Demo mode so user can test immediately!
            RideForegroundService.postLiveNotification(context, 0L, 0.0, 0.0, isPaused = false)
        }
        startTicker()
    }

    fun pauseRide() {
        if (_state.value.status != RideStatus.RIDING) return
        _state.update { it.copy(status = RideStatus.PAUSED, currentSpeedKmh = 0.0) }
        val cur = _state.value
        RideForegroundService.postLiveNotification(context, cur.elapsedSeconds, cur.distanceKm, 0.0, isPaused = true)
    }

    fun resumeRide() {
        if (_state.value.status != RideStatus.PAUSED) return
        _state.update { it.copy(status = RideStatus.RIDING) }
        val cur = _state.value
        RideForegroundService.postLiveNotification(context, cur.elapsedSeconds, cur.distanceKm, cur.currentSpeedKmh, isPaused = false)
    }

    fun acknowledgeHydration() {
        val intervalSec = prefs.settings.value.hydrationIntervalMinutes * 60L
        secondsSinceLastHydration = 0L
        _state.update {
            it.copy(
                waterSips = it.waterSips + 1,
                hydrationAlertDue = false,
                nextHydrationInSeconds = intervalSec
            )
        }
    }

    fun finishAndSaveRide(): RideRecord? {
        val current = _state.value
        if (current.status == RideStatus.IDLE) return null

        stopLocationUpdates()
        stopForegroundTrackingService()
        RideForegroundService.cancelLiveNotification(context)
        timerJob?.cancel()
        timerJob = null

        val record = if (current.elapsedSeconds >= 5L || current.distanceKm >= 0.02) {
            val saved = RideRecord(
                title = current.routeTitle,
                startTimeMillis = current.startTimeMillis,
                durationSeconds = current.elapsedSeconds,
                stopSeconds = current.stopSeconds,
                distanceKm = current.distanceKm,
                avgSpeedKmh = current.avgSpeedKmh,
                maxSpeedKmh = current.maxSpeedKmh,
                calories = current.calories,
                waterSips = current.waterSips,
                points = current.points
            )
            val id = db.insertRide(saved)
            saved.copy(id = id)
        } else {
            null
        }

        _state.update {
            RideState(
                isDemoMode = it.isDemoMode,
                lastKnownLat = it.lastKnownLat,
                lastKnownLng = it.lastKnownLng
            )
        }
        return record
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val cur = _state.value
                val settings = prefs.settings.value
                val hydrationIntervalSec = max(60L, settings.hydrationIntervalMinutes * 60L)

                if (cur.status == RideStatus.RIDING) {
                    val newElapsed = cur.elapsedSeconds + 1L
                    secondsSinceLastHydration += 1L

                    val triggerDemoHydration = cur.isDemoMode && settings.hydrationEnabled &&
                        secondsSinceLastHydration >= 45L && !cur.hydrationAlertDue
                    val triggerRealHydration = !cur.isDemoMode && settings.hydrationEnabled &&
                        secondsSinceLastHydration >= hydrationIntervalSec && !cur.hydrationAlertDue

                    if (triggerDemoHydration || triggerRealHydration) {
                        notifyHydrationReminder()
                    }

                    if (cur.isDemoMode) {
                        stepDemoSimulation(newElapsed, settings.riderWeightKg, hydrationIntervalSec, triggerDemoHydration)
                    } else {
                        val avgSpd = if (newElapsed > 0) (cur.distanceKm / (newElapsed / 3600.0)) else 0.0
                        val kcal = estimateCalories(newElapsed, cur.distanceKm, avgSpd, settings.riderWeightKg)
                        _state.update {
                            it.copy(
                                elapsedSeconds = newElapsed,
                                avgSpeedKmh = avgSpd,
                                calories = kcal,
                                hydrationAlertDue = it.hydrationAlertDue || triggerRealHydration,
                                nextHydrationInSeconds = max(0L, hydrationIntervalSec - secondsSinceLastHydration)
                            )
                        }
                    }

                    // Update system Live Pill notification every 2 seconds (chronometer ticks every second natively!)
                    if (newElapsed % 2L == 0L) {
                        val latest = _state.value
                        RideForegroundService.postLiveNotification(
                            context,
                            latest.elapsedSeconds,
                            latest.distanceKm,
                            latest.currentSpeedKmh,
                            isPaused = false
                        )
                    }
                } else if (cur.status == RideStatus.PAUSED) {
                    _state.update { it.copy(stopSeconds = it.stopSeconds + 1L) }
                }
            }
        }
    }

    private fun stepDemoSimulation(
        newElapsed: Long,
        weightKg: Int,
        hydrationIntervalSec: Long,
        triggerHydration: Boolean
    ) {
        demoStep += 1
        // Fast demo simulation: ~125m/s so 1 km milestone triggers in ~8 seconds for easy testing!
        val angle = demoStep * 0.12
        val displaySpeedKmh = 20.5 + sin(demoStep * 0.3) * 3.2
        val simulatedMetersPerSec = 125.0
        val dLat = (simulatedMetersPerSec * cos(angle)) / 111_111.0
        val dLng = (simulatedMetersPerSec * sin(angle)) / (111_111.0 * cos(Math.toRadians(demoLat)))
        demoLat += dLat
        demoLng += dLng

        val cur = _state.value
        val newDistKm = cur.distanceKm + (simulatedMetersPerSec / 1000.0)
        val newAvg = displaySpeedKmh
        val newMax = max(cur.maxSpeedKmh, displaySpeedKmh)
        val kcal = estimateCalories(newElapsed, newDistKm, newAvg, weightKg)
        val newPoint = RoutePoint(demoLat, demoLng, System.currentTimeMillis(), displaySpeedKmh)

        _state.update {
            it.copy(
                elapsedSeconds = newElapsed,
                distanceKm = newDistKm,
                currentSpeedKmh = displaySpeedKmh,
                avgSpeedKmh = newAvg,
                maxSpeedKmh = newMax,
                calories = kcal,
                hydrationAlertDue = it.hydrationAlertDue || triggerHydration,
                nextHydrationInSeconds = max(0L, (if (cur.isDemoMode) 45L else hydrationIntervalSec) - secondsSinceLastHydration),
                points = it.points + newPoint,
                lastKnownLat = demoLat,
                lastKnownLng = demoLng
            )
        }
        checkAndAnnounceKmMilestone(newDistKm, newAvg)
    }

    private fun onRealLocationUpdate(location: Location) {
        _state.update { it.copy(lastKnownLat = location.latitude, lastKnownLng = location.longitude) }
        val cur = _state.value
        if (cur.status != RideStatus.RIDING) return
        if (location.accuracy > 35f) return

        val prev = lastLocation
        var addedKm = 0.0
        if (prev != null) {
            val meters = prev.distanceTo(location)
            if (meters in 2.0f..150.0f) {
                addedKm = meters / 1000.0
            }
        }
        lastLocation = location

        val speedKmh = if (location.hasSpeed()) (location.speed * 3.6).toDouble() else 0.0
        val newDist = cur.distanceKm + addedKm
        val newMax = max(cur.maxSpeedKmh, speedKmh)
        val newAvg = if (cur.elapsedSeconds > 0) newDist / (cur.elapsedSeconds / 3600.0) else speedKmh
        val pt = RoutePoint(location.latitude, location.longitude, location.time, speedKmh)

        _state.update {
            it.copy(
                distanceKm = newDist,
                currentSpeedKmh = speedKmh,
                avgSpeedKmh = newAvg,
                maxSpeedKmh = newMax,
                points = it.points + pt
            )
        }
        checkAndAnnounceKmMilestone(newDist, newAvg)
    }

    private fun estimateCalories(
        elapsedSec: Long,
        distanceKm: Double,
        avgSpeedKmh: Double,
        weightKg: Int
    ): Int {
        // Hybrid cycling expenditure: realistic distance-based kcal (~0.42–0.56 kcal/kg/km) + MET time floor
        val met = when {
            avgSpeedKmh < 12.0 -> 4.0
            avgSpeedKmh < 16.0 -> 5.8
            avgSpeedKmh < 20.0 -> 6.8
            else -> 8.0
        }
        val kcalPerKgPerKm = when {
            avgSpeedKmh < 14.0 -> 0.42
            avgSpeedKmh < 18.0 -> 0.46
            avgSpeedKmh < 22.0 -> 0.50
            else -> 0.56
        }
        val timeKcal = met * weightKg * (elapsedSec / 3600.0)
        val distKcal = distanceKm * weightKg * kcalPerKgPerKm
        return max(timeKcal, distKcal).roundToInt()
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        if (!hasLocationPermission()) return
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    2000L,
                    3f,
                    locationListener,
                    Looper.getMainLooper()
                )
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    5000L,
                    10f,
                    locationListener,
                    Looper.getMainLooper()
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun stopLocationUpdates() {
        try {
            locationManager.removeUpdates(locationListener)
        } catch (_: Exception) {
        }
    }

    private fun startForegroundTrackingService() {
        if (!hasLocationPermission()) return
        try {
            val intent = Intent(context, RideForegroundService::class.java)
            ContextCompat.startForegroundService(context, intent)
        } catch (_: Exception) {
        }
    }

    private fun stopForegroundTrackingService() {
        try {
            context.stopService(Intent(context, RideForegroundService::class.java))
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    private fun notifyHydrationReminder() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(350, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.vibrate(VibrationEffect.createOneShot(350, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        } catch (_: Exception) {
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val notification = NotificationCompat.Builder(context, BiekApp.CHANNEL_HYDRATION)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Nhắc uống nước & nghỉ nhẹ")
            .setContentText("Cha nhớ uống vài ngụm nước và hít thở đều nhé!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_HYDRATION, notification)
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    companion object {
        private const val NOTIFICATION_ID_HYDRATION = 2002
    }
}
