/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

import com.telen.easylineup.domain.Constants
import com.telen.easylineup.domain.model.export.PlayerPositionExport
import java.util.UUID

/**
 * @property id
 * @property playerId
 * @property lineupId
 * @property position
 * @property x
 * @property y
 * @property order
 * @property flags
 * @property hash
 */
data class PlayerFieldPosition(
    val id: Long = 0,
    val playerId: Long = 0,
    val lineupId: Long = 0,
    val position: Int = -1,
    val x: Float = 0f,
    val y: Float = 0f,
    val order: Int = 0,
    val flags: Int = 0,
    val hash: String? = UUID.randomUUID().toString()
) {
    companion object {
        const val FLAG_FLEX = 0x01
        const val FLAG_NONE = 0x00
    }
}

fun PlayerFieldPosition.toPlayerFieldPositionsExport(playerUuid: String?): PlayerPositionExport {
    return PlayerPositionExport(
        hash ?: UUID.randomUUID().toString(),
        playerUuid,
        position,
        x,
        y,
        flags,
        order
    )
}

/**
 * Whether these two can't both be in one lineup: the same player twice, or two players on the
 * same position. The bench is no such position: it holds as many as needed.
 */
fun PlayerFieldPosition.clashesWith(other: PlayerFieldPosition): Boolean {
    val bench = setOf(FieldPosition.OLD_SUBSTITUTE.id, FieldPosition.SUBSTITUTE.id)
    val samePosition = position == other.position && position >= 0 && position !in bench
    return playerId == other.playerId || samePosition
}

/** Whether these two bat at the same place; those who don't bat share no place. */
fun PlayerFieldPosition.sharesBattingSlotWith(other: PlayerFieldPosition): Boolean =
    order == other.order && order in 1 until Constants.SUBSTITUTE_ORDER_VALUE

/**
 * On the bench, not batting, if its position is none this version knows: a file edited by hand,
 * or exported by a later version, must not leave a player nowhere on the field.
 */
fun PlayerFieldPosition.onTheBenchIfUnknown(): PlayerFieldPosition =
    if (position < 0 || FieldPosition.getFieldPositionById(position) != null) {
        this
    } else {
        copy(
            position = FieldPosition.SUBSTITUTE.id,
            x = 0f,
            y = 0f,
            order = Constants.SUBSTITUTE_ORDER_VALUE,
            flags = PlayerFieldPosition.FLAG_NONE
        )
    }
