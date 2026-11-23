/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * The app's analytics events. An interface injected through Koin rather than a static object, so
 * a test can stand in for it and check which events a screen sends.
 */
interface AnalyticsTracker {
    fun emptyTeamName()
    fun emptyPlayerName()
    fun invalidPlayerEmail()
    fun invalidPlayerPhoneNumber()
    fun missingPitcher()
    fun missingDpFlex()
    fun onClick(clickEventName: String)
    fun onScreen(screenName: String)
    fun importData()
    fun exportData()
    fun deleteData()
    fun startTutorial(firstTeam: Boolean)
    fun endTutorial()
}

/** [AnalyticsTracker] on Firebase Analytics. */
@SuppressLint("MissingPermission")
class FirebaseAnalyticsTracker(context: Context) : AnalyticsTracker {
    private val analytics by lazy { FirebaseAnalytics.getInstance(context) }

    override fun emptyTeamName() =
        log(EVENT_NAME_EXCEPTION, Bundle().apply { putString(KEY_EMPTY_FIELD, "team_name") })

    override fun emptyPlayerName() =
        log(EVENT_NAME_EXCEPTION, Bundle().apply { putString(KEY_EMPTY_FIELD, "player_name") })

    override fun invalidPlayerEmail() =
        log(EVENT_NAME_EXCEPTION, Bundle().apply { putString(KEY_INVALID_FORMAT, "player_email") })

    override fun invalidPlayerPhoneNumber() = log(
        EVENT_NAME_EXCEPTION,
        Bundle().apply { putString(KEY_INVALID_FORMAT, "player_phone_number") }
    )

    override fun missingPitcher() = log(EVENT_MISSING_PITCHER)

    override fun missingDpFlex() = log(EVENT_MISSING_DP_FLEX)

    override fun onClick(clickEventName: String) =
        log(EVENT_CLICK, Bundle().apply { putString(CLICK_NAME, clickEventName) })

    override fun onScreen(screenName: String) = log(
        FirebaseAnalytics.Event.SCREEN_VIEW,
        Bundle().apply {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenName)
        }
    )

    override fun importData() = log(EVENT_IMPORT_DATA)

    override fun exportData() = log(EVENT_EXPORT_DATA)

    override fun deleteData() = log(EVENT_DELETE_DATA)

    override fun startTutorial(firstTeam: Boolean) = log(
        FirebaseAnalytics.Event.TUTORIAL_BEGIN,
        Bundle().apply { putBoolean(KEY_FIRST_TEAM, firstTeam) }
    )

    override fun endTutorial() = log(FirebaseAnalytics.Event.TUTORIAL_COMPLETE)

    private fun log(eventName: String, params: Bundle? = null) {
        analytics.logEvent(eventName, params)
    }

    private companion object {
        const val EVENT_NAME_EXCEPTION = "elu_exception"
        const val KEY_EMPTY_FIELD = "empty_field"
        const val KEY_INVALID_FORMAT = "invalid_format"
        const val EVENT_MISSING_PITCHER = "elu_exception_missing_pitcher"
        const val EVENT_MISSING_DP_FLEX = "elu_exception_missing_dp_flex"
        const val EVENT_IMPORT_DATA = "elu_import_data"
        const val EVENT_EXPORT_DATA = "elu_export_data"
        const val EVENT_DELETE_DATA = "elu_delete_data"
        const val KEY_FIRST_TEAM = "first_team"
        const val EVENT_CLICK = "elu_click"
        const val CLICK_NAME = "click_name"
    }
}
