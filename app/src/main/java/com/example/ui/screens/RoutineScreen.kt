package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryEntity
import com.example.data.RepeatType
import com.example.data.TaskEntity
import com.example.ui.components.CategoryManagerDialog
import com.example.ui.components.MinimalCard
import com.example.ui.components.TaskEditorDialog
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.DateTimeUtils
import com.example.util.LocalStrings
import com.example.viewmodel.DailyPlusUiState

@Composable
fun RoutineScreen(
    uiState: DailyPlusUiState,
    nowMillis: Long,
    onToggleComplete: (taskId: String, completed: Boolean) -> Unit,
    onSaveTask: (id: String?, title: String, startMin: Int, endMin: Int, categoryId: String, repeatType: String, repeatDaysCsv: String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSaveCategory: (id: String?, name: String, colorHex: String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onStartPomodoroForTask: (TaskEntity) -> Unit
) {
    val strings = LocalStrings.current
    val settings = uiState.settings
    val todayKey = DateTimeUtils.todayDateKey(nowMillis)
    val todayIso = DateTimeUtils.todayIsoDayOfWeek(nowMillis)
    val nowSeconds = DateTimeUtils.secondsOfDay(nowMillis)
    val nowMinutes = nowSeconds / 60

    val categoryMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val namazCatIds = remember(uiState.categories) {
        uiState.categories.filter { it.isNamazCategory }.map { it.id }.toSet()
    }
    val visibleCategories = remember(uiState.categories, settings.namazEnabled) {
        if (settings.namazEnabled) uiState.categories else uiState.categories.filter { !it.isNamazCategory }
    }

    var filterCategoryId by remember { mutableStateOf<String?>(null) }
    if (filterCategoryId != null && visibleCategories.none { it.id == filterCategoryId }) {
        filterCategoryId = null
    }

    val todayAllTasks = remember(uiState.tasks, todayIso, settings.namazEnabled, namazCatIds) {
        uiState.tasks
            .filter { t ->
                val allowedByNamaz = settings.namazEnabled || t.categoryId !in namazCatIds
                allowedByNamaz && t.isScheduledForIsoDay(todayIso)
            }
            .sortedWith(compareBy<TaskEntity> { it.startMinutes }.thenBy { it.endMinutes })
    }

    val filteredTasks = remember(todayAllTasks, filterCategoryId) {
        if (filterCategoryId == null) todayAllTasks
        else todayAllTasks.filter { it.categoryId == filterCategoryId }
    }

    val completedIds = remember(uiState.completions, todayKey) {
        uiState.completions.filter { it.dateKey == todayKey }.map { it.taskId }.toSet()
    }

    val completedCount = todayAllTasks.count { it.id in completedIds }
    val totalCount = todayAllTasks.size
    val progressRatio = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progressRatio,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 350f),
        label = "routine_progress"
    )
    val percentText = DateTimeUtils.localizeDigits("${(progressRatio * 100).toInt()}%", settings.language)

    val currentTask = todayAllTasks.firstOrNull { t ->
        nowMinutes >= t.startMinutes && nowMinutes < t.endMinutes
    }
    val nextTask = todayAllTasks.firstOrNull { t ->
        t.startMinutes > nowMinutes
    }

    var showAddTask by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showCategoryManager by remember { mutableStateOf(false) }

    if (showAddTask || editingTask != null) {
        TaskEditorDialog(
            existing = editingTask,
            categories = visibleCategories,
            is24Hour = settings.is24Hour,
            weekStartDay = settings.weekStartDay,
            language = settings.language,
            onDismiss = {
                showAddTask = false
                editingTask = null
            },
            onSave = { title, startMin, endMin, catId, repeatType, repeatDaysCsv ->
                onSaveTask(editingTask?.id, title, startMin, endMin, catId, repeatType, repeatDaysCsv)
                showAddTask = false
                editingTask = null
            },
            onDelete = editingTask?.let { target ->
                {
                    onDeleteTask(target.id)
                    editingTask = null
                }
            }
        )
    }

    if (showCategoryManager) {
        CategoryManagerDialog(
            categories = uiState.categories,
            namazEnabled = settings.namazEnabled,
            onDismiss = { showCategoryManager = false },
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory
        )
    }

    val primaryColor = MaterialTheme.colorScheme.primary

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Progress & Next Up Card
            item(key = "hero_card") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("routine_progress_card"),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            primaryColor.copy(alpha = 0.16f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.92f, size.height * 0.12f),
                                        radius = size.width * 0.65f
                                    )
                                )
                            }
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = strings.dailyProgress,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = DateTimeUtils.localizeDigits(
                                        "$completedCount / $totalCount ${strings.completed}",
                                        settings.language
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = percentText,
                                style = MaterialTheme.typography.displayMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )

                        // Active & Next Up Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (currentTask != null) {
                                val cat = categoryMap[currentTask.categoryId]
                                val catColor = DateTimeUtils.parseColorSafe(cat?.colorHex ?: settings.accentColorHex)
                                val endsInSec = (currentTask.endMinutes * 60 - nowSeconds).coerceAtLeast(0)
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = catColor.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, catColor.copy(alpha = 0.35f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(catColor)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = strings.nowActive,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = catColor
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = currentTask.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${strings.endsIn} ${DateTimeUtils.formatCountdown(endsInSec, settings.language)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = strings.nextUp.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    if (nextTask != null) {
                                        val startsInSec = (nextTask.startMinutes * 60 - nowSeconds).coerceAtLeast(0)
                                        Text(
                                            text = nextTask.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${strings.startsIn} ${DateTimeUtils.formatCountdown(startsInSec, settings.language)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Text(
                                            text = if (totalCount > 0 && completedCount == totalCount) {
                                                strings.allDoneToday
                                            } else {
                                                strings.noUpcomingTasks
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Timeline Header + Manage Categories button
            item(key = "section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.todayTimeline,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        onClick = { showCategoryManager = true },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.testTag("manage_categories_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Category,
                                contentDescription = strings.manageCategories,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = strings.categoriesSection,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Category Filter Chips
            item(key = "category_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterCategoryId == null,
                        onClick = { filterCategoryId = null },
                        label = { Text(strings.filterAll) }
                    )
                    visibleCategories.forEach { cat ->
                        val catColor = DateTimeUtils.parseColorSafe(cat.colorHex)
                        FilterChip(
                            selected = filterCategoryId == cat.id,
                            onClick = {
                                filterCategoryId = if (filterCategoryId == cat.id) null else cat.id
                            },
                            label = { Text(cat.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(catColor)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = catColor.copy(alpha = 0.2f)
                            )
                        )
                    }
                }
            }

            if (filteredTasks.isEmpty()) {
                item(key = "empty_state") {
                    MinimalCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = strings.emptyRoutineTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = strings.emptyRoutineSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(filteredTasks, key = { _, task -> task.id }) { index, task ->
                    val cat = categoryMap[task.categoryId]
                    val isDone = task.id in completedIds
                    val isCurrent = currentTask?.id == task.id
                    val isLast = index == filteredTasks.lastIndex

                    TimelineTaskRow(
                        task = task,
                        category = cat,
                        isDone = isDone,
                        isCurrent = isCurrent,
                        isLast = isLast,
                        is24Hour = settings.is24Hour,
                        onToggleDone = { onToggleComplete(task.id, !isDone) },
                        onClickEdit = { editingTask = task },
                        onFocusTask = { onStartPomodoroForTask(task) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddTask = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_task_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = strings.addTask)
        }
    }
}

@Composable
private fun TimelineTaskRow(
    task: TaskEntity,
    category: CategoryEntity?,
    isDone: Boolean,
    isCurrent: Boolean,
    isLast: Boolean,
    is24Hour: Boolean,
    onToggleDone: () -> Unit,
    onClickEdit: () -> Unit,
    onFocusTask: () -> Unit
) {
    val strings = LocalStrings.current
    val catColor = DateTimeUtils.parseColorSafe(category?.colorHex ?: "#64748B")
    val startStr = DateTimeUtils.formatMinutes(task.startMinutes, is24Hour, strings.language)
    val endStr = DateTimeUtils.formatMinutes(task.endMinutes, is24Hour, strings.language)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        // Timeline dot + line column
        Column(
            modifier = Modifier
                .width(24.dp)
                .padding(top = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCurrent) 14.dp else 10.dp)
                    .clip(CircleShape)
                    .background(if (isDone) catColor.copy(alpha = 0.45f) else catColor)
                    .then(
                        if (isCurrent) {
                            Modifier.border(2.5.dp, catColor.copy(alpha = 0.35f), CircleShape)
                        } else Modifier
                    )
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(1.5.dp)
                        .height(58.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        // Task card
        Surface(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable { onClickEdit() }
                .testTag("task_item_card_${task.id}"),
            shape = RoundedCornerShape(16.dp),
            color = when {
                isCurrent -> catColor.copy(alpha = 0.11f)
                isDone -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
                width = if (isCurrent) 1.5.dp else 1.dp,
                color = if (isCurrent) catColor.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Custom 48dp touch target checkbox
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { onToggleDone() }
                        .testTag("task_checkbox_${task.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (isDone) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .border(
                                width = 2.dp,
                                color = if (isDone) MaterialTheme.colorScheme.primary else catColor.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(7.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = strings.completed,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isCurrent) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = catColor
                            ) {
                                Text(
                                    text = strings.nowActive,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$startStr – $endStr",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (category != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Label,
                                    contentDescription = null,
                                    tint = catColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = catColor
                                )
                            }
                        }
                        if (task.repeatType == RepeatType.WEEKDAYS.name) {
                            Icon(
                                imageVector = Icons.Default.EventRepeat,
                                contentDescription = strings.selectedWeekdays,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                // Quick focus link icon for non-Namaz tasks
                if (category?.isNamazCategory != true && !isDone) {
                    IconButton(
                        onClick = onFocusTask,
                        modifier = Modifier.testTag("task_focus_btn_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = strings.tabPomodoro,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
