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

data class RouteClimb(
    val startDistanceMeters: Double,
    val lengthMeters: Double,
    val grade: Double,
    val totalElevationMeters: Double,
)

data class LoadedRoute(
    val name: String,
    val distanceMeters: Double,
    val reversed: Boolean,
    val pois: List<Poi>,
    val polyline: String = "",
    val rejoinDistanceMeters: Double? = null,
    val routeElevationPolyline: String? = null,
    val climbs: List<RouteClimb> = emptyList(),
    /** Karoo NavigatingToDestination (pin / navigate to POI without a saved route). */
    val pinNavigation: Boolean = false,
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
    /** True while Karoo reports RideState.Recording or RideState.Paused. */
    val rideRecordingActive: Boolean = false,
    /** True while Karoo reports RideState.Paused (auto or manual). */
    val ridePaused: Boolean = false,
    /** Bumped when the ETA field display mode toggles so graphical views refresh. */
    val etaDisplayRevision: Int = 0,
    /** Smoothed ground speed (10s), meters per second when known — diagnostics only for ETA. */
    val smoothedSpeedMetersPerSecond: Double? = null,
    /** Recent vertical speed (VAM), meters per hour when known — diagnostics / learning. */
    val verticalSpeedMetersPerHour: Double? = null,
    /** This-ride flat-only (~|grade|≤2%) rolling averages for ETA blend. */
    val flatSpeed2MinMetersPerSecond: Double? = null,
    val flatSpeed10MinMetersPerSecond: Double? = null,
)

data class RoutePoiProgress(
    val poi: Poi,
    val distanceMeters: Double,
)

data class RankedPoi(
    val poi: Poi,
    val distanceMeters: Double?,
)
