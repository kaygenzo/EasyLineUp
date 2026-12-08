/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.PlayerNumberOverlay
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.model.export.ExportBase
import com.telen.easylineup.domain.model.export.LineupExport
import com.telen.easylineup.domain.model.export.PlayerExport
import com.telen.easylineup.domain.model.export.PlayerNumberOverlayExport
import com.telen.easylineup.domain.model.export.PlayerPositionExport
import com.telen.easylineup.domain.model.export.TeamExport
import com.telen.easylineup.domain.model.export.TournamentExport
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.PlayerFieldPositionRepository
import com.telen.easylineup.domain.ports.repository.PlayerNumberOverlayRepository
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import com.telen.easylineup.domain.usecases.ImportData
import com.telen.easylineup.domain.usecases.ImportResult
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.argumentCaptor

@RunWith(MockitoJUnitRunner::class)
internal class ImportDataTests {

    @Mock lateinit var teamDao: TeamRepository
    @Mock lateinit var playerDao: PlayerRepository
    @Mock lateinit var playerNumberOverlayDao: PlayerNumberOverlayRepository
    @Mock lateinit var tournamentDao: TournamentRepository
    @Mock lateinit var lineupDao: LineupRepository
    @Mock lateinit var playerFieldPositionsDao: PlayerFieldPositionRepository

    lateinit var importData: ImportData

    private val teamHash = "team-hash"
    private val playerHash = "player-hash"
    private val tournamentHash = "tournament-hash"
    private val lineupHash = "lineup-hash"
    private val positionHash = "position-hash"
    private val overlayHash = "overlay-hash"

    private lateinit var exportBase: ExportBase

    private val transactionRunner = TestTransactionRunner()

    @Before
    fun init() {
        runBlocking {
        importData = ImportData(
            teamDao = teamDao,
            playerDao = playerDao,
            playerNumberOverlayDao = playerNumberOverlayDao,
            tournamentDao = tournamentDao,
            lineupDao = lineupDao,
            playerFieldPositionsDao = playerFieldPositionsDao,
            transactionRunner = transactionRunner,
            dispatcherProvider = testDispatcherProvider()
        )
        // No team on the device unless a test says otherwise: the import then picks a current one.
        Mockito.lenient().`when`(teamDao.getTeams()).thenReturn(emptyList())
        Mockito.lenient().`when`(tournamentDao.getTeamTournaments(any())).thenReturn(emptyList())
        Mockito.lenient()
            .`when`(playerFieldPositionsDao.getAllPlayerFieldPositionsForLineup(any()))
            .thenReturn(emptyList())
        Mockito.lenient().`when`(playerNumberOverlayDao.getPlayersNumberOverlay(any()))
            .thenReturn(emptyList())

        val playerExport = PlayerExport(
            id = playerHash,
            name = "toto",
            image = null,
            shirtNumber = 42,
            licenseNumber = "123",
            positions = 0,
            pitching = 0,
            batting = 0,
            email = "toto@mail.com",
            phone = "0102030405",
            sex = 0
        )

        val positionExport = PlayerPositionExport(
            id = positionHash,
            playerId = playerHash,
            position = 1,
            x = 0.1f,
            y = 0.2f,
            flags = 0,
            order = 1
        )

        val overlayExport = PlayerNumberOverlayExport(
            id = overlayHash,
            playerId = playerHash,
            number = 99
        )

        val lineupExport = LineupExport(
            id = lineupHash,
            name = "lineup",
            eventTime = 1000L,
            createdAt = 1000L,
            editedAt = 1000L,
            mode = 0,
            strategy = 0,
            extraHitters = 0,
            roster = listOf(playerHash),
            playerPositions = listOf(positionExport),
            playerNumberOverlays = listOf(overlayExport)
        )

        val tournamentExport = TournamentExport(
            id = tournamentHash,
            name = "champs",
            createdAt = 1000L,
            startTime = 1000L,
            endTime = 2000L,
            address = null,
            lineups = listOf(lineupExport)
        )

        val teamExport = TeamExport(
            id = teamHash,
            name = "team",
            image = null,
            type = 0,
            main = true,
            players = listOf(playerExport),
            tournaments = listOf(tournamentExport)
        )

        exportBase = ExportBase(teams = listOf(teamExport))
    }
    }

