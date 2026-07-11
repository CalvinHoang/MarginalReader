package com.marginalreader.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Frame timing for the overflow -> Settings -> scroll -> back journey the
 * performance review flagged at 10.9% jank.
 */
@RunWith(AndroidJUnit4::class)
class SettingsFlowBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun settingsFlow() = rule.measureRepeated(
        packageName = APP_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        iterations = 5,
        startupMode = StartupMode.WARM,
        compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
        setupBlock = {
            pressHome()
            startActivityAndWait()
        },
    ) {
        openSettingsAndBack()
    }
}
