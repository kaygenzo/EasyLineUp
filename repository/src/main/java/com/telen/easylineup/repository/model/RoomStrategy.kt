/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.repository.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.FieldPositionCoordinate
import com.telen.easylineup.domain.model.MatchType
import com.telen.easylineup.domain.model.PresetStrategy
import com.telen.easylineup.domain.model.StrategyPosition

/**
 * A lineup's defensive strategy: see [DefenseStrategy].
 *
 * @property id below [com.telen.easylineup.domain.model.PresetStrategies.FIRST_CUSTOM_ID] for a
 *   preset
 * @property hash
 * @property teamId null for a preset, shared by every team
 * @property matchType a [MatchType] id
 * @property presetKey a [PresetStrategy] key, null for a custom strategy
 * @property name null for a preset
 * @property archived
 */
@Entity(
    tableName = "strategies",
    indices = [
        Index(value = ["hash"], unique = true),
        Index(value = ["teamID"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = RoomTeam::class, parentColumns = ["id"], childColumns = ["teamID"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
internal data class RoomStrategy(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "hash") val hash: String,
    @ColumnInfo(name = "teamID") val teamId: Long? = null,
    @ColumnInfo(name = "matchType") val matchType: Int,
    @ColumnInfo(name = "presetKey") val presetKey: String? = null,
    @ColumnInfo(name = "name") val name: String? = null,
    @ColumnInfo(name = "archived") val archived: Boolean = false
)

/**
 * One position of a strategy and where it is drawn.
 *
 * @property strategyId
 * @property position a [FieldPosition] id
 * @property sortOrder the position's rank in the strategy's list
 * @property x
 * @property y
 */
@Entity(
    tableName = "strategyPositions",
    primaryKeys = ["strategyID", "position"],
    indices = [Index(value = ["strategyID"])],
    foreignKeys = [
        ForeignKey(
            entity = RoomStrategy::class, parentColumns = ["id"], childColumns = ["strategyID"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
internal data class RoomStrategyPosition(
    @ColumnInfo(name = "strategyID") val strategyId: Long,
    @ColumnInfo(name = "position") val position: Int,
    @ColumnInfo(name = "sortOrder") val sortOrder: Int,
    @ColumnInfo(name = "x") val x: Float,
    @ColumnInfo(name = "y") val y: Float
)

/**
 * @property strategy
 * @property positions
 */
internal data class RoomStrategyWithPositions(
    @Embedded val strategy: RoomStrategy,
    @Relation(parentColumn = "id", entityColumn = "strategyID")
    val positions: List<RoomStrategyPosition>
)

internal fun RoomStrategyWithPositions.toDomain(): DefenseStrategy {
    return DefenseStrategy(
        id = strategy.id,
        hash = strategy.hash,
        matchType = MatchType.getById(strategy.matchType),
        preset = PresetStrategy.getByKey(strategy.presetKey),
        name = strategy.name,
        teamId = strategy.teamId,
        archived = strategy.archived,
        strategyPositions = positions.sortedBy { it.sortOrder }.mapNotNull { row ->
            FieldPosition.getFieldPositionById(row.position)?.let {
                StrategyPosition(it, FieldPositionCoordinate(row.x, row.y))
            }
        }
    )
}
