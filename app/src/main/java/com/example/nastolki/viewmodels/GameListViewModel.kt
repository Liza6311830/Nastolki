package com.example.nastolki.viewmodels

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.distinctUntilChanged
import androidx.lifecycle.map
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.example.nastolki.models.CollectionSummary
import com.example.nastolki.models.GameListItem
import com.example.nastolki.repository.GameRepository
import com.example.nastolki.settings.AppSettings
import kotlinx.coroutines.launch

/** Режимы сортировки списка игр. Значение — колонка для SQL-запроса. */
enum class SortMode(val column: String) {
    NAME("name"), RECENT("recent"), MATCHES("matches");

    companion object {
        /** Режим по колонке запроса — так сортировка хранится в настройках. */
        fun fromColumn(column: String?): SortMode =
            values().firstOrNull { it.column == column } ?: NAME
    }
}

/**
 * Всё, от чего зависит список игр, в одном значении: одно изменение —
 * один новый запрос к базе, а не три подряд.
 */
data class FilterState(
    val search: String = "",
    val genre: String = "",
    val difficulty: String = "",
    val sort: SortMode = SortMode.NAME,
    val currentUserId: Long = GameRepository.NO_USER
) {
    /** Применён ли хоть один фильтр или поиск — от этого зависит текст пустого состояния. */
    val isFiltered: Boolean
        get() = search.isNotBlank() || genre.isNotEmpty() || difficulty.isNotEmpty()
}

/** Состояние экрана «Игры»: коллекция, сводка, поиск, фильтры и сортировка. */
class GameListViewModel(
    private val repository: GameRepository,
    private val settings: AppSettings
) : ViewModel() {

    // Стартовая сортировка берётся из настроек приложения.
    private val _filters = MutableLiveData(
        FilterState(sort = SortMode.fromColumn(settings.defaultSortColumn))
    )
    val filters: LiveData<FilterState> = _filters

    val games: LiveData<List<GameListItem>> = _filters.switchMap { state ->
        repository.observeGameList(
            query = state.search,
            genreFilter = state.genre,
            difficultyFilter = state.difficulty,
            sortColumn = state.sort.column,
            currentUserId = state.currentUserId
        )
    }

    /**
     * Сводка зависит только от владельца приложения, поэтому подписка
     * пересоздаётся не на каждый символ в поиске, а только при смене игрока.
     */
    val summary: LiveData<CollectionSummary> = _filters
        .map { it.currentUserId }
        .distinctUntilChanged()
        .switchMap { uid -> repository.observeSummary(uid) }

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
                val userId = repository.getCurrentUserId()
                update { it.copy(currentUserId = userId) }
            } catch (e: Exception) {
                Log.e(TAG, "Не удалось подготовить данные коллекции", e)
                _hasError.value = true
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun setSearchQuery(text: String) = update { it.copy(search = text) }

    fun setGenreFilter(genre: String) = update { it.copy(genre = genre) }

    fun setDifficultyFilter(difficulty: String) = update { it.copy(difficulty = difficulty) }

    fun setSortMode(mode: SortMode) = update { it.copy(sort = mode) }

    /** Сбрасывает поиск и оба фильтра, сортировку оставляет как есть. */
    fun resetFilters() = update { it.copy(search = "", genre = "", difficulty = "") }

    fun onErrorShown() {
        _hasError.value = false
    }

    /** Новое значение публикуется только если оно действительно изменилось. */
    private fun update(transform: (FilterState) -> FilterState) {
        val current = _filters.value ?: FilterState()
        val updated = transform(current)
        if (updated != current) _filters.value = updated
    }

    private companion object {
        const val TAG = "GameListViewModel"
    }
}
