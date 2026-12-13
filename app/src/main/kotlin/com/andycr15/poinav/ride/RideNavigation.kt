package com.andycr15.poinav.ride

import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val EARTH_RADIUS_METERS = 6_371_000.0

fun distanceMeters(from: GeoPoint, to: GeoPoint): Double {
    val latitudeDelta = Math.toRadians(to.latitude - from.latitude)
    val longitudeDelta = Math.toRadians(to.longitude - from.longitude)
    val fromLatitude = Math.toRadians(from.latitude)
    val toLatitude = Math.toRadians(to.latitude)
    val a = sin(latitudeDelta / 2).pow(2) +
        cos(fromLatitude) * cos(toLatitude) * sin(longitudeDelta / 2).pow(2)
    return 2 * EARTH_RADIUS_METERS * asin(sqrt(a))
}

/**
 * Next route POI in the direction of travel, and the distance along the route to it.
 *
 * Karoo's [LoadedRoute.pois] is used when present. When that list is empty (common),
 * saved account POIs near the route polyline are used instead — matching the yellow
 * navigation drawer. Distances are meters. Off-route remaining distance includes the
 * red rejoin path. Returns null when no route is loaded, progress is unknown, or
 * every occurrence is already behind the rider.
 */
fun RideSnapshot.nextPoiOnRoute(): RoutePoiProgress? {
    val loadedRoute = route ?: return null
    val geometry = RouteGeometry.decode(loadedRoute.polyline)
    val candidatePois = poisForRoute(loadedRoute, geometry)
    val remainingMeters = distanceToDestinationMeters
    val gpsPositionAlong = position?.let { geometry?.scaledDistance(it, loadedRoute.distanceMeters) }
    if (remainingMeters == null && gpsPositionAlong == null) return null

    val offRoute = onRoute == false ||
        (remainingMeters != null && remainingMeters > loadedRoute.distanceMeters + 1.0)
    val nextOccurrence = candidatePois
        .flatMap { poi ->
            poi.occurrencesAlongRoute(loadedRoute, geometry).mapNotNull { distanceAlongRoute ->
                val distanceAhead = distanceAheadMeters(
                    route = loadedRoute,
                    distanceAlongRoute = distanceAlongRoute,
                    remainingMeters = remainingMeters,
                    gpsPositionAlong = gpsPositionAlong,
                    offRoute = offRoute,
                ) ?: return@mapNotNull null
                poi to distanceAhead
            }
        }
        .filter { (_, distanceAhead) -> distanceAhead > 0.0 }
        .minByOrNull { (_, distanceAhead) -> distanceAhead }
        ?: return null

    return RoutePoiProgress(
        poi = nextOccurrence.first,
        distanceMeters = nextOccurrence.second,
    )
}

/**
 * Prefer Karoo's route POI list. When that list is empty (common), use saved account
 * POIs that lie near the route polyline — the same source the yellow drawer uses.
 */
private fun RideSnapshot.poisForRoute(
    route: LoadedRoute,
    geometry: RouteGeometry?,
): List<Poi> {
    if (route.pois.isNotEmpty()) return route.pois
    if (geometry == null) return emptyList()
    return savedPois.filter { poi ->
        geometry.distanceTo(GeoPoint(poi.latitude, poi.longitude)) <=
            MAX_SAVED_POI_DISTANCE_TO_ROUTE_METERS
    }
}

private fun RideSnapshot.distanceAheadMeters(
    route: LoadedRoute,
    distanceAlongRoute: Double,
    remainingMeters: Double?,
    gpsPositionAlong: Double?,
    offRoute: Boolean,
): Double? {
    if (route.reversed) {
        val positionAlongRoute = when {
            remainingMeters != null -> remainingMeters.coerceIn(0.0, route.distanceMeters)
            gpsPositionAlong != null -> gpsPositionAlong
            else -> return null
        }
        return positionAlongRoute - distanceAlongRoute
    }

    if (remainingMeters != null) {
        if (offRoute) {
            val rejoin = route.rejoinDistanceMeters
            if (rejoin != null && distanceAlongRoute < rejoin - 25.0) {
                return null
            }
            // Remaining path includes the red rejoin, then the rest of the route.
            return remainingMeters + distanceAlongRoute - route.distanceMeters
        }
        val positionAlongRoute = (route.distanceMeters - remainingMeters)
            .coerceIn(0.0, route.distanceMeters)
        return distanceAlongRoute - positionAlongRoute
    }

    val positionAlongRoute = gpsPositionAlong ?: return null
    return distanceAlongRoute - positionAlongRoute
}

private fun Poi.occurrencesAlongRoute(
    route: LoadedRoute,
    geometry: RouteGeometry?,
): List<Double> {
    if (distancesAlongRouteMeters.isNotEmpty()) return distancesAlongRouteMeters
    val alongRoute = geometry?.scaledDistance(GeoPoint(latitude, longitude), route.distanceMeters)
        ?: return emptyList()
    return listOf(alongRoute)
}

/**
 * Saved account POIs ordered from nearest to furthest from [RideSnapshot.position].
 * Straight-line distances are meters. Without a GPS fix the saved order is kept
 * and each distance is null.
 */