    private suspend fun mockAllNotFound() {
        Mockito.`when`(teamDao.getTeamByHash(teamHash)).thenReturn(null)
        Mockito.`when`(playerDao.getPlayerByHash(playerHash)).thenReturn(null)
        Mockito.`when`(tournamentDao.getTournamentByHash(1L, tournamentHash)).thenReturn(null)
        Mockito.`when`(lineupDao.getLineupByHash(lineupHash)).thenReturn(null)
        Mockito.`when`(playerFieldPositionsDao.getPlayerFieldPositionByHash(positionHash))
            .thenReturn(null)
        Mockito.`when`(playerNumberOverlayDao.getPlayerNumberOverlayByHash(overlayHash))
            .thenReturn(null)
    }

    private suspend fun mockAllInsertsSucceed() {
        Mockito.`when`(teamDao.insertTeam(any())).thenReturn(1L)
        Mockito.`when`(playerDao.insertPlayer(any())).thenReturn(2L)
        Mockito.`when`(tournamentDao.insertTournament(any())).thenReturn(3L)
        Mockito.`when`(lineupDao.insertLineup(any())).thenReturn(4L)
        Mockito.`when`(playerFieldPositionsDao.insertPlayerFieldPosition(any()))
            .thenReturn(5L)
        Mockito.`when`(playerNumberOverlayDao.insertPlayerNumberOverlay(any())).thenReturn(Unit)
    }

    private suspend fun mockAllFound() {
        val localTeam = Team(id = 1L, name = "team", hash = teamHash, main = true)
        Mockito.`when`(teamDao.getTeamByHash(teamHash)).thenReturn(localTeam)
        Mockito.lenient().`when`(teamDao.getTeams()).thenReturn(listOf(localTeam))
        Mockito.`when`(playerDao.getPlayerByHash(playerHash))
            .thenReturn(
                
                    Player(
                        id = 2L,
                        teamId = 1L,
                        name = "toto",
                        shirtNumber = 42,
                        licenseNumber = "123",
                        hash = playerHash
                    )
                
            )
        Mockito.`when`(tournamentDao.getTournamentByHash(1L, tournamentHash))
            .thenReturn(
                
                    Tournament(
                        id = 3L,
                        name = "champs",
                        createdAt = 1000L,
                        startTime = 1000L,
                        endTime = 2000L,
                        hash = tournamentHash
                    )
                
            )
        Mockito.`when`(lineupDao.getLineupByHash(lineupHash))
            .thenReturn(
                
                    Lineup(id = 4L, teamId = 1L, tournamentId = 3L, hash = lineupHash)
                
            )
        Mockito.`when`(playerFieldPositionsDao.getPlayerFieldPositionByHash(positionHash))
            .thenReturn(
                
                    PlayerFieldPosition(id = 5L, playerId = 2L, lineupId = 4L, hash = positionHash)
                
            )
        Mockito.`when`(playerNumberOverlayDao.getPlayerNumberOverlayByHash(overlayHash))
            .thenReturn(
                
                    PlayerNumberOverlay(id = 6L, lineupId = 4L, playerId = 2L, number = 99)
                
            )
    }

    private suspend fun mockAllUpdatesSucceed() {
        Mockito.`when`(teamDao.updateTeam(any())).thenReturn(Unit)
        Mockito.`when`(playerDao.updatePlayer(any())).thenReturn(Unit)
        Mockito.`when`(tournamentDao.updateTournament(any())).thenReturn(Unit)
        Mockito.`when`(lineupDao.updateLineup(any())).thenReturn(Unit)
        Mockito.`when`(playerFieldPositionsDao.updatePlayerFieldPosition(any()))
            .thenReturn(Unit)
        Mockito.`when`(playerNumberOverlayDao.updatePlayerNumberOverlay(any())).thenReturn(Unit)
    }

    private fun assertAllCounts(result: ImportResult, inserted: Int, updated: Int) {
        listOf(
            result.teams,
            result.players,
            result.tournaments,
            result.lineups,
            result.playerPositions,
            result.playerNumberOverlays
        ).forEach {
            assertEquals(inserted, it.inserted)
            assertEquals(updated, it.updated)
        }
    }

