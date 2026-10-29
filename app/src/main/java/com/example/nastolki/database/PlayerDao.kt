package com.example.nastolki.database

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.nastolki.models.Player

@Dao
interface PlayerDao {

    @Insert
    suspend fun insert(player: Player): Long

    @Update
    suspend fun update(player: Player)

    @Delete
    suspend fun delete(player: Player)

    @Query("SELECT * FROM players ORDER BY name ASC")
    fun observeAllPlayers(): LiveData<List<Player>>

    @Query("SELECT * FROM players ORDER BY name ASC")
    suspend fun getAllPlayers(): List<Player>

    @Query("SELECT COUNT(*) FROM players")
    suspend fun count(): Int

    /** Профиль владельца приложения — вокруг него считается личная статистика. */
    @Query("SELECT * FROM players WHERE isCurrentUser = 1 LIMIT 1")
    suspend fun getCurrentUser(): Player?

    @Query("SELECT id FROM players WHERE isCurrentUser = 1 LIMIT 1")
    suspend fun getCurrentUserId(): Long?
}
