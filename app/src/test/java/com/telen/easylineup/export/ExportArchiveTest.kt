/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export

import com.telen.easylineup.domain.model.export.ExportBase
import com.telen.easylineup.domain.model.export.PlayerExport
import com.telen.easylineup.domain.model.export.TeamExport
import com.telen.easylineup.export.json.InvalidExportFileException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportArchiveTest {
    private val teamPhoto = byteArrayOf(1, 2, 3)
    private val playerPhoto = byteArrayOf(4, 5, 6)

    private fun export(teamImage: String?, playerImage: String?) = ExportBase(
        listOf(
            TeamExport(
                id = "team-1",
                name = "Hawks",
                image = teamImage,
                type = 0,
                main = true,
                players = listOf(
                    PlayerExport(
                        id = "player-1",
                        name = "Jonas",
                        image = playerImage,
                        shirtNumber = 7,
                        licenseNumber = "",
                        positions = 0,
                        pitching = 0,
                        batting = 0,
                        email = null,
                        phone = null,
                        sex = 0
                    )
                ),
                tournaments = emptyList()
            )
        )
    )

    private fun archive(export: ExportBase, photos: Map<String, ByteArray>): ByteArray =
        ByteArrayOutputStream().also { output ->
            writeExportArchive(export, "data.elu", output) { photos[it] }
        }.toByteArray()

    @Test
    fun photosTravelWithTheDataAndPointAtTheirNewCopies() {
        val bytes = archive(
            export("content://old/team.jpg", "file:///old/player.png"),
            mapOf("content://old/team.jpg" to teamPhoto, "file:///old/player.png" to playerPhoto)
        )
        val saved = mutableMapOf<String, ByteArray>()

        val imported = readExportArchive(ByteArrayInputStream(bytes)) { photo, extension ->
            "file:///new/${saved.size}.$extension".also { saved[it] = photo }
        }

        val team = imported.teams.single()
        assertArrayEquals(teamPhoto, saved.getValue(team.image!!))
        assertArrayEquals(playerPhoto, saved.getValue(team.players.single().image!!))
        assertTrue(team.players.single().image!!.endsWith(".png"))
    }

    @Test
    fun thePhotoSharedByTwoEntriesIsStoredOnce() {
        val photo = "content://old/shared.jpg"
        val bytes = archive(export(photo, photo), mapOf(photo to teamPhoto))
        var savedCount = 0

        val imported = readExportArchive(ByteArrayInputStream(bytes)) { _, _ ->
            savedCount++
            "file:///new/shared.jpg"
        }

        assertEquals(1, savedCount)
        assertEquals("file:///new/shared.jpg", imported.teams.single().players.single().image)
    }

    @Test
    fun aPhotoThatCannotBeReadIsLeftOutRatherThanLinked() {
        val bytes = archive(export("content://deleted/team.jpg", null), emptyMap())

        val imported = readExportArchive(ByteArrayInputStream(bytes)) { _, _ -> "unused" }

        assertNull(imported.teams.single().image)
    }

    @Test
    fun aPhotoMissingFromTheArchiveImportsWithNoPhoto() {
        val json = """{"teams":[{"id":"team-1","name":"Hawks","image":"images/9.jpg",""" +
            """"type":0,"main":true,"players":[],"tournaments":[]}]}"""
        val bytes = ByteArrayOutputStream().also { output ->
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry("data.elu"))
                zip.write(json.toByteArray())
                zip.closeEntry()
            }
        }.toByteArray()

        val imported = readExportArchive(ByteArrayInputStream(bytes)) { _, _ -> "unused" }

        assertNull(imported.teams.single().image)
    }

    @Test
    fun aPlainEluFileFromBeforeTheArchiveStillImports() {
        val json = """{"teams":[{"id":"team-1","name":"Hawks","image":"content://old/t.jpg",""" +
            """"type":0,"main":true,"players":[],"tournaments":[]}]}"""

        val imported = readExportArchive(ByteArrayInputStream(json.toByteArray())) { _, _ ->
            error("a plain file has no photo to store")
        }

        assertEquals("Hawks", imported.teams.single().name)
        assertNull(imported.teams.single().image)
    }

    @Test(expected = InvalidExportFileException::class)
    fun anArchiveWithNoDataFileIsRefused() {
        val bytes = ByteArrayOutputStream().also { output ->
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry("images/0.jpg"))
                zip.write(teamPhoto)
                zip.closeEntry()
            }
        }.toByteArray()

        readExportArchive(ByteArrayInputStream(bytes)) { _, _ -> "unused" }
    }

    @Test
    fun aWebLinkTravelsAsIsWithNoPhotoToPack() {
        val bytes = archive(export("https://example.com/team.jpg", null), emptyMap())

        val imported = readExportArchive(ByteArrayInputStream(bytes)) { _, _ -> "unused" }

        assertEquals("https://example.com/team.jpg", imported.teams.single().image)
    }

    @Test
    fun aFileCannotPointAPhotoAtAFileOfThisDevice() {
        val json = """{"teams":[{"id":"team-1","name":"Hawks",""" +
            """"image":"file:///data/data/com.telen.easylineup/databases/easylineup_database",""" +
            """"type":0,"main":true,"players":[],"tournaments":[]}]}"""

        val imported = readExportArchive(ByteArrayInputStream(json.toByteArray())) { _, _ ->
            "unused"
        }

        assertNull(imported.teams.single().image)
    }
}
