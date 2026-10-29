package com.example.nastolki.viewmodels

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.example.nastolki.models.CollectionSummary
import com.example.nastolki.models.GameListItem
import com.example.nastolki.repository.GameRepository
import kotlinx.coroutines.launch

/**
 * Состояние экрана «Игры»: список коллекции и сводка по ней.
 *
 * Оба списка приходят из Room как [LiveData], поэтому после добавления игры
 * или партии экран обновляется сам — обновлять его вручную не нужно.
 */
class GameListViewModel(private val repository: GameRepository) : ViewModel() {

    /** Id владельца приложения: от него зависят «победы» в запросах. */
    private val currentUserId = MutableLiveData(GameRepository.NO_USER)

    val games: LiveData<List<GameListItem>> =
        currentUserId.switchMap { uid -> repository.observeGameList(uid) }

    val summary: LiveData<CollectionSummary> =
        currentUserId.switchMap { uid -> repository.observeSummary(uid) }

    private val _isLoading = MutableLiveData(true)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _hasError = MutableLiveData(false)

    /** Признак ошибки чтения базы: экран показывает сообщение и не падает. */
    val hasError: LiveData<Boolean> = _hasError

    init {
        viewModelScope.launch {
            try {
                // При первом запуске база пустая — наполняем демо-коллекцией,
                // и только потом узнаём id владельца приложения.
                repository.seedDemoDataIfEmpty()
                currentUserId.value = repository.getCurrentUserId()
            } catch (e: Exception) {
                Log.e(TAG, "Не удалось подготовить данные коллекции", e)
                _hasError.value = true
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun onErrorShown() {
        _hasError.value = false
    }

    private companion object {
        const val TAG = "GameListViewModel"
    }
}
