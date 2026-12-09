package com.sarotech.bestrength.ui.tools

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sarotech.bestrength.data.model.AppSettings
import com.sarotech.bestrength.data.model.DailyLog
import com.sarotech.bestrength.data.model.RoadmapDay
import com.sarotech.bestrength.services.MissionAlarmActivity
import com.sarotech.bestrength.services.VoiceCoachManager
import com.sarotech.bestrength.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun ToolsScreen(
    dayInfo: RoadmapDay,
    todayLog: DailyLog,
    settings: AppSettings,
    startInBreathingMode: Boolean,
    onConsumeBreathingFlag: () -> Unit,
    onUpdateLog: (DailyLog) -> Unit,
    onSaveSettings: (AppSettings) -> Unit
) {
    val context = LocalContext.current
    val voiceCoach = remember { VoiceCoachManager(context) }
    DisposableEffect(Unit) {
        onDispose { voiceCoach.shutdown() }
    }

    var subTab by remember { mutableIntStateOf(if (startInBreathingMode) 1 else 0) }
    LaunchedEffect(startInBreathingMode) {
        if (startInBreathingMode) {
            subTab = 1
            onConsumeBreathingFlag()
        }
    }

    // Workout Timer State
    val w = dayInfo.workout
    var isRunning by remember { mutableStateOf(false) }
    var voiceOn by remember { mutableStateOf(settings.voiceCoachEnabled) }

    // For HIIT: phase 0=warmup, 1=run, 2=walk
    var hiitPhase by remember(dayInfo.day) { mutableIntStateOf(if (w.warmupSec > 0) 0 else 1) }
    var hiitRound by remember(dayInfo.day) { mutableIntStateOf(1) }
    var secondsLeft by remember(dayInfo.day) {
        mutableIntStateOf(
            when (w.timerType) {
                "HIIT" -> if (w.warmupSec > 0) w.warmupSec else w.runSec
                "STRENGTH" -> if (w.roundsOrPlankSec > 0) w.roundsOrPlankSec else 45
                "STEADY" -> w.durationSec.coerceAtLeast(60)
                else -> 600
            }
        )
    }
    var checkedExercises by remember(dayInfo.day) { mutableStateOf(setOf<Int>()) }

    LaunchedEffect(isRunning, secondsLeft, hiitPhase, hiitRound) {
        if (!isRunning) return@LaunchedEffect
        if (secondsLeft > 0) {
            if (voiceOn && secondsLeft == 10) {
                voiceCoach.speak("Ten seconds left! Hold strong.")
            }
            delay(1000)
            secondsLeft--
        } else {
            if (w.timerType == "HIIT") {
                val totalRounds = w.roundsOrPlankSec.coerceAtLeast(1)
                when (hiitPhase) {
                    0 -> {
                        hiitPhase = 1
                        secondsLeft = w.runSec
                        if (voiceOn) voiceCoach.speak("Round 1 sprint! Fast run start.")
                    }
                    1 -> {
                        hiitPhase = 2
                        secondsLeft = w.walkSec
                        if (voiceOn) voiceCoach.speak("Slow down and walk to recover.")
                    }
                    else -> {
                        if (hiitRound < totalRounds) {
                            hiitRound++
                            hiitPhase = 1
                            secondsLeft = w.runSec
                            if (voiceOn) voiceCoach.speak("Round $hiitRound sprint! Push your pace.")
                        } else {
                            isRunning = false
                            if (voiceOn) voiceCoach.speak("HIIT session complete! Great discipline.")
                            onUpdateLog(todayLog.copy(workoutDone = true, hiitCompleted = true))
                        }
                    }
                }
            } else {
                isRunning = false
                if (voiceOn) voiceCoach.speak("Timer complete! Great work.")
                onUpdateLog(todayLog.copy(workoutDone = true))
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PureBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Workout", 1 to "2 AM 4-7-8", 2 to "Smart Alarm").forEach { (idx, label) ->
                    val active = subTab == idx
                    val activeColor = when (idx) {
                        0 -> CalmBlue
                        1 -> AlertRed
                        else -> OliveGreen
                    }
                    Surface(
                        color = if (active) SurfaceElevated else SurfaceCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (active) activeColor else CardBorder),
                        modifier = Modifier.weight(1f).clickable { subTab = idx }
                    ) {
                        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(label, color = if (active) activeColor else TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // SUB-TAB 0: AUTO-LOADED WORKOUT TIMER + VOICE COACH
        if (subTab == 0) {
            item {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, if (secondsLeft <= 10 && isRunning) AlertRed else CalmBlue.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("DAY ${dayInfo.day} • ${w.timerType}", color = CalmBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable {
                                    voiceOn = !voiceOn
                                    onSaveSettings(settings.copy(voiceCoachEnabled = voiceOn))
                                }
                            ) {
                                Icon(
                                    imageVector = if (voiceOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = null,
                                    tint = if (voiceOn) OliveGreen else TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (voiceOn) "Voice ON" else "Muted", color = if (voiceOn) OliveGreen else TextMuted, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(w.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)

                        if (w.timerType == "HIIT") {
                            Spacer(Modifier.height(6.dp))
                            val phaseLabel = when (hiitPhase) {
                                0 -> "WARM-UP WALK"
                                1 -> "FAST RUN • Round $hiitRound / ${w.roundsOrPlankSec}"
                                else -> "RECOVERY WALK • Round $hiitRound / ${w.roundsOrPlankSec}"
                            }
                            Text(phaseLabel, color = if (hiitPhase == 1) AlertRed else CalmBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(Modifier.height(16.dp))
                        val mins = secondsLeft / 60
                        val secs = secondsLeft % 60
                        Text(
                            text = String.format("%02d:%02d", mins, secs),
                            color = if (secondsLeft <= 10 && isRunning) AlertRed else TextPrimary,
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(16.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    isRunning = !isRunning
                                    if (isRunning && voiceOn) {
                                        voiceCoach.speak("Be Strength workout started. Focus on form and breathing.")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRunning) AlertRed else CalmBlue,
                                    contentColor = PureBlack
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isRunning) "PAUSE" else "START", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    isRunning = false
                                    hiitRound = 1
                                    hiitPhase = if (w.warmupSec > 0) 0 else 1
                                    secondsLeft = when (w.timerType) {
                                        "HIIT" -> if (w.warmupSec > 0) w.warmupSec else w.runSec
                                        "STRENGTH" -> if (w.roundsOrPlankSec > 0) w.roundsOrPlankSec else 45
                                        "STEADY" -> w.durationSec.coerceAtLeast(60)
                                        else -> 600
                                    }
                                },
                                border = BorderStroke(1.dp, CardBorder),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, null, tint = TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }

                        // Quick Plank Preset Pills (30s / 45s / 60s)
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30, 45, 60).forEach { plankSec ->
                                Surface(
                                    color = SurfaceElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CardBorder),
                                    modifier = Modifier.clickable {
                                        isRunning = false
                                        secondsLeft = plankSec
                                    }
                                ) {
                                    Text(
                                        text = "Plank ${plankSec}s",
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Strength Set / Rep Checklist
            if (w.exercises.isNotEmpty()) {
                item {
                    Surface(
                        color = SurfaceCard,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("STRENGTH REP CHECKLIST", color = OliveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            w.exercises.forEachIndexed { idx, ex ->
                                val done = checkedExercises.contains(idx)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            checkedExercises = if (done) checkedExercises - idx else checkedExercises + idx
                                            if (checkedExercises.size == w.exercises.size) {
                                                onUpdateLog(todayLog.copy(workoutDone = true))
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (done) OliveGreen else TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(ex, color = if (done) OliveGreen else TextPrimary, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // SUB-TAB 1: ULTRA-DIM RED 4-7-8 DEEP SLEEP BREATHING PACER
        if (subTab == 1) {
            item {
                Breathing478Card()
            }
        }

        // SUB-TAB 2: SMART 5:15 AM NO-SNOOZE ALARM CONFIG
        if (subTab == 2) {
            item {
                var stepsInput by remember(settings) { mutableStateOf(settings.alarmMissionSteps.toString()) }
                var pinInput by remember(settings) { mutableStateOf(settings.kitchenPin) }

                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("5:15 AM NO-SNOOZE SMART ALARM", color = AlertRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Alarm tabhi band hoga jab aap bistar chhodkar steps chalein ya kitchen bottle ka 4-digit PIN daalein.",
                            color = TextMuted,
                            fontSize = 12.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Enable 5:15 AM Mission Alarm", color = TextPrimary, fontSize = 13.sp)
                            Switch(
                                checked = settings.alarmEnabled,
                                onCheckedChange = { onSaveSettings(settings.copy(alarmEnabled = it)) },
                                colors = SwitchDefaults.colors(checkedThumbColor = PureBlack, checkedTrackColor = OliveGreen)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Shift 1 Hourly Water Pings (8:30–11:30)", color = TextPrimary, fontSize = 13.sp)
                            Switch(
                                checked = settings.hourlyWaterPings,
                                onCheckedChange = { onSaveSettings(settings.copy(hourlyWaterPings = it)) },
                                colors = SwitchDefaults.colors(checkedThumbColor = PureBlack, checkedTrackColor = CalmBlue)
                            )
                        }

                        OutlinedTextField(
                            value = stepsInput,
                            onValueChange = { stepsInput = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Mission Steps to Dismiss (Default 25)", color = TextMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CalmBlue,
                                unfocusedBorderColor = CardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text("Kitchen Bottle PIN (Tape on bottle)", color = TextMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = OliveGreen,
                                unfocusedBorderColor = CardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    onSaveSettings(
                                        settings.copy(
                                            alarmMissionSteps = (stepsInput.toIntOrNull() ?: 25).coerceIn(10, 60),
                                            kitchenPin = pinInput.ifBlank { "5150" }
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = OliveGreen, contentColor = PureBlack),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("SAVE ALARM", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(Intent(context, MissionAlarmActivity::class.java))
                                },
                                border = BorderStroke(1.dp, AlertRed),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("TEST MISSION", color = AlertRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Breathing478Card() {
    var active by remember { mutableStateOf(false) }
    var phase by remember { mutableIntStateOf(0) } // 0=Inhale 4s, 1=Hold 7s, 2=Exhale 8s
    var sec by remember { mutableIntStateOf(4) }
    var cycles by remember { mutableIntStateOf(0) }

    LaunchedEffect(active, phase, sec) {
        if (!active) return@LaunchedEffect
        delay(1000)
        if (sec > 1) {
            sec--
        } else {
            when (phase) {
                0 -> { phase = 1; sec = 7 }
                1 -> { phase = 2; sec = 8 }
                else -> { phase = 0; sec = 4; cycles++ }
            }
        }
    }

    val (label, fraction) = when (phase) {
        0 -> "INHALE (4s)" to (5 - sec) / 4f
        1 -> "HOLD (7s)" to 1f
        else -> "EXHALE (8s)" to sec / 8f
    }

    Surface(
        color = PureBlack,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, NightRedDim),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("2:00 AM NIGHT GUARD • ULTRA-DIM", color = NightRedDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("4-7-8 Deep Sleep Breathing", color = AlertRed.copy(alpha = 0.8f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(22.dp))

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(170.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(color = NightRedDim.copy(alpha = 0.25f), style = Stroke(width = 8f))
                    drawCircle(
                        color = NightRedDim,
                        radius = (size.minDimension / 2f) * (0.45f + 0.45f * fraction.coerceIn(0f, 1f)),
                        style = Stroke(width = 10f, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$sec", color = AlertRed.copy(alpha = 0.85f), fontSize = 42.sp, fontWeight = FontWeight.Bold)
                    Text(label, color = NightRedDim, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Completed Cycles: $cycles  (Target: 4 cycles)", color = TextMuted, fontSize = 12.sp)
            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = {
                    active = !active
                    if (!active) {
                        phase = 0
                        sec = 4
                    }
                },
                border = BorderStroke(1.dp, NightRedDim),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (active) "STOP PACER" else "START 4-7-8 BREATHING", color = AlertRed.copy(alpha = 0.85f), fontWeight = FontWeight.Bold)
            }
        }
    }
}
