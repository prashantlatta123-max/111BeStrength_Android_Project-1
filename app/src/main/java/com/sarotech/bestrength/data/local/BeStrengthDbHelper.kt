package com.sarotech.bestrength.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.sarotech.bestrength.data.model.AppSettings
import com.sarotech.bestrength.data.model.DailyLog
import com.sarotech.bestrength.data.model.LipidRecord
import com.sarotech.bestrength.data.model.RewardItem
import com.sarotech.bestrength.data.model.WeightEntry
import org.json.JSONArray
import org.json.JSONObject

class BeStrengthDbHelper(context: Context) :
    SQLiteOpenHelper(context, "be_strength.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE daily_logs (
                day_number INTEGER PRIMARY KEY,
                wake_done INTEGER DEFAULT 0,
                workout_done INTEGER DEFAULT 0,
                breakfast_done INTEGER DEFAULT 0,
                shift1_water_done INTEGER DEFAULT 0,
                lunch_done INTEGER DEFAULT 0,
                chai_lock_done INTEGER DEFAULT 0,
                dinner_done INTEGER DEFAULT 0,
                detox_done INTEGER DEFAULT 0,
                oil_no_ghee_ok INTEGER DEFAULT 0,
                fiber_flax_ok INTEGER DEFAULT 0,
                whole_eggs INTEGER DEFAULT 0,
                egg_whites INTEGER DEFAULT 0,
                water_ml INTEGER DEFAULT 0,
                hiit_completed INTEGER DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE weight_logs (
                day_number INTEGER PRIMARY KEY,
                date_str TEXT NOT NULL,
                weight_kg REAL NOT NULL,
                waist_inches REAL NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE reward_vault (
                milestone_day INTEGER PRIMARY KEY,
                title TEXT NOT NULL,
                claimed INTEGER DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE kv_store (
                k TEXT PRIMARY KEY,
                v TEXT NOT NULL
            )
            """.trimIndent()
        )

        seedDefaults(db)
    }

    private fun seedDefaults(db: SQLiteDatabase) {
        val defaults = listOf(
            RewardItem(15, "Favorite Clean Treat / Movie Night", false),
            RewardItem(30, "New Running Shoes / Grip Gear", false),
            RewardItem(60, "Fitted Athletic T-Shirt", false),
            RewardItem(90, "Grand Transformation Reward + Lipid Victory", false)
        )
        defaults.forEach { item ->
            val cv = ContentValues().apply {
                put("milestone_day", item.milestoneDay)
                put("title", item.title)
                put("claimed", if (item.claimed) 1 else 0)
            }
            db.insertWithOnConflict("reward_vault", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future migrations go here
    }

    fun getAllDailyLogs(): Map<Int, DailyLog> {
        val result = mutableMapOf<Int, DailyLog>()
        readableDatabase.rawQuery("SELECT * FROM daily_logs", null).use { c ->
            while (c.moveToNext()) {
                val day = c.getInt(c.getColumnIndexOrThrow("day_number"))
                result[day] = DailyLog(
                    dayNumber = day,
                    wakeDone = c.getInt(c.getColumnIndexOrThrow("wake_done")) == 1,
                    workoutDone = c.getInt(c.getColumnIndexOrThrow("workout_done")) == 1,
                    breakfastDone = c.getInt(c.getColumnIndexOrThrow("breakfast_done")) == 1,
                    shift1WaterDone = c.getInt(c.getColumnIndexOrThrow("shift1_water_done")) == 1,
                    lunchDone = c.getInt(c.getColumnIndexOrThrow("lunch_done")) == 1,
                    chaiLockDone = c.getInt(c.getColumnIndexOrThrow("chai_lock_done")) == 1,
                    dinnerDone = c.getInt(c.getColumnIndexOrThrow("dinner_done")) == 1,
                    detoxDone = c.getInt(c.getColumnIndexOrThrow("detox_done")) == 1,
                    oilNoGheeOk = c.getInt(c.getColumnIndexOrThrow("oil_no_ghee_ok")) == 1,
                    fiberFlaxOk = c.getInt(c.getColumnIndexOrThrow("fiber_flax_ok")) == 1,
                    wholeEggs = c.getInt(c.getColumnIndexOrThrow("whole_eggs")),
                    eggWhites = c.getInt(c.getColumnIndexOrThrow("egg_whites")),
                    waterMl = c.getInt(c.getColumnIndexOrThrow("water_ml")),
                    hiitCompleted = c.getInt(c.getColumnIndexOrThrow("hiit_completed")) == 1
                )
            }
        }
        return result
    }

    fun saveDailyLog(log: DailyLog) {
        val cv = ContentValues().apply {
            put("day_number", log.dayNumber)
            put("wake_done", if (log.wakeDone) 1 else 0)
            put("workout_done", if (log.workoutDone) 1 else 0)
            put("breakfast_done", if (log.breakfastDone) 1 else 0)
            put("shift1_water_done", if (log.shift1WaterDone) 1 else 0)
            put("lunch_done", if (log.lunchDone) 1 else 0)
            put("chai_lock_done", if (log.chaiLockDone) 1 else 0)
            put("dinner_done", if (log.dinnerDone) 1 else 0)
            put("detox_done", if (log.detoxDone) 1 else 0)
            put("oil_no_ghee_ok", if (log.oilNoGheeOk) 1 else 0)
            put("fiber_flax_ok", if (log.fiberFlaxOk) 1 else 0)
            put("whole_eggs", log.wholeEggs.coerceIn(0, 1))
            put("egg_whites", log.eggWhites.coerceIn(0, 8))
            put("water_ml", log.waterMl.coerceIn(0, 6000))
            put("hiit_completed", if (log.hiitCompleted) 1 else 0)
        }
        writableDatabase.insertWithOnConflict("daily_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getWeightEntries(): List<WeightEntry> {
        val list = mutableListOf<WeightEntry>()
        readableDatabase.rawQuery("SELECT * FROM weight_logs ORDER BY day_number ASC", null).use { c ->
            while (c.moveToNext()) {
                list.add(
                    WeightEntry(
                        dayNumber = c.getInt(c.getColumnIndexOrThrow("day_number")),
                        date = c.getString(c.getColumnIndexOrThrow("date_str")),
                        weightKg = c.getFloat(c.getColumnIndexOrThrow("weight_kg")),
                        waistInches = c.getFloat(c.getColumnIndexOrThrow("waist_inches"))
                    )
                )
            }
        }
        return list
    }

    fun saveWeightEntry(entry: WeightEntry) {
        val cv = ContentValues().apply {
            put("day_number", entry.dayNumber)
            put("date_str", entry.date)
            put("weight_kg", entry.weightKg)
            put("waist_inches", entry.waistInches)
        }
        writableDatabase.insertWithOnConflict("weight_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getRewards(): List<RewardItem> {
        val list = mutableListOf<RewardItem>()
        readableDatabase.rawQuery("SELECT * FROM reward_vault ORDER BY milestone_day ASC", null).use { c ->
            while (c.moveToNext()) {
                list.add(
                    RewardItem(
                        milestoneDay = c.getInt(c.getColumnIndexOrThrow("milestone_day")),
                        title = c.getString(c.getColumnIndexOrThrow("title")),
                        claimed = c.getInt(c.getColumnIndexOrThrow("claimed")) == 1
                    )
                )
            }
        }
        return list
    }

    fun saveReward(item: RewardItem) {
        val cv = ContentValues().apply {
            put("milestone_day", item.milestoneDay)
            put("title", item.title)
            put("claimed", if (item.claimed) 1 else 0)
        }
        writableDatabase.insertWithOnConflict("reward_vault", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun getKv(key: String, defaultVal: String): String {
        readableDatabase.rawQuery("SELECT v FROM kv_store WHERE k = ?", arrayOf(key)).use { c ->
            return if (c.moveToFirst()) c.getString(0) else defaultVal
        }
    }

    private fun putKv(key: String, value: String) {
        val cv = ContentValues().apply {
            put("k", key)
            put("v", value)
        }
        writableDatabase.insertWithOnConflict("kv_store", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getSettings(): AppSettings {
        return AppSettings(
            startWeightKg = getKv("start_weight", "78.0").toFloatOrNull() ?: 78.0f,
            alarmEnabled = getKv("alarm_enabled", "1") == "1",
            alarmHour = getKv("alarm_hour", "5").toIntOrNull() ?: 5,
            alarmMinute = getKv("alarm_min", "15").toIntOrNull() ?: 15,
            alarmMissionSteps = getKv("alarm_steps", "25").toIntOrNull() ?: 25,
            kitchenPin = getKv("kitchen_pin", "5150"),
            voiceCoachEnabled = getKv("voice_coach", "1") == "1",
            hourlyWaterPings = getKv("hourly_water", "1") == "1",
            nightGuardEnabled = getKv("night_guard", "1") == "1"
        )
    }

    fun saveSettings(s: AppSettings) {
        putKv("start_weight", s.startWeightKg.toString())
        putKv("alarm_enabled", if (s.alarmEnabled) "1" else "0")
        putKv("alarm_hour", s.alarmHour.toString())
        putKv("alarm_min", s.alarmMinute.toString())
        putKv("alarm_steps", s.alarmMissionSteps.toString())
        putKv("kitchen_pin", s.kitchenPin.ifBlank { "5150" })
        putKv("voice_coach", if (s.voiceCoachEnabled) "1" else "0")
        putKv("hourly_water", if (s.hourlyWaterPings) "1" else "0")
        putKv("night_guard", if (s.nightGuardEnabled) "1" else "0")
    }

    fun getLipidRecord(): LipidRecord {
        return LipidRecord(
            baselineLdl = getKv("base_ldl", "142").toIntOrNull() ?: 142,
            baselineTotal = getKv("base_total", "210").toIntOrNull() ?: 210,
            finalLdl = getKv("final_ldl", "").toIntOrNull(),
            finalTotal = getKv("final_total", "").toIntOrNull()
        )
    }

    fun saveLipidRecord(rec: LipidRecord) {
        putKv("base_ldl", rec.baselineLdl.toString())
        putKv("base_total", rec.baselineTotal.toString())
        putKv("final_ldl", rec.finalLdl?.toString() ?: "")
        putKv("final_total", rec.finalTotal?.toString() ?: "")
    }

    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("app", "Be Strength")
        root.put("version", 1)

        val logsArr = JSONArray()
        getAllDailyLogs().values.sortedBy { it.dayNumber }.forEach { l ->
            logsArr.put(JSONObject().apply {
                put("dayNumber", l.dayNumber)
                put("wakeDone", l.wakeDone)
                put("workoutDone", l.workoutDone)
                put("breakfastDone", l.breakfastDone)
                put("shift1WaterDone", l.shift1WaterDone)
                put("lunchDone", l.lunchDone)
                put("chaiLockDone", l.chaiLockDone)
                put("dinnerDone", l.dinnerDone)
                put("detoxDone", l.detoxDone)
                put("oilNoGheeOk", l.oilNoGheeOk)
                put("fiberFlaxOk", l.fiberFlaxOk)
                put("wholeEggs", l.wholeEggs)
                put("eggWhites", l.eggWhites)
                put("waterMl", l.waterMl)
                put("hiitCompleted", l.hiitCompleted)
            })
        }
        root.put("dailyLogs", logsArr)

        val weightsArr = JSONArray()
        getWeightEntries().forEach { w ->
            weightsArr.put(JSONObject().apply {
                put("dayNumber", w.dayNumber)
                put("date", w.date)
                put("weightKg", w.weightKg.toDouble())
                put("waistInches", w.waistInches.toDouble())
            })
        }
        root.put("weightLogs", weightsArr)

        val rewardsArr = JSONArray()
        getRewards().forEach { r ->
            rewardsArr.put(JSONObject().apply {
                put("milestoneDay", r.milestoneDay)
                put("title", r.title)
                put("claimed", r.claimed)
            })
        }
        root.put("rewards", rewardsArr)

        val s = getSettings()
        root.put("settings", JSONObject().apply {
            put("startWeightKg", s.startWeightKg.toDouble())
            put("alarmEnabled", s.alarmEnabled)
            put("alarmHour", s.alarmHour)
            put("alarmMinute", s.alarmMinute)
            put("alarmMissionSteps", s.alarmMissionSteps)
            put("kitchenPin", s.kitchenPin)
            put("voiceCoachEnabled", s.voiceCoachEnabled)
            put("hourlyWaterPings", s.hourlyWaterPings)
            put("nightGuardEnabled", s.nightGuardEnabled)
        })

        val lip = getLipidRecord()
        root.put("lipid", JSONObject().apply {
            put("baselineLdl", lip.baselineLdl)
            put("baselineTotal", lip.baselineTotal)
            put("finalLdl", lip.finalLdl ?: JSONObject.NULL)
            put("finalTotal", lip.finalTotal ?: JSONObject.NULL)
        })

        return root.toString(2)
    }

    fun importBackupJson(jsonText: String): Boolean {
        return try {
            val root = JSONObject(jsonText)
            val logsArr = root.optJSONArray("dailyLogs")
            if (logsArr != null) {
                for (i in 0 until logsArr.length()) {
                    val o = logsArr.getJSONObject(i)
                    saveDailyLog(
                        DailyLog(
                            dayNumber = o.getInt("dayNumber"),
                            wakeDone = o.optBoolean("wakeDone"),
                            workoutDone = o.optBoolean("workoutDone"),
                            breakfastDone = o.optBoolean("breakfastDone"),
                            shift1WaterDone = o.optBoolean("shift1WaterDone"),
                            lunchDone = o.optBoolean("lunchDone"),
                            chaiLockDone = o.optBoolean("chaiLockDone"),
                            dinnerDone = o.optBoolean("dinnerDone"),
                            detoxDone = o.optBoolean("detoxDone"),
                            oilNoGheeOk = o.optBoolean("oilNoGheeOk"),
                            fiberFlaxOk = o.optBoolean("fiberFlaxOk"),
                            wholeEggs = o.optInt("wholeEggs", 0),
                            eggWhites = o.optInt("eggWhites", 0),
                            waterMl = o.optInt("waterMl", 0),
                            hiitCompleted = o.optBoolean("hiitCompleted")
                        )
                    )
                }
            }
            val weightsArr = root.optJSONArray("weightLogs")
            if (weightsArr != null) {
                for (i in 0 until weightsArr.length()) {
                    val o = weightsArr.getJSONObject(i)
                    saveWeightEntry(
                        WeightEntry(
                            dayNumber = o.getInt("dayNumber"),
                            date = o.getString("date"),
                            weightKg = o.getDouble("weightKg").toFloat(),
                            waistInches = o.getDouble("waistInches").toFloat()
                        )
                    )
                }
            }
            val rewardsArr = root.optJSONArray("rewards")
            if (rewardsArr != null) {
                for (i in 0 until rewardsArr.length()) {
                    val o = rewardsArr.getJSONObject(i)
                    saveReward(
                        RewardItem(
                            milestoneDay = o.getInt("milestoneDay"),
                            title = o.getString("title"),
                            claimed = o.optBoolean("claimed")
                        )
                    )
                }
            }
            root.optJSONObject("settings")?.let { o ->
                saveSettings(
                    AppSettings(
                        startWeightKg = o.optDouble("startWeightKg", 78.0).toFloat(),
                        alarmEnabled = o.optBoolean("alarmEnabled", true),
                        alarmHour = o.optInt("alarmHour", 5),
                        alarmMinute = o.optInt("alarmMinute", 15),
                        alarmMissionSteps = o.optInt("alarmMissionSteps", 25),
                        kitchenPin = o.optString("kitchenPin", "5150"),
                        voiceCoachEnabled = o.optBoolean("voiceCoachEnabled", true),
                        hourlyWaterPings = o.optBoolean("hourlyWaterPings", true),
                        nightGuardEnabled = o.optBoolean("nightGuardEnabled", true)
                    )
                )
            }
            root.optJSONObject("lipid")?.let { o ->
                saveLipidRecord(
                    LipidRecord(
                        baselineLdl = o.optInt("baselineLdl", 142),
                        baselineTotal = o.optInt("baselineTotal", 210),
                        finalLdl = if (o.isNull("finalLdl")) null else o.optInt("finalLdl"),
                        finalTotal = if (o.isNull("finalTotal")) null else o.optInt("finalTotal")
                    )
                )
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
