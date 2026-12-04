package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PomodoroPhase
import com.example.ui.components.MinimalCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.DateTimeUtils
import com.example.util.LocalStrings
import com.example.viewmodel.DailyPlusUiState
import com.example.viewmodel.PomodoroState

@Composable
fun PomodoroScreen(
    uiState: DailyPlusUiState,
    pomodoro: PomodoroState,
    nowMillis: Long,
    onSelectPhase: (PomodoroPhase) -> Unit,
    onToggleRun: () -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit,
    onLinkTask: (String?) -> Unit,
    onOpenFullscreen: () -> Unit,
    onUpdateDurations: (focus: Int, shortBreak: Int, longBreak: Int, sessionsBeforeLong: Int) -> Unit
) {
    val strings = LocalStrings.current
    val settings = uiState.settings
    val todayKey = DateTimeUtils.todayDateKey(nowMillis)

    val namazCatIds = remember(uiState.categories) {
        uiState.categories.filter { it.isNamazCategory }.map { it.id }.toSet()
    }
    val linkableTasks = remember(uiState.tasks, settings.namazEnabled, namazCatIds) {
        uiState.tasks
            .filter { settings.namazEnabled || it.categoryId !in namazCatIds }
            .sortedWith(
                compareByDescending<com.example.data.TaskEntity> { it.categoryId == "cat_study" }
                    .thenBy { it.startMinutes }
            )
    }
    val linkedTask = linkableTasks.firstOrNull { it.id == pomodoro.linkedTaskId }

    val todaySessions = remember(uiState.pomodoroSessions, todayKey) {
        uiState.pomodoroSessions.filter { it.dateKey == todayKey }
    }
    val todayMinutes = todaySessions.sumOf { it.durationMinutes }

    val animatedProgress by animateFloatAsState(
        targetValue = pomodoro.progress,
        animationSpec = tween(durationMillis = 350),
        label = "pomo_ring"
    )

    var showTaskDropdown by remember { mutableStateOf(false) }
    var showDurationDialog by remember { mutableStateOf(false) }

    if (showDurationDialog) {
        DurationSettingsDialog(
            focus = settings.pomoFocusMin,
            shortBreak = settings.pomoShortBreakMin,
            longBreak = settings.pomoLongBreakMin,
            sessionsBeforeLong = settings.pomoSessionsBeforeLong,
            onDismiss = { showDurationDialog = false },
            onSave = { f, s, l, c ->
                onUpdateDurations(f, s, l, c)
                showDurationDialog = false
            }
        )
    }

    val ringColor = when (pomodoro.phase) {
        PomodoroPhase.FOCUS -> MaterialTheme.colorScheme.primary
        PomodoroPhase.SHORT_BREAK -> MaterialTheme.colorScheme.secondary
        PomodoroPhase.LONG_BREAK -> MaterialTheme.colorScheme.tertiary
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Phase Segmented Selector
        item(key = "phase_selector") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PomodoroPhase.entries.forEach { phase ->
                        val active = pomodoro.phase == phase
                        Surface(
                            onClick = { onSelectPhase(phase) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) ringColor else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("pomo_phase_${phase.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = strings.phaseLabel(phase),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Main Circular Timer Card
        item(key = "timer_card") {
            MinimalCard(contentPadding = 22.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Top action strip inside timer card
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Cycle dots
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.cycleLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            repeat(settings.pomoSessionsBeforeLong.coerceAtMost(8)) { idx ->
                                val filled = idx < pomodoro.completedInCycle
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(if (filled) ringColor else trackColor)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { showDurationDialog = true },
                                modifier = Modifier.testTag("pomo_settings_btn")
                            ) {
                                Icon(
                                    Icons.Default.Tune,
                                    contentDescription = strings.timerSettings,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Circular Ring Canvas
                    Box(
                        modifier = Modifier
                            .size(250.dp)
                            .testTag("pomo_timer_ring"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 14.dp.toPx()
                            val pad = strokeWidth / 2f + 6.dp.toPx()
                            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                            val topLeft = Offset(pad, pad)

                            // Soft halo glow
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(ringColor.copy(alpha = 0.14f), Color.Transparent),
                                    center = center,
                                    radius = size.minDimension * 0.54f
                                )
                            )

                            // Track
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )

                            // Active progress
                            val sweep = animatedProgress * 360f
                            if (sweep > 0.5f) {
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = strings.phaseLabel(pomodoro.phase).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ringColor,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = DateTimeUtils.formatTimerMmSs(pomodoro.remainingSeconds, settings.language),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 52.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("pomo_time_text")
                            )
                            if (linkedTask != null) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = linkedTask.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Controls: Reset | Start/Pause | Skip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = onReset,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("pomo_reset_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = strings.reset)
                        }

                        Button(
                            onClick = onToggleRun,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ringColor,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 14.dp),
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("pomo_start_pause_btn")
                        ) {
                            Icon(
                                imageVector = if (pomodoro.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    pomodoro.isRunning -> strings.pause
                                    pomodoro.remainingSeconds < pomodoro.totalSeconds -> strings.resume
                                    else -> strings.start
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        FilledTonalIconButton(
                            onClick = onSkip,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("pomo_skip_btn")
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = strings.skip)
                        }
                    }

                    // Fullscreen Landscape Clock CTA
                    OutlinedButton(
                        onClick = onOpenFullscreen,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("fullscreen_clock_btn")
                    ) {
                        Icon(Icons.Default.Fullscreen, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.fullscreenClock, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Link a study/routine task
        item(key = "link_task") {
            Box {
                MinimalCard(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.large)
                        .clickable { showTaskDropdown = true }
                        .testTag("pomo_link_task_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column {
                                Text(
                                    text = strings.linkedTask,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = linkedTask?.title ?: strings.noTaskLinked,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (linkedTask != null) {
                            val linkedCount = todaySessions.count { it.taskId == linkedTask.id }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = DateTimeUtils.localizeDigits("$linkedCount×", settings.language),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                DropdownMenu(
                    expanded = showTaskDropdown,
                    onDismissRequest = { showTaskDropdown = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.noTaskLinked) },
                        onClick = {
                            onLinkTask(null)
                            showTaskDropdown = false
                        }
                    )
                    linkableTasks.forEach { t ->
                        DropdownMenuItem(
                            text = {
                                Text("${t.title} (${DateTimeUtils.formatMinutes(t.startMinutes, settings.is24Hour, settings.language)})")
                            },
                            onClick = {
                                onLinkTask(t.id)
                                showTaskDropdown = false
                            }
                        )
                    }
                }
            }
        }

        // Today's KPI row
        item(key = "today_pomo_kpis") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MinimalCard(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.sessionsToday,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = DateTimeUtils.localizeDigits(todaySessions.size.toString(), settings.language),
                        style = MaterialTheme.typography.displayMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                MinimalCard(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.focusMinutesToday,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = DateTimeUtils.localizeDigits("$todayMinutes ${strings.minutesShort}", settings.language),
                        style = MaterialTheme.typography.displayMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Recent completed sessions today
        if (todaySessions.isNotEmpty()) {
            item(key = "recent_sessions") {
                MinimalCard {
                    Text(
                        text = strings.recentSessions,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    todaySessions.take(8).forEach { sess ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = sess.taskTitle ?: strings.focus,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = DateTimeUtils.localizeDigits("${sess.durationMinutes} ${strings.minutesShort}", settings.language),
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DurationSettingsDialog(
    focus: Int,
    shortBreak: Int,
    longBreak: Int,
    sessionsBeforeLong: Int,
    onDismiss: () -> Unit,
    onSave: (Int, Int, Int, Int) -> Unit
) {
    val strings = LocalStrings.current
    var f by remember { mutableIntStateOf(focus) }
    var s by remember { mutableIntStateOf(shortBreak) }
    var l by remember { mutableIntStateOf(longBreak) }
    var c by remember { mutableIntStateOf(sessionsBeforeLong) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.timerSettings, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StepperRow(strings.focusDuration, f, 1..180) { f = it }
                StepperRow(strings.shortBreakDuration, s, 1..60) { s = it }
                StepperRow(strings.longBreakDuration, l, 1..90) { l = it }
                StepperRow(strings.sessionsBeforeLong, c, 1..12) { c = it }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(f, s, l, c) },
                modifier = Modifier.testTag("pomo_durations_save")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun StepperRow(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onChange((value - 1).coerceIn(range)) },
                enabled = value > range.first
            ) {
                Icon(Icons.Default.Remove, contentDescription = null)
            }
            Text(
                text = value.toString(),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.width(34.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            IconButton(
                onClick = { onChange((value + 1).coerceIn(range)) },
                enabled = value < range.last
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
            }
        }
    }
}
