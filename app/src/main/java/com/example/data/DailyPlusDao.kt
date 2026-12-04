package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyPlusDao {
    // Categories
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getCategoriesOnce(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    // Tasks
    @Query("SELECT * FROM tasks ORDER BY startMinutes ASC, endMinutes ASC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY startMinutes ASC, endMinutes ASC")
    suspend fun getTasksOnce(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Query("UPDATE tasks SET categoryId = :fallbackCategoryId WHERE categoryId = :deletedCategoryId")
    suspend fun reassignTaskCategory(deletedCategoryId: String, fallbackCategoryId: String)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: String)

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    // Task completions
    @Query("SELECT * FROM task_completions")
    fun observeAllCompletions(): Flow<List<TaskCompletionEntity>>

    @Query("SELECT * FROM task_completions")
    suspend fun getAllCompletionsOnce(): List<TaskCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletion(completion: TaskCompletionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletions(completions: List<TaskCompletionEntity>)

    @Query("DELETE FROM task_completions WHERE dateKey = :dateKey AND taskId = :taskId")
    suspend fun deleteCompletion(dateKey: String, taskId: String)

    @Query("DELETE FROM task_completions WHERE taskId = :taskId")
    suspend fun deleteCompletionsForTask(taskId: String)

    @Query("DELETE FROM task_completions")
    suspend fun clearCompletions()

    // Prayer times
    @Query("SELECT * FROM prayer_times ORDER BY sortOrder ASC")
    fun observePrayerTimes(): Flow<List<PrayerTimeEntity>>

    @Query("SELECT * FROM prayer_times ORDER BY sortOrder ASC")
    suspend fun getPrayerTimesOnce(): List<PrayerTimeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerTime(prayerTime: PrayerTimeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerTimes(prayerTimes: List<PrayerTimeEntity>)

    @Query("DELETE FROM prayer_times")
    suspend fun clearPrayerTimes()

    // Prayer logs
    @Query("SELECT * FROM prayer_logs")
    fun observeAllPrayerLogs(): Flow<List<PrayerLogEntity>>

    @Query("SELECT * FROM prayer_logs")
    suspend fun getAllPrayerLogsOnce(): List<PrayerLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerLog(log: PrayerLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerLogs(logs: List<PrayerLogEntity>)

    @Query("DELETE FROM prayer_logs")
    suspend fun clearPrayerLogs()

    // Pomodoro sessions
    @Query("SELECT * FROM pomodoro_sessions ORDER BY completedAt DESC")
    fun observeAllPomodoroSessions(): Flow<List<PomodoroSessionEntity>>

    @Query("SELECT * FROM pomodoro_sessions ORDER BY completedAt DESC")
    suspend fun getAllPomodoroSessionsOnce(): List<PomodoroSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPomodoroSession(session: PomodoroSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPomodoroSessions(sessions: List<PomodoroSessionEntity>)

    @Query("DELETE FROM pomodoro_sessions")
    suspend fun clearPomodoroSessions()
}
