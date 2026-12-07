/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.PlayerWithPosition
import com.telen.easylineup.domain.model.TeamStrategy
import com.telen.easylineup.domain.model.batIfExtraHitterSlotFree
import com.telen.easylineup.domain.model.closeBattingSlot
import com.telen.easylineup.domain.model.getDesignatedPlayerOrder
import com.telen.easylineup.domain.model.getNextAvailableOrder
import com.telen.easylineup.domain.model.isBatter
import com.telen.easylineup.domain.model.isBattingSubstitute
import com.telen.easylineup.domain.model.isDpDh
import com.telen.easylineup.domain.model.isFlex
import com.telen.easylineup.domain.model.isSubstitute
import com.telen.easylineup.domain.model.reset
import com.telen.easylineup.domain.model.update
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.usecases.exceptions.NeedAssignBothPlayersException
import kotlinx.coroutines.withContext

class SaveDpAndFlex(private val dispatcherProvider: DispatcherProvider) {
    /** Returns [players] with [dp] and [flex] linked; [players] itself is untouched. */
    suspend operator fun invoke(
        lineup: Lineup,
        dp: Player?,
        flex: Player?,
        players: List<PlayerWithPosition>
    ): Result<List<PlayerWithPosition>> = runCatchingCancellable {
        withContext(dispatcherProvider.io()) {
            val theDp = dp ?: throw NeedAssignBothPlayersException()
            val theFlex = flex ?: throw NeedAssignBothPlayersException()
            val strategy = TeamStrategy.getStrategyById(lineup.strategy)
            val draft = players.toMutableList()
            val battingSubstitutesBefore = players.count { it.isBattingSubstitute() }

            val oldFlex = draft.indices.filter { draft[it].isFlex() }

            // assign the new player as flex
            val newFlex = draft.indexOfFirst { it.playerId == theFlex.id }
            // the slot the flex leaves in the batting order, which the DP takes
            val flexFreedOrder = draft.getOrNull(newFlex)
                ?.takeIf { it.isBatter() && !it.isFlex() }
                ?.order
            if (newFlex >= 0) {
                draft.update(newFlex) {
                    it.copy(
                        flags = PlayerFieldPosition.FLAG_FLEX,
                        order = strategy.getDesignatedPlayerOrder(lineup.extraHitters)
                    )
                }
            }

            // reset old flex flags and reset them because there can be only one flex
            oldFlex.filter { draft[it].playerId != theFlex.id }.forEach { index ->
                draft.update(index) { it.copy(flags = PlayerFieldPosition.FLAG_NONE) }
                val order = draft.getNextAvailableOrder(listOf(draft[index].order))
                draft.update(index) { it.copy(order = order) }
            }

            // check if there is a dp and reset him because there can be only one dp
            val oldDp = draft.indexOfFirst { it.isDpDh() }
            if (oldDp >= 0) {
                draft.update(oldDp) { it.reset() }
            }

            val newDp = draft.indexOfFirst { it.playerId == theDp.id }
            if (newDp >= 0) {
                val wasBattingSubstitute = draft[newDp].isBattingSubstitute()
                val previousOrder = draft[newDp].order
                draft.update(newDp) { it.copy(position = FieldPosition.DP_DH.id) }
                // The DP bats in the flex's place, wherever the DP batted before (a batting
                // substitute's own slot then closes, so the order stays continuous). Without
                // such a slot still free - the flex didn't bat, or the former flex took it back -
                // the DP takes the first free one.
                val order = flexFreedOrder?.takeIf { freed ->
                    draft.indices.none { index ->
                        index != newDp && draft[index].isBatter() && !draft[index].isFlex() &&
                            draft[index].order == freed
                    }
                } ?: draft.getNextAvailableOrder(listOf(previousOrder))
                draft.update(newDp) { it.copy(order = order) }
                if (wasBattingSubstitute && order != previousOrder) {
                    draft.closeBattingSlot(previousOrder)
                }
            }
            // whoever this sends to the bench follows the substitutes' rule: the former DP bats
            // while an extra-hitter slot is free; then, only if this freed an extra-hitter slot (a
            // batting substitute became the DP), the first one on the bench only takes it
            draft.batIfExtraHitterSlotFree(oldDp, strategy.batterSize, lineup.extraHitters)
            if (draft.count { it.isBattingSubstitute() } < battingSubstitutesBefore) {
                draft.batIfExtraHitterSlotFree(
                    draft.indexOfFirst { it.isSubstitute() && it.order <= 0 },
                    strategy.batterSize,
                    lineup.extraHitters
                )
            }
            draft
        }
    }
}
