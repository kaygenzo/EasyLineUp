/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.repository.model

import com.telen.easylineup.domain.model.Lineup
import org.junit.Assert.assertEquals
import org.junit.Test

internal class RoomLineupTest {
    @Test
    fun shouldMapRoomLineupToDomain() {
        val room = RoomLineup(
            id = 1L,
            name = "Lineup",
            teamId = 2L,
            tournamentId = 3L,
            mode = 1,
            strategyId = 2L,
            extraHitters = 1,
            eventTimeInMillis = 1000L,
            createdTimeInMillis = 2000L,
            editedTimeInMillis = 3000L,
            hasRoster = true,
            hash = "hash-1"
        )

        val domain = RoomLineupWithRoster(room, listOf(1L, 2L)).toDomain()

        assertEquals(room.id, domain.id)
        assertEquals(room.name, domain.name)
        assertEquals(room.teamId, domain.teamId)
        assertEquals(room.tournamentId, domain.tournamentId)
        assertEquals(room.mode, domain.mode)
        assertEquals(room.strategyId, domain.strategyId)
        assertEquals(room.extraHitters, domain.extraHitters)
        assertEquals(room.eventTimeInMillis, domain.eventTimeInMillis)
        assertEquals(room.createdTimeInMillis, domain.createdTimeInMillis)
        assertEquals(room.editedTimeInMillis, domain.editedTimeInMillis)
        assertEquals(setOf(1L, 2L), domain.roster)
        assertEquals(room.hash, domain.hash)
    }

    @Test
    fun shouldMapDomainLineupToRoom() {
        val domain = Lineup(
            id = 1L,
            name = "Lineup",
            teamId = 2L,
            tournamentId = 3L,
            mode = 1,
            strategyId = 2L,
            extraHitters = 1,
            eventTimeInMillis = 1000L,
            createdTimeInMillis = 2000L,
            editedTimeInMillis = 3000L,
            roster = setOf(1L, 2L),
            hash = "hash-1"
        )

        val room = domain.toRoom()

        assertEquals(domain.id, room.id)
        assertEquals(domain.name, room.name)
        assertEquals(domain.teamId, room.teamId)
        assertEquals(domain.tournamentId, room.tournamentId)
        assertEquals(domain.mode, room.mode)
        assertEquals(domain.strategyId, room.strategyId)
        assertEquals(domain.extraHitters, room.extraHitters)
        assertEquals(domain.eventTimeInMillis, room.eventTimeInMillis)
        assertEquals(domain.createdTimeInMillis, room.createdTimeInMillis)
        assertEquals(domain.editedTimeInMillis, room.editedTimeInMillis)
        assertEquals(true, room.hasRoster)
        assertEquals(domain.hash, room.hash)
    }

    @Test
    fun shouldTellTheWholeTeamFromNobodyPicked() {
        val wholeTeam = RoomLineupWithRoster(RoomLineup(id = 1L, hasRoster = false))
        val nobody = RoomLineupWithRoster(RoomLineup(id = 1L, hasRoster = true))

        assertEquals(null, wholeTeam.toDomain().roster)
        assertEquals(emptySet<Long>(), nobody.toDomain().roster)
        assertEquals(false, Lineup(roster = null).toRoom().hasRoster)
        assertEquals(true, Lineup(roster = emptySet()).toRoom().hasRoster)
    }
}
