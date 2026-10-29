package com.example.nastolki.utils

/** Поля формы игры — по ним экран понимает, какое поле подсветить. */
enum class GameField { NAME, GENRE, DIFFICULTY, MIN_PLAYERS, MAX_PLAYERS, DURATION }

/** Причина ошибки. Текст подбирает экран: валидатор не знает про ресурсы. */
enum class ValidationError { REQUIRED, NOT_A_NUMBER, OUT_OF_RANGE, MIN_GREATER_THAN_MAX }

/** Введённые пользователем значения — как есть, строками. */
data class GameFormInput(
    val name: String,
    val genre: String,
    val difficulty: String,
    val minPlayers: String,
    val maxPlayers: String,
    val durationMinutes: String,
    val description: String
)

/**
 * Проверка формы игры. Вынесена в отдельный объект без зависимостей от
 * Android, поэтому покрывается обычными unit-тестами (см. `app/src/test`).
 */
object GameFormValidator {

    const val MAX_PLAYERS_ALLOWED = 20
    const val MAX_DURATION_MINUTES = 600

    /** Пустая карта — форма заполнена корректно. */
    fun validate(input: GameFormInput): Map<GameField, ValidationError> {
        val errors = mutableMapOf<GameField, ValidationError>()

        if (input.name.isBlank()) errors[GameField.NAME] = ValidationError.REQUIRED
        if (input.genre.isBlank()) errors[GameField.GENRE] = ValidationError.REQUIRED
        if (input.difficulty.isBlank()) errors[GameField.DIFFICULTY] = ValidationError.REQUIRED

        val min = checkNumber(input.minPlayers, 1, MAX_PLAYERS_ALLOWED, GameField.MIN_PLAYERS, errors)
        val max = checkNumber(input.maxPlayers, 1, MAX_PLAYERS_ALLOWED, GameField.MAX_PLAYERS, errors)
        checkNumber(input.durationMinutes, 1, MAX_DURATION_MINUTES, GameField.DURATION, errors)

        // Диапазон проверяем только если оба числа сами по себе корректны.
        if (min != null && max != null && min > max) {
            errors[GameField.MAX_PLAYERS] = ValidationError.MIN_GREATER_THAN_MAX
        }
        return errors
    }

    private fun checkNumber(
        raw: String,
        from: Int,
        to: Int,
        field: GameField,
        errors: MutableMap<GameField, ValidationError>
    ): Int? {
        val text = raw.trim()
        if (text.isEmpty()) {
            errors[field] = ValidationError.REQUIRED
            return null
        }
        val value = text.toIntOrNull()
        if (value == null) {
            errors[field] = ValidationError.NOT_A_NUMBER
            return null
        }
        if (value < from || value > to) {
            errors[field] = ValidationError.OUT_OF_RANGE
            return null
        }
        return value
    }
}
