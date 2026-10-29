package com.example.nastolki

import android.app.Application
import com.example.nastolki.database.AppDatabase
import com.example.nastolki.repository.GameRepository

/**
 * Класс приложения: держит единственные экземпляры базы и репозитория.
 * Простейший вариант внедрения зависимостей — для проекта этого размера
 * отдельный DI-фреймворк не нужен.
 */
class NastolkiApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val repository: GameRepository by lazy { GameRepository(database) }
}
