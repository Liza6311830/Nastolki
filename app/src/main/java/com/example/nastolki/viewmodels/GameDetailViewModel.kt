package com.example.nastolki.viewmodels

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.liveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.example.nastolki.models.Game
import com.example.nastolki.models.GameStats
import com.example.nastolki.models.Match
import com.example.nastolki.models.MatchHistoryItem
import com.example.nastolki.repository.GameRepository
import kotlinx.coroutines.launch

/** Состояние карточки игры: сама игра, её показатели и история партий. */
class GameDetailViewModel(
    private val repository: GameRepository,
    private val gameId: Long
) : ViewModel() {

    private val _game = MutableLiveData<Game?>()
    val game: LiveData<Game?> = _game

    private val currentUserId = MutableLiveData(GameRepository.NO_USER)

    val stats: LiveData<GameStats> =
        currentUserId.switchMap { uid -> repository.observeStatsForGame(gameId, uid) }

    /**
     * История партий с подписью участников и бейджем результата.
     *
     * Зависит и от списка партий, и от id владельца приложения: иначе бейджи
     * «Победа/Поражение» остались бы пустыми до следующего изменения списка.
     */
    val matchHistory: LiveData<List<MatchHistoryItem>> =
        currentUserId.switchMap { uid ->
            repository.observeMatchesForGame(gameId).switchMap { matches ->
                liveData { emit(matches.map { match -> match.toHistoryItem(uid) }) }
            }
        }

    private val _deleted = MutableLiveData(false)

    /** Становится true после успешного удаления — экран закрывается. */
    val deleted: LiveData<Boolean> = _deleted

    init {
        viewModelScope.launch {
            _game.value = repository.getGame(gameId)
            currentUserId.value = repository.getCurrentUserId()
        }
    }

    private suspend fun Match.toHistoryItem(currentUserId: Long): MatchHistoryItem =
        MatchHistoryItem(
            matchId = id,
            dateMillis = dateMillis,
            durationMinutes = durationMinutes,
            didCurrentUserWin = repository.didPlayerWin(id, currentUserId),
            playersSummary = repository.getPlayersSummary(id)
        )

    /** Удаляет игру вместе с её партиями (каскад настроен в схеме базы). */
    fun deleteGame() {
        val game = _game.value ?: return
        viewModelScope.launch {
            try {
                repository.deleteGame(game)
                _deleted.value = true
            } catch (e: Exception) {
                Log.e(TAG, "Не удалось удалить игру", e)
            }
        }
    }

    private companion object {
        const val TAG = "GameDetailViewModel"
    }
}
