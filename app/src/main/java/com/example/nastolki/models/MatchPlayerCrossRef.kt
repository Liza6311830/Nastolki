package com.example.nastolki.models

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Участие игрока в партии — промежуточная таблица, реализующая связь
 * «многие-ко-многим» между [Match] и [Player].
 *
 * Кроме самой связи хранит её атрибуты: набранные очки и признак победителя.
 * Составной первичный ключ не даёт добавить одного игрока в партию дважды.
 */
@Entity(
    tableName = "match_player_cross_ref",
    primaryKeys = ["matchId", "playerId"],
    foreignKeys = [
        ForeignKey(
            entity = Match::class,
            parentColumns = ["id"],
            childColumns = ["matchId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Player::class,
            parentColumns = ["id"],
            childColumns = ["playerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("matchId"), Index("playerId")]
)
data class MatchPlayerCrossRef(
    val matchId: Long,
    val playerId: Long,
    val score: Int,
    val isWinner: Boolean
)
