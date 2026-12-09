package com.sarotech.bestrength.domain

import com.sarotech.bestrength.data.model.BadgeState
import com.sarotech.bestrength.data.model.DailyLog
import com.sarotech.bestrength.data.model.DailySlot
import com.sarotech.bestrength.data.model.GamificationSummary
import com.sarotech.bestrength.data.model.RoadmapDay
import com.sarotech.bestrength.data.model.WeeklyReport
import com.sarotech.bestrength.data.model.WeightEntry
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

object GamificationEngine {

    fun computeCurrentDayNumber(startDateIso: String): Int {
        return try {
            val start = LocalDate.parse(startDateIso)
            val diff = ChronoUnit.DAYS.between(start, LocalDate.now()).toInt() + 1
            diff.coerceIn(1, 90)
        } catch (_: Exception) {
            1
        }
    }

    fun getCurrentActiveSlot(slots: List<DailySlot>): DailySlot {
        val now = LocalTime.now()
        val mins = now.hour * 60 + now.minute
        return slots.firstOrNull { s ->
            val startM = s.startHour * 60 + s.startMin
            val endM = s.endHour * 60 + s.endMin
            mins in startM..endM
        } ?: if (mins < 5 * 60 + 15) slots.first() else slots.last()
    }

    fun evaluate(
        logs: Map<Int, DailyLog>,
        weights: List<WeightEntry>,
        startWeightKg: Float,
        currentDay: Int
    ): GamificationSummary {
        var totalXp = 0
        var totalStrict = 0
        var wakeCount = 0
        var chaiCount = 0
        var cholCount = 0
        var proteinCount = 0
        var detoxCount = 0
        var hiitCount = 0

        for (d in 1..90) {
            val log = logs[d] ?: continue
            totalXp += log.calculateXp()
            if (log.isStrictDay()) totalStrict++
            if (log.wakeDone) wakeCount++
            if (log.chaiLockDone) chaiCount++
            if (log.allFiveCholesterolRulesOk()) cholCount++
            if (log.breakfastDone && log.lunchDone && log.dinnerDone) proteinCount++
            if (log.detoxDone) detoxCount++
            if (log.hiitCompleted) hiitCount++
        }

        // Strict streak and active streak up to currentDay (with earned shield logic)
        var shieldsEarned = (totalStrict / 7).coerceAtMost(2)
        var strictStreak = 0
        for (d in currentDay downTo 1) {
            val log = logs[d]
            if (log != null && log.isStrictDay()) {
                strictStreak++
            } else if (d == currentDay) {
                // Today still in progress, check yesterday onward
                continue
            } else {
                break
            }
        }

        var activeStreak = 0
        var shieldsRemaining = shieldsEarned
        for (d in currentDay downTo 1) {
            val log = logs[d]
            if (log != null && (log.isStrictDay() || log.isPartialDay())) {
                activeStreak++
            } else if (d == currentDay) {
                continue
            } else if (shieldsRemaining > 0 && d < currentDay) {
                shieldsRemaining--
                activeStreak++
            } else {
                break
            }
        }

        val (rankLevel, rankTitle) = when {
            totalXp >= 7500 -> 5 to "Be Strength Legend"
            totalXp >= 5000 -> 4 to "Discipline Monk"
            totalXp >= 2800 -> 3 to "Fat Burner"
            totalXp >= 1000 -> 2 to "Iron Runner"
            else -> 1 to "Day 1 Starter"
        }

        val latestWeight = weights.lastOrNull()?.weightKg ?: startWeightKg
        val weightDrop = (startWeightKg - latestWeight).coerceAtLeast(0f)

        val badges = listOf(
            BadgeState("wake7", "5:15 AM Club", "7 din bina snooze morning wake", "$wakeCount / 7", wakeCount >= 7),
            BadgeState("chai14", "Chai-Free Warrior", "14 din 4 PM ke baad zero chai", "$chaiCount / 14", chaiCount >= 14),
            BadgeState("ldl30", "LDL Destroyer", "30 din paancho cholesterol rules", "$cholCount / 30", cholCount >= 30),
            BadgeState("pro21", "Protein Beast", "21 din teeno high-protein meals", "$proteinCount / 21", proteinCount >= 21),
            BadgeState("monk10", "Digital Monk", "10 din 9:30 PM phone detox", "$detoxCount / 10", detoxCount >= 10),
            BadgeState("scale2", "Scale Crusher", "Minimum 2.0 kg weight loss", "${String.format("%.1f", weightDrop)} / 2.0 kg", weightDrop >= 2.0f),
            BadgeState("hiit4", "Interval King", "4 HIIT interval sessions pure", "$hiitCount / 4", hiitCount >= 4)
        )

        // Last 7 days Weekly Report Card
        val windowStart = (currentDay - 6).coerceAtLeast(1)
        var wStrict = 0
        var wXpSum = 0
        var wWaterSum = 0
        var wWorkouts = 0
        val countDays = (currentDay - windowStart + 1).coerceAtLeast(1)

        for (d in windowStart..currentDay) {
            val l = logs[d] ?: DailyLog(d)
            if (l.isStrictDay()) wStrict++
            wXpSum += l.calculateXp()
            wWaterSum += l.waterMl
            if (l.workoutDone) wWorkouts++
        }
        val avgXp = wXpSum / countDays
        val avgWater = (wWaterSum.toFloat() / countDays) / 1000f
        val (grade, note) = when {
            avgXp >= 90 && wWorkouts >= 5 -> "S" to "Elite discipline! LDL aur fat loss dono fast track par hain."
            avgXp >= 78 && wWorkouts >= 4 -> "A+" to "Solid week! Bas 9:30 PM detox aur paani lock rakho."
            avgXp >= 60 -> "B" to "Average week — agle hafte morning workout miss mat karna."
            else -> "C" to "Reset time! Aaj se 5:15 AM aur 3 meals strict follow karo."
        }

        return GamificationSummary(
            currentStrictStreak = strictStreak,
            currentActiveStreak = activeStreak,
            totalStrictDays = totalStrict,
            totalXp = totalXp,
            rankTitle = rankTitle,
            rankLevel = rankLevel,
            shieldsAvailable = shieldsRemaining,
            badges = badges,
            weeklyReport = WeeklyReport(grade, wStrict, avgXp, avgWater, wWorkouts, note)
        )
    }

