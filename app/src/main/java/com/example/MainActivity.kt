package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.NavTab
import com.example.data.ThemeMode
import com.example.ui.components.AppTopHeader
import com.example.ui.screens.FullscreenClockScreen
import com.example.ui.screens.NamazScreen
import com.example.ui.screens.PomodoroScreen
import com.example.ui.screens.RoutineScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.DailyPlusTheme
import com.example.util.DateTimeUtils
import com.example.util.LocalStrings
import com.example.viewmodel.DailyPlusViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DailyPlusApp()
        }
    }
}

@Composable
fun DailyPlusApp(vm: DailyPlusViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val isFullscreenClock by vm.isFullscreenClock.collectAsStateWithLifecycle()
    val nowMillis by vm.nowMillis.collectAsStateWithLifecycle()
    val pomodoro by vm.pomodoro.collectAsStateWithLifecycle()

    val settings = uiState.settings
    val systemDark = isSystemInDarkTheme()
    val useDarkIcons = when (settings.themeMode) {
        ThemeMode.LIGHT -> !isFullscreenClock
        ThemeMode.AUTO -> !systemDark && !isFullscreenClock
        ThemeMode.DARK, ThemeMode.AMOLED -> false
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = useDarkIcons
            controller.isAppearanceLightNavigationBars = useDarkIcons
        }
    }

    DailyPlusTheme(settings = settings) {
        val strings = LocalStrings.current
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(Unit) {
            vm.snackbarEvents.collect { msg ->
                snackbarHostState.showSnackbar(msg)
            }
        }

        // SAF zero-permission JSON Export launcher
        val exportLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val result = runCatching {
                        val json = vm.buildExportJson()
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(json.toByteArray(Charsets.UTF_8))
                            } ?: error("Cannot open output stream")
                        }
                    }
                    if (result.isSuccess) {
                        vm.notifyExportSuccess()
                    } else {
                        vm.emitMessage(strings.importFailed)
                    }
                }
            }
        }

        // SAF zero-permission JSON Import launcher
        val importLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val text = runCatching {
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        }
                    }.getOrNull()
                    if (text != null) {
                        vm.importBackupJson(text)
                    } else {
                        vm.emitMessage(strings.importFailed)
                    }
                }
            }
        }

        if (isFullscreenClock) {
            val nowMin = DateTimeUtils.minutesOfDay(nowMillis)
            val todayIso = DateTimeUtils.todayIsoDayOfWeek(nowMillis)
            val namazCatIds = remember(uiState.categories) {
                uiState.categories.filter { it.isNamazCategory }.map { it.id }.toSet()
            }
            val activeTaskName = uiState.tasks.firstOrNull { it.id == pomodoro.linkedTaskId }?.title
                ?: uiState.tasks.firstOrNull { t ->
                    (settings.namazEnabled || t.categoryId !in namazCatIds) &&
                        t.isScheduledForIsoDay(todayIso) &&
                        nowMin >= t.startMinutes && nowMin < t.endMinutes
                }?.title

            FullscreenClockScreen(
                settings = settings,
                pomodoro = pomodoro,
                nowMillis = nowMillis,
                currentTaskName = activeTaskName,
                onToggleRun = vm::togglePomodoroRun,
                onReset = vm::resetPomodoro,
                onSkip = vm::skipPomodoroPhase,
                onExit = { vm.setFullscreenClock(false) }
            )
            return@DailyPlusTheme
        }

        val visibleTabs = remember(settings.navOrder, settings.hiddenNavTabs, settings.namazEnabled) {
            settings.visibleTabs()
        }
        val activeTab = if (selectedTab in visibleTabs) selectedTab else (visibleTabs.firstOrNull() ?: NavTab.SETTINGS)
        val homeTab = visibleTabs.firstOrNull() ?: NavTab.ROUTINE

        BackHandler(enabled = activeTab != homeTab) {
            vm.selectTab(homeTab)
        }

        val dateSubtitle = DateTimeUtils.formatDateShort(nowMillis, settings.language)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val useRail = maxWidth >= 680.dp

            if (useRail) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            visibleTabs.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { vm.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = strings.tabLabel(tab)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = strings.tabLabel(tab),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .widthIn(max = 780.dp)
                                    .fillMaxWidth()
                            ) {
                                AppTopHeader(
                                    appName = settings.appName,
                                    tagline = settings.tagline,
                                    dateSubtitle = dateSubtitle
                                )
                                TabContentHost(
                                    activeTab = activeTab,
                                    vm = vm,
                                    uiState = uiState,
                                    pomodoro = pomodoro,
                                    nowMillis = nowMillis,
                                    onExportJson = { exportLauncher.launch("daily-plus-backup.json") },
                                    onImportJson = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                                .statusBarsPadding()
                        ) {
                            AppTopHeader(
                                appName = settings.appName,
                                tagline = settings.tagline,
                                dateSubtitle = dateSubtitle
                            )
                        }
                    },
                    bottomBar = {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                visibleTabs.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { vm.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = strings.tabLabel(tab)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = strings.tabLabel(tab),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        TabContentHost(
                            activeTab = activeTab,
                            vm = vm,
                            uiState = uiState,
                            pomodoro = pomodoro,
                            nowMillis = nowMillis,
                            onExportJson = { exportLauncher.launch("daily-plus-backup.json") },
                            onImportJson = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabContentHost(
    activeTab: NavTab,
    vm: DailyPlusViewModel,
    uiState: com.example.viewmodel.DailyPlusUiState,
    pomodoro: com.example.viewmodel.PomodoroState,
    nowMillis: Long,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    modifier: Modifier = Modifier
) {
    Crossfade(
        targetState = activeTab,
        animationSpec = tween(durationMillis = 180),
        modifier = modifier,
        label = "tab_crossfade"
    ) { tab ->
        when (tab) {
            NavTab.ROUTINE -> RoutineScreen(
                uiState = uiState,
                nowMillis = nowMillis,
                onToggleComplete = vm::toggleTaskCompletion,
                onSaveTask = vm::saveTask,
                onDeleteTask = vm::deleteTask,
                onSaveCategory = { id, name, hex -> vm.saveCategory(id, name, hex) },
                onDeleteCategory = vm::deleteCategory,
                onStartPomodoroForTask = { task ->
                    vm.linkPomodoroTask(task.id)
                    vm.selectTab(NavTab.POMODORO)
                }
            )

            NavTab.NAMAZ -> NamazScreen(
                uiState = uiState,
                nowMillis = nowMillis,
                onUpdatePrayerTime = vm::updatePrayerTime,
                onTogglePrayerPrayed = vm::togglePrayerPrayed
            )

            NavTab.POMODORO -> PomodoroScreen(
                uiState = uiState,
                pomodoro = pomodoro,
                nowMillis = nowMillis,
                onSelectPhase = vm::selectPomodoroPhase,
                onToggleRun = vm::togglePomodoroRun,
                onReset = vm::resetPomodoro,
                onSkip = vm::skipPomodoroPhase,
                onLinkTask = vm::linkPomodoroTask,
                onOpenFullscreen = { vm.setFullscreenClock(true) },
                onUpdateDurations = vm::updatePomodoroDurations
            )

            NavTab.STATS -> StatsScreen(
                uiState = uiState,
                nowMillis = nowMillis
            )

            NavTab.SETTINGS -> SettingsScreen(
                uiState = uiState,
                onUpdateSettings = vm::updateSettings,
                onMoveNavTab = vm::moveNavTab,
                onToggleNavTabVisibility = vm::toggleNavTabVisibility,
                onSaveCategory = { id, name, hex -> vm.saveCategory(id, name, hex) },
                onDeleteCategory = vm::deleteCategory,
                onTestSound = vm::testAlarmSound,
                onExportJson = onExportJson,
                onImportJson = onImportJson,
                onResetDefaults = vm::resetAllToDefaults
            )
        }
    }
}

private fun tabIcon(tab: NavTab, selected: Boolean): ImageVector = when (tab) {
    NavTab.ROUTINE -> if (selected) Icons.Filled.CalendarToday else Icons.Outlined.CalendarToday
    NavTab.NAMAZ -> if (selected) Icons.Filled.Mosque else Icons.Outlined.Mosque
    NavTab.POMODORO -> if (selected) Icons.Filled.Timer else Icons.Outlined.Timer
    NavTab.STATS -> if (selected) Icons.Filled.BarChart else Icons.Outlined.BarChart
    NavTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}
