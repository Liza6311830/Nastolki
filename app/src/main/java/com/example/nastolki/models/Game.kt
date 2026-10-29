package com.example.nastolki.models

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Настольная игра в коллекции пользователя — основная сущность №1.
 *
 * [nameLower] — это [name] в нижнем регистре. Отдельное поле нужно потому,
 * что SQLite приводит регистр только для латиницы: `lower('Каркассон')`
 * возвращает строку без изменений, и поиск по русскому названию без учёта
 * регистра в SQL иначе не сделать. Поле заполняет репозиторий при сохранении.
 */
@Entity(tableName = "games")
data class Game(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val name: String,
    val nameLower: String = name.lowercase(),

    val genre: String,              // Стратегия, Кооператив, Семейная, Карточная, Ролевая, Абстрактная, Детектив
    val description: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val durationMinutes: Int,
    val difficulty: String,         // Легкая, Средняя, Сложная, Эксперт
    val imageResName: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
