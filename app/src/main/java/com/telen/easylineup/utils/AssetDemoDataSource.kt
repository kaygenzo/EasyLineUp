/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

import android.content.Context
import androidx.core.content.edit
import com.telen.easylineup.domain.ports.DemoData
import com.telen.easylineup.domain.ports.DemoDataSource
import com.telen.easylineup.export.json.parseExportFile

/**
 * The demo flavor's data set: `assets/demo.elu`, only the demo's source set has one. Written by
 * `scripts/demo-data/generate.py`, its dates as if today was [WRITTEN_FOR].
 */
class AssetDemoDataSource(private val context: Context) : DemoDataSource {
    private val preferences by lazy {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    }

    override fun pending(): DemoData? {
        val shipped = ASSET in context.assets.list("").orEmpty()
        if (!shipped || preferences.getBoolean(IMPORTED, false)) {
            return null
        }
        val export = context.assets.open(ASSET).bufferedReader().use { parseExportFile(it) }
        return DemoData(export, WRITTEN_FOR)
    }

    override fun markImported() {
        preferences.edit { putBoolean(IMPORTED, true) }
    }

    companion object {
        private const val ASSET = "demo.elu"
        /** Where [markImported] remembers it: the demo's own test clears it to import again. */
        internal const val PREFERENCES = "demo_data"
        private const val IMPORTED = "imported"

        /** 2026-01-01T00:00:00Z, generate.py's ANCHOR. */
        const val WRITTEN_FOR = 1_767_225_600_000L

        /**
         * Keeps the data set from ever being imported on this install: for the instrumented tests,
         * run on the demo flavor, which each start from data of their own.
         */
        fun skip(context: Context) {
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit(commit = true) { putBoolean(IMPORTED, true) }
        }
    }
}
