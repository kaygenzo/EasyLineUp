/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

import java.text.Normalizer
import java.util.Locale

private val combiningMarks = Regex("\\p{Mn}+")

/**
 * Whether this text contains [query] the way a person searching means it: whatever the case or
 * the accents, in any alphabet ("ete" and "ÉTÉ" both find "Été"), and every character taken
 * literally. A blank query matches everything.
 */
fun String.matchesSearch(query: String): Boolean =
    query.isBlank() || foldForSearch().contains(query.trim().foldForSearch())

/**
 * The order a person expects in a list of names: case and accents aside ("éclair" between
 * "bravo" and "Zulu", not after it), the exact text only breaking a tie.
 */
val searchTextOrder: Comparator<String> =
    compareBy<String> { it.foldForSearch() }.thenBy { it }

private fun String.foldForSearch(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace(combiningMarks, "")
        .lowercase(Locale.ROOT)
