package com.mori.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.TraceSectionMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalMetricApi::class)
class ReaderInteractionsBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    private val device
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private fun tag(name: String) = By.res(name)
    private fun tagPrefix(prefix: String) = By.res(Pattern.compile(".*$prefix.*"))

    @Test
    fun readerOpenAndPageTurns() = rule.measureRepeated(
        packageName = BuildConfig.TARGET_PACKAGE,
        metrics = listOf(
            TraceSectionMetric("mori.archive.open"),
            TraceSectionMetric("mori.page.decode"),
            FrameTimingMetric(),
        ),
        compilationMode = CompilationMode.Partial(),
        iterations = 5,
        startupMode = StartupMode.WARM,
        setupBlock = {
            startActivityAndWait()
            assumeTrue("requires a comic in library", device.wait(Until.findObject(tagPrefix("libraryCard:")), 10_000) != null)
            device.waitForIdle()
        },
    ) {
        val card = device.findObject(tagPrefix("libraryCard:"))
        assumeTrue("requires a visible comic card", card != null)
        card!!.click()
        device.wait(Until.hasObject(tag("readerPager")), 15_000)
        device.waitForIdle()

        val w = device.displayWidth
        val h = device.displayHeight
        // Rapid page turns (tap right third 4 times)
        repeat(4) {
            device.click((w * 0.85f).toInt(), h / 2)
            device.waitForIdle()
        }
        // Toggle chrome (center tap), open settings sheet, close, hide chrome
        device.click(w / 2, h / 2)
        device.wait(Until.hasObject(tag("readerSettingsButton")), 3_000)
        device.findObject(tag("readerSettingsButton"))?.click()
        device.wait(Until.hasObject(tag("readerSettingsSheet")), 3_000)
        device.pressBack()
        device.waitForIdle()
        device.click(w / 2, h / 2)
        device.waitForIdle()

        device.pressBack()
        device.wait(Until.findObject(tagPrefix("libraryCard:")), 10_000)
    }
}
