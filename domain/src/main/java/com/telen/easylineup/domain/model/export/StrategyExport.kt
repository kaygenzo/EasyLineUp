/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model.export

/**
 * A team's own strategy, written in full so another device can draw it: a lineup only names
 * its strategy by hash, and a preset never needs this since every device has them.
 *
 * @property id the strategy's hash, which lineups' `strategyHash` points at
 * @property name
 * @property matchType a match type id
 * @property archived
 * @property positions in display order
 */
data class StrategyExport(
    val id: String,
    val name: String?,
    val matchType: Int,
    val archived: Boolean,
    val positions: List<StrategyPositionExport>
)

/**
 * @property position a field position id
 * @property x in percent of the field's width
 * @property y in percent of the field's height
 */
data class StrategyPositionExport(
    val position: Int,
    val x: Float,
    val y: Float
)
