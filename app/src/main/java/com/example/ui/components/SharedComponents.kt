package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CategoryEntity
import com.example.data.DefaultSeedData
import com.example.data.RepeatType
import com.example.data.TaskEntity
import com.example.data.WeekStartDay
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.onAccentFor
import com.example.util.DateTimeUtils
import com.example.util.LocalStrings

@Composable
fun MinimalCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: androidx.compose.ui.unit.Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun AppTopHeader(
    appName: String,
    tagline: String,
    dateSubtitle: String,
    trailing: (@Composable () -> Unit)? = null
) {
    val strings = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = appName.ifBlank { "Daily Plus" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tagline.isNotBlank()) {
                    Text(
                        text = tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                Text(
                    text = dateSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.testTag("offline_ready_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = strings.offlineReady,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = strings.offlineReady,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            trailing?.invoke()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerModal(
    title: String,
    initialMinutes: Int,
    is24Hour: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val strings = LocalStrings.current
    val safe = ((initialMinutes % 1440) + 1440) % 1440
    val pickerState = rememberTimePickerState(
        initialHour = safe / 60,
        initialMinute = safe % 60,
        is24Hour = is24Hour
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = pickerState)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pickerState.hour * 60 + pickerState.minute) },
                modifier = Modifier.testTag("time_picker_confirm")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun CustomColorPickerDialog(
    initialHex: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val strings = LocalStrings.current
    val initialColor = remember(initialHex) { DateTimeUtils.parseColorSafe(initialHex) }
    var r by remember { mutableFloatStateOf(initialColor.red * 255f) }
    var g by remember { mutableFloatStateOf(initialColor.green * 255f) }
    var b by remember { mutableFloatStateOf(initialColor.blue * 255f) }
    var hexInput by remember { mutableStateOf(DateTimeUtils.colorToHex(initialColor)) }

    val previewColor = Color(r.toInt() / 255f, g.toInt() / 255f, b.toInt() / 255f)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.customColor, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(previewColor)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = DateTimeUtils.colorToHex(previewColor),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = onAccentFor(previewColor)
                    )
                }

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        hexInput = raw
                        val clean = raw.trim().removePrefix("#")
                        if (clean.length == 6 && clean.all { it in "0123456789abcdefABCDEF" }) {
                            val parsed = DateTimeUtils.parseColorSafe("#$clean")
                            r = parsed.red * 255f
                            g = parsed.green * 255f
                            b = parsed.blue * 255f
                        }
                    },
                    label = { Text("HEX") },
                    placeholder = { Text(strings.pickHexHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_color_hex_input")
                )

                RgbSlider("R", r, Color(0xFFEF4444)) {
                    r = it
                    hexInput = DateTimeUtils.colorToHex(Color(r.toInt(), g.toInt(), b.toInt()))
                }
                RgbSlider("G", g, Color(0xFF10B981)) {
                    g = it
                    hexInput = DateTimeUtils.colorToHex(Color(r.toInt(), g.toInt(), b.toInt()))
                }
                RgbSlider("B", b, Color(0xFF3B82F6)) {
                    b = it
                    hexInput = DateTimeUtils.colorToHex(Color(r.toInt(), g.toInt(), b.toInt()))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(DateTimeUtils.colorToHex(previewColor)) },
                modifier = Modifier.testTag("custom_color_apply")
            ) {
                Text(strings.apply)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
private fun RgbSlider(label: String, value: Float, color: Color, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.width(20.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value.toInt().toString(),
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(32.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatchRow(
    colors: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit,
    onOpenCustom: (() -> Unit)? = null
) {
    val strings = LocalStrings.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        colors.forEach { hex ->
            val c = DateTimeUtils.parseColorSafe(hex)
            val selected = hex.equals(selectedHex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.2f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) }
                    .testTag("color_swatch_${hex.removePrefix("#")}"),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = onAccentFor(c),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        if (onOpenCustom != null) {
            val isCustom = colors.none { it.equals(selectedHex, ignoreCase = true) }
            val customColor = DateTimeUtils.parseColorSafe(selectedHex)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (isCustom) customColor else MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        width = if (isCustom) 2.5.dp else 1.dp,
                        color = if (isCustom) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
                    .clickable { onOpenCustom() }
                    .testTag("custom_color_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = strings.customColor,
                    tint = if (isCustom) onAccentFor(customColor) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
    existing: TaskEntity?,
    categories: List<CategoryEntity>,
    is24Hour: Boolean,
    weekStartDay: WeekStartDay,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (title: String, startMin: Int, endMin: Int, categoryId: String, repeatType: String, repeatDaysCsv: String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val strings = LocalStrings.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var startMin by remember { mutableIntStateOf(existing?.startMinutes ?: (9 * 60)) }
    var endMin by remember { mutableIntStateOf(existing?.endMinutes ?: (10 * 60)) }
    var categoryId by remember {
        mutableStateOf(
            existing?.categoryId?.takeIf { id -> categories.any { it.id == id } }
                ?: categories.firstOrNull()?.id
                ?: "cat_other"
        )
    }
    var repeatType by remember {
        mutableStateOf(existing?.repeatType ?: RepeatType.EVERY_DAY.name)
    }
    var selectedDays by remember {
        mutableStateOf(existing?.repeatDaysSet() ?: setOf(1, 2, 3, 4, 5, 6, 7))
    }

    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    if (pickingStart) {
        TimePickerModal(
            title = strings.startTime,
            initialMinutes = startMin,
            is24Hour = is24Hour,
            onDismiss = { pickingStart = false },
            onConfirm = { picked ->
                startMin = picked
                if (endMin <= startMin) {
                    endMin = (startMin + 30).coerceAtMost(1439)
                }
                pickingStart = false
            }
        )
    }

    if (pickingEnd) {
        TimePickerModal(
            title = strings.endTime,
            initialMinutes = endMin,
            is24Hour = is24Hour,
            onDismiss = { pickingEnd = false },
            onConfirm = { picked ->
                endMin = picked
                pickingEnd = false
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) strings.addTask else strings.editTask,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.taskTitle) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickingStart = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("task_start_time_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                strings.startTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Schedule, null, Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    DateTimeUtils.formatMinutes(startMin, is24Hour, language),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { pickingEnd = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("task_end_time_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                strings.endTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Schedule, null, Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    DateTimeUtils.formatMinutes(endMin, is24Hour, language),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                Text(strings.category, style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val catColor = DateTimeUtils.parseColorSafe(cat.colorHex)
                        val isSelected = cat.id == categoryId
                        FilterChip(
                            selected = isSelected,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(catColor)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = catColor.copy(alpha = 0.22f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }

                Text(strings.repeat, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = repeatType == RepeatType.EVERY_DAY.name,
                        onClick = { repeatType = RepeatType.EVERY_DAY.name },
                        label = { Text(strings.everyDay) }
                    )
                    FilterChip(
                        selected = repeatType == RepeatType.WEEKDAYS.name,
                        onClick = { repeatType = RepeatType.WEEKDAYS.name },
                        label = { Text(strings.selectedWeekdays) }
                    )
                }

                if (repeatType == RepeatType.WEEKDAYS.name) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DateTimeUtils.orderedWeekdays(weekStartDay).forEach { iso ->
                            val picked = iso in selectedDays
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    selectedDays = if (picked && selectedDays.size > 1) {
                                        selectedDays - iso
                                    } else {
                                        selectedDays + iso
                                    }
                                },
                                label = { Text(DateTimeUtils.shortWeekday(iso, language)) }
                            )
                        }
                    }
                }

                if (existing != null && onDelete != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_task_button")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = strings.delete,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.delete, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.trim().isNotEmpty(),
                onClick = {
                    val csv = if (repeatType == RepeatType.EVERY_DAY.name) {
                        "1,2,3,4,5,6,7"
                    } else {
                        selectedDays.sorted().joinToString(",")
                    }
                    onSave(title.trim(), startMin, endMin, categoryId, repeatType, csv)
                },
                modifier = Modifier.testTag("save_task_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun CategoryManagerDialog(
    categories: List<CategoryEntity>,
    namazEnabled: Boolean,
    onDismiss: () -> Unit,
    onSaveCategory: (id: String?, name: String, colorHex: String) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    val strings = LocalStrings.current
    val visibleCats = remember(categories, namazEnabled) {
        if (namazEnabled) categories else categories.filter { !it.isNamazCategory }
    }
    var editingCat by remember { mutableStateOf<CategoryEntity?>(null) }
    var addingNew by remember { mutableStateOf(false) }

    if (addingNew || editingCat != null) {
        val target = editingCat
        var name by remember(target) { mutableStateOf(target?.name ?: "") }
        var colorHex by remember(target) { mutableStateOf(target?.colorHex ?: DefaultSeedData.presetAccentColors.first()) }
        var showCustomColor by remember { mutableStateOf(false) }

        if (showCustomColor) {
            CustomColorPickerDialog(
                initialHex = colorHex,
                onDismiss = { showCustomColor = false },
                onConfirm = {
                    colorHex = it
                    showCustomColor = false
                }
            )
        }

        AlertDialog(
            onDismissRequest = {
                addingNew = false
                editingCat = null
            },
            title = {
                Text(if (target == null) strings.addCategory else strings.editCategory)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.categoryName) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("category_name_input")
                    )
                    Text(strings.color, style = MaterialTheme.typography.labelLarge)
                    ColorSwatchRow(
                        colors = DefaultSeedData.presetAccentColors + listOf("#EF4444", "#6366F1", "#64748B"),
                        selectedHex = colorHex,
                        onSelect = { colorHex = it },
                        onOpenCustom = { showCustomColor = true }
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = name.trim().isNotEmpty(),
                    onClick = {
                        onSaveCategory(target?.id, name.trim(), colorHex)
                        addingNew = false
                        editingCat = null
                    },
                    modifier = Modifier.testTag("save_category_button")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    addingNew = false
                    editingCat = null
                }) { Text(strings.cancel) }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.manageCategories, style = MaterialTheme.typography.titleLarge)
                IconButton(
                    onClick = { addingNew = true },
                    modifier = Modifier.testTag("add_category_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.addCategory, tint = MaterialTheme.colorScheme.primary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                visibleCats.forEach { cat ->
                    val c = DateTimeUtils.parseColorSafe(cat.colorHex)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(c)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { editingCat = cat }) {
                                Icon(Icons.Default.Edit, contentDescription = strings.edit, modifier = Modifier.size(18.dp))
                            }
                            if (!cat.isNamazCategory && visibleCats.size > 1) {
                                IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = strings.delete,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        }
    )
}
