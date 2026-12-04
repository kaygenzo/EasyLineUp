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
 * The batting order as a lineup card prints it: those who bat, then the flex, who has no slot of
 * their own but is named so the reader knows whose place the DP (or the DH) takes.
 */
fun List<BatterState>.battingOnlyThenFlex(): List<BatterState> =
    battingOnly() + filter { it.isFlex() && !it.canShowOrder }

/** The fielder the DP (or the DH) bats for: they play without batting. */
fun BatterState.isFlex(): Boolean = playerFlag and PlayerFieldPosition.FLAG_FLEX > 0

/** The DP (or the DH, in baseball): they bat in the flex's place, without playing the field. */
fun BatterState.isDpDh(): Boolean = playerPosition == FieldPosition.DP_DH

/**
 * A substitute who bats: they hold one of the extra-hitter slots, on top of the players in the
 * field. A substitute on the bench only has no batting order, so isn't one.
 */
fun BatterState.isExtraHitter(): Boolean = playerPosition.isSubstitute() && canShowOrder
