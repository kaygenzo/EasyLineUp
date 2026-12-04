/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

/**
 * A shirt number as every screen and the lineup card print it: "#" and at least two digits
 * ("#07", "#23", "#100"), so the same number never reads "7" on one screen and "07" on another.
 */
fun shirtNumberLabel(number: Int): String = "#" + number.toString().padStart(2, '0')

/** [shirtNumberLabel] for a number held as text; text that isn't a number stays as it is. */
fun shirtNumberLabel(number: String): String =
    number.toIntOrNull()?.let(::shirtNumberLabel) ?: number
