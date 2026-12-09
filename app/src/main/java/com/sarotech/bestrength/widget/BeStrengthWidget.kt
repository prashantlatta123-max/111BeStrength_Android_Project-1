package com.sarotech.bestrength.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.sarotech.bestrength.MainActivity
import com.sarotech.bestrength.R
import com.sarotech.bestrength.data.local.BeStrengthDbHelper
import com.sarotech.bestrength.data.local.RoadmapLoader
import com.sarotech.bestrength.data.model.DailyLog
import com.sarotech.bestrength.domain.GamificationEngine

class BeStrengthWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, id)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, BeStrengthWidget::class.java))
            for (id in ids) {
                updateSingleWidget(context, mgr, id)
            }
        }

        private fun updateSingleWidget(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_bestrength)
            try {
                val bundle = RoadmapLoader.load(context)
                val todayNum = GamificationEngine.computeCurrentDayNumber(bundle.meta.startDate)
                val activeSlot = GamificationEngine.getCurrentActiveSlot(bundle.dailySlots)
                val db = BeStrengthDbHelper(context)
                val logs = db.getAllDailyLogs()
                val weights = db.getWeightEntries()
                val settings = db.getSettings()
                db.close()

                val todayLog = logs[todayNum] ?: DailyLog(todayNum)
                val summary = GamificationEngine.evaluate(logs, weights, settings.startWeightKg, todayNum)

                views.setTextViewText(R.id.widget_day, "Day $todayNum / 90")
                views.setTextViewText(R.id.widget_next_slot, "${activeSlot.timeLabel} • ${activeSlot.title}")
                views.setTextViewText(R.id.widget_streak, "Streak: ${summary.currentStrictStreak}d • ${todayLog.calculateXp()} XP")
                views.setTextViewText(R.id.widget_water, "Water: ${String.format("%.2f", todayLog.waterMl / 1000f)} / 3.5L")
            } catch (_: Exception) { }

            val openPi = PendingIntent.getActivity(
                context,
                701,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)
            mgr.updateAppWidget(widgetId, views)
        }
    }
}
