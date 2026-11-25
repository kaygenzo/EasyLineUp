/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export.json

import com.telen.easylineup.domain.model.export.PlayerExport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** A file edited by hand, or by another program, is read even when not quite the app's JSON. */
class ExportFileParsingLeniencyTest {
    private fun file(player: String) =
        """{"teams":[{"id":"t","name":"T","players":[{"id":"p","name":"P",$player}]}]}"""

    private fun read(player: String): PlayerExport =
        parseExportFile(file(player).reader()).teams.single().players.single()

    @Test
    fun aLicenseNumberMayMissItsQuotes() {
        assertEquals("1000", read(""""licenseNumber":1000""").licenseNumber)
        assertEquals("AB12", read(""""licenseNumber":AB12""").licenseNumber)
    }

    @Test
    fun aLicenseNumberKeepsItsDigitsAsWritten() {
        assertEquals("0071.0", read(""""licenseNumber":"0071.0"""").licenseNumber)
    }

    @Test
    fun aWholeNumberMayBeWrittenWithDecimals() {
        assertEquals(7, read(""""shirtNumber":7.0""").shirtNumber)
        assertEquals(-7, read(""""shirtNumber":-7.00""").shirtNumber)
        assertEquals(70, read(""""shirtNumber":7e1""").shirtNumber)
    }

    @Test
    fun aNumberMayBeQuoted() {
        assertEquals(7, read(""""shirtNumber":"7"""").shirtNumber)
    }

    @Test
    fun aDateMayBeWrittenWithDecimals() {
        val json = """{"teams":[{"id":"t","name":"T","createdAt":1697000000000.0}]}"""

        assertEquals(1697000000000L, parseExportFile(json.reader()).teams.single().createdAt)
    }

    @Test
    fun aByteOrderMarkIsSkipped() {
        val text = "\uFEFF" + file(""""shirtNumber":7""")

        assertEquals(1, parseExportFile(text.reader()).teams.size)
    }

    @Test
    fun aNumberThatIsNotWholeOrTooLargeIsStillRefused() {
        listOf("7.5", "1e400", "99999999999").forEach { number ->
            assertThrows(number, InvalidExportFileException::class.java) {
                read(""""shirtNumber":$number""")
            }
        }
    }

    @Test
    fun aFileThatIsNotAnExportIsStillRefused() {
        listOf("not valid json at all", "[]", "7", "\"text\"", "{\"teams\":[", "\uFEFF").forEach {
            assertThrows(it, InvalidExportFileException::class.java) {
                parseExportFile(it.reader())
            }
        }
    }
}
