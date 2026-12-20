package com.mori.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryInteractionsBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    private val device
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private fun tag(name: String) = By.res(name)
    private fun tagPrefix(prefix: String) = By.res(Pattern.compile(".*$prefix.*"))

    @Test
    fun libraryFling() = rule.measureRepeated(
        packageName = BuildConfig.TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        iterations = 5,
        startupMode = StartupMode.WARM,
        setupBlock = {
            startActivityAndWait()
            device.wait(Until.findObject(By.scrollable(true)), 10_000)
            device.waitForIdle()
        },
    ) {
        val grid = device.findObject(By.scrollable(true))
        assumeTrue("library needs comics to scroll", grid != null)
        grid!!
        grid.setGestureMargin(device.displayWidth / 5)
        repeat(3) {
            grid.fling(Direction.DOWN)
            device.waitForIdle()
        }
        grid.fling(Direction.UP)
        device.waitForIdle()
    }

    @Test
    fun tabSwitchFilterSheetAndDetailRoundTrip() = rule.measureRepeated(
        packageName = BuildConfig.TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        iterations = 5,
        startupMode = StartupMode.WARM,
        setupBlock = {
            startActivityAndWait()
            device.wait(Until.findObject(tag("mainNavStats")), 10_000)
            device.waitForIdle()
        },
    ) {
        device.findObject(tag("mainNavStats"))?.click()
        device.waitForIdle()
        device.findObject(tag("mainNavSettings"))?.click()
        device.waitForIdle()
        device.findObject(tag("mainNavLibrary"))?.click()
        device.waitForIdle()

        device.findObject(tag("libraryFilterButton"))?.click()
        device.wait(Until.hasObject(tag("librarySortFilterSheet")), 3_000)
        device.pressBack()
        device.waitForIdle()

        val card = device.findObject(tagPrefix("libraryCard:"))
        if (card != null) {
            card.click(600)
            device.waitForIdle()
            device.pressBack()
            device.waitForIdle()
        }
    }
}
