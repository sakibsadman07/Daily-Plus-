package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.CategoryEntity
import com.example.data.DailyPlusDatabase
import com.example.data.DailyPlusRepository
import com.example.data.NavTab
import com.example.data.PomodoroPhase
import com.example.data.PomodoroSessionEntity
import com.example.data.PrayerLogEntity
import com.example.data.PrayerTimeEntity
import com.example.data.SettingsRepository
import com.example.data.TaskCompletionEntity
import com.example.data.TaskEntity
import com.example.util.DateTimeUtils
import com.example.util.NotificationHelper
import com.example.util.SoundPlayer
import com.example.util.stringsFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

data class PomodoroState(
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val completedInCycle: Int = 0,
    val linkedTaskId: String? = null
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f
        else ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
}

data class DailyPlusUiState(
    val settings: AppSettings = AppSettings(),
    val categories: List<CategoryEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val completions: List<TaskCompletionEntity> = emptyList(),
    val prayerTimes: List<PrayerTimeEntity> = emptyList(),
    val prayerLogs: List<PrayerLogEntity> = emptyList(),
    val pomodoroSessions: List<PomodoroSessionEntity> = emptyList(),
    val isReady: Boolean = false
)

class DailyPlusViewModel(application: Application) : AndroidViewModel(application) {

    private val repo: DailyPlusRepository = DailyPlusRepository(
        dao = DailyPlusDatabase.getInstance(application).dao(),
        settingsRepo = SettingsRepository(application)
    )

    private val _selectedTab = MutableStateFlow(NavTab.ROUTINE)
    val selectedTab: StateFlow<NavTab> = _selectedTab.asStateFlow()

    private val _isFullscreenClock = MutableStateFlow(false)
    val isFullscreenClock: StateFlow<Boolean> = _isFullscreenClock.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _pomodoro = MutableStateFlow(PomodoroState())
    val pomodoro: StateFlow<PomodoroState> = _pomodoro.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val firedAlertKeys = mutableSetOf<String>()

    private val coreDataFlow = combine(
        repo.settings,
        repo.categories,
        repo.tasks,
        repo.completions
    ) { settings, categories, tasks, completions ->
        CoreBundle(settings, categories, tasks, completions)
    }

