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
import com.example.nastolki.models.MatchListItem
import com.example.nastolki.models.MatchParticipantRow
import com.example.nastolki.models.MatchPlayerCrossRef
import com.example.nastolki.models.Player
import com.example.nastolki.models.PlayerRating
import com.example.nastolki.models.StatsData
import com.example.nastolki.utils.EloRating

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

    /** Добавляет нового игрока и возвращает его вместе с присвоенным id. */
    suspend fun createPlayer(name: String): Player {
        val trimmed = name.trim()
        val id = playerDao.insert(Player(name = trimmed))
        return Player(id = id, name = trimmed)
    }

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

    // ---- Партии ---------------------------------------------------------

    fun observeMatchList(): LiveData<List<MatchListItem>> = matchDao.observeMatchList()

    fun observeGamesCount(): LiveData<Int> = gameDao.observeGamesCount()

    suspend fun getMatch(matchId: Long): Match? = matchDao.getMatch(matchId)

    suspend fun getParticipants(matchId: Long): List<MatchParticipantRow> =
        matchDao.getParticipants(matchId)

    suspend fun getAllGames(): List<Game> = gameDao.getAllGames()

    /**
     * Сохраняет партию вместе со списком участников одной транзакцией: при
     * правке старый состав сначала удаляется, иначе в промежуточной таблице
     * остались бы игроки, которых убрали из партии.
     */
    suspend fun saveMatch(match: Match, participants: List<MatchPlayerCrossRef>): Long =
        db.withTransaction {
            val matchId = if (match.id == 0L) {
                matchDao.insertMatch(match)
            } else {
                matchDao.updateMatch(match)
                matchDao.clearPlayersForMatch(match.id)
                match.id
            }
            matchDao.insertMatchPlayers(participants.map { it.copy(matchId = matchId) })
            matchId
        }

    suspend fun deleteMatch(match: Match) = matchDao.deleteMatch(match)

    // ---- Статистика ------------------------------------------------------

    /**
     * Собирает данные экрана статистики. Запросы выполняются один раз за
     * пересчёт, а не по одному на каждый показатель на экране.
     */
    suspend fun loadStats(currentUserId: Long): StatsData = StatsData(
        gamesCount = gameDao.count(),
        matchesCount = matchDao.count(),
        results = matchDao.getPersonalResults(currentUserId),
        averageDurationMinutes = matchDao.getAverageDuration()?.toInt() ?: 0,
        topGames = matchDao.getMatchesPerGame(TOP_GAMES_LIMIT)
    )

    /**
     * Рейтинг игроков (изюминка проекта). В таблицу попадают только те, кто
     * сыграл не меньше [minMatches] партий — порог задаётся в настройках.
     */
    suspend fun loadPlayerRatings(minMatches: Int): List<PlayerRating> =
        EloRating.calculate(matchDao.getAllParticipations())
            .filter { it.matches >= minMatches }

    /** Удаляет всю историю партий; игры и игроки остаются. */
    suspend fun clearMatchHistory() = matchDao.deleteAllMatches()

    companion object {

        /** Сколько игр показывать на столбчатой диаграмме. */
        private const val TOP_GAMES_LIMIT = 5

        /** Id, который используется, пока владелец приложения неизвестен. */
        const val NO_USER = -1L
    }
}
