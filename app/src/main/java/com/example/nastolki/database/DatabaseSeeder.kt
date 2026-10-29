package com.example.nastolki.database

import com.example.nastolki.models.Game
import com.example.nastolki.models.Match
import com.example.nastolki.models.MatchPlayerCrossRef
import com.example.nastolki.models.Player
import java.util.Calendar

/**
 * Наполняет пустую базу демо-данными при первом запуске, чтобы экраны не были
 * пустыми на защите. Вызывается из репозитория, а не из колбэка Room:
 * колбэк срабатывает, пока база ещё открывается, и ошибка внутри него уронила
 * бы приложение целиком.
 */
object DatabaseSeeder {

    suspend fun seed(db: AppDatabase) {
        val playerDao = db.playerDao()
        val gameDao = db.gameDao()
        val matchDao = db.matchDao()

        val you = playerDao.insert(Player(name = "Ярослав", isCurrentUser = true))
        val anya = playerDao.insert(Player(name = "Аня"))
        val misha = playerDao.insert(Player(name = "Миша"))
        val vadim = playerDao.insert(Player(name = "Вадим"))

        val carcassonne = gameDao.insert(
            Game(
                name = "Каркассон",
                genre = "Стратегия",
                description = "Классическая настольная игра, в которой игроки пошагово " +
                    "собирают карту средневековой местности из плиток дорог, монастырей и полей.",
                minPlayers = 2,
                maxPlayers = 5,
                durationMinutes = 45,
                difficulty = "Средняя",
                imageResName = "cover_carcassonne"
            )
        )
        val firstAid = gameDao.insert(
            Game(
                name = "Первая помощь",
                genre = "Кооператив",
                description = "Кооперативная игра, в которой игроки совместно проходят " +
                    "сценарии и учатся оказывать первую помощь.",
                minPlayers = 2,
                maxPlayers = 4,
                durationMinutes = 70,
                difficulty = "Легкая",
                imageResName = "cover_first_aid"
            )
        )
        gameDao.insert(
            Game(
                name = "Крылья",
                genre = "Семейная",
                description = "Семейная настольная игра о привлечении птиц в свой заповедник.",
                minPlayers = 1,
                maxPlayers = 5,
                durationMinutes = 60,
                difficulty = "Средняя",
                imageResName = "cover_wingspan"
            )
        )

        addMatch(matchDao, carcassonne, daysAgo(4), 55, listOf(you to 124, anya to 98, misha to 76), winnerId = you)
        addMatch(matchDao, carcassonne, daysAgo(11), 40, listOf(anya to 115, you to 112, vadim to 82), winnerId = anya)
        addMatch(matchDao, carcassonne, daysAgo(20), 50, listOf(you to 130, misha to 90), winnerId = you)
        // Кооперативная партия: победителя нет.
        addMatch(matchDao, firstAid, daysAgo(6), 70, listOf(you to 0, anya to 0, misha to 0, vadim to 0), winnerId = null)
    }

    private suspend fun addMatch(
        matchDao: MatchDao,
        gameId: Long,
        dateMillis: Long,
        durationMinutes: Int,
        scores: List<Pair<Long, Int>>,
        winnerId: Long?
    ) {
        val matchId = matchDao.insertMatch(
            Match(gameId = gameId, dateMillis = dateMillis, durationMinutes = durationMinutes)
        )
        matchDao.insertMatchPlayers(
            scores.map { (playerId, score) ->
                MatchPlayerCrossRef(
                    matchId = matchId,
                    playerId = playerId,
                    score = score,
                    isWinner = playerId == winnerId
                )
            }
        )
    }

    private fun daysAgo(days: Int): Long =
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -days) }.timeInMillis
}
