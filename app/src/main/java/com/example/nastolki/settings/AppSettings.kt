package com.example.nastolki.settings

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/**
 * Пользовательские настройки приложения. Хранятся в `SharedPreferences`:
 * значений немного, они простые, и отдельная база под них не нужна.
 */
class AppSettings(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Оформление приложения. */
    enum class ThemeMode(val storedValue: String, val nightMode: Int) {
        SYSTEM("system", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
        LIGHT("light", AppCompatDelegate.MODE_NIGHT_NO),
        DARK("dark", AppCompatDelegate.MODE_NIGHT_YES);

        companion object {
            fun from(value: String?): ThemeMode =
                values().firstOrNull { it.storedValue == value } ?: SYSTEM
        }
    }

    var themeMode: ThemeMode
        get() = ThemeMode.from(prefs.getString(KEY_THEME, null))
        set(value) {
            prefs.edit().putString(KEY_THEME, value.storedValue).apply()
            applyTheme()
        }

    /** Сортировка коллекции по умолчанию: колонка запроса («name», «recent», «matches»). */
    var defaultSortColumn: String
        get() = prefs.getString(KEY_SORT, DEFAULT_SORT) ?: DEFAULT_SORT
        set(value) = prefs.edit().putString(KEY_SORT, value).apply()

    /**
     * Формат показа результатов: true — «60% побед», false — «3 из 5».
     * Это «единицы измерения» из требований ТЗ к экрану настроек.
     */
    var showWinRateAsPercent: Boolean
        get() = prefs.getBoolean(KEY_WIN_RATE_PERCENT, true)
        set(value) = prefs.edit().putBoolean(KEY_WIN_RATE_PERCENT, value).apply()

    /** Сколько партий надо сыграть, чтобы попасть в рейтинг игроков. */
    var minMatchesForRating: Int
        get() = prefs.getInt(KEY_MIN_MATCHES, DEFAULT_MIN_MATCHES)
        set(value) = prefs.edit().putInt(KEY_MIN_MATCHES, value).apply()

    /** Применяет выбранную тему ко всему приложению. */
    fun applyTheme() {
        AppCompatDelegate.setDefaultNightMode(themeMode.nightMode)
    }

    private companion object {
        const val PREFS_NAME = "nastolki_settings"
        const val KEY_THEME = "theme_mode"
        const val KEY_SORT = "default_sort"
        const val KEY_WIN_RATE_PERCENT = "win_rate_percent"
        const val KEY_MIN_MATCHES = "min_matches_for_rating"
        const val DEFAULT_SORT = "name"
        const val DEFAULT_MIN_MATCHES = 2
    }
}
