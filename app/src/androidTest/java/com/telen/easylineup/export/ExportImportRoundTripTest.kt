/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.telen.easylineup.domain.model.PlayerNumberOverlay
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.ports.ImportFileReader
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.PlayerFieldPositionRepository
import com.telen.easylineup.domain.ports.repository.PlayerNumberOverlayRepository
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import com.telen.easylineup.domain.usecases.DeleteAllData
import com.telen.easylineup.domain.usecases.ExportData
import com.telen.easylineup.domain.usecases.ImportData
import com.telen.easylineup.testing.SeedDatabaseRule
import com.telen.easylineup.testing.inject
import com.telen.easylineup.utils.ImageStore
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * An `.elu` file is how a coach backs up or moves their whole season, so this runs the real chain
 * end to end - use cases, JSON wire format, a file on disk, real Room database - and compares
 * what comes back row by row. Every piece has its own mocked test elsewhere; only this one proves
 * they agree with each other, for instance that a position still points at the right player
 * once every id has been regenerated.
 *
 * Not covered: [com.telen.easylineup.utils.ExportFileWriterImpl], which needs a real folder
 * picked through the system's document picker. The file is written directly here instead.
 */
@RunWith(AndroidJUnit4::class)
class ExportImportRoundTripTest {
    @get:Rule
    val seedRule = SeedDatabaseRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val exportData: ExportData by inject()
    private val importData: ImportData by inject()
    private val deleteAllData: DeleteAllData by inject()
    private val teams: TeamRepository by inject()
    private val players: PlayerRepository by inject()
    private val tournaments: TournamentRepository by inject()
    private val lineups: LineupRepository by inject()
    private val positions: PlayerFieldPositionRepository by inject()
    private val overlays: PlayerNumberOverlayRepository by inject()

    /** Every field that must survive, keyed by hash since ids are regenerated on import. */
    private data class Snapshot(
        val teams: Set<List<Any?>>,
        val players: Set<List<Any?>>,
        val tournaments: Set<List<Any?>>,
        val lineups: Set<List<Any?>>,
        val positions: Set<List<Any?>>,
        val overlays: Set<List<Any?>>
    )

    private suspend fun snapshot(): Snapshot {
        val playerHashes = players.getPlayers().associate { it.id to it.hash }
        val allLineups = lineups.getLineups()
        val lineupHashes = allLineups.associate { it.id to it.hash }
        val tournamentHashes = tournaments.getTournaments().associate { it.id to it.hash }
        val teamHashes = teams.getTeams().associate { it.id to it.hash }
        return Snapshot(
            teams = teams.getTeams().map { listOf(it.hash, it.name, it.type) }.toSet(),
            players = players.getPlayers().map {
                listOf(it.hash, it.name, it.shirtNumber, it.licenseNumber, it.positions, it.sex)
            }.toSet(),
            tournaments = tournaments.getTournaments().map {
                listOf(
                    teamHashes[it.teamId], it.hash, it.name, it.startTime, it.endTime, it.address
                )
            }.toSet(),
            lineups = allLineups.map {
                listOf(
                    it.hash,
                    it.name,
                    tournamentHashes[it.tournamentId],
                    it.mode,
                    it.strategyId,
                    it.extraHitters,
                    it.eventTimeInMillis
                )
            }.toSet(),
            positions = positions.getPlayerFieldPositions().map {
                listOf(
                    it.hash,
                    playerHashes[it.playerId],
                    lineupHashes[it.lineupId],
                    it.position,
                    it.x,
                    it.y,
                    it.order,
                    it.flags
                )
            }.toSet(),
            overlays = allLineups.flatMap { overlays.getPlayersNumberOverlay(it.id) }.map {
                listOf(it.hash, playerHashes[it.playerId], lineupHashes[it.lineupId], it.number)
            }.toSet()
        )
    }

    /** The export archive, as the app writes it: the data file and the photos. */
    private suspend fun exportToFile(): File {
        val export = exportData().getOrThrow()
        return File(context.cacheDir, "round_trip.zip").apply {
            outputStream().use {
                writeExportArchive(export, "round_trip.elu", it, imageStore::read)
            }
        }
    }

    // From Koin, as the app gets them: R8 may reshape a constructor the app never calls itself.
    private val imageStore: ImageStore by inject()
    private val importFileReader: ImportFileReader by inject()

    private fun read(file: File) = importFileReader.read(Uri.fromFile(file).toString())

    @Before
    fun addANumberOverlay() = runBlocking {
        val fixture = seedRule.fixture
        overlays.insertPlayerNumberOverlay(
            PlayerNumberOverlay(
                lineupId = fixture.lineupId,
                playerId = fixture.playerIds.first(),
                number = 42
            )
        )
    }

    @Test
    fun importingAnExportIntoAnEmptyDatabaseRestoresEveryRow() = runBlocking {
        val file = exportToFile()
        val before = snapshot()
        assertEquals(12, before.players.size)
        assertEquals(12, before.positions.size)
        assertEquals(1, before.overlays.size)

        deleteAllData().getOrThrow()
        assertTrue(teams.getTeams().isEmpty())
        importData(read(file), updateIfExists = false).getOrThrow()

        assertEquals(before, snapshot())
    }

