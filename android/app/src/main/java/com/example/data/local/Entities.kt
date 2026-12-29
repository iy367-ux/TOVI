package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wallet_apps")
data class WalletAppEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val category: String = "Shared Wallet",
    val softCapMinutes: Int = 0, // 0 means draw purely from shared wallet
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "purposeful_sessions")
data class PurposefulSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val intention: String,
    val description: String = "",
    val category: String,
    val targetMinutes: Int,
    val actualSeconds: Int,
    val status: String, // ACTIVE, COMPLETED, ENDED_EARLY
    val reflection: String = "",
    val startedAtMillis: Long,
    val endedAtMillis: Long? = null
)

@Entity(tableName = "interruption_events")
data class InterruptionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourcePackage: String,
    val appLabel: String,
    val reason: String, // APP_OPEN, RE_INTERVENTION, SCROLL_THRESHOLD, WALLET_LOW, RETURN_CUE, MANUAL_PAUSE
    val outcome: String, // STEPPED_AWAY, CONTINUED_AFTER_PAUSE, EMERGENCY_BYPASS, STARTED_SESSION
    val styleUsed: String = "BREATHE",
    val note: String = "",
    val coolingSecondsTaken: Int = 0,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "return_cues")
data class ReturnCueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val prompt: String,
    val triggerLabel: String,
    val isEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_snapshots")
data class DailySnapshotEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val totalForegroundMinutes: Int,
    val walletMinutesUsed: Int,
    val walletBudgetMinutes: Int,
    val purposefulSessionsCount: Int,
    val pausesTakenCount: Int,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "intervention_schedules")
data class InterventionScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val daysCsv: String, // e.g. "1,2,3,4,5" where Calendar.MONDAY=2, SUNDAY=1 -> ISO 1=Mon..7=Sun
    val startMinuteOfDay: Int, // 0..1439
    val endMinuteOfDay: Int,   // 0..1439 (may be < start for overnight)
    val preferredStyle: String, // InterruptionStyle name
    val isEnabled: Boolean = true
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val period: String, // MORNING, AFTERNOON, EVENING, CUSTOM
    val scheduledTimeLabel: String = "",
    val isEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "routine_items")
data class RoutineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val title: String,
    val durationMinutes: Int = 5,
    val sortOrder: Int = 0,
    val isEnabled: Boolean = true,
    val isSkippedToday: Boolean = false,
    val lastCompletedDateKey: String = ""
)

@Entity(tableName = "personal_goals")
data class PersonalGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    val targetDaysPerWeek: Int = 4,
    val checkInsThisWeek: Int = 0,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mood: String,
    val intention: String = "",
    val distraction: String = "",
    val nextTime: String = "",
    val linkedContext: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "healthy_alternatives")
data class HealthyAlternativeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val hint: String = "",
    val isEnabled: Boolean = true
)
