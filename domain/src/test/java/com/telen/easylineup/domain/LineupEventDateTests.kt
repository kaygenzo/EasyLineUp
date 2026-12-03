/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.hasEventDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class LineupEventDateTests {
    @Test
    fun aLineupWithAGameDateHasOne() {
        assertTrue(Lineup(eventTimeInMillis = 1_700_000_000_000L).hasEventDate())
    }

    @Test
    fun aLineupWithoutAGameDateHasNone() {
        assertFalse(Lineup(eventTimeInMillis = 0L).hasEventDate())
    }
}
