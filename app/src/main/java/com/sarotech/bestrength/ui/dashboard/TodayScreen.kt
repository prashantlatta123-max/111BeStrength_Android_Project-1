package com.sarotech.bestrength.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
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
                                text = if (todayLog.allFiveCholesterolRulesOk()) "ALL LOCKED" else "IN PROGRESS",
                                color = if (todayLog.allFiveCholesterolRulesOk()) OliveGreen else TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        GuardrailToggleRow(
                            label = "Oil ≤ 2–3 tsp & Roti par Zero Ghee",
                            checked = todayLog.oilNoGheeOk,
                            activeColor = OliveGreen,
                            onToggle = { onUpdateLog(todayLog.copy(oilNoGheeOk = !todayLog.oilNoGheeOk)) }
                        )
                        GuardrailToggleRow(
                            label = "Soluble Fiber: Oats/Dalia + 1 tsp Flaxseed",
                            checked = todayLog.fiberFlaxOk,
                            activeColor = OliveGreen,
                            onToggle = { onUpdateLog(todayLog.copy(fiberFlaxOk = !todayLog.fiberFlaxOk)) }
                        )
                        GuardrailToggleRow(
                            label = "4:00 PM Chai / Coffee Cutoff Lock",
                            checked = todayLog.chaiLockDone,
                            activeColor = AlertRed,
                            onToggle = { onUpdateLog(todayLog.copy(chaiLockDone = !todayLog.chaiLockDone)) }
                        )

                        // Egg Stepper (Hard lock max 1 whole egg + 4–6 egg whites)
                        HorizontalDivider(color = CardBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Egg Rule (Max 1 Whole)", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text("LDL safe: 1 whole max + 4–6 whites", color = TextMuted, fontSize = 11.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                // Whole egg toggle (0 or 1 lock)
                                Surface(
                                    color = if (todayLog.wholeEggs == 1) OliveTint else SurfaceElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (todayLog.wholeEggs == 1) OliveGreen else CardBorder),
                                    modifier = Modifier.clickable {
                                        onUpdateLog(todayLog.copy(wholeEggs = if (todayLog.wholeEggs == 0) 1 else 0))
                                    }
                                ) {
                                    Text(
                                        text = "${todayLog.wholeEggs}/1 Whole",
                                        color = if (todayLog.wholeEggs == 1) OliveGreen else TextMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                                // Egg whites stepper
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onUpdateLog(todayLog.copy(eggWhites = (todayLog.eggWhites - 1).coerceAtLeast(0))) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.Remove, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                    }
                                    Text("${todayLog.eggWhites}W", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    IconButton(
                                        onClick = { onUpdateLog(todayLog.copy(eggWhites = (todayLog.eggWhites + 1).coerceAtMost(8))) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, null, tint = OliveGreen, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Today's 3-Meal Clean Plan + Protein/Kcal Target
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
                            Text("TODAY'S 3 MEALS", color = OliveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${dayInfo.kcalTarget} kcal • ${dayInfo.proteinTargetG}g Protein",
                                color = RewardPink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        MealCheckItem("Breakfast (6:45 AM)", dayInfo.meals.breakfast, todayLog.breakfastDone) {
                            onUpdateLog(todayLog.copy(breakfastDone = !todayLog.breakfastDone))
                        }
                        MealCheckItem("Lunch (1:00 PM)", dayInfo.meals.lunch, todayLog.lunchDone) {
                            onUpdateLog(todayLog.copy(lunchDone = !todayLog.lunchDone))
                        }
                        MealCheckItem("Dinner (8:00 PM)", dayInfo.meals.dinner, todayLog.dinnerDone) {
                            onUpdateLog(todayLog.copy(dinnerDone = !todayLog.dinnerDone))
                        }
                    }
                }
            }

            // 7. Full Daily Timetable Checklist (Expandable Minimal List)
            item {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAllSlots = !showAllSlots },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("FULL DAILY TIMETABLE (8 SLOTS)", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(if (showAllSlots) "HIDE" else "EXPAND", color = CalmBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        if (showAllSlots) {
                            Spacer(Modifier.height(10.dp))
                            bundle.dailySlots.forEach { slot ->
                                val done = isSlotCompleted(todayLog, slot.id)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onUpdateLog(toggleSlot(todayLog, slot.id)) }
                                        .padding(vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (done) OliveGreen else TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${slot.timeLabel} • ${slot.title}", color = if (done) TextMuted else TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text(slot.detail, color = TextMuted, fontSize = 11.sp)
                                    }
                                    Text("+${slot.xp}", color = RewardPink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Minimal Craving SOS Pill (Alert Red)
        Surface(
            color = RedTint,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, AlertRed),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 14.dp)
                .clickable { showSosDialog = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Warning, null, tint = AlertRed, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("CRAVING SOS", color = AlertRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showSosDialog) {
        CravingSosDialog(
            lipid = lipid,
            latestWeightKg = latestWeightKg,
            startWeightKg = startWeightKg,
            onDismiss = { showSosDialog = false }
        )
    }
}

@Composable
private fun GuardrailToggleRow(
    label: String,
    checked: Boolean,
    activeColor: Color,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (checked) activeColor else TextMuted,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(label, color = if (checked) TextPrimary else TextMuted, fontSize = 13.sp)
    }
}

@Composable
private fun MealCheckItem(title: String, detail: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (checked) OliveGreen else TextMuted,
            modifier = Modifier.padding(top = 2.dp).size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = if (checked) OliveGreen else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = TextMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun CravingSosDialog(
    lipid: LipidRecord,
    latestWeightKg: Float,
    startWeightKg: Float,
    onDismiss: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(180) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
    }
    val mins = secondsLeft / 60
    val secs = secondsLeft % 60

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SurfaceCard,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, AlertRed)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("CRAVING PAUSE — 3 MIN RULE", color = AlertRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = String.format("%02d:%02d", mins, secs),
                    color = TextPrimary,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Mission Yaad Rakho: LDL ${lipid.baselineLdl} → <100 mg/dL
Weight: ${String.format("%.1f", latestWeightKg)} kg (Start: ${String.format("%.1f", startWeightKg)} kg → Target 68–70 kg)",
                    color = TextMuted,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = OliveTint,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, OliveGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("INSTANT SAFE SWAPS", color = OliveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("• 1 glass paani dhire-dhire piyo", color = TextPrimary, fontSize = 12.sp)
                        Text("• 1 mutthi bhune chane ya roasted makhane", color = TextPrimary, fontSize = 12.sp)
                        Text("• 5 min walk karo — craving apne aap khatam hogi", color = TextPrimary, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = OliveGreen, contentColor = PureBlack),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("CRAVING DEFEATED — STAY STRICT", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

private fun isSlotCompleted(log: DailyLog, slotId: String): Boolean = when (slotId) {
    "wake" -> log.wakeDone
    "workout" -> log.workoutDone
    "breakfast" -> log.breakfastDone
    "shift1" -> log.shift1WaterDone || log.waterMl >= 1250
    "lunch" -> log.lunchDone
    "chai_lock" -> log.chaiLockDone
    "dinner" -> log.dinnerDone
    "detox" -> log.detoxDone
    else -> false
}

private fun toggleSlot(log: DailyLog, slotId: String): DailyLog = when (slotId) {
    "wake" -> log.copy(wakeDone = !log.wakeDone)
    "workout" -> log.copy(workoutDone = !log.workoutDone)
    "breakfast" -> log.copy(breakfastDone = !log.breakfastDone)
    "shift1" -> log.copy(shift1WaterDone = !log.shift1WaterDone)
    "lunch" -> log.copy(lunchDone = !log.lunchDone)
    "chai_lock" -> log.copy(chaiLockDone = !log.chaiLockDone)
    "dinner" -> log.copy(dinnerDone = !log.dinnerDone)
    "detox" -> log.copy(detoxDone = !log.detoxDone)
    else -> log
}
