package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerSaveDao {
    @Query("SELECT * FROM player_save WHERE userId = :userId")
    fun observeSave(userId: String): Flow<PlayerSaveEntity?>

    @Query("SELECT * FROM player_save WHERE userId = :userId")
    suspend fun getSave(userId: String): PlayerSaveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSave(save: PlayerSaveEntity)

    @Query("DELETE FROM player_save WHERE userId = :userId")
    suspend fun clearSave(userId: String)
}
