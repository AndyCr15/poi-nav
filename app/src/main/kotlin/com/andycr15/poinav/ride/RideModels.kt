package com.andycr15.poinav.ride

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
)

enum class UnitSystem {
    METRIC,
    IMPERIAL,
}

data class PreferredUnits(
    val distance: UnitSystem,
    val elevation: UnitSystem,
    val temperature: UnitSystem,
    val weight: UnitSystem,
)

data class Poi(
    val id: String,
    val name: String?,
    val latitude: Double,
    val longitude: Double,
    val type: String = "GENERIC",
    val distancesAlongRouteMeters: List<Double> = emptyList(),
)

data class LoadedRoute(
    val name: String,
    val distanceMeters: Double,
    val reversed: Boolean,
    val pois: List<Poi>,
    val polyline: String = "",
    val rejoinDistanceMeters: Double? = null,
)

/** Saved POIs farther than this from the route line are ignored as route POIs. */
internal const val MAX_SAVED_POI_DISTANCE_TO_ROUTE_METERS = 500.0

data class RideSnapshot(
    val savedPois: List<Poi> = emptyList(),
    val route: LoadedRoute? = null,
    val position: GeoPoint? = null,
    val distanceToDestinationMeters: Double? = null,
    val onRoute: Boolean? = null,
    val preferredUnits: PreferredUnits? = null,
)

data class RoutePoiProgress(
    val poi: Poi,
    val distanceMeters: Double,
)

data class RankedPoi(
    val poi: Poi,
    val distanceMeters: Double?,
)
