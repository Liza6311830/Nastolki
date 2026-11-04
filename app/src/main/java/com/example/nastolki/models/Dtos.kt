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
