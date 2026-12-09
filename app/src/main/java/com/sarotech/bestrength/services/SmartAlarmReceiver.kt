package com.sarotech.bestrength.services

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.sarotech.bestrength.R

class SmartAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        AlarmScheduler.ensureChannels(context)
        val fullIntent = Intent(context, MissionAlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val fullPi = PendingIntent.getActivity(
            context,
            9100,
            fullIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, AlarmScheduler.CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_dumbbell_notif)
            .setContentTitle("Be Strength — 5:15 AM Mission")
            .setContentText("No Snooze! Walk 25 steps or enter Kitchen Bottle PIN.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullPi, true)
            .setOngoing(true)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(9100, notif)

        try {
            context.startActivity(fullIntent)
        } catch (_: Exception) {
            // Full screen intent notification handles lockscreen launch
        }

        // Reschedule for tomorrow
        AlarmScheduler.scheduleAll(context)
    }
}
