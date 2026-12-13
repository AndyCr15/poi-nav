package com.andycr15.poinav.ride

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZoneOffset

class NextPoiEtaTest {
    @Test
    fun noRouteShowsADash() {
        val field = RideSnapshot(
            distanceToDestinationMeters = 5_000.0,
            smoothedSpeedMetersPerSecond = 5.0,
        ).nextPoiEtaField(
            displayMode = NextPoiEtaDisplayMode.TIME_REMAINING,
            resolvedSpeeds = ResolvedEtaSpeeds(
                flatSpeedMetersPerSecond = 5.0,
                moderateClimbVamMetersPerHour = DEFAULT_CLIMB_VAM_METERS_PER_HOUR,
                steepClimbVamMetersPerHour = DEFAULT_CLIMB_VAM_METERS_PER_HOUR * ETA_STEEP_FROM_MODERATE_FACTOR,
                flatSource = EtaSpeedSource.USER_SETTING,
                moderateClimbSource = EtaSpeedSource.DEFAULT,
                steepClimbSource = EtaSpeedSource.DEFAULT,
            ),
            headerRemaining = "Next POI in",
            headerArrival = "Next POI at",
        )

        assertEquals(NEXT_POI_UNAVAILABLE, field.primaryText)
        assertEquals("Next POI in", field.headerText)
    }

    @Test
    fun noPoiAheadEstimatesToDestination() {
        val field = routeSnapshot(
            distanceToDestinationMeters = 4_000.0,
            pois = listOf(poi("Cafe", 5_000.0)),
            smoothedSpeedMetersPerSecond = 4.0,
        ).resolvedEtaField(NextPoiEtaDisplayMode.TIME_REMAINING)

        // 4000 m at 4 m/s = 1000 s -> 0:16
        assertEquals("0:16", field.primaryText)
        assertEquals("Next POI in", field.headerText)
        assertEquals(NextPoiProximity.WITHIN_5_KM, field.proximity)
    }

    @Test
    fun poiAheadIncludesNameAndProximity() {
        val field = routeSnapshot(
            distanceToDestinationMeters = 7_500.0,
            pois = listOf(poi("Cafe", 4_000.0)),
            smoothedSpeedMetersPerSecond = 5.0,
        ).resolvedEtaField(NextPoiEtaDisplayMode.TIME_REMAINING)

        assertEquals("Cafe in", field.headerText)
        assertEquals(NextPoiProximity.WITHIN_2_KM, field.proximity)
        assertEquals("0:05", field.primaryText)
    }

    @Test
    fun climbAddsTimeBeyondFlatEstimate() {
        val flatOnly = estimateEtaSeconds(
            distanceMeters = 1_000.0,
            ascentMeters = 0.0,
            flatSpeedMetersPerSecond = 5.0,
            verticalSpeedMetersPerHour = null,
        )
        val withClimb = estimateEtaSeconds(
            distanceMeters = 1_000.0,
            ascentMeters = 100.0,
            flatSpeedMetersPerSecond = 5.0,
            verticalSpeedMetersPerHour = null,
        )

        assertTrue(withClimb > flatOnly)
    }

    @Test
    fun remainingAscentUsesClimbSegments() {
        val route = LoadedRoute(
            name = "Hilly",
            distanceMeters = 10_000.0,
            reversed = false,
            pois = emptyList(),
            climbs = listOf(
                RouteClimb(
                    startDistanceMeters = 1_000.0,
                    lengthMeters = 2_000.0,
                    grade = 5.0,
                    totalElevationMeters = 100.0,
                ),
            ),
        )
        val ascent = remainingAscentByGrade(route, fromAlongRouteMeters = 1_500.0, toAlongRouteMeters = 2_500.0)

        assertEquals(50.0, ascent.moderateMeters, 0.01)
        assertEquals(0.0, ascent.steepMeters, 0.01)
    }

