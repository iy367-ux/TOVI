package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ToviDao {
    // Wallet Apps
    @Query("SELECT * FROM wallet_apps ORDER BY appLabel ASC")
    fun observeWalletApps(): Flow<List<WalletAppEntity>>

    @Query("SELECT * FROM wallet_apps ORDER BY appLabel ASC")
    suspend fun getWalletAppsNow(): List<WalletAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWalletApp(app: WalletAppEntity)

    @Query("UPDATE wallet_apps SET softCapMinutes = :softCapMinutes WHERE packageName = :packageName")
    suspend fun updateWalletAppSoftCap(packageName: String, softCapMinutes: Int)

    @Query("DELETE FROM wallet_apps WHERE packageName = :packageName")
    suspend fun removeWalletApp(packageName: String)

    // Purposeful Sessions
    @Query("SELECT * FROM purposeful_sessions ORDER BY startedAtMillis DESC")
    fun observeSessions(): Flow<List<PurposefulSessionEntity>>

    @Query("SELECT * FROM purposeful_sessions WHERE status = 'ACTIVE' ORDER BY startedAtMillis DESC LIMIT 1")
    suspend fun getActiveSession(): PurposefulSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: PurposefulSessionEntity): Long

    @Update
    suspend fun updateSession(session: PurposefulSessionEntity)

    @Query("DELETE FROM purposeful_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    // Interruptions & Bypass Log
    @Query("SELECT * FROM interruption_events ORDER BY timestampMillis DESC LIMIT 100")
    fun observeInterruptions(): Flow<List<InterruptionEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInterruption(event: InterruptionEventEntity): Long

    // Return Cues
    @Query("SELECT * FROM return_cues ORDER BY isEnabled DESC, createdAtMillis ASC")
    fun observeReturnCues(): Flow<List<ReturnCueEntity>>

    @Query("SELECT COUNT(*) FROM return_cues")
    suspend fun countReturnCues(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReturnCue(cue: ReturnCueEntity): Long

    @Update
    suspend fun updateReturnCue(cue: ReturnCueEntity)

    @Query("DELETE FROM return_cues WHERE id = :id")
    suspend fun deleteReturnCue(id: Long)

    // Daily Snapshots
    @Query("SELECT * FROM daily_snapshots ORDER BY dateKey DESC LIMIT 14")
    fun observeRecentSnapshots(): Flow<List<DailySnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: DailySnapshotEntity)

    // Intervention Schedules (day-of-week + time-of-day)
    @Query("SELECT * FROM intervention_schedules ORDER BY id ASC")
    fun observeSchedules(): Flow<List<InterventionScheduleEntity>>

    @Query("SELECT * FROM intervention_schedules WHERE isEnabled = 1 ORDER BY id ASC")
    suspend fun getEnabledSchedulesNow(): List<InterventionScheduleEntity>

    @Query("SELECT COUNT(*) FROM intervention_schedules")
    suspend fun countSchedules(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(schedule: InterventionScheduleEntity): Long

    @Query("DELETE FROM intervention_schedules WHERE id = :id")
    suspend fun deleteSchedule(id: Long)

    // Routines & Items
    @Query("SELECT * FROM routines ORDER BY id ASC")
    fun observeRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routine_items ORDER BY routineId ASC, sortOrder ASC, id ASC")
    fun observeRoutineItems(): Flow<List<RoutineItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: RoutineEntity): Long

    @Update
    suspend fun updateRoutine(routine: RoutineEntity)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutine(id: Long)

    @Query("DELETE FROM routine_items WHERE routineId = :routineId")
    suspend fun deleteItemsForRoutine(routineId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineItem(item: RoutineItemEntity): Long

    @Update
    suspend fun updateRoutineItem(item: RoutineItemEntity)

    @Query("DELETE FROM routine_items WHERE id = :id")
    suspend fun deleteRoutineItem(id: Long)

    // Personal Goals
    @Query("SELECT * FROM personal_goals ORDER BY isActive DESC, createdAtMillis DESC")
    fun observeGoals(): Flow<List<PersonalGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: PersonalGoalEntity): Long

    @Update
    suspend fun updateGoal(goal: PersonalGoalEntity)

    @Query("DELETE FROM personal_goals WHERE id = :id")
    suspend fun deleteGoal(id: Long)

    // Journal Entries
    @Query("SELECT * FROM journal_entries ORDER BY timestampMillis DESC LIMIT 200")
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY timestampMillis DESC")
    suspend fun getAllJournalEntriesNow(): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntry(entry: JournalEntryEntity): Long

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteJournalEntry(id: Long)

    // Healthy Alternatives
    @Query("SELECT * FROM healthy_alternatives ORDER BY isEnabled DESC, id ASC")
    fun observeAlternatives(): Flow<List<HealthyAlternativeEntity>>

    @Query("SELECT COUNT(*) FROM healthy_alternatives")
    suspend fun countAlternatives(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlternative(alt: HealthyAlternativeEntity): Long

    @Update
    suspend fun updateAlternative(alt: HealthyAlternativeEntity)

    @Query("DELETE FROM healthy_alternatives WHERE id = :id")
    suspend fun deleteAlternative(id: Long)

    // Clear all local user records
    @Query("DELETE FROM wallet_apps") suspend fun clearWalletApps()
    @Query("DELETE FROM purposeful_sessions") suspend fun clearSessions()
    @Query("DELETE FROM interruption_events") suspend fun clearInterruptions()
    @Query("DELETE FROM daily_snapshots") suspend fun clearSnapshots()
    @Query("DELETE FROM return_cues") suspend fun clearReturnCues()
    @Query("DELETE FROM intervention_schedules") suspend fun clearSchedules()
    @Query("DELETE FROM routine_items") suspend fun clearRoutineItems()
    @Query("DELETE FROM routines") suspend fun clearRoutines()
    @Query("DELETE FROM personal_goals") suspend fun clearGoals()
    @Query("DELETE FROM journal_entries") suspend fun clearJournal()
    @Query("DELETE FROM healthy_alternatives") suspend fun clearAlternatives()
}
