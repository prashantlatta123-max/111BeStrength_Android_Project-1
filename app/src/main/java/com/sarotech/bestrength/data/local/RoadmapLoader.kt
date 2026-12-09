package com.sarotech.bestrength.data.local

import android.content.Context
import com.sarotech.bestrength.data.model.DailySlot
import com.sarotech.bestrength.data.model.MealsSpec
import com.sarotech.bestrength.data.model.MonthInfo
import com.sarotech.bestrength.data.model.RoadmapBundle
import com.sarotech.bestrength.data.model.RoadmapDay
import com.sarotech.bestrength.data.model.RoadmapMeta
import com.sarotech.bestrength.data.model.WorkoutSpec
import org.json.JSONObject

object RoadmapLoader {
    @Volatile
    private var cached: RoadmapBundle? = null

    fun load(context: Context): RoadmapBundle {
        cached?.let { return it }
        val raw = context.assets.open("roadmap_90.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)

        val metaObj = root.getJSONObject("meta")
        val monthsArr = metaObj.getJSONArray("months")
        val months = mutableListOf<MonthInfo>()
        for (i in 0 until monthsArr.length()) {
            val m = monthsArr.getJSONObject(i)
            months.add(
                MonthInfo(
                    month = m.getInt("month"),
                    title = m.getString("title"),
                    target = m.getString("target"),
                    kcal = m.getString("kcal"),
                    protein = m.getString("protein")
                )
            )
        }

        val meta = RoadmapMeta(
            appName = metaObj.getString("appName"),
            startDate = metaObj.getString("startDate"),
            totalDays = metaObj.getInt("totalDays"),
            heightCm = metaObj.getInt("heightCm"),
            defaultStartWeightKg = metaObj.getDouble("defaultStartWeightKg").toFloat(),
            targetWeightMinKg = metaObj.getDouble("targetWeightMinKg").toFloat(),
            targetWeightMaxKg = metaObj.getDouble("targetWeightMaxKg").toFloat(),
            lipidBaselineLdl = metaObj.getInt("lipidBaselineLdl"),
            lipidTargetLdl = metaObj.getInt("lipidTargetLdl"),
            lipidBaselineTotal = metaObj.getInt("lipidBaselineTotal"),
            lipidTargetTotal = metaObj.getInt("lipidTargetTotal"),
            months = months
        )

        val slotsArr = root.getJSONArray("dailySlots")
        val slots = mutableListOf<DailySlot>()
        for (i in 0 until slotsArr.length()) {
            val s = slotsArr.getJSONObject(i)
            slots.add(
                DailySlot(
                    id = s.getString("id"),
                    startHour = s.getInt("startHour"),
                    startMin = s.getInt("startMin"),
                    endHour = s.getInt("endHour"),
                    endMin = s.getInt("endMin"),
                    timeLabel = s.getString("timeLabel"),
                    title = s.getString("title"),
                    detail = s.getString("detail"),
                    xp = s.getInt("xp"),
                    accent = s.getString("accent")
                )
            )
        }

        val daysArr = root.getJSONArray("days")
        val days = mutableListOf<RoadmapDay>()
        for (i in 0 until daysArr.length()) {
            val d = daysArr.getJSONObject(i)
            val w = d.getJSONObject("workout")
            val exArr = w.getJSONArray("exercises")
            val exList = mutableListOf<String>()
            for (j in 0 until exArr.length()) {
                exList.add(exArr.getString(j))
            }
            val ml = d.getJSONObject("meals")
            days.add(
                RoadmapDay(
                    day = d.getInt("day"),
                    date = d.getString("date"),
                    weekday = d.getString("weekday"),
                    month = d.getInt("month"),
                    kcalTarget = d.getInt("kcalTarget"),
                    proteinTargetG = d.getInt("proteinTargetG"),
                    workout = WorkoutSpec(
                        title = w.getString("title"),
                        timerType = w.getString("timerType"),
                        durationSec = w.getInt("durationSec"),
                        warmupSec = w.getInt("warmupSec"),
                        runSec = w.getInt("runSec"),
                        walkSec = w.getInt("walkSec"),
                        roundsOrPlankSec = w.getInt("roundsOrPlankSec"),
                        exercises = exList
                    ),
                    meals = MealsSpec(
                        breakfast = ml.getString("breakfast"),
                        lunch = ml.getString("lunch"),
                        dinner = ml.getString("dinner")
                    ),
                    sleepRule = d.getString("sleepRule"),
                    isSundayCheckIn = d.getBoolean("isSundayCheckIn"),
                    isMilestone = d.getBoolean("isMilestone")
                )
            )
        }

        return RoadmapBundle(meta, slots, days).also { cached = it }
    }
}
