package com.sarotech.bestrength.services

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.sarotech.bestrength.MainActivity
import com.sarotech.bestrength.R

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AlarmScheduler.ensureChannels(context)
        val reqCode = intent.getIntExtra("req_code", 200)
        val title = intent.getStringExtra("title") ?: "Be Strength"
        val body = intent.getStringExtra("body") ?: "Discipline check-in!"

        val openPi = PendingIntent.getActivity(
            context,
            reqCode,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, AlarmScheduler.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_dumbbell_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(reqCode, notif)

        // Schedule next day's reminder
        AlarmScheduler.scheduleAll(context)
    }
}