    @Test
    fun steepClimbSegmentsUseSteepBucket() {
        val route = LoadedRoute(
            name = "Steep",
            distanceMeters = 5_000.0,
            reversed = false,
            pois = emptyList(),
            climbs = listOf(
                RouteClimb(
                    startDistanceMeters = 0.0,
                    lengthMeters = 1_000.0,
                    grade = 12.0,
                    totalElevationMeters = 120.0,
                ),
            ),
        )
        val ascent = remainingAscentByGrade(route, 0.0, 1_000.0)
        assertEquals(0.0, ascent.moderateMeters, 0.01)
        assertEquals(120.0, ascent.steepMeters, 0.01)
    }

    @Test
    fun formatDurationAndArrivalClock() {
        assertEquals("0:16", formatEtaDuration(1_000.0))
        assertEquals("0:06", formatEtaDuration(400.0))
        assertEquals("2:41", formatEtaDuration(9_660.0))
        assertEquals(
            "00:05",
            formatEtaArrivalClock(
                secondsFromNow = 300.0,
                nowMillis = 0L,
                zoneId = ZoneOffset.UTC,
            ),
        )
    }

    @Test
    fun arrivalModeUsesAtLabel() {
        val field = routeSnapshot(
            distanceToDestinationMeters = 1_000.0,
            pois = emptyList(),
            smoothedSpeedMetersPerSecond = 5.0,
        ).nextPoiEtaField(
            displayMode = NextPoiEtaDisplayMode.ARRIVAL_CLOCK,
            resolvedSpeeds = fixedSpeeds(5.0),
            nowMillis = 0L,
            headerRemaining = "Next POI in",
            headerArrival = "Next POI at",
        )

        assertEquals("Next POI at", field.headerText)
        val expectedClock = formatEtaArrivalClock(
            secondsFromNow = estimateEtaSeconds(
                distanceMeters = 1_000.0,
                ascentMeters = 0.0,
                flatSpeedMetersPerSecond = 5.0,
                verticalSpeedMetersPerHour = null,
            ),
            nowMillis = 0L,
            zoneId = ZoneId.systemDefault(),
        )
        assertEquals(expectedClock, field.primaryText)
    }

    @Test
    fun normalizeFlatSpeedAcceptsKphValues() {
        val metersPerSecond = normalizeFlatSpeed(36.0)
        assertEquals(10.0, metersPerSecond!!, 0.01)
    }

    private fun RideSnapshot.resolvedEtaField(mode: NextPoiEtaDisplayMode): NextPoiEtaFieldContent {
        val flat = smoothedSpeedMetersPerSecond ?: DEFAULT_FLAT_SPEED_METERS_PER_SECOND
        return nextPoiEtaField(
            displayMode = mode,
            resolvedSpeeds = fixedSpeeds(flat),
            headerRemaining = "Next POI in",
            headerArrival = "Next POI at",
        )
    }

    private fun fixedSpeeds(flatMetersPerSecond: Double): ResolvedEtaSpeeds {
        return ResolvedEtaSpeeds(
            flatSpeedMetersPerSecond = flatMetersPerSecond,
            moderateClimbVamMetersPerHour = DEFAULT_CLIMB_VAM_METERS_PER_HOUR,
            steepClimbVamMetersPerHour = DEFAULT_CLIMB_VAM_METERS_PER_HOUR * ETA_STEEP_FROM_MODERATE_FACTOR,
            flatSource = EtaSpeedSource.USER_SETTING,
            moderateClimbSource = EtaSpeedSource.DEFAULT,
            steepClimbSource = EtaSpeedSource.DEFAULT,
        )
    }

    private fun routeSnapshot(
        distanceToDestinationMeters: Double,
        pois: List<Poi>,
        smoothedSpeedMetersPerSecond: Double? = 4.0,
    ): RideSnapshot {
        return RideSnapshot(
            route = LoadedRoute(
                name = "Loop",
                distanceMeters = 10_000.0,
                reversed = false,
                pois = pois,
            ),
            distanceToDestinationMeters = distanceToDestinationMeters,
            smoothedSpeedMetersPerSecond = smoothedSpeedMetersPerSecond,
            onRoute = true,
        )
    }

    private fun poi(name: String, vararg distancesAlongRouteMeters: Double): Poi {
        return Poi(
            id = name,
            name = name,
            latitude = 0.0,
            longitude = 0.0,
            distancesAlongRouteMeters = distancesAlongRouteMeters.toList(),
        )
    }
}