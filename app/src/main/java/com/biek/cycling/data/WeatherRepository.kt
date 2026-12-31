package com.biek.cycling.data

import com.biek.cycling.model.AfternoonWeather
import com.biek.cycling.model.WeatherConditionLevel
import com.biek.cycling.model.WeatherSlot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

class WeatherRepository {

    private val _weather = MutableStateFlow(AfternoonWeather())
    val weather: StateFlow<AfternoonWeather> = _weather.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    suspend fun fetchAfternoonWeather(lat: Double, lng: Double) {
        _isLoading.value = true
        try {
            val result = withContext(Dispatchers.IO) {
                val urlStr = String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m&hourly=temperature_2m,precipitation_probability,weather_code,wind_speed_10m,uv_index&timezone=auto&forecast_days=1",
                    lat,
                    lng
                )
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 7000
                    readTimeout = 7000
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                parseOpenMeteo(body)
            }
            if (result != null) {
                _weather.value = result
            }
        } catch (_: Exception) {
            // Keep existing or fallback weather gracefully when offline
        } finally {
            _isLoading.value = false
        }
    }

    private fun parseOpenMeteo(jsonStr: String): AfternoonWeather? {
        val root = JSONObject(jsonStr)
        val current = root.optJSONObject("current") ?: return null
        val hourly = root.optJSONObject("hourly") ?: return null

        val currentTemp = current.optDouble("temperature_2m", 29.0).roundToInt()
        val feelsLike = current.optDouble("apparent_temperature", 30.0).roundToInt()
        val humidity = current.optInt("relative_humidity_2m", 65)
        val wind = current.optDouble("wind_speed_10m", 10.0).roundToInt()
        val currentCode = current.optInt("weather_code", 1)

        val times = hourly.optJSONArray("time")
        val temps = hourly.optJSONArray("temperature_2m")
        val rains = hourly.optJSONArray("precipitation_probability")
        val winds = hourly.optJSONArray("wind_speed_10m")
        val codes = hourly.optJSONArray("weather_code")
        val uvs = hourly.optJSONArray("uv_index")

        val afternoonHours = setOf("15:00", "16:00", "17:00", "18:00")
        val slots = mutableListOf<WeatherSlot>()
        var maxRain = 0
        var afternoonUv = 3.0

        if (times != null && temps != null && rains != null && winds != null && codes != null) {
            for (i in 0 until times.length()) {
                val timeStr = times.optString(i, "")
                val hhmm = if (timeStr.length >= 16) timeStr.substring(11, 16) else ""
                if (hhmm in afternoonHours) {
                    val r = rains.optInt(i, 0)
                    if (r > maxRain) maxRain = r
                    if (hhmm == "16:00" && uvs != null) {
                        afternoonUv = uvs.optDouble(i, 3.0)
                    }
                    slots.add(
                        WeatherSlot(
                            hourLabel = hhmm,
                            tempC = temps.optDouble(i, currentTemp.toDouble()).roundToInt(),
                            rainProbability = r,
                            windKmh = winds.optDouble(i, wind.toDouble()).roundToInt(),
                            weatherCode = codes.optInt(i, currentCode)
                        )
                    )
                }
            }
        }

        val (level, adviceTitle, adviceDetail) = evaluateCyclingAdvice(
            tempC = currentTemp,
            rainProb = maxRain,
            windKmh = wind,
            weatherCode = currentCode
        )

        return AfternoonWeather(
            locationName = "Thời tiết buổi chiều",
            currentTempC = currentTemp,
            feelsLikeC = feelsLike,
            humidity = humidity,
            windKmh = wind,
            rainProbability = maxRain,
            uvIndex = afternoonUv,
            conditionLabel = mapWmoToVietnamese(currentCode),
            adviceTitle = adviceTitle,
            adviceDetail = adviceDetail,
            conditionLevel = level,
            hourlyAfternoon = slots.ifEmpty { _weather.value.hourlyAfternoon },
            updatedAtMillis = System.currentTimeMillis(),
            isLive = true
        )
    }

    private fun evaluateCyclingAdvice(
        tempC: Int,
        rainProb: Int,
        windKmh: Int,
        weatherCode: Int
    ): Triple<WeatherConditionLevel, String, String> {
        return when {
            weatherCode >= 95 || rainProb >= 65 -> Triple(
                WeatherConditionLevel.WARNING,
                "Khả năng mưa cao",
                "Chiều nay dễ có mưa lớn hoặc giông, Cha cân nhắc nghỉ hoặc đạp gần nhà."
            )
            tempC >= 36 -> Triple(
                WeatherConditionLevel.WARNING,
                "Trời khá nắng nóng",
                "Nên đợi sau 17:00 cho dịu nắng và mang theo bình nước đầy."
            )
            rainProb >= 35 || windKmh >= 24 || tempC >= 33 -> Triple(
                WeatherConditionLevel.CAUTION,
                "Cần lưu ý nhẹ",
                "Mang theo áo mưa gọn nhẹ và uống nước đều mỗi 15 phút."
            )
            else -> Triple(
                WeatherConditionLevel.IDEAL,
                "Điều kiện tốt",
                "Trời chiều dễ chịu, gió nhẹ — rất lý tưởng để Cha đạp xe thư giãn!"
            )
        }
    }

    private fun mapWmoToVietnamese(code: Int): String = when (code) {
        0 -> "Trời quang nắng đẹp"
        1, 2 -> "Ít mây, chiều mát"
        3 -> "Nhiều mây dịu mát"
        45, 48 -> "Có sương nhẹ"
        51, 53, 55 -> "Mưa phùn nhẹ"
        61, 63, 65 -> "Có mưa rào"
        80, 81, 82 -> "Mưa rào rải rác"
        95, 96, 99 -> "Có mưa giông"
        else -> "Chiều mát mẻ"
    }
}
