package com.example.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class DailyPlusRepository(
    private val dao: DailyPlusDao,
    val settingsRepo: SettingsRepository
) {
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val tasks: Flow<List<TaskEntity>> = dao.observeTasks()
    val completions: Flow<List<TaskCompletionEntity>> = dao.observeAllCompletions()
    val prayerTimes: Flow<List<PrayerTimeEntity>> = dao.observePrayerTimes()
    val prayerLogs: Flow<List<PrayerLogEntity>> = dao.observeAllPrayerLogs()
    val pomodoroSessions: Flow<List<PomodoroSessionEntity>> = dao.observeAllPomodoroSessions()
    val settings: Flow<AppSettings> = settingsRepo.settingsFlow

    suspend fun ensureSeeded() {
        val currentSettings = settingsRepo.getSettingsOnce()
        val existingCats = dao.getCategoriesOnce()
        val existingPrayers = dao.getPrayerTimesOnce()
        if (!currentSettings.seeded || existingCats.isEmpty()) {
            if (existingCats.isEmpty()) {
                dao.upsertCategories(DefaultSeedData.defaultCategories)
            }
            if (dao.getTasksOnce().isEmpty()) {
                dao.upsertTasks(DefaultSeedData.defaultTasks)
            }
            if (existingPrayers.isEmpty()) {
                dao.upsertPrayerTimes(DefaultSeedData.defaultPrayerTimes)
            }
            settingsRepo.updateSettings { it.copy(seeded = true) }
        } else if (existingPrayers.isEmpty()) {
            dao.upsertPrayerTimes(DefaultSeedData.defaultPrayerTimes)
        }
    }

    suspend fun saveTask(task: TaskEntity) = dao.upsertTask(task)

    suspend fun deleteTask(taskId: String) {
        dao.deleteTaskById(taskId)
        dao.deleteCompletionsForTask(taskId)
    }

    suspend fun setTaskCompleted(dateKey: String, taskId: String, completed: Boolean) {
        if (completed) {
            dao.insertCompletion(TaskCompletionEntity(dateKey = dateKey, taskId = taskId))
        } else {
            dao.deleteCompletion(dateKey = dateKey, taskId = taskId)
        }
    }

    suspend fun saveCategory(category: CategoryEntity) = dao.upsertCategory(category)

    suspend fun deleteCategory(categoryId: String) {
        // Reassign tasks to "cat_other" or any remaining non-deleted category
        val remaining = dao.getCategoriesOnce().filter { it.id != categoryId }
        val fallback = remaining.firstOrNull { it.id == "cat_other" }?.id
            ?: remaining.firstOrNull()?.id
            ?: "cat_other"
        if (remaining.isEmpty()) {
            dao.upsertCategory(CategoryEntity("cat_other", "Other", "#64748B", isDefault = true, sortOrder = 7))
        }
        dao.reassignTaskCategory(categoryId, fallback)
        dao.deleteCategoryById(categoryId)
    }

    suspend fun savePrayerTime(prayerTime: PrayerTimeEntity) = dao.upsertPrayerTime(prayerTime)

    suspend fun setPrayerPrayed(dateKey: String, prayerKey: String, prayed: Boolean) {
        dao.upsertPrayerLog(PrayerLogEntity(dateKey = dateKey, prayerKey = prayerKey, prayed = prayed))
    }

    suspend fun recordPomodoroSession(
        dateKey: String,
        taskId: String?,
        taskTitle: String?,
        durationMinutes: Int
    ) {
        dao.insertPomodoroSession(
            PomodoroSessionEntity(
                id = UUID.randomUUID().toString(),
                dateKey = dateKey,
                taskId = taskId,
                taskTitle = taskTitle,
                durationMinutes = durationMinutes,
                completedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settingsRepo.updateSettings(transform)
    }

    suspend fun resetAllToDefaults() {
        dao.clearCompletions()
        dao.clearTasks()
        dao.clearCategories()
        dao.clearPrayerLogs()
        dao.clearPrayerTimes()
        dao.clearPomodoroSessions()
        dao.upsertCategories(DefaultSeedData.defaultCategories)
        dao.upsertTasks(DefaultSeedData.defaultTasks)
        dao.upsertPrayerTimes(DefaultSeedData.defaultPrayerTimes)
        settingsRepo.resetSettings(keepSeeded = true)
    }

    suspend fun exportToJson(): String {
        val settings = settingsRepo.getSettingsOnce()
        val cats = dao.getCategoriesOnce()
        val taskList = dao.getTasksOnce()
        val comps = dao.getAllCompletionsOnce()
        val prayers = dao.getPrayerTimesOnce()
        val logs = dao.getAllPrayerLogsOnce()
        val pomos = dao.getAllPomodoroSessionsOnce()

        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val s = JSONObject().apply {
            put("namazEnabled", settings.namazEnabled)
            put("themeMode", settings.themeMode.name)
            put("accentColorHex", settings.accentColorHex)
            put("fontSize", settings.fontSize.name)
            put("appName", settings.appName)
            put("tagline", settings.tagline)
            put("is24Hour", settings.is24Hour)
            put("weekStartDay", settings.weekStartDay.name)
            put("navOrder", JSONArray(settings.navOrder.map { it.name }))
            put("hiddenNavTabs", JSONArray(settings.hiddenNavTabs.map { it.name }))
            put("pomoFocusMin", settings.pomoFocusMin)
            put("pomoShortBreakMin", settings.pomoShortBreakMin)
            put("pomoLongBreakMin", settings.pomoLongBreakMin)
            put("pomoSessionsBeforeLong", settings.pomoSessionsBeforeLong)
            put("clockStyle", settings.clockStyle.name)
            put("clockFont", settings.clockFont.name)
            put("clockDigitColorHex", settings.clockDigitColorHex)
            put("clockShowSeconds", settings.clockShowSeconds)
            put("clockShowDate", settings.clockShowDate)
            put("clockShowTask", settings.clockShowTask)
            put("alarmSound", settings.alarmSound.name)
            put("alarmVolume", settings.alarmVolume.toDouble())
            put("notifyTasks", settings.notifyTasks)
            put("notifyPrayers", settings.notifyPrayers)
            put("notifyPomodoro", settings.notifyPomodoro)
            put("language", settings.language.name)
        }
        root.put("settings", s)

        root.put("categories", JSONArray().apply {
            cats.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("colorHex", c.colorHex)
                    put("isDefault", c.isDefault)
                    put("isNamazCategory", c.isNamazCategory)
                    put("sortOrder", c.sortOrder)
                })
            }
        })

        root.put("tasks", JSONArray().apply {
            taskList.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("startMinutes", t.startMinutes)
                    put("endMinutes", t.endMinutes)
                    put("categoryId", t.categoryId)
                    put("repeatType", t.repeatType)
                    put("repeatDaysCsv", t.repeatDaysCsv)
                })
            }
        })

        root.put("completions", JSONArray().apply {
            comps.forEach { c ->
                put(JSONObject().apply {
                    put("dateKey", c.dateKey)
                    put("taskId", c.taskId)
                    put("completedAt", c.completedAt)
                })
            }
        })

        root.put("prayerTimes", JSONArray().apply {
            prayers.forEach { p ->
                put(JSONObject().apply {
                    put("prayerKey", p.prayerKey)
                    put("timeMinutes", p.timeMinutes)
                    put("notifyEnabled", p.notifyEnabled)
                    put("sortOrder", p.sortOrder)
                })
            }
        })

        root.put("prayerLogs", JSONArray().apply {
            logs.forEach { l ->
                put(JSONObject().apply {
                    put("dateKey", l.dateKey)
                    put("prayerKey", l.prayerKey)
                    put("prayed", l.prayed)
                    put("updatedAt", l.updatedAt)
                })
            }
        })

        root.put("pomodoroSessions", JSONArray().apply {
            pomos.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("dateKey", p.dateKey)
                    put("taskId", p.taskId ?: JSONObject.NULL)
                    put("taskTitle", p.taskTitle ?: JSONObject.NULL)
                    put("durationMinutes", p.durationMinutes)
                    put("completedAt", p.completedAt)
                })
            }
        })

        return root.toString(2)
    }

    suspend fun importFromJson(jsonText: String): Result<Unit> = runCatching {
        val root = JSONObject(jsonText)
        val def = AppSettings(seeded = true)

        val importedSettings = root.optJSONObject("settings")?.let { s ->
            val navOrderArr = s.optJSONArray("navOrder")
            val navOrder = if (navOrderArr != null && navOrderArr.length() > 0) {
                (0 until navOrderArr.length()).mapNotNull { i ->
                    runCatching { NavTab.valueOf(navOrderArr.getString(i)) }.getOrNull()
                }.ifEmpty { def.navOrder }
            } else def.navOrder

            val hiddenArr = s.optJSONArray("hiddenNavTabs")
            val hiddenTabs = if (hiddenArr != null) {
                (0 until hiddenArr.length()).mapNotNull { i ->
                    runCatching { NavTab.valueOf(hiddenArr.getString(i)) }.getOrNull()
                }.toSet()
            } else emptySet()

            AppSettings(
                namazEnabled = s.optBoolean("namazEnabled", def.namazEnabled),
                themeMode = runCatching { ThemeMode.valueOf(s.optString("themeMode", def.themeMode.name)) }.getOrDefault(def.themeMode),
                accentColorHex = s.optString("accentColorHex", def.accentColorHex),
                fontSize = runCatching { FontSizeOption.valueOf(s.optString("fontSize", def.fontSize.name)) }.getOrDefault(def.fontSize),
                appName = s.optString("appName", def.appName).ifBlank { "Daily Plus" },
                tagline = s.optString("tagline", def.tagline),
                is24Hour = s.optBoolean("is24Hour", def.is24Hour),
                weekStartDay = runCatching { WeekStartDay.valueOf(s.optString("weekStartDay", def.weekStartDay.name)) }.getOrDefault(def.weekStartDay),
                navOrder = navOrder,
                hiddenNavTabs = hiddenTabs,
                pomoFocusMin = s.optInt("pomoFocusMin", def.pomoFocusMin).coerceIn(1, 180),
                pomoShortBreakMin = s.optInt("pomoShortBreakMin", def.pomoShortBreakMin).coerceIn(1, 60),
                pomoLongBreakMin = s.optInt("pomoLongBreakMin", def.pomoLongBreakMin).coerceIn(1, 90),
                pomoSessionsBeforeLong = s.optInt("pomoSessionsBeforeLong", def.pomoSessionsBeforeLong).coerceIn(1, 12),
                clockStyle = runCatching { ClockStyle.valueOf(s.optString("clockStyle", def.clockStyle.name)) }.getOrDefault(def.clockStyle),
                clockFont = runCatching { ClockFont.valueOf(s.optString("clockFont", def.clockFont.name)) }.getOrDefault(def.clockFont),
                clockDigitColorHex = s.optString("clockDigitColorHex", def.clockDigitColorHex),
                clockShowSeconds = s.optBoolean("clockShowSeconds", def.clockShowSeconds),
                clockShowDate = s.optBoolean("clockShowDate", def.clockShowDate),
                clockShowTask = s.optBoolean("clockShowTask", def.clockShowTask),
                alarmSound = runCatching { AlarmSound.valueOf(s.optString("alarmSound", def.alarmSound.name)) }.getOrDefault(def.alarmSound),
                alarmVolume = s.optDouble("alarmVolume", def.alarmVolume.toDouble()).toFloat().coerceIn(0f, 1f),
                notifyTasks = s.optBoolean("notifyTasks", def.notifyTasks),
                notifyPrayers = s.optBoolean("notifyPrayers", def.notifyPrayers),
                notifyPomodoro = s.optBoolean("notifyPomodoro", def.notifyPomodoro),
                language = runCatching { AppLanguage.valueOf(s.optString("language", def.language.name)) }.getOrDefault(def.language),
                seeded = true
            )
        }

        val cats = mutableListOf<CategoryEntity>()
        root.optJSONArray("categories")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                cats.add(
                    CategoryEntity(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        colorHex = o.optString("colorHex", "#64748B"),
                        isDefault = o.optBoolean("isDefault", false),
                        isNamazCategory = o.optBoolean("isNamazCategory", false),
                        sortOrder = o.optInt("sortOrder", i)
                    )
                )
            }
        }

        val taskList = mutableListOf<TaskEntity>()
        root.optJSONArray("tasks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                taskList.add(
                    TaskEntity(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        startMinutes = o.optInt("startMinutes", 0).coerceIn(0, 1439),
                        endMinutes = o.optInt("endMinutes", 30).coerceIn(0, 1439),
                        categoryId = o.optString("categoryId", "cat_other"),
                        repeatType = o.optString("repeatType", RepeatType.EVERY_DAY.name),
                        repeatDaysCsv = o.optString("repeatDaysCsv", "1,2,3,4,5,6,7")
                    )
                )
            }
        }

        val comps = mutableListOf<TaskCompletionEntity>()
        root.optJSONArray("completions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                comps.add(
                    TaskCompletionEntity(
                        dateKey = o.getString("dateKey"),
                        taskId = o.getString("taskId"),
                        completedAt = o.optLong("completedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val prayers = mutableListOf<PrayerTimeEntity>()
        root.optJSONArray("prayerTimes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                prayers.add(
                    PrayerTimeEntity(
                        prayerKey = o.getString("prayerKey"),
                        timeMinutes = o.optInt("timeMinutes", 300).coerceIn(0, 1439),
                        notifyEnabled = o.optBoolean("notifyEnabled", true),
                        sortOrder = o.optInt("sortOrder", i)
                    )
                )
            }
        }

        val logs = mutableListOf<PrayerLogEntity>()
        root.optJSONArray("prayerLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                logs.add(
                    PrayerLogEntity(
                        dateKey = o.getString("dateKey"),
                        prayerKey = o.getString("prayerKey"),
                        prayed = o.optBoolean("prayed", false),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val pomos = mutableListOf<PomodoroSessionEntity>()
        root.optJSONArray("pomodoroSessions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                pomos.add(
                    PomodoroSessionEntity(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        dateKey = o.getString("dateKey"),
                        taskId = if (o.isNull("taskId")) null else o.optString("taskId"),
                        taskTitle = if (o.isNull("taskTitle")) null else o.optString("taskTitle"),
                        durationMinutes = o.optInt("durationMinutes", 25),
                        completedAt = o.optLong("completedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        if (cats.isNotEmpty()) {
            dao.clearCategories()
            dao.upsertCategories(cats)
        }
        if (root.has("tasks")) {
            dao.clearTasks()
            dao.upsertTasks(taskList)
        }
        if (root.has("completions")) {
            dao.clearCompletions()
            dao.insertCompletions(comps)
        }
        if (prayers.isNotEmpty()) {
            dao.clearPrayerTimes()
            dao.upsertPrayerTimes(prayers)
        }
        if (root.has("prayerLogs")) {
            dao.clearPrayerLogs()
            dao.upsertPrayerLogs(logs)
        }
        if (root.has("pomodoroSessions")) {
            dao.clearPomodoroSessions()
            dao.insertPomodoroSessions(pomos)
        }
        if (importedSettings != null) {
            settingsRepo.saveSettings(importedSettings)
        }
    }
}
