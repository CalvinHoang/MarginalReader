package com.marginalreader.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the classes and methods exercised by the app's critical journeys —
 * cold start, feed scrolling, Explore, and the Settings flow — so release
 * builds ship a baseline profile and run them pre-compiled.
 *
 * Regenerate with: gradlew :app:generateBaselineProfile
 * Output is written into app/src/release/generated/baselineProfiles/.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(APP_PACKAGE) {
        pressHome()
        startActivityAndWait()
        scrollFeed()
        openExplore()
        openSettingsAndBack()
    }
}
