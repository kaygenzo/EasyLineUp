/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

/**
 * @property id
 * @property mask
 * @property position
 */
enum class FieldPosition(val id: Int, val mask: Int, val position: Int) {
    OLD_SUBSTITUTE(0, 0, 0),
    PITCHER(1, 0x01, 1),
    CATCHER(2, 0x02, 2),
    FIRST_BASE(3, 0x04, 3),
    SECOND_BASE(4, 0x08, 4),
    THIRD_BASE(5, 0x10, 5),
    SHORT_STOP(6, 0x20, 6),
    LEFT_FIELD(7, 0x40, 7),
    CENTER_FIELD(8, 0x80, 8),
    RIGHT_FIELD(9, 0x0_100, 9),
    DP_DH(10, 0x0_200, 255),

    // Slowpitch
    SLOWPITCH_LF(11, LEFT_FIELD.mask, 7),
    SLOWPITCH_LCF(12, 0x0_800, 8),
    SLOWPITCH_RCF(13, 0x1_000, 9),
    SLOWPITCH_RF(14, RIGHT_FIELD.mask, 10),

    // baseball5
    MID_FIELDER(15, 0x2_000, 10),
    SUBSTITUTE(16, 0, 999),
    ;

    companion object {
        fun getFieldPositionById(id: Int): FieldPosition? {
            return entries.firstOrNull { id == it.id }
        }

        /**
         * The first defense position (substitute/DP-DH excluded) a player's `positions` bitmask
         * covers - used to show a player's "main" position when only one can be displayed.
         */
        fun findPrimaryDefensePosition(positionsMask: Int): FieldPosition? {
            return entries.firstOrNull { it.isDefensePlayer() && it.matches(positionsMask) }
        }

        /** One representative position per mask group - the handful the position pickers offer. */
        val availablePositions: List<FieldPosition> by lazy {
            entries.filter { it.isDefensePlayer() }.groupBy { it.mask }.map { it.value.first() }
        }
    }
}

fun FieldPosition.isSubstitute(): Boolean {
    return id == FieldPosition.OLD_SUBSTITUTE.id || id == FieldPosition.SUBSTITUTE.id
}

fun FieldPosition.isDefensePlayer(): Boolean {
    return !isSubstitute() && id != FieldPosition.DP_DH.id
}

/** Whether a player's `positions` bitmask includes this position. */
fun FieldPosition.matches(positionsMask: Int): Boolean {
    return (positionsMask and mask) != 0
}

/** Packs a set of positions into the single bitmask a player's `positions` field stores. */
fun Collection<FieldPosition>.toPositionsMask(): Int {
    return fold(0) { acc, position -> acc or position.mask }
}

/**
 * The position a player's statistics count this one as. Slowpitch has its own outfield, with four
 * players instead of three: its left and right fielders count with the classic ones, and its two
 * center fielders (left-center and right-center) with the classic center fielder.
 */
val FieldPosition.statisticsPosition: FieldPosition
    get() = when (this) {
        FieldPosition.SLOWPITCH_LF -> FieldPosition.LEFT_FIELD
        FieldPosition.SLOWPITCH_LCF, FieldPosition.SLOWPITCH_RCF -> FieldPosition.CENTER_FIELD
        FieldPosition.SLOWPITCH_RF -> FieldPosition.RIGHT_FIELD
        else -> this
    }

/** How many times each [statisticsPosition] was held, in field order, whatever the strategy. */
fun List<FieldPosition>.countByStatisticsPosition(): Map<FieldPosition, Int> =
    groupingBy { it.statisticsPosition }.eachCount().toSortedMap()

/**
 * @property x
 * @property y
 */
data class FieldPositionCoordinate(val x: Float, val y: Float)
