/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

import org.junit.Assert.assertEquals
import org.junit.Test

/** Every character is 1 wide: a line of 10 holds 10 characters. */
class WrapTextTest {
    private fun wrap(text: String, width: Float = 10f) =
        wrapText(text, width) { it.length.toFloat() }

    @Test
    fun aShortTextStaysOnOneLine() {
        assertEquals(listOf("Albert #90"), wrap("Albert #90"))
    }

    @Test
    fun aLongTextWrapsAtSpaces() {
        assertEquals(listOf("de la", "Fontaine", "du", "Montparnas", "se"),
            wrap("de la Fontaine du Montparnasse"))
    }

    @Test
    fun aHyphenatedNameWrapsAfterTheHyphen() {
        assertEquals(listOf("Maximilien-", "Alexandre"), wrap("Maximilien-Alexandre", 11f))
    }

    @Test
    fun aWordWiderThanALineIsCutWithinIt() {
        assertEquals(listOf("abcdefghij", "klm"), wrap("abcdefghijklm"))
    }

    @Test
    fun anEmptyTextIsOneEmptyLine() {
        assertEquals(listOf(""), wrap(""))
    }
}