    @Test
    fun shouldInsertEverythingWhenNothingExists() = runTest {
        mockAllNotFound()
        mockAllInsertsSucceed()

        val importResult = importData(exportBase, updateIfExists = false)

        assertTrue(importResult.isSuccess)
        val result = importResult.getOrNull()!!
        assertAllCounts(result, inserted = 1, updated = 0)

        Mockito.verify(teamDao).insertTeam(any())
        Mockito.verify(playerDao).insertPlayer(any())
        Mockito.verify(tournamentDao).insertTournament(any())
        Mockito.verify(lineupDao).insertLineup(any())
        Mockito.verify(playerFieldPositionsDao).insertPlayerFieldPosition(any())
        Mockito.verify(playerNumberOverlayDao).insertPlayerNumberOverlay(any())
    }

    @Test
    fun shouldKeepTheExportedHashWhenInsertingAPlayerNumberOverlay() = runTest {
        mockAllNotFound()
        mockAllInsertsSucceed()
        val captor = argumentCaptor<PlayerNumberOverlay>()

        importData(exportBase, updateIfExists = false)

        Mockito.verify(playerNumberOverlayDao).insertPlayerNumberOverlay(captor.capture())
        assertEquals(overlayHash, captor.firstValue.hash)
    }

    @Test
    fun shouldMapEmailAndPhoneWhenInsertingPlayer() = runTest {
        mockAllNotFound()
        mockAllInsertsSucceed()

        importData(exportBase, updateIfExists = false)

        val captor = argumentCaptor<Player>()
        Mockito.verify(playerDao).insertPlayer(captor.capture())
        assertEquals("toto@mail.com", captor.firstValue.email)
        assertEquals("0102030405", captor.firstValue.phone)
    }

    @Test
    fun shouldBuildRosterFromInsertedPlayerIds() = runTest {
        mockAllNotFound()
        mockAllInsertsSucceed()

        importData(exportBase, updateIfExists = false)

        val captor = argumentCaptor<Lineup>()
        Mockito.verify(lineupDao).insertLineup(captor.capture())
        assertEquals(setOf(2L), captor.firstValue.roster)
    }

    @Test
    fun shouldUpdateEverythingWhenAllExistAndUpdateIfExistsTrue() = runTest {
        mockAllFound()
        mockAllUpdatesSucceed()

        val importResult = importData(exportBase, updateIfExists = true)

        assertTrue(importResult.isSuccess)
        val result = importResult.getOrNull()!!
        assertAllCounts(result, inserted = 0, updated = 1)

        Mockito.verify(teamDao).updateTeam(any())
        Mockito.verify(playerDao).updatePlayer(any())
        Mockito.verify(tournamentDao).updateTournament(any())
        Mockito.verify(lineupDao).updateLineup(any())
        Mockito.verify(playerFieldPositionsDao).updatePlayerFieldPosition(any())
        Mockito.verify(playerNumberOverlayDao).updatePlayerNumberOverlay(any())

        Mockito.verify(teamDao, Mockito.never()).insertTeam(any())
        Mockito.verify(playerDao, Mockito.never()).insertPlayer(any())
        Mockito.verify(tournamentDao, Mockito.never()).insertTournament(any())
        Mockito.verify(lineupDao, Mockito.never()).insertLineup(any())
        Mockito.verify(playerFieldPositionsDao, Mockito.never()).insertPlayerFieldPosition(any())
        Mockito.verify(playerNumberOverlayDao, Mockito.never()).insertPlayerNumberOverlay(any())
    }

    @Test
    fun shouldReuseALocalTournamentWithTheSameNameInsteadOfAddingASecondOne() = runTest {
        mockAllNotFound()
        mockAllInsertsSucceed()
        val local = Tournament(
            id = 9L,
            name = "champs",
            createdAt = 0L,
            startTime = 0L,
            endTime = 0L,
            hash = "local-hash"
        )
        Mockito.`when`(tournamentDao.getTeamTournaments(1L)).thenReturn(listOf(local))

        importData(exportBase, updateIfExists = false)

        Mockito.verify(tournamentDao, Mockito.never()).insertTournament(any())
        val captor = argumentCaptor<Lineup>()
        Mockito.verify(lineupDao).insertLineup(captor.capture())
        assertEquals(9L, captor.firstValue.tournamentId)
    }

