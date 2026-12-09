package com.sarotech.bestrength.ui.progress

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.sarotech.bestrength.data.model.*
import com.sarotech.bestrength.ui.theme.*

@Composable
fun ProgressScreen(
    currentDayNumber: Int,
    currentDateIso: String,
    summary: GamificationSummary,
    weights: List<WeightEntry>,
    lipid: LipidRecord,
    rewards: List<RewardItem>,
    settings: AppSettings,
    openWeighInInitially: Boolean,
    onConsumeWeighInFlag: () -> Unit,
    onAddWeight: (WeightEntry) -> Unit,
    onUpdateStartWeight: (Float) -> Unit,
    onSaveLipid: (LipidRecord) -> Unit,
    onSaveReward: (RewardItem) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    var showWeighInDialog by remember { mutableStateOf(openWeighInInitially) }
    var showLipidDialog by remember { mutableStateOf(false) }
    var editingReward by remember { mutableStateOf<RewardItem?>(null) }

    LaunchedEffect(openWeighInInitially) {
        if (openWeighInInitially) {
            showWeighInDialog = true
            onConsumeWeighInFlag()
        }
    }

    val latestWeight = weights.lastOrNull()?.weightKg ?: settings.startWeightKg
    val totalDrop = settings.startWeightKg - latestWeight

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PureBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Sunday Weekly Grade Card (S / A+ / B / C)
        item {
            val gradeColor = when (summary.weeklyReport.grade) {
                "S" -> RewardPink
                "A+" -> OliveGreen
                "B" -> CalmBlue
                else -> AlertRed
            }
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, gradeColor.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, gradeColor),
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(summary.weeklyReport.grade, color = gradeColor, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("WEEKLY REPORT CARD", color = gradeColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Avg ${summary.weeklyReport.avgXp} XP • ${summary.weeklyReport.workoutsDone} Workouts • ${String.format("%.1f", summary.weeklyReport.avgWaterLiters)}L Water",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(summary.weeklyReport.note, color = TextMuted, fontSize = 11.sp)
                    }
                }
            }
        }

        // 2. Weight & Waist Trend Chart (Olive Green)
        item {
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("WEIGHT TREND (TARGET 68–70 KG)", color = OliveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${String.format("%.1f", latestWeight)} kg  (${if (totalDrop >= 0) "-" else "+"}${String.format("%.1f", kotlin.math.abs(totalDrop))} kg)",
                                color = TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = { showWeighInDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = OliveGreen, contentColor = PureBlack),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("+ LOG", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    WeightLineChart(startWeight = settings.startWeightKg, entries = weights)
                }
            }
        }

        // 3. Lipid Profile Card (Calm Blue)
        item {
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, CalmBlue.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLipidDialog = true }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("CHOLESTEROL / LIPID PROFILE", color = CalmBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("EDIT →", color = CalmBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("LDL (Target <100)", color = TextMuted, fontSize = 11.sp)
                            Text(
                                text = "${lipid.baselineLdl} → ${lipid.finalLdl?.toString() ?: "Day 90?"} mg/dL",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Total (Target <200)", color = TextMuted, fontSize = 11.sp)
                            Text(
                                text = "${lipid.baselineTotal} → ${lipid.finalTotal?.toString() ?: "Day 90?"} mg/dL",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 4. Self-Reward Vault (Muted Pink — Real-Life Lalach!)
        item {
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, RewardPink.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("SELF-REWARD VAULT (LALACH)", color = RewardPink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("${summary.totalStrictDays} Strict Days", color = OliveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    rewards.forEach { item ->
                        val unlocked = summary.totalStrictDays >= item.milestoneDay
                        Surface(
                            color = if (unlocked) PinkTint else SurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (unlocked) RewardPink else CardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingReward = item }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (unlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) RewardPink else TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Day ${item.milestoneDay} Milestone", color = if (unlocked) RewardPink else TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(item.title, color = TextPrimary, fontSize = 13.sp)
                                }
                                Text(
                                    text = if (item.claimed) "CLAIMED" else if (unlocked) "UNLOCKED" else "LOCKED",
                                    color = if (unlocked) RewardPink else TextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. 7 Unlockable Achievements Grid (Pink Accent)
        item {
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ACHIEVEMENTS (${summary.badges.count { it.unlocked }} / ${summary.badges.size})", color = RewardPink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    summary.badges.forEach { b ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = if (b.unlocked) RewardPink else CardBorder,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.title, color = if (b.unlocked) TextPrimary else TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(b.requirement, color = TextMuted, fontSize = 11.sp)
                            }
                            Text(
                                text = if (b.unlocked) "DONE" else b.progressText,
                                color = if (b.unlocked) OliveGreen else RewardPink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 6. 1-Tap Offline JSON Backup / Restore
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onExportBackup,
                    border = BorderStroke(1.dp, CalmBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Download, null, tint = CalmBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("EXPORT JSON", color = CalmBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onImportBackup,
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Upload, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("RESTORE", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showWeighInDialog) {
        var wText by remember { mutableStateOf(String.format("%.1f", latestWeight)) }
        var waistText by remember { mutableStateOf(String.format("%.1f", weights.lastOrNull()?.waistInches ?: 34.0f)) }
        var startWText by remember { mutableStateOf(String.format("%.1f", settings.startWeightKg)) }

        Dialog(onDismissRequest = { showWeighInDialog = false }) {
            Surface(color = SurfaceCard, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, OliveGreen)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("LOG WEIGHT & WAIST (DAY $currentDayNumber)", color = OliveGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = wText,
                        onValueChange = { wText = it },
                        label = { Text("Current Weight (kg)", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = waistText,
                        onValueChange = { waistText = it },
                        label = { Text("Waist (inches)", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = startWText,
                        onValueChange = { startWText = it },
                        label = { Text("Day 1 Starting Weight (kg)", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            startWText.toFloatOrNull()?.let { onUpdateStartWeight(it) }
                            val wVal = wText.toFloatOrNull() ?: latestWeight
                            val waistVal = waistText.toFloatOrNull() ?: 34.0f
                            onAddWeight(WeightEntry(currentDayNumber, currentDateIso, wVal, waistVal))
                            showWeighInDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = OliveGreen, contentColor = PureBlack),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("SAVE ENTRY", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showLipidDialog) {
        var fLdl by remember { mutableStateOf(lipid.finalLdl?.toString() ?: "") }
        var fTotal by remember { mutableStateOf(lipid.finalTotal?.toString() ?: "") }
        Dialog(onDismissRequest = { showLipidDialog = false }) {
            Surface(color = SurfaceCard, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, CalmBlue)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("DAY 90 LIPID PROFILE UPDATE", color = CalmBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = fLdl,
                        onValueChange = { fLdl = it.filter { c -> c.isDigit() } },
                        label = { Text("New LDL (mg/dL) — Target <100", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fTotal,
                        onValueChange = { fTotal = it.filter { c -> c.isDigit() } },
                        label = { Text("New Total Cholesterol — Target <200", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveLipid(lipid.copy(finalLdl = fLdl.toIntOrNull(), finalTotal = fTotal.toIntOrNull()))
                            showLipidDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CalmBlue, contentColor = PureBlack),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("SAVE LIPID DATA", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    editingReward?.let { r ->
        var titleText by remember(r) { mutableStateOf(r.title) }
        var claimed by remember(r) { mutableStateOf(r.claimed) }
        val unlocked = summary.totalStrictDays >= r.milestoneDay
        Dialog(onDismissRequest = { editingReward = null }) {
            Surface(color = SurfaceCard, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, RewardPink)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("EDIT DAY ${r.milestoneDay} REWARD", color = RewardPink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = titleText,
                        onValueChange = { titleText = it },
                        label = { Text("Your Personal Reward", color = TextMuted) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (unlocked) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = claimed, onCheckedChange = { claimed = it })
                            Text("Mark Reward Claimed", color = TextPrimary, fontSize = 13.sp)
                        }
                    }
                    Button(
                        onClick = {
                            onSaveReward(r.copy(title = titleText.ifBlank { r.title }, claimed = claimed))
                            editingReward = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RewardPink, contentColor = PureBlack),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("SAVE REWARD", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightLineChart(startWeight: Float, entries: List<WeightEntry>) {
    val points = remember(startWeight, entries) {
        val list = mutableListOf(startWeight)
        entries.forEach { list.add(it.weightKg) }
        if (list.size == 1) list.add(startWeight)
        list
    }
    val minW = (points.minOrNull() ?: 68f).coerceAtMost(68f) - 1f
    val maxW = (points.maxOrNull() ?: 80f).coerceAtLeast(startWeight) + 1f
    val range = (maxW - minW).coerceAtLeast(1f)

    Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
        val w = size.width
        val h = size.height

        // Target 70 kg dashed reference line in CalmBlue
        val targetY = h - ((70f - minW) / range) * h
        drawLine(
            color = CalmBlue.copy(alpha = 0.45f),
            start = Offset(0f, targetY),
            end = Offset(w, targetY),
            strokeWidth = 2f
        )

        val stepX = w / (points.size - 1).coerceAtLeast(1)
        val path = Path()
        points.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = h - ((value - minW) / range) * h
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = OliveGreen, radius = 5.5f, center = Offset(x, y))
        }
        drawPath(
            path = path,
            color = OliveGreen,
            style = Stroke(width = 4.5f, cap = StrokeCap.Round)
        )
    }
}
