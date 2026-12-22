/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports

import com.telen.easylineup.domain.model.export.ExportBase

/**
 * The demo build's own data set, an export file it ships with and imports on its first launch (see
 * [com.telen.easylineup.domain.usecases.SeedDemoData]). Any other build has none.
 */
interface DemoDataSource {
    /**
     * Returns the data set still to import.
     *
     * @return the data set, or null if this build has none or has already imported it
     * @throws Exception if the data set can't be read or is not a valid export
     */
    fun pending(): DemoData?

    /**
     * Remembers that the data set was imported, so that [pending] never returns it again.
     */
    fun markImported()
}

/**
 * @property export the data set
 * @property writtenForMillis the day its dates were written for, as if it was today
 */
data class DemoData(val export: ExportBase, val writtenForMillis: Long)
