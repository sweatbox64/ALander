package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM level_progress ORDER BY levelNumber ASC")
    fun observeAllLevels(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress ORDER BY levelNumber ASC")
    suspend fun getAllLevelsSnapshot(): List<LevelProgressEntity>

    @Query("SELECT * FROM level_progress WHERE levelNumber = :levelNumber")
    suspend fun getLevel(levelNumber: Int): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevels(levels: List<LevelProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevel(level: LevelProgressEntity)

    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileSnapshot(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM endless_runs ORDER BY totalScore DESC LIMIT 10")
    fun observeTopEndlessRuns(): Flow<List<EndlessRunEntity>>

    @Insert
    suspend fun insertEndlessRun(run: EndlessRunEntity)

    @Query("DELETE FROM endless_runs")
    suspend fun clearEndlessRuns()

    @Query("DELETE FROM level_progress")
    suspend fun clearLevels()

    @Query("DELETE FROM player_profile")
    suspend fun clearProfile()

    @Query("SELECT * FROM realistic_progress ORDER BY contractId ASC")
    fun observeRealisticProgress(): Flow<List<RealisticProgressEntity>>

    @Query("SELECT * FROM realistic_progress ORDER BY contractId ASC")
    suspend fun getRealisticProgressSnapshot(): List<RealisticProgressEntity>

    @Query("SELECT * FROM realistic_progress WHERE contractId = :contractId")
    suspend fun getRealisticContract(contractId: Int): RealisticProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRealisticProgressList(list: List<RealisticProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRealisticProgress(item: RealisticProgressEntity)

    @Query("DELETE FROM realistic_progress")
    suspend fun clearRealisticProgress()
}
