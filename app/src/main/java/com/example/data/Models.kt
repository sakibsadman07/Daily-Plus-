package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ThemeMode { DARK, LIGHT, AMOLED, AUTO }

enum class FontSizeOption(val scale: Float) {
    SMALL(0.90f),
    MEDIUM(1.00f),
    LARGE(1.14f)
}

enum class WeekStartDay(val calendarConstant: Int) {
    SATURDAY(java.util.Calendar.SATURDAY),
    SUNDAY(java.util.Calendar.SUNDAY),
    MONDAY(java.util.Calendar.MONDAY)
}

enum class NavTab(val route: String) {
    ROUTINE("routine"),
    NAMAZ("namaz"),
    POMODORO("pomodoro"),
    STATS("stats"),
    SETTINGS("settings")
}

enum class ClockStyle { DIGITAL, MINIMAL }

enum class ClockFont { JETBRAINS_MONO, SPACE_GROTESK, OUTFIT, PLUS_JAKARTA }

enum class AlarmSound { CHIME, BELL, DIGITAL_BEEP, SOFT_PULSE, SERENE_CHORD }

enum class AppLanguage { EN, BN }

enum class RepeatType { EVERY_DAY, WEEKDAYS }

enum class PrayerKey(val defaultMinutes: Int, val order: Int) {
    FAJR(5 * 60, 0),
    DHUHR(12 * 60 + 30, 1),
    ASR(16 * 60, 2),
    MAGHRIB(17 * 60 + 45, 3),
    ISHA(19 * 60 + 15, 4)
}

enum class PomodoroPhase { FOCUS, SHORT_BREAK, LONG_BREAK }

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String,
    val isDefault: Boolean = false,
    val isNamazCategory: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val startMinutes: Int, // 0..1439
    val endMinutes: Int,   // 0..1439
    val categoryId: String,
    val repeatType: String = RepeatType.EVERY_DAY.name,
    /** Comma-separated ISO weekdays: 1=Mon, 2=Tue, 3=Wed, 4=Thu, 5=Fri, 6=Sat, 7=Sun */
    val repeatDaysCsv: String = "1,2,3,4,5,6,7"
) {
    fun repeatDaysSet(): Set<Int> =
        repeatDaysCsv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()

    fun isScheduledForIsoDay(isoDay: Int): Boolean {
        if (repeatType == RepeatType.EVERY_DAY.name) return true
        val days = repeatDaysSet()
        return days.isEmpty() || isoDay in days
    }
}

@Entity(
    tableName = "task_completions",
    primaryKeys = ["dateKey", "taskId"]
)
data class TaskCompletionEntity(
    val dateKey: String, // yyyy-MM-dd
    val taskId: String,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "prayer_times")
