package com.example.nastolki.models

/**
 * Строка списка «Игры»: сама игра плюс агрегаты, которые показывает карточка
 * (сыграно партий и сколько из них выиграл владелец приложения).
 */
data class GameListItem(
    val id: Long,
    val name: String,
    val genre: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val imageResName: String?,
    val matchesCount: Int,
    val winsCount: Int
) {
    val winRatePercent: Int
        get() = if (matchesCount == 0) 0 else (winsCount * 100) / matchesCount
}

/** Сводка по коллекции — три чипа в верхней части экрана «Игры». */
data class CollectionSummary(
    val gamesCount: Int,
    val matchesCount: Int,
    val winsCount: Int
)

/** Показатели в верхней части карточки игры. */
data class GameStats(
    val matchesPlayed: Int,
    val wins: Int,
    val losses: Int,
    val bestScore: Int?
) {
    val winRatePercent: Int
        get() = if (matchesPlayed == 0) 0 else (wins * 100) / matchesPlayed
}

/** Строка в списке «История партий» на карточке игры. */
data class MatchHistoryItem(
    val matchId: Long,
    val dateMillis: Long,
    val durationMinutes: Int,
    /** null — победитель в партии не отмечен (например, кооператив). */
    val didCurrentUserWin: Boolean?,
    /** Например: «Ярослав (124), Аня (98), Миша (76)». */
    val playersSummary: String
)

/** Строка списка «Партии». */
data class MatchListItem(
    val matchId: Long,
    val gameId: Long,
    val gameName: String,
    val dateMillis: Long,
    val durationMinutes: Int,
    val playersCount: Int,
    /** null — победитель не отмечен (кооперативная партия или ничья). */
    val winnerName: String?
)

/** Участник партии в том виде, в каком он лежит в базе. */
data class MatchParticipantRow(
    val playerId: Long,
    val playerName: String,
    val score: Int,
    val isWinner: Boolean
)

/**
 * Участник в форме партии. Очки хранятся строкой — это то, что ввёл
 * пользователь; в число их превращает валидатор перед сохранением.
 */
data class MatchParticipantInput(
    val playerId: Long,
    val playerName: String,
    val score: String = "",
    val isWinner: Boolean = false
)

/** Личные результаты владельца приложения — данные круговой диаграммы. */
data class PersonalResults(
    val wins: Int,
    val losses: Int,
    /** Партии, в которых победитель не отмечен (кооператив или ничья). */
    val withoutWinner: Int
)

/** Пара «подпись — число» для столбчатой диаграммы. */
data class NameValue(
    val label: String,
    val value: Int
)

/** Всё, что показывает экран статистики. */
data class StatsData(
    val gamesCount: Int,
    val matchesCount: Int,
    val results: PersonalResults,
    val averageDurationMinutes: Int,
    val topGames: List<NameValue>
) {
    /** Процент побед считается от партий, где победитель был определён. */
    val winRatePercent: Int
        get() {
            val decided = results.wins + results.losses
            return if (decided == 0) 0 else (results.wins * 100) / decided
        }

    val favoriteGame: String?
        get() = topGames.firstOrNull()?.label

    val isEmpty: Boolean
        get() = matchesCount == 0
}

/**
 * Одно участие в партии — исходные данные для расчёта рейтинга.
 * Строки приходят из базы по возрастанию даты: рейтинг Эло считается
 * последовательно, партия за партией.
 */
data class ParticipationRow(
    val matchId: Long,
    val playerId: Long,
    val playerName: String,
    val score: Int,
    val isWinner: Boolean,
    val dateMillis: Long
)

/** Строка таблицы рейтинга игроков. */
data class PlayerRating(
    val playerId: Long,
    val name: String,
    val rating: Int,
    val matches: Int,
    val wins: Int
) {
    val winRatePercent: Int
        get() = if (matches == 0) 0 else (wins * 100) / matches
}
