package com.andycr15.poinav.ride

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NextPoiFieldTest {
    @Test
    fun noRouteAndNoDestinationDistanceShowsADash() {
        val field = RideSnapshot(
            preferredUnits = metricUnits(),
        ).nextPoiField()

        assertEquals(NEXT_POI_UNAVAILABLE, field.distanceText)
        assertEquals("Next POI in", field.headerText)
    }

    @Test
    fun destinationDistanceWithoutSavedRouteShowsRemaining() {
        val field = RideSnapshot(
            distanceToDestinationMeters = 5_000.0,
            preferredUnits = metricUnits(),
        ).nextPoiField()

        assertEquals("5.00", field.distanceText)
        assertEquals("Next POI in", field.headerText)
        assertEquals(NextPoiProximity.WITHIN_5_KM, field.proximity)
    }

    @Test
    fun pinNavigationShowsDestinationNameWithRemaining() {
        val field = RideSnapshot(
            route = LoadedRoute(
                name = "Ridge Cafe",
                distanceMeters = 12_000.0,
                reversed = false,
                pois = listOf(poi("Ridge Cafe", 12_000.0)),
                pinNavigation = true,
            ),
            distanceToDestinationMeters = 2_500.0,
            preferredUnits = metricUnits(),
        ).nextPoiField()

        assertEquals("2.50", field.distanceText)
        assertEquals("Ridge Cafe in", field.headerText)
        assertEquals(NextPoiProximity.WITHIN_5_KM, field.proximity)
    }

    @Test
    fun noPoiAheadShowsDistanceToDestination() {
        val field = routeSnapshot(
            distanceToDestinationMeters = 1_000.0,
            pois = listOf(poi("Cafe", 2_000.0)),
        ).nextPoiField()

        assertEquals("1.00", field.distanceText)
        assertEquals("Next POI in", field.headerText)
        assertEquals(NextPoiProximity.WITHIN_2_KM, field.proximity)
    }

    @Test
    fun routeWithoutDestinationDistanceShowsADash() {
        val field = RideSnapshot(
            route = LoadedRoute(
                name = "Loop",
                distanceMeters = 10_000.0,
                reversed = false,
                pois = emptyList(),
            ),
            distanceToDestinationMeters = null,
            preferredUnits = metricUnits(),
        ).nextPoiField()

        assertEquals(NEXT_POI_UNAVAILABLE, field.distanceText)
        assertEquals("Next POI in", field.headerText)
    }

    @Test
    fun routePoiMeasuredOnThePolylineShowsKilometers() {
        val start = GeoPoint(51.5, -0.12)
        val cafe = GeoPoint(51.5 + 31_000.0 / 111_195.0, -0.12)
        val finish = GeoPoint(51.5 + 50_000.0 / 111_195.0, -0.12)
        val field = RideSnapshot(
            route = LoadedRoute(
                name = "Out",
                distanceMeters = 50_000.0,
                reversed = false,
                pois = listOf(
                    Poi(id = "cafe", name = "Cafe", latitude = cafe.latitude, longitude = cafe.longitude),
                ),
                polyline = encodePolyline(listOf(start, finish)),
            ),
            distanceToDestinationMeters = 50_000.0,
            preferredUnits = metricUnits(),
        ).nextPoiField()

        assertTrue(field.distanceText.startsWith("31"))
        assertEquals("Cafe in", field.headerText)
        assertEquals(NextPoiProximity.NORMAL, field.proximity)
    }

    @Test
    fun metricDistanceOmitsTheUnit() {
        val field = routeSnapshot(
            distanceToDestinationMeters = 4_370.0,
            pois = listOf(poi("Cafe", 10_000.0)),
            units = metricUnits(),
        ).nextPoiField()

        assertEquals("4.37", field.distanceText)
        assertEquals("Cafe in", field.headerText)
        assertEquals(NextPoiProximity.WITHIN_5_KM, field.proximity)
    }

    @Test
    fun withinTwoKilometersUsesDarkGreen() {
        val field = routeSnapshot(
            distanceToDestinationMeters = 1_500.0,
            pois = listOf(poi("Cafe", 10_000.0)),
        ).nextPoiField()

        assertEquals("1.50", field.distanceText)
        assertEquals(NextPoiProximity.WITHIN_2_KM, field.proximity)
    }

    @Test
    fun longMetricDistanceUsesOneDecimal() {
        val formatted = formatKarooDistance(100_300.0, UnitSystem.METRIC)

        assertEquals("100.3", formatted.value)
        assertEquals("km", formatted.unit)
    }

    @Test
    fun imperialDistanceOmitsTheUnit() {
        val field = routeSnapshot(
            distanceToDestinationMeters = 4.37 * 1_609.344,
            pois = listOf(poi("Store", 10_000.0)),
            units = imperialUnits(),
        ).nextPoiField()

        assertEquals("4.37", field.distanceText)
        assertEquals("Store in", field.headerText)
        assertEquals(NextPoiProximity.NORMAL, field.proximity)
    }

    @Test
    fun longImperialDistanceUsesOneDecimal() {
        val formatted = formatKarooDistance(100.3 * 1_609.344, UnitSystem.IMPERIAL)

        assertEquals("100.3", formatted.value)
        assertEquals("mi", formatted.unit)
    }

    @Test
    fun proximityBandsMatchClimbDrawerThresholds() {
        assertEquals(NextPoiProximity.NORMAL, nextPoiProximity(5_001.0))
        assertEquals(NextPoiProximity.WITHIN_5_KM, nextPoiProximity(5_000.0))
        assertEquals(NextPoiProximity.WITHIN_5_KM, nextPoiProximity(2_001.0))
        assertEquals(NextPoiProximity.WITHIN_2_KM, nextPoiProximity(2_000.0))
        assertEquals(NextPoiProximity.WITHIN_2_KM, nextPoiProximity(0.1))
    }

    private fun routeSnapshot(
        distanceToDestinationMeters: Double,
        pois: List<Poi>,
        units: PreferredUnits = metricUnits(),
    ): RideSnapshot {
        return RideSnapshot(
            route = LoadedRoute(
                name = "Loop",
                distanceMeters = 10_000.0,
                reversed = false,
                pois = pois,
            ),
            distanceToDestinationMeters = distanceToDestinationMeters,
            preferredUnits = units,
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

    private fun metricUnits(): PreferredUnits {
        return PreferredUnits(UnitSystem.METRIC, UnitSystem.METRIC, UnitSystem.METRIC, UnitSystem.METRIC)
    }

    private fun imperialUnits(): PreferredUnits {
        return PreferredUnits(UnitSystem.IMPERIAL, UnitSystem.IMPERIAL, UnitSystem.IMPERIAL, UnitSystem.IMPERIAL)
    }
}
