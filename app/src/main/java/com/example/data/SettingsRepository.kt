package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "daily_plus_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val NAMAZ_ENABLED = booleanPreferencesKey("namaz_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color_hex")
        val FONT_SIZE = stringPreferencesKey("font_size")
        val APP_NAME = stringPreferencesKey("app_name")
        val TAGLINE = stringPreferencesKey("tagline")
        val IS_24_HOUR = booleanPreferencesKey("is_24_hour")
        val WEEK_START_DAY = stringPreferencesKey("week_start_day")
        val NAV_ORDER = stringPreferencesKey("nav_order")
        val HIDDEN_NAV_TABS = stringPreferencesKey("hidden_nav_tabs")
        val POMO_FOCUS = intPreferencesKey("pomo_focus_min")
        val POMO_SHORT = intPreferencesKey("pomo_short_break_min")
        val POMO_LONG = intPreferencesKey("pomo_long_break_min")
        val POMO_SESSIONS = intPreferencesKey("pomo_sessions_before_long")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val CLOCK_FONT = stringPreferencesKey("clock_font")
        val CLOCK_DIGIT_COLOR = stringPreferencesKey("clock_digit_color_hex")
        val CLOCK_SHOW_SECONDS = booleanPreferencesKey("clock_show_seconds")
        val CLOCK_SHOW_DATE = booleanPreferencesKey("clock_show_date")
        val CLOCK_SHOW_TASK = booleanPreferencesKey("clock_show_task")
        val ALARM_SOUND = stringPreferencesKey("alarm_sound")
        val ALARM_VOLUME = floatPreferencesKey("alarm_volume")
        val NOTIFY_TASKS = booleanPreferencesKey("notify_tasks")
        val NOTIFY_PRAYERS = booleanPreferencesKey("notify_prayers")
        val NOTIFY_POMODORO = booleanPreferencesKey("notify_pomodoro")
        val LANGUAGE = stringPreferencesKey("language")
        val SEEDED = booleanPreferencesKey("seeded")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val default = AppSettings()
        val navOrder = prefs[Keys.NAV_ORDER]
            ?.split(",")
            ?.mapNotNull { runCatching { NavTab.valueOf(it.trim()) }.getOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: default.navOrder

        val hiddenTabs = prefs[Keys.HIDDEN_NAV_TABS]
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.mapNotNull { runCatching { NavTab.valueOf(it.trim()) }.getOrNull() }
            ?.toSet()
            ?: emptySet()

        AppSettings(
            namazEnabled = prefs[Keys.NAMAZ_ENABLED] ?: default.namazEnabled,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: default.themeMode,
            accentColorHex = prefs[Keys.ACCENT_COLOR] ?: default.accentColorHex,
            fontSize = prefs[Keys.FONT_SIZE]?.let { runCatching { FontSizeOption.valueOf(it) }.getOrNull() } ?: default.fontSize,
            appName = prefs[Keys.APP_NAME] ?: default.appName,
            tagline = prefs[Keys.TAGLINE] ?: default.tagline,
            is24Hour = prefs[Keys.IS_24_HOUR] ?: default.is24Hour,
            weekStartDay = prefs[Keys.WEEK_START_DAY]?.let { runCatching { WeekStartDay.valueOf(it) }.getOrNull() } ?: default.weekStartDay,
            navOrder = navOrder,
            hiddenNavTabs = hiddenTabs,
            pomoFocusMin = (prefs[Keys.POMO_FOCUS] ?: default.pomoFocusMin).coerceIn(1, 180),
            pomoShortBreakMin = (prefs[Keys.POMO_SHORT] ?: default.pomoShortBreakMin).coerceIn(1, 60),
            pomoLongBreakMin = (prefs[Keys.POMO_LONG] ?: default.pomoLongBreakMin).coerceIn(1, 90),
            pomoSessionsBeforeLong = (prefs[Keys.POMO_SESSIONS] ?: default.pomoSessionsBeforeLong).coerceIn(1, 12),
            clockStyle = prefs[Keys.CLOCK_STYLE]?.let { runCatching { ClockStyle.valueOf(it) }.getOrNull() } ?: default.clockStyle,
            clockFont = prefs[Keys.CLOCK_FONT]?.let { runCatching { ClockFont.valueOf(it) }.getOrNull() } ?: default.clockFont,
            clockDigitColorHex = prefs[Keys.CLOCK_DIGIT_COLOR] ?: default.clockDigitColorHex,
            clockShowSeconds = prefs[Keys.CLOCK_SHOW_SECONDS] ?: default.clockShowSeconds,
            clockShowDate = prefs[Keys.CLOCK_SHOW_DATE] ?: default.clockShowDate,
            clockShowTask = prefs[Keys.CLOCK_SHOW_TASK] ?: default.clockShowTask,
            alarmSound = prefs[Keys.ALARM_SOUND]?.let { runCatching { AlarmSound.valueOf(it) }.getOrNull() } ?: default.alarmSound,
            alarmVolume = (prefs[Keys.ALARM_VOLUME] ?: default.alarmVolume).coerceIn(0f, 1f),
            notifyTasks = prefs[Keys.NOTIFY_TASKS] ?: default.notifyTasks,
            notifyPrayers = prefs[Keys.NOTIFY_PRAYERS] ?: default.notifyPrayers,
            notifyPomodoro = prefs[Keys.NOTIFY_POMODORO] ?: default.notifyPomodoro,
            language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: default.language,
            seeded = prefs[Keys.SEEDED] ?: false
        )
    }

    suspend fun getSettingsOnce(): AppSettings = settingsFlow.first()

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val current = getSettingsOnce()
        saveSettings(transform(current))
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NAMAZ_ENABLED] = settings.namazEnabled
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.ACCENT_COLOR] = settings.accentColorHex
            prefs[Keys.FONT_SIZE] = settings.fontSize.name
            prefs[Keys.APP_NAME] = settings.appName
            prefs[Keys.TAGLINE] = settings.tagline
            prefs[Keys.IS_24_HOUR] = settings.is24Hour
            prefs[Keys.WEEK_START_DAY] = settings.weekStartDay.name
            prefs[Keys.NAV_ORDER] = settings.navOrder.joinToString(",") { it.name }
            prefs[Keys.HIDDEN_NAV_TABS] = settings.hiddenNavTabs.joinToString(",") { it.name }
            prefs[Keys.POMO_FOCUS] = settings.pomoFocusMin.coerceIn(1, 180)
            prefs[Keys.POMO_SHORT] = settings.pomoShortBreakMin.coerceIn(1, 60)
            prefs[Keys.POMO_LONG] = settings.pomoLongBreakMin.coerceIn(1, 90)
            prefs[Keys.POMO_SESSIONS] = settings.pomoSessionsBeforeLong.coerceIn(1, 12)
            prefs[Keys.CLOCK_STYLE] = settings.clockStyle.name
            prefs[Keys.CLOCK_FONT] = settings.clockFont.name
            prefs[Keys.CLOCK_DIGIT_COLOR] = settings.clockDigitColorHex
            prefs[Keys.CLOCK_SHOW_SECONDS] = settings.clockShowSeconds
            prefs[Keys.CLOCK_SHOW_DATE] = settings.clockShowDate
            prefs[Keys.CLOCK_SHOW_TASK] = settings.clockShowTask
            prefs[Keys.ALARM_SOUND] = settings.alarmSound.name
            prefs[Keys.ALARM_VOLUME] = settings.alarmVolume.coerceIn(0f, 1f)
            prefs[Keys.NOTIFY_TASKS] = settings.notifyTasks
            prefs[Keys.NOTIFY_PRAYERS] = settings.notifyPrayers
            prefs[Keys.NOTIFY_POMODORO] = settings.notifyPomodoro
            prefs[Keys.LANGUAGE] = settings.language.name
            prefs[Keys.SEEDED] = settings.seeded
        }
    }

    suspend fun resetSettings(keepSeeded: Boolean = true) {
        saveSettings(AppSettings(seeded = keepSeeded))
    }
}
