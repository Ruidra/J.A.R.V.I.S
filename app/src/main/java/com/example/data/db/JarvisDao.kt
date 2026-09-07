package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface JarvisDao {
    // Boss Profile
    @Query("SELECT * FROM boss_profile WHERE id = 1 LIMIT 1")
    fun getBossProfile(): Flow<BossProfileEntity?>

    @Query("SELECT * FROM boss_profile WHERE id = 1 LIMIT 1")
    suspend fun getBossProfileDirect(): BossProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBossProfile(profile: BossProfileEntity)

    // Habits & Learning
    @Query("SELECT * FROM habits ORDER BY executionCount DESC")
    fun getAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE habitKey = :key AND hourOfDay = :hour LIMIT 1")
    suspend fun getHabit(key: String, hour: Int): HabitEntity?

    @Query("SELECT * FROM habits WHERE hourOfDay = :hour ORDER BY executionCount DESC LIMIT 3")
    suspend fun getTopHabitsForHour(hour: Int): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    // Water Intake
    @Query("SELECT * FROM water_logs WHERE timestamp >= :sinceTimestamp ORDER BY timestamp DESC")
    fun getWaterLogsSince(sinceTimestamp: Long): Flow<List<WaterIntakeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterIntake(log: WaterIntakeEntity)

    // Command Logs
    @Query("SELECT * FROM command_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentCommandLogs(limit: Int = 25): Flow<List<CommandLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommandLog(log: CommandLogEntity)

    @Query("DELETE FROM command_logs")
    suspend fun clearCommandLogs()

    // Research Dossiers
    @Query("SELECT * FROM research_dossiers ORDER BY timestamp DESC")
    fun getAllResearchDossiers(): Flow<List<ResearchDossierEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResearchDossier(dossier: ResearchDossierEntity)

    @Query("DELETE FROM research_dossiers WHERE id = :id")
    suspend fun deleteResearchDossier(id: Long)
}