fun RideSnapshot.savedPoisNearestFirst(): List<RankedPoi> {
    val currentPosition = position ?: return savedPois.map { RankedPoi(it, null) }
    return savedPois
        .map { poi ->
            RankedPoi(
                poi = poi,
                distanceMeters = distanceMeters(
                    currentPosition,
                    GeoPoint(poi.latitude, poi.longitude),
                ),
            )
        }
        .sortedBy { it.distanceMeters }
}

data class FormattedDistance(
    val value: String,
    val unit: String,
)

enum class NextPoiProximity {
    /** Farther than 5 km — default white. */
    NORMAL,
    /** Within 5 km — climb-drawer light green. */
    WITHIN_5_KM,
    /** Within 2 km — climb-drawer dark green. */
    WITHIN_2_KM,
}

data class NextPoiFieldContent(
    val distanceText: String,
    /** Small top line, e.g. "Spokes in" or "Next POI in". */
    val headerText: String,
    val proximity: NextPoiProximity = NextPoiProximity.NORMAL,
)

const val NEXT_POI_UNAVAILABLE = "—"

/** Prefers "{name} in/at"; falls back to [fallbackHeader] when name is blank. */
fun poiTileHeader(name: String?, preposition: String, fallbackHeader: String): String {
    val label = name?.takeIf { it.isNotBlank() } ?: return fallbackHeader
    return "$label $preposition"
}

private const val METERS_PER_KILOMETER = 1_000.0
private const val METERS_PER_MILE = 1_609.344
internal const val NEXT_POI_LIGHT_GREEN_METERS = 5_000.0
internal const val NEXT_POI_DARK_GREEN_METERS = 2_000.0

/**
 * Karoo distance fields use the rider's distance unit. Values under 100 show two
 * decimal places (4.37 km). Values of 100 and above show one (100.3 km).
 */
fun formatKarooDistance(distanceMeters: Double, unitSystem: UnitSystem): FormattedDistance {
    val meters = distanceMeters.coerceAtLeast(0.0)
    val (amount, unit) = when (unitSystem) {
        UnitSystem.METRIC -> meters / METERS_PER_KILOMETER to "km"
        UnitSystem.IMPERIAL -> meters / METERS_PER_MILE to "mi"
    }
    val pattern = if (amount >= 100.0) "%.1f" else "%.2f"
    return FormattedDistance(
        value = String.format(Locale.US, pattern, amount),
        unit = unit,
    )
}

data class SavedPoiRow(
    val poi: Poi,
    val name: String,
    val distanceText: String,
)

fun RideSnapshot.savedPoiRows(): List<SavedPoiRow> {
    val unitSystem = preferredUnits?.distance ?: UnitSystem.METRIC
    return savedPoisNearestFirst().map { ranked ->
        val distanceText = ranked.distanceMeters?.let { meters ->
            val formatted = formatKarooDistance(meters, unitSystem)
            "${formatted.value} ${formatted.unit}"
        } ?: NEXT_POI_UNAVAILABLE
        SavedPoiRow(
            poi = ranked.poi,
            name = ranked.poi.name?.takeIf { it.isNotBlank() } ?: ranked.poi.id,
            distanceText = distanceText,
        )
    }
}

fun RideSnapshot.nextPoiField(fallbackHeaderIn: String = "Next POI in"): NextPoiFieldContent {
    val unitSystem = preferredUnits?.distance ?: UnitSystem.METRIC
    val next = nextPoiOnRoute()
    if (next != null) {
        val formatted = formatKarooDistance(next.distanceMeters, unitSystem)
        return NextPoiFieldContent(
            distanceText = formatted.value,
            headerText = poiTileHeader(next.poi.name, "in", fallbackHeaderIn),
            proximity = nextPoiProximity(next.distanceMeters),
        )
    }

    // No POI ahead: fall back to distance-to-destination (saved route or pin navigation).
    val remainingMeters = distanceToDestinationMeters ?: return NextPoiFieldContent(
        distanceText = NEXT_POI_UNAVAILABLE,
        headerText = fallbackHeaderIn,
    )
    val formatted = formatKarooDistance(remainingMeters, unitSystem)
    return NextPoiFieldContent(
        distanceText = formatted.value,
        headerText = poiTileHeader(destinationFallbackName(), "in", fallbackHeaderIn),
        proximity = nextPoiProximity(remainingMeters),
    )
}

/** Name shown with distance-to-destination when the destination is a single POI / pin nav. */
internal fun RideSnapshot.destinationFallbackName(): String {
    val loadedRoute = route ?: return ""
    if (!loadedRoute.pinNavigation) return ""
    return loadedRoute.pois.singleOrNull()?.name?.takeIf { it.isNotBlank() }
        ?: loadedRoute.name.takeIf { it.isNotBlank() }.orEmpty()
}

fun nextPoiProximity(distanceMeters: Double): NextPoiProximity {
    return when {
        distanceMeters <= NEXT_POI_DARK_GREEN_METERS -> NextPoiProximity.WITHIN_2_KM
        distanceMeters <= NEXT_POI_LIGHT_GREEN_METERS -> NextPoiProximity.WITHIN_5_KM
        else -> NextPoiProximity.NORMAL
    }
}
