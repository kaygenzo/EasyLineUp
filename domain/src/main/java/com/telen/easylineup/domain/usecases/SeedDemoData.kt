/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.export.shiftedBy
import com.telen.easylineup.domain.ports.Clock
import com.telen.easylineup.domain.ports.DemoDataSource
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.TeamRepository
import kotlinx.coroutines.withContext

/**
 * Imports the demo build's data set on its first launch, as any export file is imported, with its
 * dates moved to today: by whole days, so a game keeps its hour. Does nothing in any other build,
 * nor once it was imported, even if the user deleted that data since. An install that already has
 * teams keeps them alone (a demo updated from the build that shipped a prefilled database): the
 * data set would mix into them, its tournaments merged with theirs of the same name.
 */
class SeedDemoData(
    private val source: DemoDataSource,
    private val teams: TeamRepository,
    private val importData: ImportData,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider
) {
    suspend operator fun invoke(): Result<Unit> = runCatchingCancellable {
        withContext(dispatchers.io()) {
            val demo = source.pending() ?: return@withContext
            if (teams.getTeams().isNotEmpty()) {
                source.markImported()
                return@withContext
            }
            val days = (clock.nowMillis() - demo.writtenForMillis).floorDiv(DAY_MILLIS)
            importData(demo.export.shiftedBy(days * DAY_MILLIS), updateIfExists = false)
                .getOrThrow()
            source.markImported()
        }
    }

    private companion object {
        const val DAY_MILLIS = 24 * 60 * 60 * 1000L
    }
}
