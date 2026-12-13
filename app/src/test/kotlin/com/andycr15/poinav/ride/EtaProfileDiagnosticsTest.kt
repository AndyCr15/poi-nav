package com.andycr15.poinav.ride

import org.junit.Assert.assertTrue
import org.junit.Test

class EtaProfileDiagnosticsTest {
    @Test
    fun diagnosticsSectionIncludesSources() {
        val builder = StringBuilder()
        appendEtaProfileSection(
            builder = builder,
            snapshot = RideSnapshot(flatSpeed2MinMetersPerSecond = 5.0),
            learned = LearnedEtaProfile(),
            user = EtaUserSettings(flatSpeedMetersPerSecond = 6.0),
        )
        val text = builder.toString()
        assertTrue(text.contains("eta profile"))
        assertTrue(text.contains("source=RIDE_FLAT") || text.contains("flat2minMps=5"))
        assertTrue(text.contains("resolvedFlatMps="))
        assertTrue(text.contains("resolvedModClimbVamMph="))
    }
}