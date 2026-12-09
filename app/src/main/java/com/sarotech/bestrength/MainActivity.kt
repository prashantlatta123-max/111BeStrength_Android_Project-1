package com.sarotech.bestrength

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.sarotech.bestrength.data.local.BeStrengthDbHelper
import com.sarotech.bestrength.data.local.RoadmapLoader
import com.sarotech.bestrength.data.model.DailyLog
import com.sarotech.bestrength.domain.GamificationEngine
import com.sarotech.bestrength.services.AlarmScheduler
import com.sarotech.bestrength.ui.dashboard.TodayScreen
import com.sarotech.bestrength.ui.progress.ProgressScreen
import com.sarotech.bestrength.ui.roadmap.RoadmapScreen
import com.sarotech.bestrength.ui.theme.*
import com.sarotech.bestrength.ui.tools.ToolsScreen
import com.sarotech.bestrength.widget.BeStrengthWidget

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AlarmScheduler.scheduleAll(this)

        setContent {
            BeStrengthTheme {
                BeStrengthAppRoot()
            }
        }
    }
}

@Composable
private fun BeStrengthAppRoot() {
    val context = LocalContext.current
    val bundle = remember { RoadmapLoader.load(context) }
    val db = remember { BeStrengthDbHelper(context) }
    DisposableEffect(Unit) {
        onDispose { db.close() }
    }

    val realTodayNum = remember { GamificationEngine.computeCurrentDayNumber(bundle.meta.startDate) }
    var activeDayNumber by remember { mutableIntStateOf(realTodayNum) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var openBreathingFlag by remember { mutableStateOf(false) }
    var openWeighInFlag by remember { mutableStateOf(false) }

    var logs by remember { mutableStateOf(db.getAllDailyLogs()) }
    var weights by remember { mutableStateOf(db.getWeightEntries()) }
    var rewards by remember { mutableStateOf(db.getRewards()) }
    var lipid by remember { mutableStateOf(db.getLipidRecord()) }
    var settings by remember { mutableStateOf(db.getSettings()) }

    // Request notification permission gracefully on Android 13+
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // SAF 1-Tap Backup Export & Import
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(db.exportBackupJson().toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Backup exported!", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                if (db.importBackupJson(text)) {
                    logs = db.getAllDailyLogs()
                    weights = db.getWeightEntries()
                    rewards = db.getRewards()
                    lipid = db.getLipidRecord()
                    settings = db.getSettings()
                    BeStrengthWidget.refreshAll(context)
                    Toast.makeText(context, "Backup restored!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Invalid backup file", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "Restore failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val summary = remember(logs, weights, settings.startWeightKg, realTodayNum) {
        GamificationEngine.evaluate(logs, weights, settings.startWeightKg, realTodayNum)
    }

    val activeDayInfo = bundle.days.getOrElse(activeDayNumber - 1) { bundle.days.first() }
    val activeDayLog = logs[activeDayNumber] ?: DailyLog(activeDayNumber)
    val yesterdayLog = if (activeDayNumber > 1) logs[activeDayNumber - 1] else null

    Scaffold(
        containerColor = PureBlack,
        bottomBar = {
            NavigationBar(
                containerColor = PureBlack,
                tonalElevation = 0.dp
            ) {
                val items = listOf(
                    Triple(0, Icons.Rounded.Today, "Today"),
                    Triple(1, Icons.Rounded.CalendarMonth, "90 Days"),
                    Triple(2, Icons.Rounded.Timer, "Tools"),
                    Triple(3, Icons.Rounded.Insights, "Stats")
                )
                items.forEach { (idx, icon, label) ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        alwaysShowLabel = false,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = OliveGreen,
                            unselectedIconColor = TextMuted,
                            indicatorColor = OliveTint
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PureBlack)
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> TodayScreen(
                    bundle = bundle,
                    activeDayNumber = activeDayNumber,
                    todayLog = activeDayLog,
                    yesterdayLog = yesterdayLog,
                    summary = summary,
                    lipid = lipid,
                    latestWeightKg = weights.lastOrNull()?.weightKg ?: settings.startWeightKg,
                    startWeightKg = settings.startWeightKg,
                    onUpdateLog = { updated ->
                        db.saveDailyLog(updated)
                        logs = db.getAllDailyLogs()
                        BeStrengthWidget.refreshAll(context)
                    },
                    onOpenTools = { selectedTab = 2 },
                    onOpenBreathing = {
                        openBreathingFlag = true
                        selectedTab = 2
                    },
                    onOpenWeighIn = {
                        openWeighInFlag = true
                        selectedTab = 3
                    }
                )
                1 -> RoadmapScreen(
                    bundle = bundle,
                    logs = logs,
                    currentDayNumber = realTodayNum,
                    onSelectActiveDay = { pickedDay ->
                        activeDayNumber = pickedDay
                        selectedTab = 0
                    }
                )
                2 -> ToolsScreen(
                    dayInfo = activeDayInfo,
                    todayLog = activeDayLog,
                    settings = settings,
                    startInBreathingMode = openBreathingFlag,
                    onConsumeBreathingFlag = { openBreathingFlag = false },
                    onUpdateLog = { updated ->
                        db.saveDailyLog(updated)
                        logs = db.getAllDailyLogs()
                        BeStrengthWidget.refreshAll(context)
                    },
                    onSaveSettings = { newSettings ->
                        db.saveSettings(newSettings)
                        settings = newSettings
                        AlarmScheduler.scheduleAll(context)
                        Toast.makeText(context, "Smart Alarm updated!", Toast.LENGTH_SHORT).show()
                    }
                )
                3 -> ProgressScreen(
                    currentDayNumber = realTodayNum,
                    currentDateIso = activeDayInfo.date,
                    summary = summary,
                    weights = weights,
                    lipid = lipid,
                    rewards = rewards,
                    settings = settings,
                    openWeighInInitially = openWeighInFlag,
                    onConsumeWeighInFlag = { openWeighInFlag = false },
                    onAddWeight = { entry ->
                        db.saveWeightEntry(entry)
                        weights = db.getWeightEntries()
                    },
                    onUpdateStartWeight = { newStart ->
                        val updated = settings.copy(startWeightKg = newStart)
                        db.saveSettings(updated)
                        settings = updated
                    },
                    onSaveLipid = { newLipid ->
                        db.saveLipidRecord(newLipid)
                        lipid = newLipid
                    },
                    onSaveReward = { updatedReward ->
                        db.saveReward(updatedReward)
                        rewards = db.getRewards()
                    },
                    onExportBackup = { exportLauncher.launch("be_strength_backup.json") },
                    onImportBackup = { importLauncher.launch(arrayOf("application/json")) }
                )
            }
        }
    }
}