    val uiState: StateFlow<DailyPlusUiState> = combine(
        coreDataFlow,
        repo.prayerTimes,
        repo.prayerLogs,
        repo.pomodoroSessions
    ) { core, prayers, logs, pomos ->
        DailyPlusUiState(
            settings = core.settings,
            categories = core.categories,
            tasks = core.tasks,
            completions = core.completions,
            prayerTimes = prayers,
            prayerLogs = logs,
            pomodoroSessions = pomos,
            isReady = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DailyPlusUiState()
    )

    private data class CoreBundle(
        val settings: AppSettings,
        val categories: List<CategoryEntity>,
        val tasks: List<TaskEntity>,
        val completions: List<TaskCompletionEntity>
    )

    init {
        NotificationHelper.ensureChannels(getApplication())

        viewModelScope.launch {
            repo.ensureSeeded()
            val s = repo.settingsRepo.getSettingsOnce()
            _pomodoro.update {
                if (!it.isRunning && it.remainingSeconds == it.totalSeconds) {
                    val dur = phaseSeconds(it.phase, s)
                    it.copy(totalSeconds = dur, remainingSeconds = dur)
                } else it
            }
        }

        // Redirect away from hidden tabs (e.g., when Namaz is toggled off)
        viewModelScope.launch {
            repo.settings.collect { settings ->
                val visible = settings.visibleTabs()
                if (_selectedTab.value !in visible) {
                    _selectedTab.value = visible.firstOrNull() ?: NavTab.SETTINGS
                }
                // Keep idle Pomodoro synced when durations change
                _pomodoro.update { st ->
                    val target = phaseSeconds(st.phase, settings)
                    if (!st.isRunning && st.remainingSeconds == st.totalSeconds && st.totalSeconds != target) {
                        st.copy(totalSeconds = target, remainingSeconds = target)
                    } else st
                }
            }
        }

        // Single 1-second clock + Pomodoro + alert ticker
        viewModelScope.launch {
            var lastMinuteKey = ""
            while (isActive) {
                delay(1000L)
                val now = System.currentTimeMillis()
                _nowMillis.value = now

                // Tick Pomodoro if running
                val p = _pomodoro.value
                if (p.isRunning) {
                    if (p.remainingSeconds > 1) {
                        _pomodoro.update { it.copy(remainingSeconds = it.remainingSeconds - 1) }
                    } else {
                        onPomodoroPhaseFinished(now)
                    }
                }

                // Minute-level check for scheduled task/prayer alerts
                val dateKey = DateTimeUtils.todayDateKey(now)
                val minute = DateTimeUtils.minutesOfDay(now)
                val minuteKey = "$dateKey:$minute"
                if (minuteKey != lastMinuteKey) {
                    lastMinuteKey = minuteKey
                    checkScheduledAlerts(dateKey, minute, now)
                }
            }
        }
    }

    private fun phaseSeconds(phase: PomodoroPhase, s: AppSettings): Int = when (phase) {
        PomodoroPhase.FOCUS -> s.pomoFocusMin.coerceAtLeast(1) * 60
        PomodoroPhase.SHORT_BREAK -> s.pomoShortBreakMin.coerceAtLeast(1) * 60
        PomodoroPhase.LONG_BREAK -> s.pomoLongBreakMin.coerceAtLeast(1) * 60
    }

    private fun onPomodoroPhaseFinished(nowMillis: Long) {
        val state = uiState.value
        val s = state.settings
        val str = stringsFor(s.language)
        val current = _pomodoro.value
        val ctx = getApplication<Application>()

        SoundPlayer.play(ctx, s.alarmSound, s.alarmVolume)

        if (current.phase == PomodoroPhase.FOCUS) {
            val linkedTask = state.tasks.firstOrNull { it.id == current.linkedTaskId }
            viewModelScope.launch {
                repo.recordPomodoroSession(
                    dateKey = DateTimeUtils.todayDateKey(nowMillis),
                    taskId = linkedTask?.id,
                    taskTitle = linkedTask?.title,
                    durationMinutes = (current.totalSeconds / 60).coerceAtLeast(1)
                )
            }
            if (s.notifyPomodoro) {
                NotificationHelper.post(
                    ctx,
                    NotificationHelper.CHANNEL_POMODORO,
                    3001,
                    str.sessionCompleteTitle,
                    str.focusCompleteBody
                )
            }
            val nextCompleted = current.completedInCycle + 1
            val isLong = nextCompleted >= s.pomoSessionsBeforeLong
            val nextPhase = if (isLong) PomodoroPhase.LONG_BREAK else PomodoroPhase.SHORT_BREAK
            val nextDur = phaseSeconds(nextPhase, s)
            _pomodoro.value = current.copy(
                phase = nextPhase,
                totalSeconds = nextDur,
                remainingSeconds = nextDur,
                isRunning = false,
                completedInCycle = if (isLong) 0 else nextCompleted
            )
            _snackbarEvents.tryEmit(str.focusCompleteBody)
        } else {
            if (s.notifyPomodoro) {
                NotificationHelper.post(
                    ctx,
                    NotificationHelper.CHANNEL_POMODORO,
                    3002,
                    str.sessionCompleteTitle,
                    str.breakCompleteBody
                )
            }
            val nextDur = phaseSeconds(PomodoroPhase.FOCUS, s)
            _pomodoro.value = current.copy(
                phase = PomodoroPhase.FOCUS,
                totalSeconds = nextDur,
                remainingSeconds = nextDur,
                isRunning = false
            )
            _snackbarEvents.tryEmit(str.breakCompleteBody)
        }
    }

    private fun checkScheduledAlerts(dateKey: String, minuteOfDay: Int, nowMillis: Long) {
        val state = uiState.value
        if (!state.isReady) return
        val s = state.settings
        val str = stringsFor(s.language)
        val ctx = getApplication<Application>()
        val namazCategoryIds = state.categories.filter { it.isNamazCategory }.map { it.id }.toSet()

        if (s.namazEnabled && s.notifyPrayers) {
            state.prayerTimes.forEach { pt ->
                if (pt.notifyEnabled && pt.timeMinutes == minuteOfDay) {
                    val key = "prayer:$dateKey:${pt.prayerKey}"
                    if (firedAlertKeys.add(key)) {
                        SoundPlayer.play(ctx, s.alarmSound, s.alarmVolume)
                        NotificationHelper.post(
                            ctx,
                            NotificationHelper.CHANNEL_PRAYERS,
                            2000 + pt.sortOrder,
                            str.prayerTimeTitle,
                            "${str.prayerLabel(pt.prayerKey)} • ${DateTimeUtils.formatMinutes(pt.timeMinutes, s.is24Hour, s.language)}"
                        )
                    }
                }
            }
        }

        if (s.notifyTasks) {
            val todayIso = DateTimeUtils.todayIsoDayOfWeek(nowMillis)
            state.tasks.forEachIndexed { idx, task ->
                val hiddenByNamaz = !s.namazEnabled && task.categoryId in namazCategoryIds
                if (!hiddenByNamaz && task.isScheduledForIsoDay(todayIso) && task.startMinutes == minuteOfDay) {
                    val key = "task:$dateKey:${task.id}"
                    if (firedAlertKeys.add(key)) {
                        NotificationHelper.post(
                            ctx,
                            NotificationHelper.CHANNEL_TASKS,
                            1000 + idx,
                            str.taskStartTitle,
                            "${task.title} • ${DateTimeUtils.formatMinutes(task.startMinutes, s.is24Hour, s.language)}"
                        )
                    }
                }
            }
        }
    }

    // Navigation & fullscreen
    fun selectTab(tab: NavTab) {
        _selectedTab.value = tab
    }

    fun setFullscreenClock(enabled: Boolean) {
        _isFullscreenClock.value = enabled
    }

    // Tasks
    fun saveTask(
        id: String?,
        title: String,
        startMinutes: Int,
        endMinutes: Int,
        categoryId: String,
        repeatType: String,
        repeatDaysCsv: String
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repo.saveTask(
                TaskEntity(
                    id = id ?: "task_${UUID.randomUUID()}",
                    title = trimmed,
                    startMinutes = startMinutes.coerceIn(0, 1439),
                    endMinutes = endMinutes.coerceIn(0, 1439),
                    categoryId = categoryId,
                    repeatType = repeatType,
                    repeatDaysCsv = repeatDaysCsv
                )
            )
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repo.deleteTask(taskId)
            if (_pomodoro.value.linkedTaskId == taskId) {
                _pomodoro.update { it.copy(linkedTaskId = null) }
            }
        }
    }

