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
                val todayIso = toIsoDayOfWeek(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
                if (todayIso in settings.reminderDays) {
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
