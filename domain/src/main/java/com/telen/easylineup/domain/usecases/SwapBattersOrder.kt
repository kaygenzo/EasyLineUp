/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.BatterState

/**
 * Exchanges two batters' spots in the batting order, leaving everything else untouched. A
 * substitute on the bench holds no spot (order 0): swapping with it would take a batter out of
 * the batting order, so both are left as they were.
 */
class SwapBattersOrder {
    operator fun invoke(from: BatterState, to: BatterState): Pair<BatterState, BatterState> {
        if (from.isOnTheBench() || to.isOnTheBench()) {
            return from to to
        }
        return from.copy(playerOrder = to.playerOrder) to to.copy(playerOrder = from.playerOrder)
    }

    private fun BatterState.isOnTheBench() = playerOrder <= 0
}
