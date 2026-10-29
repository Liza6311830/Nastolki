package com.example.nastolki.viewmodels

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nastolki.models.Game
import com.example.nastolki.repository.GameRepository
import com.example.nastolki.utils.GameField
import com.example.nastolki.utils.GameFormInput
import com.example.nastolki.utils.GameFormValidator
import com.example.nastolki.utils.ValidationError
import kotlinx.coroutines.launch

/**
 * Состояние формы игры. Один и тот же экран работает в двух режимах:
 * создание новой игры ([gameId] == 0) и правка существующей.
 */
class GameEditViewModel(
    private val repository: GameRepository,
    private val gameId: Long
) : ViewModel() {

    /** Что произошло с формой — экран реагирует на это состояние. */
    sealed class SaveState {
        object Idle : SaveState()
        object Saving : SaveState()
        object Saved : SaveState()
        object Failed : SaveState()
    }

    val isNewGame: Boolean get() = gameId == 0L

    private val _game = MutableLiveData<Game?>()

    /** Заполняет поля при открытии существующей игры. */
    val game: LiveData<Game?> = _game

    private val _fieldErrors = MutableLiveData<Map<GameField, ValidationError>>(emptyMap())
    val fieldErrors: LiveData<Map<GameField, ValidationError>> = _fieldErrors

    private val _saveState = MutableLiveData<SaveState>(SaveState.Idle)
    val saveState: LiveData<SaveState> = _saveState

    init {
        if (!isNewGame) {
            viewModelScope.launch {
                _game.value = runCatching { repository.getGame(gameId) }.getOrNull()
            }
        }
    }

    /**
     * Проверяет форму и сохраняет игру. Ошибки ввода не доходят до базы:
     * сначала возвращается карта полей с проблемами.
     */
    fun save(input: GameFormInput) {
        val errors = GameFormValidator.validate(input)
        _fieldErrors.value = errors
        if (errors.isNotEmpty()) return

        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                repository.saveGame(buildGame(input))
                _saveState.value = SaveState.Saved
            } catch (e: Exception) {
                // Ошибку записи показываем сообщением, приложение не падает.
                Log.e(TAG, "Не удалось сохранить игру", e)
                _saveState.value = SaveState.Failed
            }
        }
    }

    /** Сбрасывает разовое состояние, чтобы сообщение не показалось дважды. */
    fun onSaveStateHandled() {
        _saveState.value = SaveState.Idle
    }

    /**
     * Собирает сущность из введённых значений. Поля, которых нет в форме
     * (обложка, дата добавления), берутся у открытой игры, а для новой
     * подставляются значения по умолчанию.
     */
    private fun buildGame(input: GameFormInput): Game {
        val existing = _game.value
        return Game(
            id = existing?.id ?: 0L,
            name = input.name.trim(),
            genre = input.genre,
            description = input.description.trim(),
            minPlayers = input.minPlayers.trim().toInt(),
            maxPlayers = input.maxPlayers.trim().toInt(),
            durationMinutes = input.durationMinutes.trim().toInt(),
            difficulty = input.difficulty,
            imageResName = existing?.imageResName,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
    }

    private companion object {
        const val TAG = "GameEditViewModel"
    }
}