    fun getPocketTrainerLine(
        dayInfo: RoadmapDay,
        todayLog: DailyLog,
        yesterdayLog: DailyLog?
    ): String {
        val hour = LocalTime.now().hour
        val min = LocalTime.now().minute
        val mins = hour * 60 + min

        if (yesterdayLog != null && !yesterdayLog.workoutDone && !todayLog.workoutDone && mins < 10 * 60) {
            return "Kal workout miss hua tha — aaj zero excuse, shoes pehno aur shuru karo!"
        }
        return when {
            mins in (5 * 60)..(5 * 60 + 34) ->
                "Good morning! 1 glass gunguna paani + 5 badam + 2 akhrot lo aur ready ho jao."
            mins in (5 * 60 + 35)..(6 * 60 + 44) ->
                if (dayInfo.workout.timerType == "REST")
                    "Aaj Rest Day hai — khali pet weight aur waist note karo!"
                else
                    "Workout time! Tools tab me Voice Coach on karke aaj ka session uda do."
            mins in (6 * 60 + 45)..(11 * 60 + 30) ->
                if (todayLog.waterMl < 1250)
                    "Shift 1 Hydration: 11:30 AM tak 1.5L paani target hai (${todayLog.waterMl}ml done)."
                else
                    "Great start! Shift 1 paani track par hai, ab lunch tak focus rakho."
            mins in (15 * 60 + 40)..(16 * 60 + 30) ->
                "4:00 PM Alert: Chai/Coffee window band! Bhune chane ya makhane lo."
            mins >= 20 * 60 && mins < 21 * 60 + 25 ->
                "8:00 PM Rule: Halka high-protein dinner lo aur ab zyada paani mat piyo."
            mins >= 21 * 60 + 25 || mins < 5 * 60 ->
                "Digital Detox! Phone side rakho. Raat me aankh khule to 4-7-8 breathing karo."
            else ->
                "Aaj ka score ${todayLog.calculateXp()}/100 XP hai — 5 cholesterol rules lock rakho!"
        }
    }
}
