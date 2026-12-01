package com.example.nastolki.utils

import com.example.nastolki.models.ParticipationRow
import com.example.nastolki.models.PlayerRating

/**
 * Изюминка проекта — рейтинг игроков по системе Эло.
 *
 * Обычный процент побед обманчив: игрок, который всегда садится за стол с
 * новичками, наберёт больше побед, чем тот, кто играет с сильными
 * соперниками. Рейтинг Эло учитывает, кого именно удалось обыграть:
 * победа над более сильным игроком добавляет больше очков, чем над слабым.
 *
 * Как считается:
 *  1. Все начинают с [START_RATING].
 *  2. Партии обрабатываются по возрастанию даты.
 *  3. Внутри партии каждый сравнивается с каждым: победитель партии
 *     обыгрывает всех, а если победитель не отмечен (кооператив), игроки
 *     сравниваются по набранным очкам.
 *  4. Изменение рейтинга делится на число соперников, иначе партия впятером
 *     меняла бы рейтинг вчетверо сильнее партии вдвоём.
 *  5. Все изменения внутри одной партии считаются от рейтингов ДО неё —
 *     порядок сравнения пар не влияет на результат.
 *
 * Объект не зависит от Android, поэтому покрыт unit-тестами.
 */
object EloRating {

    /** Стартовый рейтинг нового игрока. */
    const val START_RATING = 1000

    /** Коэффициент: насколько сильно одна партия двигает рейтинг. */
    const val K_FACTOR = 24.0

    fun calculate(participations: List<ParticipationRow>): List<PlayerRating> {
        val ratings = mutableMapOf<Long, Double>()
        val names = mutableMapOf<Long, String>()
        val matchesPlayed = mutableMapOf<Long, Int>()
        val wins = mutableMapOf<Long, Int>()

        // Партии идут в том же порядке, в каком пришли строки, то есть по дате.
        val byMatch = participations.groupBy { it.matchId }
        for ((_, rows) in byMatch) {
            if (rows.size < 2) continue

            rows.forEach { row ->
                ratings.getOrPut(row.playerId) { START_RATING.toDouble() }
                names[row.playerId] = row.playerName
                matchesPlayed[row.playerId] = (matchesPlayed[row.playerId] ?: 0) + 1
                if (row.isWinner) wins[row.playerId] = (wins[row.playerId] ?: 0) + 1
            }

            val before = rows.associate { it.playerId to (ratings[it.playerId] ?: START_RATING.toDouble()) }
            val opponents = rows.size - 1
            val deltas = mutableMapOf<Long, Double>()

            for (player in rows) {
                var delta = 0.0
                for (opponent in rows) {
                    if (opponent.playerId == player.playerId) continue
                    val ratingA = before.getValue(player.playerId)
                    val ratingB = before.getValue(opponent.playerId)
                    val expected = 1.0 / (1.0 + Math.pow(10.0, (ratingB - ratingA) / 400.0))
                    delta += K_FACTOR * (outcome(player, opponent) - expected) / opponents
                }
                deltas[player.playerId] = delta
            }
            deltas.forEach { (playerId, delta) ->
                ratings[playerId] = (ratings[playerId] ?: START_RATING.toDouble()) + delta
            }
        }

        return ratings.map { (playerId, rating) ->
            PlayerRating(
                playerId = playerId,
                name = names[playerId].orEmpty(),
                rating = Math.round(rating).toInt(),
                matches = matchesPlayed[playerId] ?: 0,
                wins = wins[playerId] ?: 0
            )
        }.sortedWith(compareByDescending<PlayerRating> { it.rating }.thenBy { it.name })
    }

    /** 1 — победа, 0 — поражение, 0.5 — ничья между этими двумя игроками. */
    private fun outcome(player: ParticipationRow, opponent: ParticipationRow): Double = when {
        player.isWinner && !opponent.isWinner -> 1.0
        opponent.isWinner && !player.isWinner -> 0.0
        player.score > opponent.score -> 1.0
        player.score < opponent.score -> 0.0
        else -> 0.5
    }
}
