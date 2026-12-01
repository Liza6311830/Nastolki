package com.example.nastolki.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.liveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.example.nastolki.models.PlayerRating
import com.example.nastolki.models.StatsData
import com.example.nastolki.repository.GameRepository
import com.example.nastolki.settings.AppSettings
import kotlinx.coroutines.launch

/**
 * Состояние экрана статистики.
 *
 * Показатели пересчитываются при любом изменении списка партий: список
 * партий — это [LiveData] из Room, поэтому после записи новой партии
 * диаграммы обновляются сами.
 */
class StatsViewModel(
    private val repository: GameRepository,
    private val settings: AppSettings
) : ViewModel() {

    private val currentUserId = MutableLiveData(GameRepository.NO_USER)

    val stats: LiveData<StatsData> = currentUserId.switchMap { uid ->
        repository.observeMatchList().switchMap {
            liveData { emit(repository.loadStats(uid)) }
        }
    }

    /**
     * Рейтинг игроков — изюминка проекта. Пересчитывается по всей истории
     * партий; порог участия берётся из настроек.
     */
    val ratings: LiveData<List<PlayerRating>> = repository.observeMatchList().switchMap {
        liveData { emit(repository.loadPlayerRatings(settings.minMatchesForRating)) }
    }

    init {
        viewModelScope.launch {
            currentUserId.value = repository.getCurrentUserId()
        }
    }
}
