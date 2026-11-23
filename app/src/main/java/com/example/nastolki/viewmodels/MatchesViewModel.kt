package com.example.nastolki.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.map
import androidx.lifecycle.ViewModel
import com.example.nastolki.models.MatchListItem
import com.example.nastolki.repository.GameRepository

/**
 * Состояние экрана «Партии». Список приходит из Room как [LiveData], поэтому
 * после записи новой партии экран обновляется сам.
 */
class MatchesViewModel(repository: GameRepository) : ViewModel() {

    val matches: LiveData<List<MatchListItem>> = repository.observeMatchList()

    /** Пока в коллекции нет игр, записывать партию не во что. */
    val hasGames: LiveData<Boolean> = repository.observeGamesCount().map { it > 0 }
}
