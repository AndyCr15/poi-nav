package com.andycr15.poinav.ride

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RideNavigationTest {
    private val nearer = Poi(id = "near", name = "Near", latitude = 51.501, longitude = -0.12)
    private val farther = Poi(id = "far", name = "Far", latitude = 51.52, longitude = -0.12)

    @Test
    fun noRoute() {
        val snapshot = riding().copy(route = null, distanceToDestinationMeters = 5_000.0)

        assertNull(snapshot.nextPoiOnRoute())
        assertNearestFirst(snapshot)
    }

    @Test
    fun noPoiLeftAhead() {
        val cafe = routePoi("cafe", 1_000.0, 4_000.0)
        val snapshot = riding().copy(
            route = route(reversed = false, cafe),
            distanceToDestinationMeters = 1_000.0,
        )

        assertNull(snapshot.nextPoiOnRoute())
        assertNearestFirst(snapshot)
    }

    @Test
    fun reversedRouteUsesTheOccurrenceTowardTheStoredStart() {
        val cafe = routePoi("cafe", 2_000.0, 8_000.0)
        val snapshot = riding().copy(
            route = route(reversed = true, cafe),
            distanceToDestinationMeters = 10_000.0,
        )

        val next = snapshot.nextPoiOnRoute()
        assertEquals("cafe", next?.poi?.id)
        assertEquals(2_000.0, next!!.distanceMeters, 0.001)
        assertNearestFirst(snapshot)
    }

    @Test
    fun poiThatAppearsTwiceUsesTheUpcomingOccurrence() {
        val cafe = routePoi("cafe", 2_000.0, 8_000.0)
        val snapshot = riding().copy(
            route = route(reversed = false, cafe),
            distanceToDestinationMeters = 7_000.0,
        )

        val next = snapshot.nextPoiOnRoute()
        assertEquals("cafe", next?.poi?.id)
        assertEquals(5_000.0, next!!.distanceMeters, 0.001)
        assertNearestFirst(snapshot)
    }

    @Test
    fun routePoiWithoutDistancesUsesThePolyline() {
        val snapshot = polylineRide(distanceToDestinationMeters = 50_000.0)

        val next = snapshot.nextPoiOnRoute()
        assertEquals("cafe", next?.poi?.id)
        assertEquals(31_000.0, next!!.distanceMeters, 20.0)
    }

    @Test
    fun gpsFixLocatesTheRiderWhenDestinationDistanceIsMissing() {
        val snapshot = polylineRide(distanceToDestinationMeters = null)

        val next = snapshot.nextPoiOnRoute()
        assertEquals("cafe", next?.poi?.id)
        assertEquals(31_000.0, next!!.distanceMeters, 20.0)
    }

    @Test
    fun emptyRoutePoisUseNearbySavedPois() {
        val start = GeoPoint(51.5, -0.12)
        val bakery = GeoPoint(51.5 + 34_766.0 / 111_195.0, -0.12)
        val finish = GeoPoint(51.5 + 50_000.0 / 111_195.0, -0.12)
        val snapshot = riding().copy(
            savedPois = listOf(
                Poi(id = "away", name = "Away", latitude = 51.5, longitude = -0.5),
                Poi(id = "bakery", name = "The Bakery Stop", latitude = bakery.latitude, longitude = bakery.longitude),
            ),
            route = LoadedRoute(
                name = "Out",
                distanceMeters = 50_000.0,
                reversed = false,
                pois = emptyList(),
                polyline = encodePolyline(listOf(start, finish)),
                rejoinDistanceMeters = 1_951.0,
            ),
            position = start,
            distanceToDestinationMeters = 51_834.0,
            onRoute = false,
        )

        val next = snapshot.nextPoiOnRoute()
        assertEquals("The Bakery Stop", next?.poi?.name)
        assertEquals(36_600.0, next!!.distanceMeters, 50.0)
    }

    @Test
    fun karooDistancesWinOverThePolyline() {
        val start = GeoPoint(51.5, -0.12)
        val finish = GeoPoint(51.5 + 50_000.0 / 111_195.0, -0.12)
        val cafe = Poi(
            id = "cafe",
            name = "Cafe",
            latitude = finish.latitude,
            longitude = finish.longitude,
            distancesAlongRouteMeters = listOf(10_000.0),
        )
        val snapshot = riding().copy(
            route = LoadedRoute(
                name = "Out",
                distanceMeters = 50_000.0,
                reversed = false,
                pois = listOf(cafe),
                polyline = encodePolyline(listOf(start, finish)),
            ),
            position = start,
            distanceToDestinationMeters = 50_000.0,
        )

        assertEquals(10_000.0, snapshot.nextPoiOnRoute()!!.distanceMeters, 0.001)
    }

    private fun polylineRide(distanceToDestinationMeters: Double?): RideSnapshot {
        val start = GeoPoint(51.5, -0.12)
        val cafePoint = GeoPoint(51.5 + 31_000.0 / 111_195.0, -0.12)
        val finish = GeoPoint(51.5 + 50_000.0 / 111_195.0, -0.12)
        return riding().copy(
            route = LoadedRoute(
                name = "Out",
                distanceMeters = 50_000.0,
                reversed = false,
                pois = listOf(
                    Poi(
                        id = "cafe",
                        name = "Cafe",
                        latitude = cafePoint.latitude,
                        longitude = cafePoint.longitude,
                    ),
                ),
                polyline = encodePolyline(listOf(start, finish)),
            ),
            position = start,
            distanceToDestinationMeters = distanceToDestinationMeters,
        )
    }

    private fun riding(): RideSnapshot {
        return RideSnapshot(
            savedPois = listOf(farther, nearer),
            position = GeoPoint(latitude = 51.5, longitude = -0.12),
            onRoute = true,
            preferredUnits = PreferredUnits(
                distance = UnitSystem.METRIC,
                elevation = UnitSystem.METRIC,
                temperature = UnitSystem.METRIC,
                weight = UnitSystem.METRIC,
            ),
        )
    }

    private fun route(reversed: Boolean, vararg pois: Poi): LoadedRoute {
        return LoadedRoute(
            name = "Loop",
            distanceMeters = 10_000.0,
            reversed = reversed,
            pois = pois.toList(),
        )
    }

    private fun routePoi(id: String, vararg distancesAlongRouteMeters: Double): Poi {
        return Poi(
            id = id,
            name = id,
            latitude = 51.5,
            longitude = -0.12,
            distancesAlongRouteMeters = distancesAlongRouteMeters.toList(),
        )
    }

    private fun assertNearestFirst(snapshot: RideSnapshot) {
        val ranked = snapshot.savedPoisNearestFirst()
        assertEquals(listOf("near", "far"), ranked.map { it.poi.id })
        val nearerDistance = ranked[0].distanceMeters
        val fartherDistance = ranked[1].distanceMeters
        assertTrue(nearerDistance != null && fartherDistance != null && nearerDistance < fartherDistance)
    }
}
