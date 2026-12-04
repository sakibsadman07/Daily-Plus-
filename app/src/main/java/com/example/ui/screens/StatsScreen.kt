package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.ui.components.MinimalCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.DateTimeUtils
import com.example.util.DaySlot
import com.example.util.LocalStrings
import com.example.viewmodel.DailyPlusUiState

@Composable
fun StatsScreen(
    uiState: DailyPlusUiState,
    nowMillis: Long
) {
    val strings = LocalStrings.current
    val settings = uiState.settings
    val todayKey = DateTimeUtils.todayDateKey(nowMillis)
    val todayIso = DateTimeUtils.todayIsoDayOfWeek(nowMillis)

    val weekSlots = remember(settings.weekStartDay, todayKey) {
        DateTimeUtils.currentWeekSlots(settings.weekStartDay, nowMillis)
    }

    val namazCatIds = remember(uiState.categories) {
        uiState.categories.filter { it.isNamazCategory }.map { it.id }.toSet()
    }
    val visibleTaskIds = remember(uiState.tasks, settings.namazEnabled, namazCatIds) {
        uiState.tasks
            .filter { settings.namazEnabled || it.categoryId !in namazCatIds }
            .map { it.id }
            .toSet()
    }
    val todayScheduledIds = remember(uiState.tasks, todayIso, settings.namazEnabled, namazCatIds) {
        uiState.tasks
            .filter { (settings.namazEnabled || it.categoryId !in namazCatIds) && it.isScheduledForIsoDay(todayIso) }
            .map { it.id }
            .toSet()
    }

    val tasksByDay = remember(uiState.completions, weekSlots, visibleTaskIds) {
        weekSlots.map { slot ->
            uiState.completions.count { it.dateKey == slot.dateKey && it.taskId in visibleTaskIds }
        }
    }
    val focusByDay = remember(uiState.pomodoroSessions, weekSlots) {
        weekSlots.map { slot ->
            uiState.pomodoroSessions.filter { it.dateKey == slot.dateKey }.sumOf { it.durationMinutes }
        }
    }
    val prayersByDay = remember(uiState.prayerLogs, weekSlots) {
        weekSlots.map { slot ->
            uiState.prayerLogs.count { it.dateKey == slot.dateKey && it.prayed }
        }
    }

    val totalTasksWeek = tasksByDay.sum()
    val totalFocusWeek = focusByDay.sum()
    val totalPrayersWeek = prayersByDay.sum()

    val todayCompletedCount = uiState.completions.count {
        it.dateKey == todayKey && it.taskId in todayScheduledIds
    }
    val todayRate = if (todayScheduledIds.isEmpty()) 0
    else ((todayCompletedCount * 100f) / todayScheduledIds.size).toInt()

    val activeDays = weekSlots.indices.count { i ->
        tasksByDay[i] > 0 || focusByDay[i] > 0 || (settings.namazEnabled && prayersByDay[i] > 0)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("stats_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "stats_heading") {
            Text(
                text = strings.weeklyOverview,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // KPI Row 1
        item(key = "kpi_row_1") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.CheckCircle,
                    label = strings.tasksCompletedWeek,
                    value = DateTimeUtils.localizeDigits(totalTasksWeek.toString(), settings.language),
                    tint = MaterialTheme.colorScheme.primary
                )
                KpiCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Timer,
                    label = strings.focusMinutesWeek,
                    value = DateTimeUtils.localizeDigits("$totalFocusWeek", settings.language),
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        }

        // KPI Row 2
        item(key = "kpi_row_2") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.TrendingUp,
                    label = strings.completionRate,
                    value = DateTimeUtils.localizeDigits("$todayRate%", settings.language),
                    tint = MaterialTheme.colorScheme.tertiary
                )
                if (settings.namazEnabled) {
                    KpiCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Mosque,
                        label = strings.prayersWeek,
                        value = DateTimeUtils.localizeDigits("$totalPrayersWeek/35", settings.language),
                        tint = MaterialTheme.colorScheme.primary
                    )
                } else {
                    KpiCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.LocalFireDepartment,
                        label = strings.streakLabel,
                        value = DateTimeUtils.localizeDigits("$activeDays ${strings.daysUnit}", settings.language),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Chart 1: Completed Tasks
        item(key = "tasks_chart") {
            WeeklyBarChartCard(
                title = strings.dailyTasksChart,
                slots = weekSlots,
                values = tasksByDay,
                maxValueHint = maxOf(5, tasksByDay.maxOrNull() ?: 5),
                barColor = MaterialTheme.colorScheme.primary,
                language = settings.language,
                unitSuffix = "",
                emptyHint = null,
                modifier = Modifier.testTag("stats_tasks_chart")
            )
        }

        // Chart 2: Focus Minutes
        item(key = "focus_chart") {
            WeeklyBarChartCard(
                title = strings.dailyFocusChart,
                slots = weekSlots,
                values = focusByDay,
                maxValueHint = maxOf(25, focusByDay.maxOrNull() ?: 25),
                barColor = MaterialTheme.colorScheme.secondary,
                language = settings.language,
                unitSuffix = "m",
                emptyHint = if (totalFocusWeek == 0) strings.noSessionsYet else null,
                modifier = Modifier.testTag("stats_focus_chart")
            )
        }

        // Chart 3: Weekly Prayers (only when Namaz is ON)
        if (settings.namazEnabled) {
            item(key = "prayers_chart") {
                WeeklyBarChartCard(
                    title = strings.dailyPrayersChart,
                    slots = weekSlots,
                    values = prayersByDay,
                    maxValueHint = 5,
                    barColor = MaterialTheme.colorScheme.primary,
                    language = settings.language,
                    unitSuffix = "",
                    emptyHint = null,
                    modifier = Modifier.testTag("stats_prayers_chart")
                )
            }
        }
    }
}

@Composable
private fun KpiCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color
) {
    MinimalCard(modifier = modifier, contentPadding = 16.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineLarge,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun WeeklyBarChartCard(
    title: String,
    slots: List<DaySlot>,
    values: List<Int>,
    maxValueHint: Int,
    barColor: Color,
    language: AppLanguage,
    unitSuffix: String,
    emptyHint: String?,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val safeMax = maxValueHint.coerceAtLeast(1)

    MinimalCard(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
        ) {
            // Subtle dashed horizontal gridlines
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                val lines = listOf(0.2f, 0.5f, 0.8f)
                lines.forEach { frac ->
                    val y = size.height * frac
                    drawLine(
                        color = gridColor.copy(alpha = 0.6f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                slots.forEachIndexed { idx, slot ->
                    val v = values.getOrElse(idx) { 0 }
                    val fraction = (v.toFloat() / safeMax.toFloat()).coerceIn(0f, 1f)
                    val animFrac by animateFloatAsState(
                        targetValue = fraction,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 300f),
                        label = "bar_$idx"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = if (v > 0) DateTimeUtils.localizeDigits("$v$unitSuffix", language) else "",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = if (slot.isToday) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .fillMaxHeight(if (v == 0) 0.04f else maxOf(0.08f, animFrac))
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .background(
                                        when {
                                            v == 0 -> MaterialTheme.colorScheme.surfaceVariant
                                            slot.isToday -> barColor
                                            else -> barColor.copy(alpha = 0.55f)
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slots.forEach { slot ->
                Text(
                    text = slot.shortLabel(language).take(3),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (slot.isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (slot.isToday) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (emptyHint != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = emptyHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
