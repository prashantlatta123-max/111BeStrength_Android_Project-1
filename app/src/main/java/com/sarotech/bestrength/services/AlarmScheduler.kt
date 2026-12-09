package com.sarotech.bestrength.services

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sarotech.bestrength.data.local.BeStrengthDbHelper
import java.util.Calendar

object AlarmScheduler {
    const val CHANNEL_ALARM = "bs_smart_alarm"
    const val CHANNEL_REMINDERS = "bs_daily_reminders"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alarmCh = NotificationChannel(
            CHANNEL_ALARM,
            "Be Strength 5:15 AM Smart Alarm",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "No-snooze morning mission alarm"
            enableVibration(true)
        }
        val remCh = NotificationChannel(
            CHANNEL_REMINDERS,
            "Be Strength Routine Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Water, 4 PM Chai Lock, 8 PM Water Slowdown & 9:25 PM Wind-Down"
        }
        nm.createNotificationChannel(alarmCh)
        nm.createNotificationChannel(remCh)
    }

    fun scheduleAll(context: Context) {
        ensureChannels(context)
        val db = BeStrengthDbHelper(context)
        val settings = db.getSettings()
        db.close()

        if (settings.alarmEnabled) {
            scheduleDailyAlarmClock(context, settings.alarmHour, settings.alarmMinute)
        } else {
            cancelSmartAlarm(context)
        }

        // Fixed Discipline Reminders (Auto-muted water after 8 PM!)
        scheduleReminder(context, 101, 5, 38, "Workout Time (5:40 AM)", "Shoes pehno — Be Strength Voice Coach ready hai!")
        if (settings.hourlyWaterPings) {
            scheduleReminder(context, 102, 8, 30, "Shift 1 Hydration", "1 glass paani piyo — 11:30 AM tak 1.5L target hai.")
            scheduleReminder(context, 103, 9, 30, "Shift 1 Hydration", "Paani check! 250ml tap karo Be Strength me.")
            scheduleReminder(context, 104, 10, 30, "Shift 1 Hydration", "Hydration streak on rakho — 1 glass paani.")
            scheduleReminder(context, 105, 11, 30, "Shift 1 Complete?", "Check karo kya 1.2–1.5L paani poora hua?")
        }
        scheduleReminder(context, 106, 13, 0, "Lunch Time (1:00 PM)", "2 multigrain roti (no ghee) + dal/soya/paneer + salad + chaas.")
        scheduleReminder(context, 107, 15, 55, "4:00 PM Chai/Coffee Lock!", "5 min me caffeine band — bhune chane ya makhane lo.")
        scheduleReminder(context, 108, 20, 0, "Dinner & Water Slowdown", "Light high-protein dinner lo. 8 PM ke baad water pings muted hain!")
        scheduleReminder(context, 109, 21, 25, "9:25 PM Digital Detox Countdown", "5 min me phone side rakho aur 10:30 PM deep sleep ke liye ready ho.")
    }

    fun scheduleDailyAlarmClock(context: Context, hour: Int, minute: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, SmartAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            9001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                val showPi = PendingIntent.getActivity(
                    context,
                    9002,
                    Intent(context, MissionAlarmActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                am.setAlarmClock(AlarmManager.AlarmClockInfo(cal.timeInMillis, showPi), pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }
    }

    fun cancelSmartAlarm(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            context,
            9001,
            Intent(context, SmartAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }

    private fun scheduleReminder(
        context: Context,
        reqCode: Int,
        hour: Int,
        minute: Int,
        title: String,
        body: String
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("req_code", reqCode)
            putExtra("title", title)
            putExtra("body", body)
            putExtra("hour", hour)
            putExtra("minute", minute)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }
    }
}
