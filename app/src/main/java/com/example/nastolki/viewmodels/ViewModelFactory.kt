package com.example.nastolki.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.nastolki.repository.GameRepository
import com.example.nastolki.settings.AppSettings

/**
 * Фабрика ViewModel'ей: каждая получает репозиторий (а где нужно — id
 * открытой записи) через конструктор. Простое внедрение зависимостей без
 * отдельного DI-фреймворка.
 */
class ViewModelFactory(
    private val repository: GameRepository,
    private val settings: AppSettings,
    private val entityId: Long = 0L
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(GameListViewModel::class.java) ->
            GameListViewModel(repository, settings) as T

        modelClass.isAssignableFrom(GameEditViewModel::class.java) ->
            GameEditViewModel(repository, entityId) as T

        modelClass.isAssignableFrom(GameDetailViewModel::class.java) ->
            GameDetailViewModel(repository, entityId) as T

        modelClass.isAssignableFrom(MatchesViewModel::class.java) ->
            MatchesViewModel(repository) as T

        modelClass.isAssignableFrom(MatchEditViewModel::class.java) ->
            MatchEditViewModel(repository, entityId) as T

        modelClass.isAssignableFrom(StatsViewModel::class.java) ->
            StatsViewModel(repository, settings) as T

        modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
            SettingsViewModel(repository, settings) as T

        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
