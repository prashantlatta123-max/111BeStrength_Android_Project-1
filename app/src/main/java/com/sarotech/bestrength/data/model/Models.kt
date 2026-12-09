package com.sarotech.bestrength.data.model

data class MonthInfo(
    val month: Int,
    val title: String,
    val target: String,
    val kcal: String,
    val protein: String
)

data class RoadmapMeta(
    val appName: String,
    val startDate: String,
    val totalDays: Int,
    val heightCm: Int,
    val defaultStartWeightKg: Float,
    val targetWeightMinKg: Float,
    val targetWeightMaxKg: Float,
    val lipidBaselineLdl: Int,
    val lipidTargetLdl: Int,
    val lipidBaselineTotal: Int,
    val lipidTargetTotal: Int,
    val months: List<MonthInfo>
)

data class DailySlot(
    val id: String,
    val startHour: Int,
    val startMin: Int,
    val endHour: Int,
    val endMin: Int,
    val timeLabel: String,
    val title: String,
    val detail: String,
    val xp: Int,
    val accent: String
)

data class WorkoutSpec(
    val title: String,
    val timerType: String, // STEADY, HIIT, STRENGTH, REST
    val durationSec: Int,
    val warmupSec: Int,
    val runSec: Int,
    val walkSec: Int,
    val roundsOrPlankSec: Int,
    val exercises: List<String>
)

data class MealsSpec(
    val breakfast: String,
    val lunch: String,
    val dinner: String
)

data class RoadmapDay(
    val day: Int,
    val date: String,
    val weekday: String,
    val month: Int,
    val kcalTarget: Int,
    val proteinTargetG: Int,
    val workout: WorkoutSpec,
    val meals: MealsSpec,
    val sleepRule: String,
    val isSundayCheckIn: Boolean,
    val isMilestone: Boolean
)

data class RoadmapBundle(
    val meta: RoadmapMeta,
    val dailySlots: List<DailySlot>,
    val days: List<RoadmapDay>
)

data class DailyLog(
    val dayNumber: Int,
    val wakeDone: Boolean = false,
    val workoutDone: Boolean = false,
    val breakfastDone: Boolean = false,
    val shift1WaterDone: Boolean = false,
    val lunchDone: Boolean = false,
    val chaiLockDone: Boolean = false,
    val dinnerDone: Boolean = false,
    val detoxDone: Boolean = false,
    val oilNoGheeOk: Boolean = false,
    val fiberFlaxOk: Boolean = false,
    val wholeEggs: Int = 0, // Max hard lock 1
    val eggWhites: Int = 0, // 0..8
    val waterMl: Int = 0,   // Target 3500
    val hiitCompleted: Boolean = false
) {
    fun calculateXp(): Int {
        var xp = 0
        if (wakeDone) xp += 15
        if (workoutDone) xp += 25
        if (breakfastDone) xp += 10
        if (shift1WaterDone || waterMl >= 1250) xp += 5
        if (lunchDone) xp += 10
        if (chaiLockDone) xp += 10
        if (dinnerDone) xp += 10
        if (detoxDone) xp += 15
        return xp.coerceIn(0, 100)
    }

    fun allFiveCholesterolRulesOk(): Boolean {
        val eggRule = wholeEggs <= 1 && (wholeEggs + eggWhites) >= 4
        return oilNoGheeOk && fiberFlaxOk && chaiLockDone && waterMl >= 3000 && eggRule
    }

    fun isStrictDay(): Boolean = calculateXp() >= 100 && allFiveCholesterolRulesOk()

    fun isPartialDay(): Boolean = !isStrictDay() && calculateXp() >= 75
}

data class WeightEntry(
    val dayNumber: Int,
    val date: String,
    val weightKg: Float,
    val waistInches: Float
)

data class LipidRecord(
    val baselineLdl: Int = 142,
    val baselineTotal: Int = 210,
    val finalLdl: Int? = null,
    val finalTotal: Int? = null
)

data class RewardItem(
    val milestoneDay: Int,
    val title: String,
    val claimed: Boolean = false
)

data class AppSettings(
    val startWeightKg: Float = 78.0f,
    val alarmEnabled: Boolean = true,
    val alarmHour: Int = 5,
    val alarmMinute: Int = 15,
    val alarmMissionSteps: Int = 25,
    val kitchenPin: String = "5150",
    val voiceCoachEnabled: Boolean = true,
    val hourlyWaterPings: Boolean = true,
    val nightGuardEnabled: Boolean = true
)

data class BadgeState(
    val id: String,
    val title: String,
    val requirement: String,
    val progressText: String,
    val unlocked: Boolean
)

data class WeeklyReport(
    val grade: String,
    val strictDays: Int,
    val avgXp: Int,
    val avgWaterLiters: Float,
    val workoutsDone: Int,
    val note: String
)

data class GamificationSummary(
    val currentStrictStreak: Int,
    val currentActiveStreak: Int,
    val totalStrictDays: Int,
    val totalXp: Int,
    val rankTitle: String,
    val rankLevel: Int, // 1..5 for evolving trainer visual
    val shieldsAvailable: Int,
    val badges: List<BadgeState>,
    val weeklyReport: WeeklyReport
)