    @Test
    fun aTournamentListedUnderTwoTeamsGivesEachTeamItsOwnCopy() = runTest {
        // as files exported before tournaments became a team's own list a shared one
        val teamExport = exportBase.teams.first()
        val otherTeam = teamExport.copy(
            id = "other-team-hash",
            main = false,
            players = emptyList(),
            tournaments = listOf(teamExport.tournaments.single().copy(lineups = emptyList()))
        )
        Mockito.`when`(teamDao.getTeamByHash(any())).thenReturn(null)
        Mockito.`when`(playerDao.getPlayerByHash(playerHash)).thenReturn(null)
        Mockito.`when`(tournamentDao.getTournamentByHash(any(), any())).thenReturn(null)
        Mockito.`when`(lineupDao.getLineupByHash(any())).thenReturn(null)
        Mockito.`when`(playerFieldPositionsDao.getPlayerFieldPositionByHash(any())).thenReturn(null)
        Mockito.`when`(playerNumberOverlayDao.getPlayerNumberOverlayByHash(any())).thenReturn(null)
        mockAllInsertsSucceed()
        Mockito.`when`(teamDao.insertTeam(any())).thenReturn(1L, 7L)

        importData(ExportBase(listOf(teamExport, otherTeam)), updateIfExists = false)

        val captor = argumentCaptor<Tournament>()
        Mockito.verify(tournamentDao, Mockito.times(2)).insertTournament(captor.capture())
        assertEquals(listOf(1L, 7L), captor.allValues.map { it.teamId })
        assertEquals(listOf(tournamentHash, tournamentHash), captor.allValues.map { it.hash })
    }

    @Test
    fun shouldKeepTheLocalNameWhenTheFileRenamesATournamentToATakenName() = runTest {
        mockAllFound()
        mockAllUpdatesSucceed()
        val other = Tournament(
            id = 8L,
            name = "champs",
            createdAt = 0L,
            startTime = 0L,
            endTime = 0L,
            hash = "other-hash"
        )
        Mockito.`when`(tournamentDao.getTournamentByHash(1L, tournamentHash)).thenReturn(
            other.copy(id = 3L, name = "local name", hash = tournamentHash)
        )
        Mockito.`when`(tournamentDao.getTeamTournaments(1L)).thenReturn(listOf(other))

        importData(exportBase, updateIfExists = true)

        val captor = argumentCaptor<Tournament>()
        Mockito.verify(tournamentDao).updateTournament(captor.capture())
        assertEquals(3L, captor.firstValue.id)
        assertEquals("local name", captor.firstValue.name)
    }

    @Test
    fun shouldSkipEverythingWhenAllExistAndUpdateIfExistsFalse() = runTest {
        mockAllFound()

        val importResult = importData(exportBase, updateIfExists = false)

        assertTrue(importResult.isSuccess)
        val result = importResult.getOrNull()!!
        assertAllCounts(result, inserted = 0, updated = 0)

        Mockito.verify(teamDao, Mockito.never()).insertTeam(any())
        Mockito.verify(teamDao, Mockito.never()).updateTeam(any())
        Mockito.verify(playerDao, Mockito.never()).insertPlayer(any())
        Mockito.verify(playerDao, Mockito.never()).updatePlayer(any())
    }

    @Test
    fun shouldReturnAllZerosForEmptyExport() = runTest {
        val importResult = importData(ExportBase(teams = listOf()), updateIfExists = false)

        assertTrue(importResult.isSuccess)
        val result = importResult.getOrNull()!!
        assertAllCounts(result, inserted = 0, updated = 0)
    }

    @Test
    fun shouldKeepAnAlphanumericLicenseNumber() = runTest {
        val teamExport = exportBase.teams.first()
        val brokenPlayer = teamExport.players.first().copy(licenseNumber = "FR-22841A")
        val brokenExport = ExportBase(
            teams = listOf(teamExport.copy(players = listOf(brokenPlayer)))
        )

        Mockito.`when`(teamDao.getTeamByHash(teamHash)).thenReturn(null)
        Mockito.`when`(playerDao.getPlayerByHash(playerHash)).thenReturn(null)
        Mockito.`when`(tournamentDao.getTournamentByHash(any(), any())).thenReturn(null)
        Mockito.`when`(lineupDao.getLineupByHash(any())).thenReturn(null)
        Mockito.`when`(playerFieldPositionsDao.getPlayerFieldPositionByHash(any())).thenReturn(null)
        Mockito.`when`(playerNumberOverlayDao.getPlayerNumberOverlayByHash(any())).thenReturn(null)
        mockAllInsertsSucceed()

        val importResult = importData(brokenExport, updateIfExists = false)

        assertTrue(importResult.isSuccess)
        val captor = argumentCaptor<Player>()
        Mockito.verify(playerDao).insertPlayer(captor.capture())
        assertEquals("FR-22841A", captor.firstValue.licenseNumber)
    }

