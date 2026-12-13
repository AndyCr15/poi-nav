package com.andycr15.poinav.ride

import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticReportTest {
    @Test
    fun reportIncludesRouteAndSavedPoiSummary() {
        val report = buildDiagnosticReport(
            RideSnapshot(
                savedPois = listOf(
                    Poi("1", "Cafe", 51.5, -0.12, type = "COFFEE"),
                ),
                route = LoadedRoute(
                    name = "Loop",
                    distanceMeters = 10_000.0,
                    reversed = false,
                    pois = emptyList(),
                    polyline = "abc",
                ),
                distanceToDestinationMeters = 4_000.0,
                onRoute = true,
            ),
        )

        assertTrue(report.contains("savedPois=1"))
        assertTrue(report.contains("COFFEE"))
        assertTrue(report.contains("routeName=Loop"))
        assertTrue(report.contains("dtdM=4000"))
        assertTrue(report.contains("recent log"))
        assertTrue(!report.contains("eta profile"))
    }
}