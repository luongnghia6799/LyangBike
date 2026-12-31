package com.biek.cycling.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.biek.cycling.model.RideRecord
import com.biek.cycling.model.RoutePoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

class RideDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    private val _rides = MutableStateFlow<List<RideRecord>>(emptyList())
    val rides: StateFlow<List<RideRecord>> = _rides.asStateFlow()

    init {
        refreshRides()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_RIDES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                start_time INTEGER NOT NULL,
                duration_sec INTEGER NOT NULL,
                stop_sec INTEGER NOT NULL,
                distance_km REAL NOT NULL,
                avg_speed REAL NOT NULL,
                max_speed REAL NOT NULL,
                calories INTEGER NOT NULL,
                water_sips INTEGER NOT NULL,
                points_json TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_RIDES")
        onCreate(db)
    }

    fun refreshRides() {
        val list = mutableListOf<RideRecord>()
        readableDatabase.query(
            TABLE_RIDES,
            arrayOf(
                "id", "title", "start_time", "duration_sec", "stop_sec",
                "distance_km", "avg_speed", "max_speed", "calories", "water_sips", "points_json"
            ),
            null,
            null,
            null,
            null,
            "start_time DESC",
            "200"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    RideRecord(
                        id = cursor.getLong(0),
                        title = cursor.getString(1),
                        startTimeMillis = cursor.getLong(2),
                        durationSeconds = cursor.getLong(3),
                        stopSeconds = cursor.getLong(4),
                        distanceKm = cursor.getDouble(5),
                        avgSpeedKmh = cursor.getDouble(6),
                        maxSpeedKmh = cursor.getDouble(7),
                        calories = cursor.getInt(8),
                        waterSips = cursor.getInt(9),
                        // Downsample to max 16 preview points so memory & rendering stay ultra-light
                        points = decodePointsSampled(cursor.getString(10), maxPoints = 16)
                    )
                )
            }
        }
        _rides.value = list
    }

    fun getFullPointsForRide(id: Long): List<RoutePoint> {
        readableDatabase.query(
            TABLE_RIDES,
            arrayOf("points_json"),
            "id = ?",
            arrayOf(id.toString()),
            null,
            null,
            null,
            "1"
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return decodePointsSampled(cursor.getString(0), maxPoints = 200)
            }
        }
        return emptyList()
    }

    fun insertRide(ride: RideRecord): Long {
        val values = ContentValues().apply {
            put("title", ride.title)
            put("start_time", ride.startTimeMillis)
            put("duration_sec", ride.durationSeconds)
            put("stop_sec", ride.stopSeconds)
            put("distance_km", ride.distanceKm)
            put("avg_speed", ride.avgSpeedKmh)
            put("max_speed", ride.maxSpeedKmh)
            put("calories", ride.calories)
            put("water_sips", ride.waterSips)
            put("points_json", encodePoints(ride.points))
        }
        val id = writableDatabase.insert(TABLE_RIDES, null, values)
        refreshRides()
        return id
    }

    fun deleteRide(id: Long) {
        writableDatabase.delete(TABLE_RIDES, "id = ?", arrayOf(id.toString()))
        refreshRides()
    }

    private fun seedSampleRides() {
        val now = Calendar.getInstance()
        val samples = listOf(
            createSampleRide(now, daysAgo = 1, hour = 16, minute = 40, title = "Vòng Công Viên Chiều", distance = 8.6, durationSec = 1860, stopSec = 240, avgSpeed = 16.6, maxSpeed = 22.4, calories = 245, waterSips = 2, curveShift = 0.0),
            createSampleRide(now, daysAgo = 2, hour = 17, minute = 5, title = "Đường Ven Sông Mát", distance = 12.34, durationSec = 2340, stopSec = 420, avgSpeed = 19.2, maxSpeed = 25.0, calories = 340, waterSips = 3, curveShift = 0.004),
            createSampleRide(now, daysAgo = 4, hour = 16, minute = 30, title = "Dạo Phố Hoàng Hôn", distance = 6.8, durationSec = 1520, stopSec = 180, avgSpeed = 16.1, maxSpeed = 21.0, calories = 195, waterSips = 2, curveShift = -0.003)
        )
        samples.forEach { insertRide(it) }
    }

    private fun createSampleRide(
        base: Calendar,
        daysAgo: Int,
        hour: Int,
        minute: Int,
        title: String,
        distance: Double,
        durationSec: Long,
        stopSec: Long,
        avgSpeed: Double,
        maxSpeed: Double,
        calories: Int,
        waterSips: Int,
        curveShift: Double
    ): RideRecord {
        val cal = (base.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
        }
        val baseLat = 10.7769 + curveShift
        val baseLng = 106.7009 + curveShift
        val pts = (0..14).map { i ->
            val t = i / 14.0
            val lat = baseLat + t * 0.012 + kotlin.math.sin(t * Math.PI * 2.2) * 0.0028
            val lng = baseLng + t * 0.009 + kotlin.math.cos(t * Math.PI * 1.8) * 0.0022
            RoutePoint(lat, lng, cal.timeInMillis + i * 90_000L, avgSpeed)
        }
        return RideRecord(
            title = title,
            startTimeMillis = cal.timeInMillis,
            durationSeconds = durationSec,
            stopSeconds = stopSec,
            distanceKm = distance,
            avgSpeedKmh = avgSpeed,
            maxSpeedKmh = maxSpeed,
            calories = calories,
            waterSips = waterSips,
            points = pts
        )
    }

    private fun encodePoints(points: List<RoutePoint>): String {
        val arr = JSONArray()
        points.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("lat", p.lat)
                    put("lng", p.lng)
                    put("t", p.timestamp)
                    put("s", p.speedKmh)
                }
            )
        }
        return arr.toString()
    }

    private fun decodePointsSampled(json: String, maxPoints: Int): List<RoutePoint> {
        val list = mutableListOf<RoutePoint>()
        try {
            val arr = JSONArray(json)
            val total = arr.length()
            if (total == 0) return emptyList()
            val step = kotlin.math.max(1, total / maxPoints)
            var i = 0
            while (i < total) {
                val obj = arr.getJSONObject(i)
                list.add(
                    RoutePoint(
                        lat = obj.optDouble("lat", 0.0),
                        lng = obj.optDouble("lng", 0.0),
                        timestamp = obj.optLong("t", 0L),
                        speedKmh = obj.optDouble("s", 0.0)
                    )
                )
                i += step
            }
            // Always include final endpoint
            if (total > 1 && (total - 1) % step != 0) {
                val last = arr.getJSONObject(total - 1)
                list.add(
                    RoutePoint(
                        lat = last.optDouble("lat", 0.0),
                        lng = last.optDouble("lng", 0.0),
                        timestamp = last.optLong("t", 0L),
                        speedKmh = last.optDouble("s", 0.0)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    companion object {
        private const val DATABASE_NAME = "dap_chieu.db"
        private const val DATABASE_VERSION = 2
        private const val TABLE_RIDES = "rides"
    }
}
