/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.shirtNumberDigits
import org.junit.Assert.assertEquals
import org.junit.Test

internal class ShirtNumberTests {
    @Test
    fun keepsOnlyTheDigits() {
        assertEquals("42", shirtNumberDigits("4a2 "))
    }

    @Test
    fun keepsAtMostThree() {
        assertEquals("123", shirtNumberDigits("12345678901"))
    }

    @Test
    fun keepsLeadingZeros() {
        assertEquals("007", shirtNumberDigits("007"))
    }
}
