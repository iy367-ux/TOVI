package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WalletAppEntity::class,
        PurposefulSessionEntity::class,
        InterruptionEventEntity::class,
        ReturnCueEntity::class,
        DailySnapshotEntity::class,
        InterventionScheduleEntity::class,
        RoutineEntity::class,
        RoutineItemEntity::class,
        PersonalGoalEntity::class,
        JournalEntryEntity::class,
        HealthyAlternativeEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ToviDatabase : RoomDatabase() {
    abstract fun toviDao(): ToviDao

    companion object {
        @Volatile
        private var INSTANCE: ToviDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE purposeful_sessions ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE interruption_events ADD COLUMN styleUsed TEXT NOT NULL DEFAULT 'BREATHE'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS intervention_schedules (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        daysCsv TEXT NOT NULL,
                        startMinuteOfDay INTEGER NOT NULL,
                        endMinuteOfDay INTEGER NOT NULL,
                        preferredStyle TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS routines (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        period TEXT NOT NULL,
                        scheduledTimeLabel TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS routine_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        routineId INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        durationMinutes INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        isEnabled INTEGER NOT NULL,
                        isSkippedToday INTEGER NOT NULL,
                        lastCompletedDateKey TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS personal_goals (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        note TEXT NOT NULL,
                        targetDaysPerWeek INTEGER NOT NULL,
                        checkInsThisWeek INTEGER NOT NULL,
                        isActive INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS journal_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        mood TEXT NOT NULL,
                        intention TEXT NOT NULL,
                        distraction TEXT NOT NULL,
                        nextTime TEXT NOT NULL,
                        linkedContext TEXT NOT NULL,
                        timestampMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS healthy_alternatives (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        hint TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ToviDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ToviDatabase::class.java,
                    "tovi_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
