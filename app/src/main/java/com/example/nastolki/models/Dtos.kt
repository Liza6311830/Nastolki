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
