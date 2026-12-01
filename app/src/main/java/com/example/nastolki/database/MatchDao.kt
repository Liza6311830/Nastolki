package com.example.nastolki.database

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.nastolki.models.GameStats
import com.example.nastolki.models.Match
import com.example.nastolki.models.MatchListItem
import com.example.nastolki.models.MatchParticipantRow
import com.example.nastolki.models.MatchPlayerCrossRef
import com.example.nastolki.models.NameValue
import com.example.nastolki.models.ParticipationRow
import com.example.nastolki.models.PersonalResults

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

    // ---- Экран «Партии» -------------------------------------------------

    /**
     * Все партии от новых к старым: с названием игры, числом участников и
     * именем победителя. Победитель берётся подзапросом, потому что его
     * может и не быть — в кооперативных партиях победителя не отмечают.
     */
    @Query(
        """
        SELECT m.id AS matchId, m.dateMillis AS dateMillis,
               m.durationMinutes AS durationMinutes,
               g.id AS gameId, g.name AS gameName,
               (SELECT COUNT(*) FROM match_player_cross_ref cr
                  WHERE cr.matchId = m.id) AS playersCount,
               (SELECT p.name FROM match_player_cross_ref cr
                  JOIN players p ON p.id = cr.playerId
                  WHERE cr.matchId = m.id AND cr.isWinner = 1 LIMIT 1) AS winnerName
        FROM matches m
        JOIN games g ON g.id = m.gameId
        ORDER BY m.dateMillis DESC
        """
    )
    fun observeMatchList(): LiveData<List<MatchListItem>>

    // ---- Экран «Статистика» ---------------------------------------------

    /**
     * Победы, поражения и партии без победителя у владельца приложения.
     * Поражением считается только партия, в которой победитель был отмечен:
     * иначе кооперативные партии попадали бы в поражения.
     */
    @Query(
        """
        SELECT
          COALESCE(SUM(CASE WHEN cr.isWinner = 1 THEN 1 ELSE 0 END), 0) AS wins,
          COALESCE(SUM(CASE WHEN cr.isWinner = 0 AND EXISTS (
              SELECT 1 FROM match_player_cross_ref w
                WHERE w.matchId = cr.matchId AND w.isWinner = 1) THEN 1 ELSE 0 END), 0) AS losses,
          COALESCE(SUM(CASE WHEN NOT EXISTS (
              SELECT 1 FROM match_player_cross_ref w
                WHERE w.matchId = cr.matchId AND w.isWinner = 1) THEN 1 ELSE 0 END), 0) AS withoutWinner
        FROM match_player_cross_ref cr
        WHERE cr.playerId = :currentUserId
        """
    )
    suspend fun getPersonalResults(currentUserId: Long): PersonalResults

    /** Самые частые игры — данные столбчатой диаграммы. */
    @Query(
        """
        SELECT g.name AS label, COUNT(m.id) AS value
        FROM games g
        JOIN matches m ON m.gameId = g.id
        GROUP BY g.id
        ORDER BY value DESC, g.name ASC
        LIMIT :limit
        """
    )
    suspend fun getMatchesPerGame(limit: Int): List<NameValue>

    /** Средняя длительность партии; null, если партий ещё нет. */
    @Query("SELECT AVG(durationMinutes) FROM matches")
    suspend fun getAverageDuration(): Double?

    /**
     * Все участия по возрастанию даты — исходные данные рейтинга Эло.
     * Рейтинг пересчитывается по всей истории, поэтому важен порядок.
     */
    @Query(
        """
        SELECT cr.matchId AS matchId, cr.playerId AS playerId, p.name AS playerName,
               cr.score AS score, cr.isWinner AS isWinner, m.dateMillis AS dateMillis
        FROM match_player_cross_ref cr
        JOIN matches m ON m.id = cr.matchId
        JOIN players p ON p.id = cr.playerId
        ORDER BY m.dateMillis ASC, cr.matchId ASC
        """
    )
    suspend fun getAllParticipations(): List<ParticipationRow>

    /** Удаляет всю историю партий (действие на экране настроек). */
    @Query("DELETE FROM matches")
    suspend fun deleteAllMatches()

    /** Участники одной партии с именами — для формы редактирования. */
    @Query(
        """
        SELECT cr.playerId AS playerId, p.name AS playerName,
               cr.score AS score, cr.isWinner AS isWinner
        FROM match_player_cross_ref cr
        JOIN players p ON p.id = cr.playerId
        WHERE cr.matchId = :matchId
        ORDER BY cr.isWinner DESC, cr.score DESC
        """
    )
    suspend fun getParticipants(matchId: Long): List<MatchParticipantRow>
}
