package com.example.nastolki.repository

import androidx.lifecycle.LiveData
import androidx.room.withTransaction
import com.example.nastolki.database.AppDatabase
import com.example.nastolki.database.DatabaseSeeder
import com.example.nastolki.models.CollectionSummary
import com.example.nastolki.models.Game
import com.example.nastolki.models.GameListItem
import com.example.nastolki.models.GameStats
import com.example.nastolki.models.Match
import com.example.nastolki.models.Player

/**
 * Единая точка доступа к данным: ViewModel'и работают только с репозиторием и
 * ничего не знают про Room и DAO — так требует архитектура MVVM из ТЗ.
 *
 * Агрегаты (победы, личная статистика) считаются относительно игрока-владельца
 * приложения, поэтому его id запрашивается через [getCurrentUserId] и дальше
 * передаётся в запросы.
 */
class GameRepository(private val db: AppDatabase) {

    private val gameDao = db.gameDao()
    private val matchDao = db.matchDao()
    private val playerDao = db.playerDao()

    // ---- Демо-данные ----------------------------------------------------

    /**
     * Наполняет базу демо-коллекцией, если она пуста. Вся вставка идёт одной
     * транзакцией: при ошибке в базе не останется половины данных.
     */
    suspend fun seedDemoDataIfEmpty() {
        if (gameDao.count() > 0 || playerDao.count() > 0) return
        db.withTransaction { DatabaseSeeder.seed(db) }
    }

    // ---- Игроки ---------------------------------------------------------

    /** [NO_USER], если профиль владельца ещё не создан. */
    suspend fun getCurrentUserId(): Long = playerDao.getCurrentUserId() ?: NO_USER

    suspend fun getPlayers(): List<Player> = playerDao.getAllPlayers()

    // ---- Игры -----------------------------------------------------------

    /**
     * Список игр с поиском, фильтрами и сортировкой. Строка поиска
     * приводится к нижнему регистру здесь — запрос сравнивает её с
     * нормализованным названием игры.
     */
    fun observeGameList(
        query: String,
        genreFilter: String,
        difficultyFilter: String,
        sortColumn: String,
        currentUserId: Long
    ): LiveData<List<GameListItem>> = gameDao.observeGameList(
        query = query.trim().lowercase(),
        genreFilter = genreFilter,
        difficultyFilter = difficultyFilter,
        sortColumn = sortColumn,
        currentUserId = currentUserId
    )

    fun observeSummary(currentUserId: Long): LiveData<CollectionSummary> =
        gameDao.observeSummary(currentUserId)

    suspend fun getGame(gameId: Long): Game? = gameDao.getById(gameId)

    /**
     * Сохраняет игру: новая — вставка, существующая — обновление.
     * Здесь же нормализуются название и поле поиска [Game.nameLower].
     */
    suspend fun saveGame(game: Game): Long {
        val normalized = game.copy(
            name = game.name.trim(),
            nameLower = game.name.trim().lowercase()
        )
        return if (normalized.id == 0L) {
            gameDao.insert(normalized)
        } else {
            gameDao.update(normalized)
            normalized.id
        }
    }

    suspend fun deleteGame(game: Game) = gameDao.delete(game)

    // ---- Карточка игры --------------------------------------------------

    fun observeStatsForGame(gameId: Long, currentUserId: Long): LiveData<GameStats> =
        matchDao.observeStatsForGame(gameId, currentUserId)

    fun observeMatchesForGame(gameId: Long): LiveData<List<Match>> =
        matchDao.observeMatchesForGame(gameId)

    /** Подпись участников партии: «Ярослав (124), Аня (98)». */
    suspend fun getPlayersSummary(matchId: Long): String =
        playerDao.getScoreLinesForMatch(matchId).joinToString(", ")

    /** null, если победитель в партии не отмечен или игрок в ней не участвовал. */
    suspend fun didPlayerWin(matchId: Long, playerId: Long): Boolean? =
        matchDao.getPlayersForMatch(matchId)
            .firstOrNull { it.playerId == playerId }
            ?.isWinner

    companion object {
        /** Id, который используется, пока владелец приложения неизвестен. */
        const val NO_USER = -1L
    }
}
