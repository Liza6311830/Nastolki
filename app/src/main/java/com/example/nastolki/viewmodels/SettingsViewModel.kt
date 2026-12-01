package com.example.nastolki.viewmodels

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nastolki.repository.GameRepository
import com.example.nastolki.settings.AppSettings
import kotlinx.coroutines.launch

/**
 * Состояние экрана настроек. Сами настройки читаются и пишутся напрямую
 * через [AppSettings], а через ViewModel идёт то, что работает с базой.
 */
class SettingsViewModel(
    private val repository: GameRepository,
    val settings: AppSettings
) : ViewModel() {

    /** Результат очистки истории: true — успешно, false — ошибка. */
    private val _historyCleared = MutableLiveData<Boolean?>()
    val historyCleared: LiveData<Boolean?> = _historyCleared

    fun clearMatchHistory() {
        viewModelScope.launch {
            try {
                repository.clearMatchHistory()
                _historyCleared.value = true
            } catch (e: Exception) {
                Log.e(TAG, "Не удалось очистить историю партий", e)
                _historyCleared.value = false
            }
        }
    }

    fun onHistoryResultShown() {
        _historyCleared.value = null
    }

    private companion object {
        const val TAG = "SettingsViewModel"
    }
}
