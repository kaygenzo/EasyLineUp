/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.PlayerWithPosition
import com.telen.easylineup.domain.model.isAssigned
import com.telen.easylineup.domain.model.isDefensePlayer
import com.telen.easylineup.domain.model.isSubstitute
import com.telen.easylineup.domain.model.searchTextOrder
import com.telen.easylineup.domain.ports.DispatcherProvider
import kotlinx.coroutines.withContext

/**
 * The players that can be put on a position of [lineup]: those of its roster not on the field
 * yet, or on the bench unless the position is the bench itself. The roster is the one [lineup]
 * carries, not the one saved: an edit session changes it in memory until the lineup is saved,
 * and the players it adds must be offered right away.
 */
class GetListAvailablePlayersForSelection(
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(
        players: List<PlayerWithPosition>,
        position: FieldPosition?,
        lineup: Lineup
    ): Result<List<PlayerWithPosition>> = runCatchingCancellable {
        withContext(dispatcherProvider.io()) {
            var listAvailablePlayers = players
                // get only player no placed on a position except the substitutes, but only
                // if it is not to add in the container of substitutes
                .filter {
                    val setAsSubstitute = position == FieldPosition.SUBSTITUTE
                    !it.isAssigned() || (it.isSubstitute() && !setAsSubstitute)
                }
                // no player excluded from the lineup roster (null: the whole team)
                .filter { lineup.roster?.contains(it.playerId) ?: true }

            position?.run {
                if (isDefensePlayer()) {
                    listAvailablePlayers = listAvailablePlayers
                        .sortedWith(getPlayerComparator(this))
                }
            }

            listAvailablePlayers
        }
    }

    private fun getPlayerComparator(position: FieldPosition): Comparator<PlayerWithPosition> {
        return Comparator { position1, position2 ->
            val firstHasPosition = position1.playerPositions and position.mask > 0
            val secondHasPosition = position2.playerPositions and position.mask > 0
            if (firstHasPosition && !secondHasPosition) {
                -1
            } else if (!firstHasPosition && secondHasPosition) {
                1
            } else {
                searchTextOrder.compare(position1.playerName, position2.playerName)
            }
        }
    }
}
