package com.sarotech.bestrength.services

import android.app.NotificationManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sarotech.bestrength.data.local.BeStrengthDbHelper
import com.sarotech.bestrength.data.local.RoadmapLoader
import com.sarotech.bestrength.data.model.DailyLog
import com.sarotech.bestrength.domain.GamificationEngine
import com.sarotech.bestrength.ui.theme.*
import com.sarotech.bestrength.widget.BeStrengthWidget
import kotlin.math.sqrt

class MissionAlarmActivity : ComponentActivity(), SensorEventListener {

    private var ringtone: Ringtone? = null
    private var sensorManager: SensorManager? = null
    private var stepCountState = mutableIntStateOf(0)
    private var targetSteps = 25
    private var kitchenPin = "5150"
    private var lastAccelStepTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Block back button (No Snooze!)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Must finish mission to dismiss alarm
            }
        })

        val db = BeStrengthDbHelper(this)
        val settings = db.getSettings()
        targetSteps = settings.alarmMissionSteps.coerceIn(10, 60)
        kitchenPin = settings.kitchenPin
        db.close()

        startAlarmSoundAndVibe()
        registerStepSensors()

        setContent {
            BeStrengthTheme {
                var pinInput by remember { mutableStateOf("") }
                var pinError by remember { mutableStateOf(false) }
                val steps by stepCountState

                LaunchedEffect(steps) {
                    if (steps >= targetSteps) {
                        completeMissionAndDismiss()
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PureBlack)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "NO SNOOZE • 5:15 AM MISSION",
                        color = AlertRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "BE STRENGTH",
                        color = TextPrimary,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "1 glass gunguna paani + 5 badam + 2 akhrot",
                        color = TextMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(28.dp))

                    // Mission 1: Walk 25 Steps
                    Surface(
                        color = SurfaceCard,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, CalmBlue.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("MISSION 1: WALK OUT OF BED", color = CalmBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "$steps / $targetSteps",
                                color = TextPrimary,
                                fontSize = 40.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (steps.toFloat() / targetSteps).coerceIn(0f, 1f) },
                                color = OliveGreen,
                                trackColor = CardBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Phone haath me lekar $targetSteps kadam chalo — alarm khud band hoga",
                                color = TextMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Mission 2: Kitchen Water Bottle Code
                    Surface(
                        color = SurfaceCard,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("MISSION 2: KITCHEN BOTTLE PIN", color = OliveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = {
                                    pinInput = it.take(6)
                                    pinError = false
                                },
                                label = { Text("Enter Kitchen PIN", color = TextMuted) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = OliveGreen,
                                    unfocusedBorderColor = CardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (pinError) {
                                Spacer(Modifier.height(6.dp))
                                Text("Galat PIN! Kitchen bottle par likha code daalo.", color = AlertRed, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    if (pinInput.trim() == kitchenPin.trim()) {
                                        completeMissionAndDismiss()
                                    } else {
                                        pinError = true
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = OliveGreen, contentColor = PureBlack),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("VERIFY & STOP ALARM (+15 XP)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun startAlarmSoundAndVibe() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(this, uri)?.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                play()
            }
        } catch (_: Exception) { }

        try {
            val pattern = longArrayOf(0, 500, 400, 500, 800)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.vibrate(VibrationEffect.createWaveform(pattern, 0))
            }
        } catch (_: Exception) { }
    }

    private fun stopAlarmSoundAndVibe() {
        try {
            ringtone?.stop()
        } catch (_: Exception) { }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.cancel()
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.cancel()
            }
        } catch (_: Exception) { }
    }

    private fun registerStepSensors() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val stepDetector = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
        if (stepDetector != null) {
            sensorManager?.registerListener(this, stepDetector, SensorManager.SENSOR_DELAY_UI)
        } else {
            // Accelerometer fallback so step mission works on every Android device
            val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (accel != null) {
                sensorManager?.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_STEP_DETECTOR) {
            stepCountState.intValue += 1
        } else if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val mag = sqrt(
                event.values[0] * event.values[0] +
                    event.values[1] * event.values[1] +
                    event.values[2] * event.values[2]
            )
            val now = System.currentTimeMillis()
            if (mag > 12.6f && (now - lastAccelStepTime) > 380L) {
                lastAccelStepTime = now
                stepCountState.intValue += 1
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun completeMissionAndDismiss() {
        stopAlarmSoundAndVibe()
        sensorManager?.unregisterListener(this)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(9100)

        // Automatically award +15 XP Wake-Up credit for today!
        try {
            val bundle = RoadmapLoader.load(this)
            val todayNum = GamificationEngine.computeCurrentDayNumber(bundle.meta.startDate)
            val db = BeStrengthDbHelper(this)
            val existing = db.getAllDailyLogs()[todayNum] ?: DailyLog(todayNum)
            db.saveDailyLog(existing.copy(wakeDone = true))
            db.close()
            BeStrengthWidget.refreshAll(this)
        } catch (_: Exception) { }

        finish()
    }

    override fun onDestroy() {
        stopAlarmSoundAndVibe()
        sensorManager?.unregisterListener(this)
        super.onDestroy()
    }
}
