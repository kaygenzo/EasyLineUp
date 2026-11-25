/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

/** A shirt number has at most this many digits: enough for any, and always readable as one. */
private const val SHIRT_NUMBER_MAX_DIGITS = 3

/** What of [text], as typed, can be a shirt number: its first digits. */
fun shirtNumberDigits(text: String): String =
    text.filter { it in '0'..'9' }.take(SHIRT_NUMBER_MAX_DIGITS)
