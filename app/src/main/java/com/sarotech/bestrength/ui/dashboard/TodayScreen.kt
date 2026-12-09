package com.sarotech.bestrength.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.sarotech.bestrength.data.model.*
import com.sarotech.bestrength.domain.GamificationEngine
import com.sarotech.bestrength.ui.components.DumbbellLogoMark
import com.sarotech.bestrength.ui.components.PocketTrainerAvatar
import com.sarotech.bestrength.ui.theme.*
import kotlinx.coroutines.delay
import java.time.LocalTime

@Composable
fun TodayScreen(
    bundle: RoadmapBundle,
    activeDayNumber: Int,
    todayLog: DailyLog,
    yesterdayLog: DailyLog?,
    summary: GamificationSummary,
    lipid: LipidRecord,
    latestWeightKg: Float,
    startWeightKg: Float,
    onUpdateLog: (DailyLog) -> Unit,
    onOpenTools: () -> Unit,
    onOpenBreathing: () -> Unit,
    onOpenWeighIn: () -> Unit
) {
    val dayInfo = bundle.days.getOrElse(activeDayNumber - 1) { bundle.days.first() }
    val activeSlot = remember(bundle) { GamificationEngine.getCurrentActiveSlot(bundle.dailySlots) }
    val trainerMessage = remember(dayInfo, todayLog, yesterdayLog) {
        GamificationEngine.getPocketTrainerLine(dayInfo, todayLog, yesterdayLog)
    }
    var showSosDialog by remember { mutableStateOf(false) }
    var showAllSlots by remember { mutableStateOf(false) }

    val currentHour = LocalTime.now().hour
    val waterMutedAfter8Pm = currentHour >= 20
    val isNightGuardWindow = currentHour >= 23 || currentHour < 5
    val dailyXp = todayLog.calculateXp()

    Box(modifier = Modifier.fillMaxSize().background(PureBlack)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Minimal Header Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DumbbellLogoMark(size = 28.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "BE STRENGTH",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Day ${dayInfo.day} / 90 • ${dayInfo.date} (${dayInfo.weekday})",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Olive Streak Pill
                        Surface(
                            color = OliveTint,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, OliveGreen.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, null, tint = OliveGreen, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("${summary.currentStrictStreak}d", color = OliveGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Pink XP Pill
                        Surface(
                            color = PinkTint,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RewardPink.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("$dailyXp XP", color = RewardPink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 2. Pocket Small Trainer + Rank & Shield Bar
            item {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PocketTrainerAvatar(rankLevel = summary.rankLevel, size = 50.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = summary.rankTitle,
                                    color = RewardPink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (summary.shieldsAvailable > 0) {
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.Rounded.Shield, null, tint = CalmBlue, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("${summary.shieldsAvailable}", color = CalmBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = trainerMessage,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            // 2:00 AM Anti-Scroll Night Guard Banner (Ultra-Dim Red)
            if (isNightGuardWindow) {
                item {
                    Surface(
                        color = PureBlack,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, NightRedDim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBreathing() }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("NIGHT GUARD • ANTI-SCROLL", color = AlertRed.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Raat me phone mat chalao — 4-7-8 breathing shuru karo", color = TextMuted, fontSize = 12.sp)
                            }
                            Text("4-7-8 →", color = AlertRed.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Sunday Empty-Stomach Weigh-In Banner
            if (dayInfo.isSundayCheckIn) {
                item {
                    Surface(
                        color = OliveTint,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, OliveGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenWeighIn() }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SUNDAY CHECK-IN", color = OliveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Khali pet weight aur waist note karo", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Text("LOG →", color = OliveGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 3. Hero "NOW" Active Time Slot Card
            item {
                val slotAccent = when (activeSlot.accent) {
                    "BLUE" -> CalmBlue
                    "RED" -> AlertRed
                    else -> OliveGreen
                }
                val isSlotDone = isSlotCompleted(todayLog, activeSlot.id)

                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, if (isSlotDone) OliveGreen else slotAccent.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "NOW • ${activeSlot.timeLabel}",
                                color = slotAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "+${activeSlot.xp} XP",
                                color = RewardPink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = activeSlot.title,
                            color = TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (activeSlot.id == "workout") dayInfo.workout.title else activeSlot.detail,
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onUpdateLog(toggleSlot(todayLog, activeSlot.id)) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSlotDone) OliveTint else OliveGreen,
                                    contentColor = if (isSlotDone) OliveGreen else PureBlack
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isSlotDone) "COMPLETED" else "MARK DONE",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }

                            if (activeSlot.id == "workout" && dayInfo.workout.timerType != "REST") {
                                OutlinedButton(
                                    onClick = onOpenTools,
                                    border = BorderStroke(1.dp, CalmBlue),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("TIMER", color = CalmBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            } else if (activeSlot.id == "detox") {
                                OutlinedButton(
                                    onClick = onOpenBreathing,
                                    border = BorderStroke(1.dp, AlertRed),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("4-7-8", color = AlertRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Smart Water Tracker (Calm Blue + 8 PM Auto-Mute)
            item {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.WaterDrop, null, tint = CalmBlue, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("WATER TARGET", color = CalmBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "${String.format("%.2f", todayLog.waterMl / 1000f)} / 3.50 L",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (todayLog.waterMl / 3500f).coerceIn(0f, 1f) },
                            color = CalmBlue,
                            trackColor = BlueTint,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (waterMutedAfter8Pm) "8 PM+ Sleep Guard: Pings muted" else "Shift 1: 1.5L by 11:30 AM",
                                color = if (waterMutedAfter8Pm) AlertRed else TextMuted,
                                fontSize = 11.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val next = (todayLog.waterMl - 250).coerceAtLeast(0)
                                        onUpdateLog(todayLog.copy(waterMl = next, shift1WaterDone = next >= 1250))
                                    },
                                    border = BorderStroke(1.dp, CardBorder),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("-250", color = TextMuted, fontSize = 11.sp)
                                }
                                Button(
                                    onClick = {
                                        val next = (todayLog.waterMl + 250).coerceAtMost(5000)
                                        onUpdateLog(todayLog.copy(waterMl = next, shift1WaterDone = next >= 1250))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CalmBlue, contentColor = PureBlack),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("+250 ml", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 5. 5 Cholesterol & Sleep Guardrails (Interactive Minimal Chips)
            item {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("5 LDL & SLEEP GUARDRAILS", color = OliveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(
            