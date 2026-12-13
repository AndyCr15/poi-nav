package com.andycr15.poinav.ride

import org.junit.Assert.assertEquals
import org.junit.Test

class NextPoiEtaDisplayTest {
    @Test
    fun flipTogglesBetweenModes() {
        assertEquals(
            NextPoiEtaDisplayMode.ARRIVAL_CLOCK,
            flipNextPoiEtaDisplayMode(NextPoiEtaDisplayMode.TIME_REMAINING),
        )
        assertEquals(
            NextPoiEtaDisplayMode.TIME_REMAINING,
            flipNextPoiEtaDisplayMode(NextPoiEtaDisplayMode.ARRIVAL_CLOCK),
        )
    }

    @Test
    fun effectiveModeUsesPreferredWhileRecording() {
        assertEquals(
            NextPoiEtaDisplayMode.ARRIVAL_CLOCK,
            effectiveNextPoiEtaDisplayMode(
                preferred = NextPoiEtaDisplayMode.ARRIVAL_CLOCK,
                ridePaused = false,
                pausedAlternateMode = NextPoiEtaDisplayMode.TIME_REMAINING,
            ),
        )
    }

    @Test
    fun effectiveModeUsesAlternateWhilePaused() {
        assertEquals(
            NextPoiEtaDisplayMode.TIME_REMAINING,
            effectiveNextPoiEtaDisplayMode(
                preferred = NextPoiEtaDisplayMode.ARRIVAL_CLOCK,
                ridePaused = true,
                pausedAlternateMode = NextPoiEtaDisplayMode.TIME_REMAINING,
            ),
        )
    }
}