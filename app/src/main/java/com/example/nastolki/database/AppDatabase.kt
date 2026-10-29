package com.example.nastolki.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.nastolki.models.Game
import com.example.nastolki.models.Match
import com.example.nastolki.models.MatchPlayerCrossRef
import com.example.nastolki.models.Player

/**
 * База данных приложения: три основные таблицы и одна промежуточная.
 * Структура соответствует проекту из `docs/03-database-design.md`.
 */
@Database(
    entities = [Game::class, Match::class, Player::class, MatchPlayerCrossRef::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun gameDao(): GameDao
    abstract fun matchDao(): MatchDao
    abstract fun playerDao(): PlayerDao

    companion object {

        private const val DB_NAME = "nastolki_collection.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    // Учебный проект: если на устройстве осталась база от
                    // сборки с другой схемой, её надо пересоздать, а не
                    // падать на старте с «Room cannot verify the data
                    // integrity». Демо-данные наполнятся заново.
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
