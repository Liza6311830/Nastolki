package com.example.nastolki.models

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Игрок, который участвует в партиях — основная сущность №2.
 *
 * [isCurrentUser] помечает профиль владельца приложения: вокруг него
 * считается личная статистика («мои победы», «процент побед»).
 */
@Entity(tableName = "players")
data class Player(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val name: String,
    val isCurrentUser: Boolean = false
)