    @Test
    fun importingTwiceDoesNotDuplicateAnything() = runBlocking {
        val file = exportToFile()
        val before = snapshot()

        val result = importData(read(file), updateIfExists = false).getOrThrow()

        assertEquals(before, snapshot())
        assertEquals(0, result.teams.inserted)
        assertEquals(0, result.players.inserted)
        assertEquals(0, result.lineups.inserted)
        assertEquals(0, result.playerPositions.inserted)
        assertEquals(0, result.playerNumberOverlays.inserted)
    }

    @Test
    fun importingTheSameFileAgainAfterARestoreDoesNotDuplicateAnything() = runBlocking {
        val file = exportToFile()
        val before = snapshot()
        deleteAllData().getOrThrow()
        importData(read(file), updateIfExists = false).getOrThrow()

        importData(read(file), updateIfExists = false).getOrThrow()

        assertEquals(before, snapshot())
    }

    @Test
    fun importingWithoutUpdateKeepsLocalChanges() = runBlocking {
        val file = exportToFile()
        val player = players.getPlayerById(seedRule.fixture.playerIds.first())
        players.updatePlayer(player.copy(name = "Renamed Locally"))

        importData(read(file), updateIfExists = false).getOrThrow()

        assertEquals("Renamed Locally", players.getPlayerById(player.id).name)
    }

    @Test
    fun importingWithUpdateOverwritesLocalChanges() = runBlocking {
        val file = exportToFile()
        val before = snapshot()
        val player = players.getPlayerById(seedRule.fixture.playerIds.first())
        players.updatePlayer(player.copy(name = "Renamed Locally"))

        val result = importData(read(file), updateIfExists = true).getOrThrow()

        assertEquals(before, snapshot())
        assertEquals(12, result.players.updated)
    }

    @Test
    fun importingAnotherDevicesFileKeepsTheLocalCurrentTeam() = runBlocking {
        // The file's team is the current one where it was exported, so it is marked main too.
        val file = exportToFile()
        deleteAllData().getOrThrow()
        val localId = teams.insertTeam(Team(name = "Local", main = true))

        importData(read(file), updateIfExists = false).getOrThrow()

        assertEquals(listOf(localId), teams.getTeams().filter { it.main }.map { it.id })
    }

    @Test
    fun importingAFileWithoutACurrentTeamStillLeavesOne() = runBlocking {
        val team = teams.getTeams().single()
        teams.updateTeam(team.copy(main = false))
        val file = exportToFile()
        deleteAllData().getOrThrow()

        importData(read(file), updateIfExists = false).getOrThrow()

        assertEquals(1, teams.getTeams().count { it.main })
    }

    @Test
    fun photosComeBackWithTheirPlayersAndTeams() = runBlocking {
        val teamPhoto = byteArrayOf(1, 2, 3)
        val playerPhoto = byteArrayOf(4, 5, 6)
        val team = teams.getTeams().single()
        teams.updateTeam(team.copy(image = imageStore.save(teamPhoto, "png")))
        val player = players.getPlayerById(seedRule.fixture.playerIds.first())
        players.updatePlayer(player.copy(image = imageStore.save(playerPhoto, "jpg")))
        val file = exportToFile()

        // Another device: neither the data nor the photos are there.
        deleteAllData().getOrThrow()
        File(context.filesDir, "images").deleteRecursively()
        importData(read(file), updateIfExists = false).getOrThrow()

        val importedTeam = teams.getTeams().single()
        val importedPlayer = players.getPlayerByHash(player.hash!!)!!
        assertArrayEquals(teamPhoto, imageStore.read(importedTeam.image!!))
        assertArrayEquals(playerPhoto, imageStore.read(importedPlayer.image!!))
        assertEquals(1, players.getPlayers().count { it.image != null })
    }

    @Test
    fun overwritingWithAFileThatHasNoPhotoRemovesTheLocalOne() = runBlocking {
        val file = exportToFile()
        val player = players.getPlayerById(seedRule.fixture.playerIds.first())
        players.updatePlayer(player.copy(image = imageStore.save(byteArrayOf(7, 8), "jpg")))

        importData(read(file), updateIfExists = true).getOrThrow()

        assertEquals(null, players.getPlayerById(player.id).image)
    }

    /** Null for the whole team, and the players picked otherwise, perhaps nobody. */
    @Test
    fun aLineupsRosterComesBackAsItWas() = runBlocking {
        val lineup = lineups.getLineupById(seedRule.fixture.lineupId)
        val picked = seedRule.fixture.playerIds.take(2).toSet()
        val pickedHashes = players.getPlayers().filter { it.id in picked }.map { it.hash }.toSet()

        listOf(null, emptySet(), picked).forEach { roster ->
            val current = lineups.getLineupByHash(lineup.hash!!)!!
            val ids = roster?.let {
                players.getPlayers().filter { p -> p.hash in pickedHashes && it.isNotEmpty() }
                    .map { p -> p.id }.toSet()
            }
            lineups.updateLineup(current.copy(roster = ids))
            val file = exportToFile()
            deleteAllData().getOrThrow()

            importData(read(file), updateIfExists = false).getOrThrow()

            val imported = lineups.getLineupByHash(lineup.hash!!)!!.roster
            val importedHashes = imported?.map { players.getPlayerById(it).hash }?.toSet()
            assertEquals(if (roster.isNullOrEmpty()) roster else pickedHashes, importedHashes)
        }
    }
}
