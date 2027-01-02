package com.biek.cycling.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.biek.cycling.data.PreferencesManager
import java.util.Calendar

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = PreferencesManager(context)
        val settings = prefs.settings.value
        if (!settings.reminderEnabled) return

        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                ReminderScheduler.scheduleDailyReminder(context, settings.reminderHour, settings.reminderMinute)
            }
            ACTION_AFTERNOON_REMINDER -> {
                val now = Calendar.getInstance()
                val todayIso = toIsoDayOfWeek(now.get(Calendar.DAY_OF_WEEK))
                val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
                val targetMinutes = settings.reminderHour * 60 + settings.reminderMinute
                val withinWindow = kotlin.math.abs(nowMinutes - targetMinutes) <= 45

                val dayKey = "${now.get(Calendar.YEAR)}-${now.get(Calendar.DAY_OF_YEAR)}"
                val sp = context.getSharedPreferences("dap_chieu_prefs", Context.MODE_PRIVATE)
                val alreadyShownToday = sp.getString("last_reminder_day", "") == dayKey

                // Guard against stale overnight Doze-deferred alarms firing at the wrong hour (e.g. 08:10 for 16:00)
                if (todayIso in settings.reminderDays && withinWindow && !alreadyShownToday) {
                    sp.edit().putString("last_reminder_day", dayKey).apply()
                    ReminderScheduler.showAfternoonNotification(context, isTest = false)
                }
                ReminderScheduler.scheduleDailyReminder(context, settings.reminderHour, settings.reminderMinute)
            }
        }
    }

    private fun toIsoDayOfWeek(calDay: Int): Int = when (calDay) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 1
    }

    companion object {
        const val ACTION_AFTERNOON_REMINDER = "com.biek.cycling.ACTION_AFTERNOON_REMINDER"
    }
}