    fun toggleTaskCompletion(taskId: String, completed: Boolean) {
        val today = DateTimeUtils.todayDateKey(_nowMillis.value)
        viewModelScope.launch {
            repo.setTaskCompleted(today, taskId, completed)
        }
    }

    // Categories
    fun saveCategory(id: String?, name: String, colorHex: String, isNamaz: Boolean = false) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val existing = uiState.value.categories.firstOrNull { it.id == id }
            val entity = CategoryEntity(
                id = id ?: "cat_${UUID.randomUUID()}",
                name = trimmed,
                colorHex = colorHex,
                isDefault = existing?.isDefault ?: false,
                isNamazCategory = existing?.isNamazCategory ?: isNamaz,
                sortOrder = existing?.sortOrder ?: (uiState.value.categories.size + 1)
            )
            repo.saveCategory(entity)
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            repo.deleteCategory(categoryId)
        }
    }

    // Prayers
    fun updatePrayerTime(prayerKey: String, timeMinutes: Int, notifyEnabled: Boolean) {
        val existing = uiState.value.prayerTimes.firstOrNull { it.prayerKey == prayerKey }
        viewModelScope.launch {
            repo.savePrayerTime(
                PrayerTimeEntity(
                    prayerKey = prayerKey,
                    timeMinutes = timeMinutes.coerceIn(0, 1439),
                    notifyEnabled = notifyEnabled,
                    sortOrder = existing?.sortOrder ?: 0
                )
            )
        }
    }

    fun togglePrayerPrayed(dateKey: String, prayerKey: String, prayed: Boolean) {
        viewModelScope.launch {
            repo.setPrayerPrayed(dateKey, prayerKey, prayed)
        }
    }

    // Pomodoro controls
    fun togglePomodoroRun() {
        _pomodoro.update { it.copy(isRunning = !it.isRunning) }
    }

    fun resetPomodoro() {
        val s = uiState.value.settings
        _pomodoro.update {
            val dur = phaseSeconds(it.phase, s)
            it.copy(isRunning = false, totalSeconds = dur, remainingSeconds = dur)
        }
    }

    fun selectPomodoroPhase(phase: PomodoroPhase) {
        val s = uiState.value.settings
        val dur = phaseSeconds(phase, s)
        _pomodoro.update {
            it.copy(phase = phase, totalSeconds = dur, remainingSeconds = dur, isRunning = false)
        }
    }

    fun skipPomodoroPhase() {
        val s = uiState.value.settings
        _pomodoro.update { current ->
            val nextPhase = when (current.phase) {
                PomodoroPhase.FOCUS -> {
                    if (current.completedInCycle + 1 >= s.pomoSessionsBeforeLong) {
                        PomodoroPhase.LONG_BREAK
                    } else {
                        PomodoroPhase.SHORT_BREAK
                    }
                }
                PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> PomodoroPhase.FOCUS
            }
            val nextDur = phaseSeconds(nextPhase, s)
            current.copy(
                phase = nextPhase,
                totalSeconds = nextDur,
                remainingSeconds = nextDur,
                isRunning = false
            )
        }
    }

    fun linkPomodoroTask(taskId: String?) {
        _pomodoro.update { it.copy(linkedTaskId = taskId) }
    }

    fun updatePomodoroDurations(focus: Int, shortBreak: Int, longBreak: Int, sessionsBeforeLong: Int) {
        updateSettings {
            it.copy(
                pomoFocusMin = focus.coerceIn(1, 180),
                pomoShortBreakMin = shortBreak.coerceIn(1, 60),
                pomoLongBreakMin = longBreak.coerceIn(1, 90),
                pomoSessionsBeforeLong = sessionsBeforeLong.coerceIn(1, 12)
            )
        }
    }

    // Settings
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repo.updateSettings(transform)
        }
    }

    fun moveNavTab(tab: NavTab, delta: Int) {
        updateSettings { s ->
            val list = s.navOrder.toMutableList()
            val idx = list.indexOf(tab)
            if (idx == -1) return@updateSettings s
            val newIdx = (idx + delta).coerceIn(0, list.lastIndex)
            if (newIdx == idx) return@updateSettings s
            list.removeAt(idx)
            list.add(newIdx, tab)
            s.copy(navOrder = list)
        }
    }

    fun toggleNavTabVisibility(tab: NavTab, visible: Boolean) {
        if (tab == NavTab.SETTINGS) return
        updateSettings { s ->
            val next = s.hiddenNavTabs.toMutableSet()
            if (visible) next.remove(tab) else next.add(tab)
            s.copy(hiddenNavTabs = next)
        }
    }

    fun testAlarmSound() {
        val s = uiState.value.settings
        SoundPlayer.play(getApplication(), s.alarmSound, s.alarmVolume)
    }

    // Backup & Reset
    suspend fun buildExportJson(): String = repo.exportToJson()

    fun notifyExportSuccess() {
        val str = stringsFor(uiState.value.settings.language)
        _snackbarEvents.tryEmit(str.exportSuccess)
    }

    fun importBackupJson(jsonText: String) {
        viewModelScope.launch {
            val str = stringsFor(uiState.value.settings.language)
            val result = repo.importFromJson(jsonText)
            if (result.isSuccess) {
                _snackbarEvents.tryEmit(str.importSuccess)
            } else {
                _snackbarEvents.tryEmit(str.importFailed)
            }
        }
    }

    fun resetAllToDefaults() {
        viewModelScope.launch {
            repo.resetAllToDefaults()
            _pomodoro.value = PomodoroState()
            val str = stringsFor(uiState.value.settings.language)
            _snackbarEvents.tryEmit(str.resetDone)
        }
    }

    fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }
}
