/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.splashscreen

import androidx.lifecycle.ViewModel
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.usecases.GetTeam
import com.telen.easylineup.domain.usecases.SeedDemoData
import timber.log.Timber

/**
 * Whether a main team already exists, to route the splash screen to Home or Login. The demo
 * build's data set is imported first, on its first launch: it lands on Home with it.
 */
class SplashViewModel(
    private val getTeamUseCase: GetTeam,
    private val seedDemoData: SeedDemoData
) : ViewModel() {
    suspend fun getTeam(): Result<Team> {
        // Without it, the demo starts empty like any other build: worth a log, not a stop.
        seedDemoData().onFailure { Timber.e(it, "Demo data not imported") }
        return getTeamUseCase()
    }
}
