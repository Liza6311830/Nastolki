package com.example.nastolki

import android.app.Application
import com.example.nastolki.database.AppDatabase
import com.example.nastolki.repository.GameRepository
import com.example.nastolki.settings.AppSettings

/**
 * Класс приложения: держит единственные экземпляры базы, репозитория и
 * настроек. Простейший вариант внедрения зависимостей — для проекта этого
 * размера отдельный DI-фреймворк не нужен.
 */
class NastolkiApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val repository: GameRepository by lazy { GameRepository(database) }

    val settings: AppSettings by lazy { AppSettings(this) }

    override fun onCreate() {
        super.onCreate()
        // Выбранную тему надо применить до создания первого экрана.
        settings.applyTheme()
    }
}