    @Test
    fun shouldReadALegacyZeroLicenseNumberAsNone() = runTest {
        val teamExport = exportBase.teams.first()
        val brokenPlayer = teamExport.players.first().copy(licenseNumber = "0")
        val brokenExport = ExportBase(
            teams = listOf(teamExport.copy(players = listOf(brokenPlayer)))
        )

        Mockito.`when`(teamDao.getTeamByHash(teamHash)).thenReturn(null)
        Mockito.`when`(playerDao.getPlayerByHash(playerHash)).thenReturn(null)
        Mockito.`when`(tournamentDao.getTournamentByHash(any(), any())).thenReturn(null)
        Mockito.`when`(lineupDao.getLineupByHash(any())).thenReturn(null)
        Mockito.`when`(playerFieldPositionsDao.getPlayerFieldPositionByHash(any())).thenReturn(null)
        Mockito.`when`(playerNumberOverlayDao.getPlayerNumberOverlayByHash(any())).thenReturn(null)
        mockAllInsertsSucceed()

        val importResult = importData(brokenExport, updateIfExists = false)

        assertTrue(importResult.isSuccess)
        val captor = argumentCaptor<Player>()
        Mockito.verify(playerDao).insertPlayer(captor.capture())
        // numeric-only versions of the app exported "0" for a player without a license
        assertEquals("", captor.firstValue.licenseNumber)
    }

    @Test
    fun shouldPropagateInsertErrors() = runTest {
        mockAllNotFound()
        val exception = Exception("db error")
        Mockito.`when`(teamDao.insertTeam(any())).thenAnswer { throw exception }

        val importResult = importData(exportBase, updateIfExists = false)

        assertEquals(exception.message, importResult.exceptionOrNull()?.message)
    }

    /**
     * [teamDao.getTeamByHash] returning null means "not found" (an ordinary, expected outcome
     * handled by inserting); an actual repository error is a distinct failure that must
     * propagate instead of being interpreted as "team does not exist yet".
     */
    @Test
    fun shouldPropagateLookupErrorsInsteadOfTreatingThemAsNotFound() = runTest {
        val exception = RuntimeException("connection lost")
        Mockito.`when`(teamDao.getTeamByHash(teamHash)).thenAnswer { throw exception }

        val importResult = importData(exportBase, updateIfExists = false)

        assertEquals(exception, importResult.exceptionOrNull())
        Mockito.verify(teamDao, Mockito.never()).insertTeam(any())
    }

    @Test
    fun shouldImportEverythingInOneTransaction() = runTest {
        mockAllNotFound()
        mockAllInsertsSucceed()
        val inTransaction = mutableListOf<Boolean>()
        Mockito.`when`(teamDao.insertTeam(any())).thenAnswer {
            inTransaction.add(transactionRunner.isInTransaction)
            1L
        }
        Mockito.`when`(playerFieldPositionsDao.insertPlayerFieldPosition(any())).thenAnswer {
            inTransaction.add(transactionRunner.isInTransaction)
            5L
        }

        assertTrue(importData(exportBase, updateIfExists = false).isSuccess)
        assertEquals(listOf(true, true), inTransaction)
        assertEquals(1, transactionRunner.transactions)
    }

    @Test
    fun shouldKeepTheCurrentTeamHereWhenTheFileHasItsOwn() = runTest {
        mockAllNotFound()
        mockAllInsertsSucceed()
        Mockito.`when`(teamDao.getTeams())
            .thenReturn(listOf(Team(id = 9L, name = "local", main = true)))

        assertTrue(importData(exportBase, updateIfExists = false).isSuccess)

        Mockito.verify(teamDao).insertTeam(argThat { !main })
        Mockito.verify(teamDao, Mockito.never()).updateTeam(any())
    }

    @Test
    fun shouldKeepTheLocalFlagWhenUpdatingAnExistingTeam() = runTest {
        mockAllFound()
        mockAllUpdatesSucceed()
        val local = Team(id = 1L, name = "team", hash = teamHash, main = false)
        Mockito.`when`(teamDao.getTeamByHash(teamHash)).thenReturn(local)
        Mockito.`when`(teamDao.getTeams())
            .thenReturn(listOf(local, Team(id = 9L, name = "local", main = true)))

        assertTrue(importData(exportBase, updateIfExists = true).isSuccess)

        Mockito.verify(teamDao).updateTeam(argThat { id == 1L && !main })
        Mockito.verify(teamDao, Mockito.never()).updateTeam(argThat { main })
    }

