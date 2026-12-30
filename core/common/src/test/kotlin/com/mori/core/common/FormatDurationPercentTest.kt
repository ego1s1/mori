package com.mori.core.common

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatDurationPercentTest {

    @Test
    fun percentTruncatesToWholePercent() {
        assertEquals("0%", formatPercent(0f))
        assertEquals("75%", formatPercent(0.756f))
        assertEquals("100%", formatPercent(1f))
        assertEquals("0%", formatPercent(0.009f))
    }

    @Test
    fun percentKeepsSignForNegativeSliderValues() {
        assertEquals("-40%", formatPercent(-0.4f))
        assertEquals("-100%", formatPercent(-1f))
        assertEquals("0%", formatPercent(-0.009f))
    }

    @Test
    fun durationUnderAMinuteReadsSeconds() {
        assertEquals("0s", formatDuration(0))
        assertEquals("0s", formatDuration(999))
        assertEquals("45s", formatDuration(45_000))
        assertEquals("59s", formatDuration(59_999))
    }

    @Test
    fun durationMinutesDropSeconds() {
        assertEquals("1m", formatDuration(60_000))
        assertEquals("1m", formatDuration(90_000))
        assertEquals("12m", formatDuration(12 * 60_000L))
        assertEquals("59m", formatDuration(59 * 60_000L))
    }

    @Test
    fun durationHoursKeepMinutesComponent() {
        assertEquals("1h 0m", formatDuration(3_600_000))
        assertEquals("3h 20m", formatDuration((3 * 3600L + 20 * 60) * 1000L))
        assertEquals("1h 1m", formatDuration(3_661_000))
    }

    @Test
    fun durationNegativeInputClampsToZero() {
        assertEquals("0s", formatDuration(-1))
        assertEquals("0s", formatDuration(-60_000))
    }

    @Test
    fun bytesAtUnitBoundaries() {
        assertEquals("1 KB", formatBytes(1024))
        assertEquals("1 MB", formatBytes(1024L * 1024))
        assertEquals("1.5 MB", formatBytes(1536L * 1024))
    }
}
