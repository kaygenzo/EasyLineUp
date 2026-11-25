/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.repository.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Relation
import com.telen.easylineup.domain.model.Lineup

/**
 * A player picked for a lineup. A lineup with [RoomLineup.hasRoster] off has no row: it takes the
 * whole team. Deleting the player or the lineup deletes the row.
 *
 * @property lineupId
 * @property playerId
 */
@Entity(
    tableName = "lineupRoster",
    primaryKeys = ["lineupID", "playerID"],
    indices = [Index(value = ["playerID"])],
    foreignKeys = [
        ForeignKey(
            entity = RoomLineup::class, parentColumns = ["id"], childColumns = ["lineupID"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RoomPlayer::class, parentColumns = ["id"], childColumns = ["playerID"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
internal data class RoomLineupRoster(
    @ColumnInfo(name = "lineupID") val lineupId: Long,
    @ColumnInfo(name = "playerID") val playerId: Long
)

/**
 * A lineup along with the players picked for it.
 *
 * @property lineup
 * @property pickedIds
 */
internal data class RoomLineupWithRoster(
    @Embedded val lineup: RoomLineup,
    @Relation(
        entity = RoomLineupRoster::class,
        parentColumn = "id",
        entityColumn = "lineupID",
        projection = ["playerID"]
    )
    val pickedIds: List<Long> = emptyList()
)

internal fun RoomLineupWithRoster.toDomain(): Lineup = lineup.toDomain(
    roster = if (lineup.hasRoster) pickedIds.toSet() else null
)
