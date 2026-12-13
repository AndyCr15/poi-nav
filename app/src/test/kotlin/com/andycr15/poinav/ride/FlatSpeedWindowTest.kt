package com.andycr15.poinav.ride

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FlatSpeedWindowTest {
    @Test
    fun averageRequiresMinimumSamples() {
        val window = FlatSpeedWindow(ETA_FLAT_WINDOW_2_MIN_MS)
        repeat(ETA_FLAT_WINDOW_MIN_SAMPLES - 1) { index ->
            window.add(1_000L + index * 1_000L, 5.0)
        }
        assertNull(window.averageMetersPerSecond(1_000L + 60_000L))

        window.add(1_000L + ETA_FLAT_WINDOW_MIN_SAMPLES * 1_000L, 5.0)
        assertEquals(5.0, window.averageMetersPerSecond(1_000L + 60_000L)!!, 0.001)
    }

    @Test
    fun oldSamplesFallOutOfWindow() {
        val window = FlatSpeedWindow(10_000L)
        repeat(ETA_FLAT_WINDOW_MIN_SAMPLES) { index ->
            window.add(index * 1_000L, 4.0)
        }
        // Far in the future: everything expired
        assertNull(window.averageMetersPerSecond(100_000L))
    }
}