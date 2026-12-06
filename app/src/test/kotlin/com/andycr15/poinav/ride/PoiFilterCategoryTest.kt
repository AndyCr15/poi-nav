package com.andycr15.poinav.ride

import org.junit.Assert.assertEquals
import org.junit.Test

class PoiFilterCategoryTest {
    @Test
    fun mapsKnownTypesIntoCategories() {
        assertEquals(PoiFilterCategory.FOOD, PoiFilterCategory.categoryForType("COFFEE"))
        assertEquals(PoiFilterCategory.FOOD, PoiFilterCategory.categoryForType("water"))
        assertEquals(PoiFilterCategory.BIKE, PoiFilterCategory.categoryForType("BIKE_SHOP"))
        assertEquals(PoiFilterCategory.MEDICAL, PoiFilterCategory.categoryForType("HOSPITAL"))
        assertEquals(PoiFilterCategory.STAY, PoiFilterCategory.categoryForType("LODGING"))
        assertEquals(PoiFilterCategory.PLACES, PoiFilterCategory.categoryForType("VIEWPOINT"))
        assertEquals(PoiFilterCategory.PLACES, PoiFilterCategory.categoryForType("GENERIC"))
    }

    @Test
    fun onlyShowsCategoriesThatHavePois() {
        val rows = listOf(
            row("coffee", "COFFEE"),
            row("view", "VIEWPOINT"),
        )

        assertEquals(
            listOf(PoiFilterCategory.FOOD, PoiFilterCategory.PLACES),
            PoiFilterCategory.presentIn(rows),
        )
    }

    @Test
    fun noneSelectedShowsAllInNearestOrder() {
        val rows = listOf(
            row("near-coffee", "COFFEE"),
            row("mid-shop", "BIKE_SHOP"),
            row("far-view", "VIEWPOINT"),
        )

        assertEquals(
            listOf("near-coffee", "mid-shop", "far-view"),
            rows.filteredBy(emptySet()).map { it.poi.id },
        )
    }

    @Test
    fun selectedCategoryKeepsNearestFirstAmongMatches() {
        val rows = listOf(
            row("near-coffee", "COFFEE"),
            row("mid-shop", "BIKE_SHOP"),
            row("far-coffee", "FOOD"),
            row("far-view", "VIEWPOINT"),
        )

        assertEquals(
            listOf("near-coffee", "far-coffee"),
            rows.filteredBy(setOf(PoiFilterCategory.FOOD)).map { it.poi.id },
        )
    }

    private fun row(id: String, type: String): SavedPoiRow {
        return SavedPoiRow(
            poi = Poi(id = id, name = id, latitude = 0.0, longitude = 0.0, type = type),
            name = id,
            distanceText = "1.00 km",
        )
    }
}
