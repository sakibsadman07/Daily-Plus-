package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AlarmSound
import com.example.data.AppLanguage
import com.example.data.AppSettings
import com.example.data.ClockFont
import com.example.data.ClockStyle
import com.example.data.DefaultSeedData
import com.example.data.FontSizeOption
import com.example.data.NavTab
import com.example.data.ThemeMode
import com.example.data.WeekStartDay
import com.example.ui.components.CategoryManagerDialog
import com.example.ui.components.ColorSwatchRow
import com.example.ui.components.CustomColorPickerDialog
import com.example.ui.components.MinimalCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.DateTimeUtils
import com.example.util.LocalStrings
import com.example.util.NotificationHelper
import com.example.viewmodel.DailyPlusUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: DailyPlusUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onMoveNavTab: (NavTab, Int) -> Unit,
    onToggleNavTabVisibility: (NavTab, Boolean) -> Unit,
    onSaveCategory: (id: String?, name: String, colorHex: String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onTestSound: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onResetDefaults: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val s = uiState.settings

    var showAccentPicker by remember { mutableStateOf(false) }
    var showClockColorPicker by remember { mutableStateOf(false) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    if (showAccentPicker) {
        CustomColorPickerDialog(
            initialHex = s.accentColorHex,
            onDismiss = { showAccentPicker = false },
            onConfirm = { hex ->
                onUpdateSettings { it.copy(accentColorHex = hex) }
                showAccentPicker = false
            }
        )
    }

    if (showClockColorPicker) {
        CustomColorPickerDialog(
            initialHex = s.clockDigitColorHex,
            onDismiss = { showClockColorPicker = false },
            onConfirm = { hex ->
                onUpdateSettings { it.copy(clockDigitColorHex = hex) }
                showClockColorPicker = false
            }
        )
    }

    if (showCategoryManager) {
        CategoryManagerDialog(
            categories = uiState.categories,
            namazEnabled = s.namazEnabled,
            onDismiss = { showCategoryManager = false },
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(strings.resetConfirmTitle) },
            text = { Text(strings.resetConfirmBody) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        showResetConfirm = false
                        onResetDefaults()
                    },
                    modifier = Modifier.testTag("confirm_reset_btn")
                ) {
                    Text(strings.confirmReset)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Namaz Feature Toggle
        item(key = "sec_features") {
            SectionTitle(strings.sectionFeatures)
            MinimalCard {
                SettingToggleRow(
                    title = strings.namazFeature,
                    subtitle = strings.namazFeatureDesc,
                    checked = s.namazEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(namazEnabled = enabled) }
                    },
                    testTag = "namaz_feature_switch"
                )
            }
        }

        // 2. Appearance (Theme, Accent, Font Size)
        item(key = "sec_appearance") {
            SectionTitle(strings.sectionAppearance)
            MinimalCard {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.themeLabel, style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = s.themeMode == mode,
                                    onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                    label = { Text(strings.themeLabel(mode)) },
                                    modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.accentColor, style = MaterialTheme.typography.labelLarge)
                        ColorSwatchRow(
                            colors = DefaultSeedData.presetAccentColors,
                            selectedHex = s.accentColorHex,
                            onSelect = { hex -> onUpdateSettings { it.copy(accentColorHex = hex) } },
                            onOpenCustom = { showAccentPicker = true }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.fontSizeLabel, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FontSizeOption.entries.forEach { opt ->
                                FilterChip(
                                    selected = s.fontSize == opt,
                                    onClick = { onUpdateSettings { it.copy(fontSize = opt) } },
                                    label = { Text(strings.fontSizeLabel(opt)) },
                                    modifier = Modifier.testTag("font_size_${opt.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. App Identity & Language
        item(key = "sec_identity") {
            SectionTitle(strings.sectionIdentity)
            MinimalCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = s.appName,
                        onValueChange = { name -> onUpdateSettings { it.copy(appName = name.take(30)) } },
                        label = { Text(strings.appNameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_app_name_input")
                    )
                    OutlinedTextField(
                        value = s.tagline,
                        onValueChange = { tag -> onUpdateSettings { it.copy(tagline = tag.take(50)) } },
                        label = { Text(strings.taglineLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_tagline_input")
                    )
                    Text(strings.languageLabel, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = s.language == AppLanguage.EN,
                            onClick = { onUpdateSettings { it.copy(language = AppLanguage.EN) } },
                            label = { Text("English") },
                            modifier = Modifier.testTag("lang_en_chip")
                        )
                        FilterChip(
                            selected = s.language == AppLanguage.BN,
                            onClick = { onUpdateSettings { it.copy(language = AppLanguage.BN) } },
                            label = { Text("বাংলা (Bangla)") },
                            modifier = Modifier.testTag("lang_bn_chip")
                        )
                    }
                }
            }
        }

        // 4. Categories shortcut
        item(key = "sec_categories") {
            SectionTitle(strings.categoriesSection)
            MinimalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.manageCategories, style = MaterialTheme.typography.titleMedium)
                        Text(
                            strings.categoriesDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(
                        onClick = { showCategoryManager = true },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Category, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.edit)
                    }
                }
            }
        }

        // 5. Time & Calendar
        item(key = "sec_datetime") {
            SectionTitle(strings.sectionDateTime)
            MinimalCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.timeFormatLabel, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !s.is24Hour,
                                onClick = { onUpdateSettings { it.copy(is24Hour = false) } },
                                label = { Text(strings.format12h) }
                            )
                            FilterChip(
                                selected = s.is24Hour,
                                onClick = { onUpdateSettings { it.copy(is24Hour = true) } },
                                label = { Text(strings.format24h) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.weekStartsOn, style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WeekStartDay.entries.forEach { day ->
                                FilterChip(
                                    selected = s.weekStartDay == day,
                                    onClick = { onUpdateSettings { it.copy(weekStartDay = day) } },
                                    label = { Text(strings.weekStartLabel(day)) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Bottom Navigation (visibility & reorder)
        item(key = "sec_navigation") {
            SectionTitle(strings.sectionNavigation)
            MinimalCard {
                Text(
                    text = strings.navigationDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                val fullOrder = remember(s.navOrder) {
                    val base = s.navOrder.distinct()
                    base + NavTab.entries.filter { it !in base }
                }
                fullOrder.forEachIndexed { idx, tab ->
                    val isNamazOff = tab == NavTab.NAMAZ && !s.namazEnabled
                    val isSettings = tab == NavTab.SETTINGS
                    val checked = when {
                        isSettings -> true
                        isNamazOff -> false
                        else -> tab !in s.hiddenNavTabs
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.tabLabel(tab),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isNamazOff) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onMoveNavTab(tab, -1) },
                            enabled = idx > 0
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { onMoveNavTab(tab, 1) },
                            enabled = idx < fullOrder.lastIndex
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                        }
                        Switch(
                            checked = checked,
                            enabled = !isSettings && !isNamazOff,
                            onCheckedChange = { onToggleNavTabVisibility(tab, it) }
                        )
                    }
                }
            }
        }

        // 7. Fullscreen Clock Customization
        item(key = "sec_clock") {
            SectionTitle(strings.sectionClock)
            MinimalCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.clockStyleLabel, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClockStyle.entries.forEach { st ->
                                FilterChip(
                                    selected = s.clockStyle == st,
                                    onClick = { onUpdateSettings { it.copy(clockStyle = st) } },
                                    label = { Text(strings.clockStyleLabel(st)) }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.clockFontLabel, style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClockFont.entries.forEach { f ->
                                FilterChip(
                                    selected = s.clockFont == f,
                                    onClick = { onUpdateSettings { it.copy(clockFont = f) } },
                                    label = { Text(strings.clockFontLabel(f)) }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.clockDigitColor, style = MaterialTheme.typography.labelLarge)
                        ColorSwatchRow(
                            colors = DefaultSeedData.presetClockColors,
                            selectedHex = s.clockDigitColorHex,
                            onSelect = { hex -> onUpdateSettings { it.copy(clockDigitColorHex = hex) } },
                            onOpenCustom = { showClockColorPicker = true }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingToggleRow(
                        title = strings.showSeconds,
                        checked = s.clockShowSeconds,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(clockShowSeconds = v) } }
                    )
                    SettingToggleRow(
                        title = strings.showDate,
                        checked = s.clockShowDate,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(clockShowDate = v) } }
                    )
                    SettingToggleRow(
                        title = strings.showCurrentTask,
                        checked = s.clockShowTask,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(clockShowTask = v) } }
                    )
                }
            }
        }

        // 8. Alarm Sound
        item(key = "sec_audio") {
            SectionTitle(strings.sectionAudio)
            MinimalCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.alarmSoundLabel, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AlarmSound.entries.forEach { sound ->
                            FilterChip(
                                selected = s.alarmSound == sound,
                                onClick = { onUpdateSettings { it.copy(alarmSound = sound) } },
                                label = { Text(strings.soundLabel(sound)) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.volumeLabel, style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = DateTimeUtils.localizeDigits("${(s.alarmVolume * 100).toInt()}%", s.language),
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Slider(
                            value = s.alarmVolume,
                            onValueChange = { v -> onUpdateSettings { it.copy(alarmVolume = v) } },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onTestSound,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("test_sound_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.testSound)
                        }
                    }
                }
            }
        }

        // 9. Notifications
        item(key = "sec_notifications") {
            SectionTitle(strings.sectionNotifications)
            MinimalCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Notifications, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.grantPermission)
                        }
                    }
                    SettingToggleRow(
                        title = strings.notifyTasksLabel,
                        checked = s.notifyTasks,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(notifyTasks = v) } }
                    )
                    if (s.namazEnabled) {
                        SettingToggleRow(
                            title = strings.notifyPrayersLabel,
                            checked = s.notifyPrayers,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(notifyPrayers = v) } }
                        )
                    }
                    SettingToggleRow(
                        title = strings.notifyPomodoroLabel,
                        checked = s.notifyPomodoro,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(notifyPomodoro = v) } }
                    )
                }
            }
        }

        // 10. Backup & Reset
        item(key = "sec_backup") {
            SectionTitle(strings.sectionBackup)
            MinimalCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportJson,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_json_btn")
                        ) {
                            Icon(Icons.Default.Download, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.exportJson, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onImportJson,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_json_btn")
                        ) {
                            Icon(Icons.Default.Upload, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.importJson, maxLines = 1)
                        }
                    }

                    Button(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_defaults_btn")
                    ) {
                        Icon(Icons.Default.RestartAlt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.resetDefaults)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp, top = 4.dp)
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
