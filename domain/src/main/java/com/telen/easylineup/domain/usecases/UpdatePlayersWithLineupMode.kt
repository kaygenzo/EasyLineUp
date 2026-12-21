/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.MODE_DISABLED
import com.telen.easylineup.domain.model.MODE_ENABLED
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.PlayerWithPosition
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.batIfExtraHitterSlotFree
import com.telen.easylineup.domain.model.closeBattingSlot
import com.telen.easylineup.domain.model.getDesignatedPlayerOrder
import com.telen.easylineup.domain.model.getNextAvailableOrder
import com.telen.easylineup.domain.model.isDpDh
import com.telen.easylineup.domain.model.isDpDhOrFlex
import com.telen.easylineup.domain.model.isFlex
import com.telen.easylineup.domain.model.isPitcher
import com.telen.easylineup.domain.model.reset
import com.telen.easylineup.domain.model.update
import com.telen.easylineup.domain.ports.DispatcherProvider
import kotlinx.coroutines.withContext

class UpdatePlayersWithLineupMode(private val dispatcherProvider: DispatcherProvider) {
    /** Returns [players] as [lineup]'s mode wants them; [players] itself is untouched. */
    suspend operator fun invoke(
        players: List<PlayerWithPosition>,
        lineup: Lineup,
        strategy: DefenseStrategy,
        teamType: Int
    ): Result<List<PlayerWithPosition>> = runCatchingCancellable {
        withContext(dispatcherProvider.io()) {
            val draft = players.toMutableList()
            when (lineup.mode) {
                MODE_ENABLED -> when (teamType) {
                    TeamType.SOFTBALL.id -> {
                        /* nothing to do */
                    }

                    TeamType.BASEBALL.id -> {
                        // find the pitcher if exists and set him at position 10 in lineup
                        val pitcher = draft.indexOfFirst { it.isPitcher() }
                        if (pitcher >= 0) {
                            draft.update(pitcher) {
                                it.copy(
                                    order = strategy.getDesignatedPlayerOrder(lineup.extraHitters),
                                    flags = PlayerFieldPosition.FLAG_FLEX
                                )
                            }
                        }
                    }

                    else -> throw IllegalArgumentException()
                }

                MODE_DISABLED -> {
                    // the DP goes to the bench, then follows the substitutes' rule
                    val dpIndex = draft.indexOfFirst { it.isDpDh() }
                    val dpOrder = draft.getOrNull(dpIndex)?.order ?: 0
                    // in baseball the DH only ever bats for the pitcher, who keeps pitching and
                    // bats again; in softball the flex can be anyone, and goes to the bench too
                    val pitcherIndex = draft.indexOfFirst { it.isPitcher() && it.isFlex() }
                        .takeIf { teamType == TeamType.BASEBALL.id } ?: -1
                    draft.indices
                        .filter { it != pitcherIndex && draft[it].isDpDhOrFlex() }
                        .forEach { draft.update(it) { player -> player.reset() } }
                    if (pitcherIndex >= 0) {
                        draft.batAgain(pitcherIndex, dpOrder)
                    } else {
                        // nobody takes the DP's slot: the batters after it move up
                        draft.closeBattingSlot(dpOrder)
                    }
                    draft.batIfExtraHitterSlotFree(
                        dpIndex,
                        strategy.batterSize,
                        lineup.extraHitters
                    )
                }
            }
            draft
        }
    }

    /**
     * The pitcher at [index] bats again: in the DH's slot, [dhOrder], or without a DH in the
     * first free one - the slot they left when the DH was turned on.
     */
    private fun MutableList<PlayerWithPosition>.batAgain(index: Int, dhOrder: Int) {
        update(index) { it.copy(order = 0, flags = PlayerFieldPosition.FLAG_NONE) }
        val order = dhOrder.takeIf { it > 0 } ?: getNextAvailableOrder()
        update(index) { it.copy(order = order) }
    }
}
