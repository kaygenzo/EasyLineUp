/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.login

import android.os.Bundle
import androidx.activity.compose.setContent
import com.telen.easylineup.BaseImportActivity
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.utils.AnalyticsTracker
import org.koin.android.ext.android.get

class LoginActivity : BaseImportActivity() {
    private val analytics: AnalyticsTracker by lazy { get() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DugoutTheme {
                WelcomeScreen(
                    onCreateTeam = {
                        analytics.onClick("click_login_create")
                        launchTeamCreation()
                    },
                    onImportTeam = {
                        analytics.onClick("click_login_import")
                        importDataFromBrowser()
                    }
                )

                ImportSheets()
            }
        }
    }

    override fun onTeamCreated() {
        launchHome()
    }
}