data class PrayerTimeEntity(
    @PrimaryKey val prayerKey: String,
    val timeMinutes: Int,
    val notifyEnabled: Boolean = true,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "prayer_logs",
    primaryKeys = ["dateKey", "prayerKey"]
)
data class PrayerLogEntity(
    val dateKey: String, // yyyy-MM-dd
    val prayerKey: String,
    val prayed: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pomodoro_sessions")
data class PomodoroSessionEntity(
    @PrimaryKey val id: String,
    val dateKey: String, // yyyy-MM-dd
    val taskId: String? = null,
    val taskTitle: String? = null,
    val durationMinutes: Int,
    val completedAt: Long = System.currentTimeMillis()
)

data class AppSettings(
    val namazEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentColorHex: String = "#10B981",
    val fontSize: FontSizeOption = FontSizeOption.MEDIUM,
    val appName: String = "Daily Plus",
    val tagline: String = "Plan. Pray. Focus.",
    val is24Hour: Boolean = false,
    val weekStartDay: WeekStartDay = WeekStartDay.SATURDAY,
    val navOrder: List<NavTab> = listOf(
        NavTab.ROUTINE,
        NavTab.NAMAZ,
        NavTab.POMODORO,
        NavTab.STATS,
        NavTab.SETTINGS
    ),
    val hiddenNavTabs: Set<NavTab> = emptySet(),
    val pomoFocusMin: Int = 25,
    val pomoShortBreakMin: Int = 5,
    val pomoLongBreakMin: Int = 15,
    val pomoSessionsBeforeLong: Int = 4,
    val clockStyle: ClockStyle = ClockStyle.DIGITAL,
    val clockFont: ClockFont = ClockFont.JETBRAINS_MONO,
    val clockDigitColorHex: String = "#F8FAFC",
    val clockShowSeconds: Boolean = true,
    val clockShowDate: Boolean = true,
    val clockShowTask: Boolean = true,
    val alarmSound: AlarmSound = AlarmSound.CHIME,
    val alarmVolume: Float = 0.8f,
    val notifyTasks: Boolean = true,
    val notifyPrayers: Boolean = true,
    val notifyPomodoro: Boolean = true,
    val language: AppLanguage = AppLanguage.EN,
    val seeded: Boolean = false
) {
    fun visibleTabs(): List<NavTab> {
        val base = navOrder.distinct().let { ordered ->
            val missing = NavTab.entries.filter { it !in ordered }
            ordered + missing
        }
        return base.filter { tab ->
            when (tab) {
                NavTab.SETTINGS -> true // Always accessible
                NavTab.NAMAZ -> namazEnabled && tab !in hiddenNavTabs
                else -> tab !in hiddenNavTabs
            }
        }
    }
}

object DefaultSeedData {
    val presetAccentColors = listOf(
        "#10B981", // Emerald
        "#3B82F6", // Azure Blue
        "#8B5CF6", // Violet
        "#F59E0B", // Amber Gold
        "#F43F5E", // Rose Coral
        "#06B6D4", // Cyan Teal
        "#EC4899", // Magenta
        "#84CC16"  // Lime
    )

    val presetClockColors = listOf(
        "#F8FAFC", // Pure Ice White
        "#10B981", // Emerald
        "#38BDF8", // Sky Blue
        "#FBBF24", // Warm Amber
        "#F43F5E", // Coral Red
        "#A78BFA", // Soft Lavender
        "#A3E635"  // Neon Lime
    )

    val defaultCategories = listOf(
        CategoryEntity("cat_wakeup", "Wake up", "#F59E0B", isDefault = true, sortOrder = 0),
        CategoryEntity("cat_namaz", "Namaz", "#10B981", isDefault = true, isNamazCategory = true, sortOrder = 1),
        CategoryEntity("cat_study", "Study", "#3B82F6", isDefault = true, sortOrder = 2),
        CategoryEntity("cat_work", "Work", "#8B5CF6", isDefault = true, sortOrder = 3),
        CategoryEntity("cat_exercise", "Exercise", "#EF4444", isDefault = true, sortOrder = 4),
        CategoryEntity("cat_meal", "Meal", "#EC4899", isDefault = true, sortOrder = 5),
        CategoryEntity("cat_sleep", "Sleep", "#6366F1", isDefault = true, sortOrder = 6),
        CategoryEntity("cat_other", "Other", "#64748B", isDefault = true, sortOrder = 7)
    )

    val defaultTasks = listOf(
        TaskEntity("task_1", "Wake up", 4 * 60 + 45, 5 * 60, "cat_wakeup"),
        TaskEntity("task_2", "Fajr", 5 * 60, 5 * 60 + 30, "cat_namaz"),
        TaskEntity("task_3", "Study", 8 * 60, 11 * 60, "cat_study"),
        TaskEntity("task_4", "Dhuhr", 12 * 60 + 30, 13 * 60, "cat_namaz"),
        TaskEntity("task_5", "Lunch", 13 * 60, 13 * 60 + 45, "cat_meal"),
        TaskEntity("task_6", "Asr", 16 * 60, 16 * 60 + 30, "cat_namaz"),
        TaskEntity("task_7", "Study", 16 * 60 + 30, 17 * 60 + 40, "cat_study"),
        TaskEntity("task_8", "Maghrib", 17 * 60 + 45, 18 * 60 + 15, "cat_namaz"),
        TaskEntity("task_9", "Isha", 19 * 60 + 15, 19 * 60 + 45, "cat_namaz"),
        TaskEntity("task_10", "Sleep", 22 * 60 + 30, 23 * 60 + 59, "cat_sleep")
    )

    val defaultPrayerTimes = PrayerKey.entries.map { key ->
        PrayerTimeEntity(
            prayerKey = key.name,
            timeMinutes = key.defaultMinutes,
            notifyEnabled = true,
            sortOrder = key.order
        )
    }
}
