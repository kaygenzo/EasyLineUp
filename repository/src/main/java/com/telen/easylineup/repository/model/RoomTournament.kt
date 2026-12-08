/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.repository.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.telen.easylineup.domain.model.Tournament
import java.io.Serializable

/**
 * @property id
 * @property name
 * @property createdAt
 * @property startTime
 * @property endTime
 * @property address
 * @property hash
 * @property teamId the team it belongs to; its names and hashes are unique within that team only
 */
@Entity(
    tableName = "tournaments",
    indices = [
        Index(value = ["teamID"]),
        Index(value = ["teamID", "name"], unique = true),
        Index(value = ["teamID", "hash"], unique = true)
    ],
    foreignKeys = [
        ForeignKey(
            entity = RoomTeam::class, parentColumns = ["id"], childColumns = ["teamID"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
internal data class RoomTournament(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "teamID") val teamId: Long = 0,
    @ColumnInfo(name = "name") val name: String = "",
    @ColumnInfo(name = "createdAt") val createdAt: Long = 0L,
    @ColumnInfo(name = "startTime") val startTime: Long = 0L,
    @ColumnInfo(name = "endTime") val endTime: Long = 0L,
    @ColumnInfo(name = "address") val address: String? = null,
    @ColumnInfo(name = "hash") val hash: String? = null
) : Serializable {
    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        if (javaClass != other?.javaClass) {
            return false
        }

        other as RoomTournament

        if (id != other.id) {
            return false
        }
        if (name != other.name) {
            return false
        }
        if (createdAt != other.createdAt) {
            return false
        }
        if (startTime != other.startTime) {
            return false
        }
        if (endTime != other.endTime) {
            return false
        }
        if (address != other.address) {
            return false
        }
        if (teamId != other.teamId) {
            return false
        }

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + createdAt.hashCode()
        result = 31 * result + startTime.hashCode()
        result = 31 * result + endTime.hashCode()
        result = 31 * result + (address?.hashCode() ?: 0)
        result = 31 * result + teamId.hashCode()
        return result
    }
}

internal fun Tournament.toRoom(): RoomTournament {
    return RoomTournament(
        id = id,
        name = name,
        createdAt = createdAt,
        startTime = startTime,
        endTime = endTime,
        address = address,
        hash = hash,
        teamId = teamId
    )
}

internal fun RoomTournament.toDomain(): Tournament {
    return Tournament(
        id = id,
        name = name,
        createdAt = createdAt,
        startTime = startTime,
        endTime = endTime,
        address = address,
        hash = hash,
        teamId = teamId
    )
}
