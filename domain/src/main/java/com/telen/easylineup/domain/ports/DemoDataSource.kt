/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports

import com.telen.easylineup.domain.model.export.ExportBase

/**
 * The demo build's own data set, an export file it ships with and imports on its first launch
 * (see [com.telen.easylineup.domain.usecases.SeedDemoData]). Any other build has none.
 */
interface DemoDataSource {
    /** The data set, if this build has one it hasn't imported yet: else null. */
    fun pending(): DemoData?

    /** Remembers the data set was imported, so it never is again. */
    fun markImported()
}

/**
 * @property export the data set
 * @property writtenForMillis the day its dates were written for, as if it was today
 */
data class DemoData(val export: ExportBase, val writtenForMillis: Long)
