package com.example.nastolki.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.nastolki.models.Match
import com.example.nastolki.models.MatchPlayerCrossRef

@Dao
interface MatchDao {

    // ---- CRUD партии ---------------------------------------------------

    @Insert
    suspend fun insertMatch(match: Match): Long

    @Insert
    suspend fun insertMatchPlayers(crossRefs: List<MatchPlayerCrossRef>)

    @Update
    suspend fun updateMatch(match: Match)

    @Delete
    suspend fun deleteMatch(match: Match)

    @Query("SELECT * FROM matches WHERE id = :matchId")
    suspend fun getMatch(matchId: Long): Match?

    @Query("SELECT COUNT(*) FROM matches")
    suspend fun count(): Int

    // ---- Участники партии ----------------------------------------------

    @Query("SELECT * FROM match_player_cross_ref WHERE matchId = :matchId")
    suspend fun getPlayersForMatch(matchId: Long): List<MatchPlayerCrossRef>

    @Query("DELETE FROM match_player_cross_ref WHERE matchId = :matchId")
    suspend fun clearPlayersForMatch(matchId: Long)
}
