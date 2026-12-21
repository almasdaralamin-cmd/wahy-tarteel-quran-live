package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.DailyStatEntity
import com.example.data.ReflectionEntity
import com.example.data.WirdGoalEntity
import com.example.data.toEasternArabicDigits
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.WahyThemeExtras

@Composable
fun WirdScreen(
    goals: List<WirdGoalEntity>,
    dailyStats: List<DailyStatEntity>,
    reflections: List<ReflectionEntity>,
    onUpdateGoal: (WirdGoalEntity) -> Unit,
    onStartRecitation: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingGoal by remember { mutableStateOf<WirdGoalEntity?>(null) }

    val todayStat = dailyStats.lastOrNull()
    val totalAttempts = ((todayStat?.correctFirstTry ?: 0) + (todayStat?.mistakesCount ?: 0) + (todayStat?.hintsCount ?: 0)).coerceAtLeast(1)
    val masteryPercent = (((todayStat?.correctFirstTry ?: 0).toFloat() / totalAttempts.toFloat()) * 100f).toInt().coerceIn(0, 100)

    // Consecutive streak count (days with pagesCompleted > 0 from most recent)
    val streakDays = remember(dailyStats) {
        var count = 0
        for (item in dailyStats.asReversed()) {
            if (item.pagesCompleted > 0) count++ else break
        }
        count
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mastery Gauge & Streak Hero Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "درجة الإتقان اليومي",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "تُحتسب تلقائياً من الكلمات الصحيحة من أول مرة مقابل الأخطاء والتلميحات.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.LocalFireDepartment,
                                    contentDescription = "أيام الاستمرارية",
                                    tint = WahyThemeExtras.tajweed.goldText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "استمرارية ${streakDays.toEasternArabicDigits()} أيام متتالية",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = WahyThemeExtras.tajweed.goldText
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    // Custom Canvas Circular Mastery Ring
                    val ringColor = if (masteryPercent >= 80) CorrectGreen else MaterialTheme.colorScheme.primary
                    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    Box(
                        modifier = Modifier.size(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 9.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = (masteryPercent / 100f) * 360f,
                                useCenter = false,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${masteryPercent.toEasternArabicDigits()}٪",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = ringColor
                            )
                            Text(
                                text = "إتقان",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Independent Daily Wird Goals (New Memorization & Review)
        item {
            Text(
                text = "الأوراد والأهداف اليومية",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        items(goals) { goal ->
            val progress = (goal.completedPages.toFloat() / goal.targetPages.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goal.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                goal.targetSurahRange,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { editingGoal = goal },
                            modifier = Modifier.testTag("edit_goal_${goal.goalType}")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "تعديل الهدف", tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (progress >= 1f) CorrectGreen else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "المنجز: ${goal.completedPages.toEasternArabicDigits()} من ${goal.targetPages.toEasternArabicDigits()} صفحات",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = { onUpdateGoal(goal.copy(completedPages = goal.completedPages + 1)) },
                            modifier = Modifier.testTag("increment_goal_${goal.goalType}")
                        ) {
                            Text("+ صفحة")
                        }
                    }
                }
            }
        }

        // Weekly Progress Bar Chart (Custom Compose Canvas)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("إنجاز الأسبوع (عدد الصفحات)", style = MaterialTheme.typography.titleMedium)
                    }

                    val barColor = MaterialTheme.colorScheme.primary
                    val peakColor = WahyThemeExtras.tajweed.ornamentFrame
                    val maxPages = (dailyStats.maxOfOrNull { it.pagesCompleted } ?: 4).coerceAtLeast(1)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    ) {
                        val count = dailyStats.size.coerceAtLeast(1)
                        val slotW = size.width / count
                        val barW = slotW * 0.48f
                        dailyStats.forEachIndexed { idx, stat ->
                            val ratio = stat.pagesCompleted.toFloat() / maxPages.toFloat()
                            val barH = (size.height - 16.dp.toPx()) * ratio.coerceAtLeast(0.08f)
                            val left = idx * slotW + (slotW - barW) / 2f
                            val top = size.height - barH
                            drawRoundRect(
                                color = if (idx == dailyStats.lastIndex) peakColor else barColor,
                                topLeft = Offset(left, top),
                                size = Size(barW, barH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        dailyStats.forEach { stat ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    stat.pagesCompleted.toEasternArabicDigits(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    stat.labelAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // CTA to launch Smart Recitation
        item {
            Button(
                onClick = onStartRecitation,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wird_start_recitation_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("بدء جلسة التسميع لتحديث ورد اليوم", modifier = Modifier.padding(vertical = 4.dp))
            }
        }

        // Recent Reflections Preview
        if (reflections.isNotEmpty()) {
            item {
                Text(
                    "آخر الخواطر التدبرية",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(reflections.take(3)) { ref ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "سورة ${ref.surahName} • آية ${ref.ayahNumber.toEasternArabicDigits()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = WahyThemeExtras.tajweed.goldText
                        )
                        Text(ref.noteText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }

    editingGoal?.let { goal ->
        EditWirdGoalDialog(
            goal = goal,
            onSave = { updated ->
                onUpdateGoal(updated)
                editingGoal = null
            },
            onDismiss = { editingGoal = null }
        )
    }
}

@Composable
private fun EditWirdGoalDialog(
    goal: WirdGoalEntity,
    onSave: (WirdGoalEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var targetPages by remember { mutableIntStateOf(goal.targetPages) }
    var rangeText by remember { mutableStateOf(goal.targetSurahRange) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("تعديل ${goal.title}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الهدف اليومي (صفحات):")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { if (targetPages > 1) targetPages-- }) { Text("-") }
                        Text(targetPages.toEasternArabicDigits(), style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { if (targetPages < 20) targetPages++ }) { Text("+") }
                    }
                }
                OutlinedTextField(
                    value = rangeText,
                    onValueChange = { rangeText = it },
                    label = { Text("نطاق السور أو الصفحات") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("إلغاء") }
                    Button(onClick = { onSave(goal.copy(targetPages = targetPages, targetSurahRange = rangeText)) }) {
                        Text("حفظ")
                    }
                }
            }
        }
    }
}
