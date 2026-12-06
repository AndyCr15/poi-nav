package com.andycr15.poinav.ride

import org.junit.Assert.assertEquals
import org.junit.Test

class RouteGeometryTest {
    @Test
    fun decodesTheStandardGooglePolyline() {
        val geometry = RouteGeometry.decode("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        val encodedAgain = encodePolyline(
            listOf(
                GeoPoint(38.5, -120.2),
                GeoPoint(40.7, -120.95),
                GeoPoint(43.252, -126.453),
            ),
        )

        val start = GeoPoint(38.5, -120.2)
        val second = GeoPoint(40.7, -120.95)
        assertEquals("_p~iF~ps|U_ulLnnqC_mqNvxq`@", encodedAgain)
        assertEquals(0.0, geometry!!.distanceAlong(start), 1.0)
        assertEquals(distanceMeters(start, second), geometry.distanceAlong(second), 50.0)
    }
}