    @Test
    fun shouldMakeTheFilesCurrentTeamCurrentWhenThereIsNoneHere() = runTest {
        mockAllNotFound()
        mockAllInsertsSucceed()
        Mockito.`when`(teamDao.getTeams()).thenReturn(emptyList())

        assertTrue(importData(exportBase, updateIfExists = false).isSuccess)

        Mockito.verify(teamDao).updateTeam(argThat { id == 1L && main })
    }

    @Test
    fun shouldMakeTheFirstImportedTeamCurrentWhenTheFileMarksNone() = runTest {
        mockAllNotFound()
        mockAllInsertsSucceed()
        Mockito.`when`(teamDao.getTeams()).thenReturn(emptyList())
        val unmarked = ExportBase(exportBase.teams.map { it.copy(main = false) })

        assertTrue(importData(unmarked, updateIfExists = false).isSuccess)

        Mockito.verify(teamDao).updateTeam(argThat { id == 1L && main })
    }

    /** Overwriting makes the file the reference for every field, a missing photo included. */
    @Test
    fun shouldRemoveTheLocalPhotoWhenOverwritingWithAFileThatHasNone() = runTest {
        mockAllFound()
        mockAllUpdatesSucceed()
        Mockito.`when`(playerDao.getPlayerByHash(playerHash)).thenReturn(
            Player(
                id = 1L,
                teamId = 1L,
                name = "toto",
                shirtNumber = 42,
                licenseNumber = "123",
                image = "file:///images/1.jpg",
                hash = playerHash
            )
        )

        assertTrue(importData(exportBase, updateIfExists = true).isSuccess)

        val captor = argumentCaptor<Player>()
        Mockito.verify(playerDao).updatePlayer(captor.capture())
        assertEquals(null, captor.firstValue.image)
    }

    /** A position only this device has in the imported lineup, 4. */
    private suspend fun mockLocalPosition(
        playerId: Long,
        position: Int,
        order: Int
    ): PlayerFieldPosition {
        val local = PlayerFieldPosition(
            id = 50L,
            playerId = playerId,
            lineupId = 4L,
            position = position,
            order = order,
            hash = "only-here"
        )
        Mockito.`when`(playerFieldPositionsDao.getAllPlayerFieldPositionsForLineup(4L))
            .thenReturn(listOf(local))
        return local
    }

    // The file's only position: player 2, on position 1, batting first.

    @Test
    fun shouldReplaceALocalPlayerOnTheSamePositionWhenOverwriting() = runTest {
        mockAllFound()
        mockAllUpdatesSucceed()
        val local = mockLocalPosition(playerId = 9L, position = 1, order = 5)

        assertTrue(importData(exportBase, updateIfExists = true).isSuccess)

        Mockito.verify(playerFieldPositionsDao).deletePositions(listOf(local))
    }

    @Test
    fun shouldReplaceTheSamePlayerElsewhereWhenOverwriting() = runTest {
        mockAllFound()
        mockAllUpdatesSucceed()
        val local = mockLocalPosition(playerId = 2L, position = 7, order = 5)

        assertTrue(importData(exportBase, updateIfExists = true).isSuccess)

        Mockito.verify(playerFieldPositionsDao).deletePositions(listOf(local))
    }

    @Test
    fun shouldReplaceALocalPlayerBattingAtTheSamePlaceWhenOverwriting() = runTest {
        mockAllFound()
        mockAllUpdatesSucceed()
        val local = mockLocalPosition(playerId = 9L, position = 7, order = 1)

        assertTrue(importData(exportBase, updateIfExists = true).isSuccess)

        Mockito.verify(playerFieldPositionsDao).deletePositions(listOf(local))
    }

    @Test
    fun shouldKeepALocalPositionThatClashesWithNothingWhenOverwriting() = runTest {
        mockAllFound()
        mockAllUpdatesSucceed()
        mockLocalPosition(playerId = 9L, position = 7, order = 5)

        assertTrue(importData(exportBase, updateIfExists = true).isSuccess)

        Mockito.verify(playerFieldPositionsDao, Mockito.never()).deletePositions(any())
    }

