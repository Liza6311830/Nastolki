package com.example.nastolki.database

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.nastolki.models.CollectionSummary
import com.example.nastolki.models.Game
import com.example.nastolki.models.GameListItem

@Dao
interface GameDao {

    // ---- CRUD ----------------------------------------------------------

    @Insert
    suspend fun insert(game: Game): Long

    @Update
    suspend fun update(game: Game)

    @Delete
    suspend fun delete(game: Game)

    @Query("SELECT * FROM games WHERE id = :gameId")
    suspend fun getById(gameId: Long): Game?

    /** Нужен, чтобы понять, надо ли наполнять базу демо-данными. */
    @Query("SELECT COUNT(*) FROM games")
    suspend fun count(): Int

    @Query("SELECT * FROM games ORDER BY name ASC")
    fun observeAllGames(): LiveData<List<Game>>

    // ---- Список игр с агрегатами ---------------------------------------

    /**
     * Игры вместе с числом партий и числом побед владельца приложения.
     *
     * Партии считаются через `COUNT(DISTINCT m.id)`: из-за второго JOIN
     * на промежуточную таблицу одна партия даёт столько строк, сколько в ней
     * участников, и обычный `COUNT` завысил бы результат.
     */
    @Query(
        """
        SELECT g.id AS id, g.name AS name, g.genre AS genre,
               g.minPlayers AS minPlayers, g.maxPlayers AS maxPlayers,
               g.imageResName AS imageResName,
               COUNT(DISTINCT m.id) AS matchesCount,
               COALESCE(SUM(CASE WHEN cr.isWinner = 1 AND cr.playerId = :currentUserId
                                 THEN 1 ELSE 0 END), 0) AS winsCount
        FROM games g
        LEFT JOIN matches m ON m.gameId = g.id
        LEFT JOIN match_player_cross_ref cr ON cr.matchId = m.id
        GROUP BY g.id
        ORDER BY g.name ASC
        """
    )
    fun observeGameList(currentUserId: Long): LiveData<List<GameListItem>>

    /** Сводка по всей коллекции: игр, партий, побед. */
    @Query(
        """
        SELECT
          (SELECT COUNT(*) FROM games) AS gamesCount,
          (SELECT COUNT(*) FROM matches) AS matchesCount,
          (SELECT COUNT(*) FROM match_player_cross_ref
             WHERE isWinner = 1 AND playerId = :currentUserId) AS winsCount
        """
    )
    fun observeSummary(currentUserId: Long): LiveData<CollectionSummary>
}
