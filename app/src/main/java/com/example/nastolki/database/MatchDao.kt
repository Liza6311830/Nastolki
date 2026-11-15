package com.example.nastolki.database

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.nastolki.models.GameStats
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

    // ---- Показатели по одной игре --------------------------------------

    /**
     * Сыграно партий, побед и поражений владельца приложения и его лучший
     * результат в этой игре. Партии считаются через `COUNT(DISTINCT m.id)`,
     * иначе join на участников задвоил бы их.
     */
    @Query(
        """
        SELECT
          COUNT(DISTINCT m.id) AS matchesPlayed,
          COALESCE(SUM(CASE WHEN cr.isWinner = 1 AND cr.playerId = :currentUserId
                            THEN 1 ELSE 0 END), 0) AS wins,
          COALESCE(SUM(CASE WHEN cr.isWinner = 0 AND cr.playerId = :currentUserId
                            THEN 1 ELSE 0 END), 0) AS losses,
          MAX(CASE WHEN cr.playerId = :currentUserId THEN cr.score END) AS bestScore
        FROM matches m
        LEFT JOIN match_player_cross_ref cr ON cr.matchId = m.id
        WHERE m.gameId = :gameId
        """
    )
    fun observeStatsForGame(gameId: Long, currentUserId: Long): LiveData<GameStats>

    @Query("SELECT * FROM matches WHERE gameId = :gameId ORDER BY dateMillis DESC")
    fun observeMatchesForGame(gameId: Long): LiveData<List<Match>>
}
