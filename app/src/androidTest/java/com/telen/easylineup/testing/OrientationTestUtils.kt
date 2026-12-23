/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.testing

import android.content.res.Configuration
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.UiDevice

/**
 * Rotates the device under test via [UiDevice] - the modern, Compose-compatible replacement
 * for the old (deleted) Espresso `OrientationChangeAction`.
 *
 * By the screen's shape, never `setOrientationNatural()`/`setOrientationLeft()`: a tablet's
 * natural orientation is landscape, so those two did the opposite of what the test asked for.
 */
object OrientationTestUtils {
    private const val SETTLE_TIMEOUT_MILLIS = 2_000L
    private const val POLL_MILLIS = 50L

    private val device: UiDevice
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    fun rotateToLandscape() {
        device.setOrientationLandscape()
        settleIn(Configuration.ORIENTATION_LANDSCAPE)
    }

    fun rotateToPortrait() {
        device.setOrientationPortrait()
        settleIn(Configuration.ORIENTATION_PORTRAIT)
    }

    /**
     * Rotation is asynchronous: [UiDevice] can report idle before the Activity has been
     * recreated. Querying Compose at that moment fails with "No compose hierarchies found", or
     * never returns at all: it waits for a frame of the old Activity's view, which is gone. So
     * this waits for the app's Activity to be up and laid out in the new [orientation]. Without
     * one (another app is in front), or if it never gets there, the test carries on.
     */
    private fun settleIn(orientation: Int) {
        device.waitForIdle(SETTLE_TIMEOUT_MILLIS)
        val deadline = SystemClock.uptimeMillis() + UI_TIMEOUT_MILLIS
        while (isShownInAnotherOrientation(orientation) && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(POLL_MILLIS)
        }
    }

    private fun isShownInAnotherOrientation(orientation: Int): Boolean {
        var result = false
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            result = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED)
                .any {
                    it.resources.configuration.orientation != orientation ||
                        !it.window.decorView.isLaidOut
                }
        }
        return result
    }
}
