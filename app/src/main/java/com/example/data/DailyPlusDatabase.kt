package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CategoryEntity::class,
        TaskEntity::class,
        TaskCompletionEntity::class,
        PrayerTimeEntity::class,
        PrayerLogEntity::class,
        PomodoroSessionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DailyPlusDatabase : RoomDatabase() {
    abstract fun dao(): DailyPlusDao

    companion object {
        @Volatile
        private var INSTANCE: DailyPlusDatabase? = null

        fun getInstance(context: Context): DailyPlusDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DailyPlusDatabase::class.java,
                    "daily_plus_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
