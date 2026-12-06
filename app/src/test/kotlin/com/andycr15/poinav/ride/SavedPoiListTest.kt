package com.andycr15.poinav.ride

import org.junit.Assert.assertEquals
import org.junit.Test

class SavedPoiListTest {
    @Test
    fun rowsAreNearestFirstWithNameAndDistance() {
        val snapshot = RideSnapshot(
            position = GeoPoint(51.5, -0.12),
            preferredUnits = PreferredUnits(
                UnitSystem.METRIC,
                UnitSystem.METRIC,
                UnitSystem.METRIC,
                UnitSystem.METRIC,
            ),
            savedPois = listOf(
                Poi("far", "Far Cafe", 51.52, -0.12),
                Poi("near", "Near Shop", 51.501, -0.12),
            ),
        )

        val rows = snapshot.savedPoiRows()

        assertEquals(listOf("Near Shop", "Far Cafe"), rows.map { it.name })
        assertEquals("near", rows[0].poi.id)
        assertEquals(true, rows[0].distanceText.endsWith(" km"))
        assertEquals(true, rows[1].distanceText.endsWith(" km"))
    }

    @Test
    fun noSavedPoisProducesNoRows() {
        val rows = RideSnapshot(position = GeoPoint(51.5, -0.12)).savedPoiRows()

        assertEquals(emptyList<SavedPoiRow>(), rows)
    }

    @Test
    fun missingPositionShowsADashAndKeepsTheSavedName() {
        val snapshot = RideSnapshot(
            savedPois = listOf(Poi("home", "Home", 51.5, -0.12)),
        )

        val rows = snapshot.savedPoiRows()

        assertEquals("Home", rows.single().name)
        assertEquals(NEXT_POI_UNAVAILABLE, rows.single().distanceText)
    }
}
