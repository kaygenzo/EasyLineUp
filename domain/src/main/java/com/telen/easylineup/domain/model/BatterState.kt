/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

/**
 * @property playerId
 * @property playerFlag
 * @property playerOrder
 * @property playerName
 * @property playerNumber
 * @property playerPosition
 * @property playerPositionDesc
 * @property canShowPosition
 * @property canMove
 * @property canShowDescription
 * @property canShowOrder
 * @property applyBackground
 * @property isEditable
 */
data class BatterState(
    val playerId: Long,
    val playerFlag: Int,
    val playerOrder: Int,
    val playerName: String,
    val playerNumber: String,
    val playerPosition: FieldPosition,
    val playerPositionDesc: String,
    val canShowPosition: Boolean,
    val canMove: Boolean,
    val canShowDescription: Boolean,
    val canShowOrder: Boolean,
    val applyBackground: Boolean,
    val isEditable: Boolean
)

/**
 * Those who bat, in their batting order: the list without the substitutes on the bench and the
 * flex, who don't (the DP, or the DH, bats in the flex's place). They keep their own order, so
 * an empty slot - a position nobody holds yet - stays visible instead of shifting the numbers.
 */
fun List<BatterState>.battingOnly(): List<BatterState> =
    filter { it.canShowOrder }.sortedBy { it.playerOrder }

/**
 * A substitute who bats: they hold one of the extra-hitter slots, on top of the players in the
 * field. A substitute on the bench only has no batting order, so isn't one.
 */
fun BatterState.isExtraHitter(): Boolean = playerPosition.isSubstitute() && canShowOrder
