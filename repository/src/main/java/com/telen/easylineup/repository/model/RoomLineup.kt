/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.repository.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.PresetStrategies

/**
 * @property id
 * @property name
 * @property teamId
 * @property tournamentId
 * @property mode
 * @property strategyId its [RoomStrategy]; that strategy can't be deleted while a lineup uses it
 * @property extraHitters
 * @property eventTimeInMillis
 * @property createdTimeInMillis
 * @property editedTimeInMillis
 * @property hasRoster whether only the players of its [RoomLineupRoster] rows are picked, rather
 *   than the whole team
 * @property hash
 */
@Entity(
    tableName = "lineups",
    indices = [
        Index(value = ["name", "teamID", "tournamentID"]),
        Index(value = ["teamID"]),
        Index(value = ["tournamentID"]),
        Index(value = ["hash"], unique = true),
        Index(value = ["strategyID"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = RoomTeam::class, parentColumns = ["id"], childColumns = ["teamID"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RoomTournament::class, parentColumns = ["id"], childColumns = ["tournamentID"],
            onDelete = ForeignKey.CASCADE
        ),
        // NO_ACTION, not RESTRICT: checked at the end of the statement, so deleting a team
        // deletes its lineups and its own strategies in one go instead of failing
        ForeignKey(
            entity = RoomStrategy::class, parentColumns = ["id"], childColumns = ["strategyID"],
            onDelete = ForeignKey.NO_ACTION
        )
    ]
)
internal data class RoomLineup(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "name") val name: String = "",
    @ColumnInfo(name = "teamID") val teamId: Long = 0,
    @ColumnInfo(name = "tournamentID") val tournamentId: Long = 0,
    @ColumnInfo(name = "mode") val mode: Int = 0,
    @ColumnInfo(name = "strategyID") val strategyId: Long = PresetStrategies.CLASSIC_ID,
    @ColumnInfo(name = "extraHitters") val extraHitters: Int = 0,
    @ColumnInfo(name = "eventTime") val eventTimeInMillis: Long = 0,
    @ColumnInfo(name = "createdAt")
    val createdTimeInMillis: Long = 0L,
    @ColumnInfo(name = "editedAt")
    val editedTimeInMillis: Long = 0L,
    @ColumnInfo(name = "hasRoster") val hasRoster: Boolean = false,
    @ColumnInfo(name = "hash") val hash: String? = null
)

internal fun Lineup.toRoom(): RoomLineup {
    return RoomLineup(
        id = id,
        name = name,
        teamId = teamId,
        tournamentId = tournamentId,
        mode = mode,
        eventTimeInMillis = eventTimeInMillis,
        createdTimeInMillis = createdTimeInMillis,
        editedTimeInMillis = editedTimeInMillis,
        hasRoster = roster != null,
        hash = hash,
        strategyId = strategyId,
        extraHitters = extraHitters
    )
}

/** [roster] lives in a table of its own: see [RoomLineupWithRoster]. */
internal fun RoomLineup.toDomain(roster: Set<Long>?): Lineup {
    return Lineup(
        id = id,
        name = name,
        teamId = teamId,
        tournamentId = tournamentId,
        mode = mode,
        strategyId = strategyId,
        extraHitters = extraHitters,
        eventTimeInMillis = eventTimeInMillis,
        createdTimeInMillis = createdTimeInMillis,
        editedTimeInMillis = editedTimeInMillis,
        roster = roster,
        hash = hash
    )
}
