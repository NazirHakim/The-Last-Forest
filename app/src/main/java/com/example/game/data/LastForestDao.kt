package com.example.game.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LastForestDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM run_history ORDER BY timestampMillis DESC")
    fun observeRunHistory(): Flow<List<RunHistoryEntity>>

    @Query("SELECT * FROM run_history ORDER BY score DESC, survivalDurationMs DESC LIMIT 1")
    suspend fun getHighestScoringRun(): RunHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRun(run: RunHistoryEntity)

    @Query("DELETE FROM run_history")
    suspend fun clearRunHistory()

    @Query("DELETE FROM player_profile")
    suspend fun clearProfile()
}