    @Test
    fun shouldKeepTheLocalPlayerOnTheSamePositionWhenNotOverwriting() = runTest {
        mockAllFound()
        Mockito.`when`(playerFieldPositionsDao.getPlayerFieldPositionByHash(positionHash))
            .thenReturn(null)
        mockLocalPosition(playerId = 9L, position = 1, order = 5)

        assertTrue(importData(exportBase, updateIfExists = false).isSuccess)

        Mockito.verify(playerFieldPositionsDao, Mockito.never()).insertPlayerFieldPosition(any())
        Mockito.verify(playerFieldPositionsDao, Mockito.never()).deletePositions(any())
    }

    @Test
    fun shouldKeepTheFirstOfTwoPositionsTheFileItselfClashesOn() = runTest {
        mockAllNotFound()
        mockAllInsertsSucceed()
        val team = exportBase.teams.single()
        val tournament = team.tournaments.single()
        val lineup = tournament.lineups.single()
        val twice = lineup.playerPositions.single().copy(id = "again", position = 7)
        val clashing = ExportBase(
            listOf(
                team.copy(
                    tournaments = listOf(
                        tournament.copy(
                            lineups = listOf(
                                lineup.copy(playerPositions = lineup.playerPositions + twice)
                            )
                        )
                    )
                )
            )
        )

        assertTrue(importData(clashing, updateIfExists = false).isSuccess)

        val captor = argumentCaptor<PlayerFieldPosition>()
        Mockito.verify(playerFieldPositionsDao).insertPlayerFieldPosition(captor.capture())
        assertEquals(positionHash, captor.firstValue.hash)
    }

    @Test
    fun shouldReplaceAPlayersOtherNumberInTheLineupWhenOverwriting() = runTest {
        mockAllFound()
        mockAllUpdatesSucceed()
        val local = PlayerNumberOverlay(60L, 4L, 2L, 12, "only-here")
        Mockito.`when`(playerNumberOverlayDao.getPlayersNumberOverlay(4L))
            .thenReturn(listOf(local))

        assertTrue(importData(exportBase, updateIfExists = true).isSuccess)

        Mockito.verify(playerNumberOverlayDao).deletePlayerNumberOverlays(listOf(local))
    }

    @Test
    fun shouldPutAPlayerOnAnUnknownPositionOnTheBench() = runTest {
        mockAllNotFound()
        mockAllInsertsSucceed()
        val team = exportBase.teams.single()
        val tournament = team.tournaments.single()
        val lineup = tournament.lineups.single()
        val unknown = lineup.playerPositions.single().copy(position = 99)
        val file = ExportBase(
            listOf(
                team.copy(
                    tournaments = listOf(
                        tournament.copy(
                            lineups = listOf(lineup.copy(playerPositions = listOf(unknown)))
                        )
                    )
                )
            )
        )

        assertTrue(importData(file, updateIfExists = false).isSuccess)

        val captor = argumentCaptor<PlayerFieldPosition>()
        Mockito.verify(playerFieldPositionsDao).insertPlayerFieldPosition(captor.capture())
        assertEquals(FieldPosition.SUBSTITUTE.id, captor.firstValue.position)
        assertEquals(0, captor.firstValue.order)
    }
    @Test
    fun shouldTakeTheBenchOfAnOlderFileOutOfTheBattingOrder() = runTest {
        // Up to 3.0, a substitute on the bench only was exported at order 200: it holds no spot.
        mockAllNotFound()
        mockAllInsertsSucceed()
        val team = exportBase.teams.single()
        val tournament = team.tournaments.single()
        val lineup = tournament.lineups.single()
        val bench = lineup.playerPositions.single()
            .copy(position = FieldPosition.SUBSTITUTE.id, order = 200, flags = 0)
        val file = ExportBase(
            listOf(
                team.copy(
                    tournaments = listOf(
                        tournament.copy(
                            lineups = listOf(lineup.copy(playerPositions = listOf(bench)))
                        )
                    )
                )
            )
        )

        assertTrue(importData(file, updateIfExists = false).isSuccess)

        val captor = argumentCaptor<PlayerFieldPosition>()
        Mockito.verify(playerFieldPositionsDao).insertPlayerFieldPosition(captor.capture())
        assertEquals(FieldPosition.SUBSTITUTE.id, captor.firstValue.position)
        assertEquals(0, captor.firstValue.order)
    }
}
