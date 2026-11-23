package com.example.nastolki.utils

import com.example.nastolki.models.MatchParticipantInput

/** Поля формы партии. */
enum class MatchField { GAME, DURATION, PARTICIPANTS, SCORES }

/**
 * Проверка формы партии. Как и проверка формы игры, не зависит от Android
 * и покрыта unit-тестами.
 *
 * Пустое поле очков считается нулём: в кооперативных играх очки не ведут,
 * и заставлять пользователя вбивать нули незачем.
 */
object MatchFormValidator {

    const val MAX_DURATION_MINUTES = 1440
    const val MIN_PARTICIPANTS = 2
    const val MIN_SCORE = -999
    const val MAX_SCORE = 9999

    /** Пустая карта — форму можно сохранять. */
    fun validate(
        gameId: Long,
        durationMinutes: String,
        participants: List<MatchParticipantInput>
    ): Map<MatchField, ValidationError> {
        val errors = mutableMapOf<MatchField, ValidationError>()

        if (gameId <= 0L) errors[MatchField.GAME] = ValidationError.REQUIRED

        val duration = durationMinutes.trim()
        when {
            duration.isEmpty() -> errors[MatchField.DURATION] = ValidationError.REQUIRED
            duration.toIntOrNull() == null -> errors[MatchField.DURATION] = ValidationError.NOT_A_NUMBER
            duration.toInt() !in 1..MAX_DURATION_MINUTES ->
                errors[MatchField.DURATION] = ValidationError.OUT_OF_RANGE
        }

        if (participants.size < MIN_PARTICIPANTS) {
            errors[MatchField.PARTICIPANTS] = ValidationError.TOO_FEW
        }

        val badScore = participants.firstOrNull { parseScore(it.score) == null }
        if (badScore != null) {
            val parsed = badScore.score.trim().toIntOrNull()
            errors[MatchField.SCORES] =
                if (parsed == null) ValidationError.NOT_A_NUMBER else ValidationError.OUT_OF_RANGE
        }
        return errors
    }

    /** Очки как число: пустая строка — это 0, некорректный ввод — null. */
    fun parseScore(raw: String): Int? {
        val text = raw.trim()
        if (text.isEmpty()) return 0
        val value = text.toIntOrNull() ?: return null
        return if (value in MIN_SCORE..MAX_SCORE) value else null
    }
}
