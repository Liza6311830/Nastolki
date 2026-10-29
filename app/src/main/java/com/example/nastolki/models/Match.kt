package com.example.nastolki.models

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Сыгранная партия — основная сущность №3.
 *
 * Связь «один-ко-многим»: одна игра — много партий. Внешний ключ объявлен
 * с каскадным удалением, поэтому вместе с игрой уходит и её история партий.
 */
@Entity(
    tableName = "matches",
    foreignKeys = [
        ForeignKey(
            entity = Game::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("gameId")]
)
data class Match(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val gameId: Long,
    val dateMillis: Long,
    val durationMinutes: Int,
    val notes: String = ""
)
