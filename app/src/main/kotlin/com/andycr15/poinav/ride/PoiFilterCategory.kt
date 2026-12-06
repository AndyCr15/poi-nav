package com.andycr15.poinav.ride

/**
 * Coarse filters for the Saved POIs list. Types match [io.hammerhead.karooext.models.Symbol.POI.Types].
 * Only categories present in the list are shown. None selected means show all;
 * selecting one category filters to that category only.
 */
enum class PoiFilterCategory {
    FOOD,
    BIKE,
    MEDICAL,
    STAY,
    PLACES,
    ;

    fun matches(poi: Poi): Boolean = categoryForType(poi.type) == this

    companion object {
        private val foodTypes = setOf(
            "COFFEE",
            "FOOD",
            "BAR",
            "WATER",
            "WINERY",
            "CONVENIENCE_STORE",
        )
        private val bikeTypes = setOf(
            "BIKE_SHOP",
            "BIKE_PARKING",
            "BIKE_SHARE",
            "GAS_STATION",
            "PARKING",
            "REST_STOP",
            "RESTROOM",
            "SHOWER",
            "ATM",
            "SHOPPING",
        )
        private val medicalTypes = setOf(
            "FIRST_AID",
            "HOSPITAL",
            "AID_STATION",
            "CAUTION",
        )
        private val stayTypes = setOf(
            "LODGING",
            "CAMPING",
            "HOME",
        )

        fun categoryForType(type: String): PoiFilterCategory {
            val normalized = type.uppercase()
            return when {
                normalized in foodTypes -> FOOD
                normalized in bikeTypes -> BIKE
                normalized in medicalTypes -> MEDICAL
                normalized in stayTypes -> STAY
                else -> PLACES
            }
        }

        /** Categories that appear at least once, in display order. */
        fun presentIn(rows: List<SavedPoiRow>): List<PoiFilterCategory> {
            val present = rows.mapTo(mutableSetOf()) { categoryForType(it.poi.type) }
            return entries.filter { it in present }
        }
    }
}

/**
 * None selected → all rows, still in the caller's order (nearest first).
 * One or more selected → those categories only, order preserved.
 */
fun List<SavedPoiRow>.filteredBy(activeCategories: Set<PoiFilterCategory>): List<SavedPoiRow> {
    if (activeCategories.isEmpty()) return this
    return filter { PoiFilterCategory.categoryForType(it.poi.type) in activeCategories }
}
