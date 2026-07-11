package com.marginalreader.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

const val APP_PACKAGE = "com.marginalreader.app"

private const val UI_TIMEOUT_MS = 10_000L

/** Scrolls the feed a couple of screens the way a reader would. */
fun MacrobenchmarkScope.scrollFeed() {
    device.wait(Until.hasObject(By.textContains("by Tyler Cowen")), UI_TIMEOUT_MS)
    val w = device.displayWidth
    val h = device.displayHeight
    repeat(2) {
        device.swipe(w / 2, (h * 0.75).toInt(), w / 2, (h * 0.25).toInt(), 20)
        device.waitForIdle()
    }
}

/** Opens the Explore bottom tab and lets its lists settle. */
fun MacrobenchmarkScope.openExplore() {
    val w = device.displayWidth
    val h = device.displayHeight
    device.click(w / 2, (h * 0.93).toInt())
    device.wait(Until.hasObject(By.text("Top Posts")), UI_TIMEOUT_MS)
    device.waitForIdle()
}

/** Overflow menu -> Settings -> scroll -> back. The review's jank hotspot. */
fun MacrobenchmarkScope.openSettingsAndBack() {
    device.wait(Until.findObject(By.desc("Menu")), UI_TIMEOUT_MS)?.click()
    device.wait(Until.findObject(By.text("Settings")), UI_TIMEOUT_MS)?.click()
    device.wait(Until.hasObject(By.text("Appearance")), UI_TIMEOUT_MS)
    val w = device.displayWidth
    val h = device.displayHeight
    device.swipe(w / 2, (h * 0.75).toInt(), w / 2, (h * 0.3).toInt(), 15)
    device.waitForIdle()
    device.pressBack()
    device.waitForIdle()
}
