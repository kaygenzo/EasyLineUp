/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.RosterPlayerStatus
import com.telen.easylineup.domain.model.TeamRosterSummary
import com.telen.easylineup.domain.usecases.ToggleWholeRoster
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

internal class ToggleWholeRosterTests {
    private lateinit var toggleWholeRoster: ToggleWholeRoster

    private fun player(id: Long) =
        Player(
            id = id,
            teamId = 1L,
            name = "p$id",
            shirtNumber = id.toInt(),
            licenseNumber = id.toString()
        )

    @Before
    fun init() {
        toggleWholeRoster = ToggleWholeRoster()
    }

    @Test
    fun shouldDeselectEveryPlayer() {
        val roster = TeamRosterSummary(
            status = Constants.STATUS_ALL,
            players = listOf(
                RosterPlayerStatus(player(1L), status = true, playerNumberOverlay = null),
                RosterPlayerStatus(player(2L), status = true, playerNumberOverlay = null)
            )
        )

        val result = toggleWholeRoster(roster)

        assertTrue(result.players.none { it.status })
    }

    @Test
    fun shouldReportPartialStatus() {
        val roster = TeamRosterSummary(
            status = Constants.STATUS_ALL,
            players = listOf(RosterPlayerStatus(
                player(1L),
                status = true,
                playerNumberOverlay = null
            ))
        )

        val result = toggleWholeRoster(roster)

        assertEquals(Constants.STATUS_PARTIAL, result.status)
    }
    @Test
    fun shouldSelectEveryPlayerWhenNobodyIs() {
        val roster = TeamRosterSummary(
            status = Constants.STATUS_PARTIAL,
            players = listOf(
                RosterPlayerStatus(player(1L), status = false, playerNumberOverlay = null),
                RosterPlayerStatus(player(2L), status = false, playerNumberOverlay = null)
            )
        )

        val result = toggleWholeRoster(roster)

        assertTrue(result.players.all { it.status })
        assertEquals(Constants.STATUS_ALL, result.status)
    }
}
