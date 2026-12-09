package com.sarotech.bestrength.ui.roadmap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.sarotech.bestrength.data.model.DailyLog
import com.sarotech.bestrength.data.model.RoadmapBundle
import com.sarotech.bestrength.data.model.RoadmapDay
import com.sarotech.bestrength.ui.theme.*

@Composable
fun RoadmapScreen(
    bundle: RoadmapBundle,
    logs: Map<Int, DailyLog>,
    currentDayNumber: Int,
    onSelectActiveDay: (Int) -> Unit
) {
    var selectedMonth by remember { mutableIntStateOf(if (currentDayNumber <= 30) 1 else if (currentDayNumber <= 60) 2 else 3) }
    var inspectedDay by remember { mutableStateOf<RoadmapDay?>(null) }

    val monthMeta = bundle.meta.months.firstOrNull { it.month == selectedMonth } ?: bundle.meta.months.first()
    val monthDays = bundle.days.filter { it.month == selectedMonth }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PureBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("90-DAY ROADMAP", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("09 Dec 2026 → 08 Mar 2027 • Zero Excuse Grid", color = TextMuted, fontSize = 12.sp)
        }

        // Month 1, 2, 3 Minimal Segmented Tabs
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "Month 1", 2 to "Month 2", 3 to "Month 3").forEach { (m, label) ->
                    val active = selectedMonth == m
                    Surface(
                        color = if (active) OliveTint else SurfaceCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (active) OliveGreen else CardBorder),
                        modifier = Modifier.weight(1f).clickable { selectedMonth = m }
                    ) {
                        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(label, color = if (active) OliveGreen else TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Month Summary Banner
        item {
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(monthMeta.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Target: ${monthMeta.target}", color = OliveGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("${monthMeta.kcal} kcal • ${monthMeta.protein}", color = RewardPink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 30-Day Color Heatmap Grid (6 columns x 5 rows)
        item {
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Legend
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        LegendDot(OliveGreen, "Strict")
                        LegendDot(CalmBlue, "Partial")
                        LegendDot(AlertRed, "Missed")
                        LegendDot(RewardPink, "Reward Day")
                    }
                    Spacer(Modifier.height(4.dp))

                    monthDays.chunked(6).forEach { rowDays ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowDays.forEach { d ->
                                val log = logs[d.day]
                                val isFuture = d.day > currentDayNumber
                                val bg = when {
                                    log != null && log.isStrictDay() -> OliveTint
                                    log != null && log.isPartialDay() -> BlueTint
                                    !isFuture && d.day < currentDayNumber -> RedTint
                                    else -> SurfaceElevated
                                }
                                val border = when {
                                    d.day == currentDayNumber -> TextPrimary
                                    log != null && log.isStrictDay() -> OliveGreen
                                    log != null && log.isPartialDay() -> CalmBlue
                                    !isFuture && d.day < currentDayNumber -> AlertRed.copy(alpha = 0.7f)
                                    else -> CardBorder
                                }

                                Surface(
                                    color = bg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clickable { inspectedDay = d }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${d.day}",
                                            color = if (d.day == currentDayNumber) TextPrimary else TextMuted,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (d.isMilestone) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(RewardPink)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact Day Cards List for Selected Month
        items(monthDays.size) { idx ->
            val d = monthDays[idx]
            val log = logs[d.day]
            val xp = log?.calculateXp() ?: 0
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (d.day == currentDayNumber) OliveGreen else CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { inspectedDay = d }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Day ${d.day} • ${d.date} (${d.weekday})",
                            color = if (d.day == currentDayNumber) OliveGreen else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(d.workout.title, color = TextMuted, fontSize = 12.sp, maxLines = 1)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "$xp XP",
                        color = if (xp >= 100) OliveGreen else if (xp >= 75) CalmBlue else TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    inspectedDay?.let { d ->
        Dialog(onDismissRequest = { inspectedDay = null }) {
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Day ${d.day} • ${d.date} (${d.weekday})", color = OliveGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("${d.kcalTarget} kcal • ${d.proteinTargetG}g Protein", color = RewardPink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    HorizontalDivider(color = CardBorder)
                    Text("5:40 AM Workout", color = CalmBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(d.workout.title, color = TextPrimary, fontSize = 13.sp)
                    Text("3-Meal Plan", color = OliveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("• Breakfast: ${d.meals.breakfast}", color = TextMuted, fontSize = 12.sp)
                    Text("• Lunch: ${d.meals.lunch}", color = TextMuted, fontSize = 12.sp)
                    Text("• Dinner: ${d.meals.dinner}", color = TextMuted, fontSize = 12.sp)
                    Text("Sleep & Rules", color = AlertRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(d.sleepRule, color = TextMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { inspectedDay = null },
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("CLOSE", color = TextMuted, fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                onSelectActiveDay(d.day)
                                inspectedDay = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OliveGreen, contentColor = PureBlack),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("OPEN DAY", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(text, color = TextMuted, fontSize = 11.sp)
    }
}
