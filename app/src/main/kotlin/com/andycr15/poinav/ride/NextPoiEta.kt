package com.andycr15.poinav.ride

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/** Fallback flat speed when no live speed stream (about 14.4 km/h). */
const val DEFAULT_FLAT_SPEED_METERS_PER_SECOND = 4.0

/** Fallback climbing rate when VAM is unknown (m/h). */
const val DEFAULT_CLIMB_VAM_METERS_PER_HOUR = 360.0

internal const val MIN_USABLE_FLAT_SPEED_METERS_PER_SECOND = 0.5
internal const val MIN_USABLE_VAM_METERS_PER_HOUR = 60.0

/** Karoo occasionally reports speed in km/h; values above this are scaled to m/s. */
private const val SPEED_KPH_THRESHOLD = 30.0

enum class NextPoiEtaDisplayMode {
    TIME_REMAINING,
    ARRIVAL_CLOCK,
}

data class NextPoiEtaFieldContent(
    val primaryText: String,
    /** Small top line, e.g. "Spokes in" / "Spokes at". */
    val headerText: String,
    val proximity: NextPoiProximity = NextPoiProximity.NORMAL,
)

private data class EtaTarget(
    val distanceAheadMeters: Double,
    val fromAlongRouteMeters: Double,
    val toAlongRouteMeters: Double,
    val poiName: String?,
)

data class RemainingAscentByGrade(
    val moderateMeters: Double = 0.0,
    val steepMeters: Double = 0.0,
) {
    val totalMeters: Double get() = moderateMeters + steepMeters
}

/**
 * Seconds until arrival: route distance at [flatSpeed] plus climb time from ascent
 * bands at moderate / steep VAM (or documented defaults).
 */
fun estimateEtaSeconds(
    distanceMeters: Double,
    ascentMeters: Double,
    flatSpeedMetersPerSecond: Double?,
    verticalSpeedMetersPerHour: Double?,
): Double {
    return estimateEtaSeconds(
        distanceMeters = distanceMeters,
        moderateAscentMeters = ascentMeters,
        steepAscentMeters = 0.0,
        flatSpeedMetersPerSecond = flatSpeedMetersPerSecond,
        moderateClimbVamMetersPerHour = verticalSpeedMetersPerHour,
        steepClimbVamMetersPerHour = verticalSpeedMetersPerHour,
    )
}

fun estimateEtaSeconds(
    distanceMeters: Double,
    moderateAscentMeters: Double,
    steepAscentMeters: Double,
    flatSpeedMetersPerSecond: Double?,
    moderateClimbVamMetersPerHour: Double?,
    steepClimbVamMetersPerHour: Double?,
): Double {
    val distance = distanceMeters.coerceAtLeast(0.0)
    val moderateAscent = moderateAscentMeters.coerceAtLeast(0.0)
    val steepAscent = steepAscentMeters.coerceAtLeast(0.0)
    val vFlat = normalizeFlatSpeed(flatSpeedMetersPerSecond) ?: DEFAULT_FLAT_SPEED_METERS_PER_SECOND
    val vModerate = moderateClimbVamMetersPerHour?.takeIf { it >= MIN_USABLE_VAM_METERS_PER_HOUR }
        ?: DEFAULT_CLIMB_VAM_METERS_PER_HOUR
    val vSteep = steepClimbVamMetersPerHour?.takeIf { it >= MIN_USABLE_VAM_METERS_PER_HOUR }
        ?: (vModerate * ETA_STEEP_FROM_MODERATE_FACTOR)
    val flatSeconds = distance / vFlat
    val climbSeconds =
        (if (moderateAscent > 0.0) moderateAscent * 3_600.0 / vModerate else 0.0) +
            (if (steepAscent > 0.0) steepAscent * 3_600.0 / vSteep else 0.0)
    return flatSeconds + climbSeconds
}

fun normalizeFlatSpeed(raw: Double?): Double? {
    val value = raw?.takeIf { it.isFinite() && it >= MIN_USABLE_FLAT_SPEED_METERS_PER_SECOND } ?: return null
    return if (value > SPEED_KPH_THRESHOLD) value / 3.6 else value
}

fun formatEtaDuration(seconds: Double): String {
    val total = seconds.coerceAtLeast(0.0).toLong()
    val hours = total / 3_600
    val minutes = (total % 3_600) / 60
    return String.format(Locale.US, "%d:%02d", hours, minutes)
}

fun formatEtaArrivalClock(secondsFromNow: Double, nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
    val instant = Instant.ofEpochMilli(nowMillis + (secondsFromNow * 1_000).toLong())
    return DateTimeFormatter.ofPattern("HH:mm").withZone(zoneId).format(instant)
}

fun remainingAscentMeters(
    route: LoadedRoute,
    fromAlongRouteMeters: Double,
    toAlongRouteMeters: Double,
): Double {
    return remainingAscentByGrade(route, fromAlongRouteMeters, toAlongRouteMeters).totalMeters
}

fun remainingAscentByGrade(
    route: LoadedRoute,
    fromAlongRouteMeters: Double,
    toAlongRouteMeters: Double,
): RemainingAscentByGrade {
    val start = min(fromAlongRouteMeters, toAlongRouteMeters)
    val end = max(fromAlongRouteMeters, toAlongRouteMeters)
    if (end <= start) return RemainingAscentByGrade()
    if (route.climbs.isNotEmpty()) {
        var moderate = 0.0
        var steep = 0.0
        for (climb in route.climbs) {
            val climbStart = climb.startDistanceMeters
            val climbEnd = climb.startDistanceMeters + climb.lengthMeters
            if (climb.lengthMeters <= 0.0 || climb.totalElevationMeters <= 0.0) continue
            val overlapStart = max(start, climbStart)
            val overlapEnd = min(end, climbEnd)
            if (overlapEnd <= overlapStart) continue
            val ascent = climb.totalElevationMeters * (overlapEnd - overlapStart) / climb.lengthMeters
            val grade = if (climb.grade > 0.0) {
                climb.grade
            } else {
                climb.totalElevationMeters / climb.lengthMeters * 100.0
            }
            if (grade > ETA_CLIMB_MODERATE_MAX_PERCENT) steep += ascent
            else moderate += ascent
        }
        return RemainingAscentByGrade(moderateMeters = moderate, steepMeters = steep)
    }
    val encoded = route.routeElevationPolyline ?: return RemainingAscentByGrade()
    val profile = decodeDistanceElevationPolyline(encoded)
    if (profile.size < 2) return RemainingAscentByGrade()
    var moderate = 0.0
    var steep = 0.0
    for (index in 0 until profile.lastIndex) {
        val a = profile[index]
        val b = profile[index + 1]
        val segmentStart = max(start, min(a.distanceMeters, b.distanceMeters))
        val segmentEnd = min(end, max(a.distanceMeters, b.distanceMeters))
        if (segmentEnd <= segmentStart) continue
        val span = kotlin.math.abs(b.distanceMeters - a.distanceMeters)
        if (span <= 0.0) continue
        val rise = b.elevationMeters - a.elevationMeters
        if (rise <= 0.0) continue
        val covered = (segmentEnd - segmentStart) / span
        val ascent = rise * covered
        val grade = rise / span * 100.0
        if (grade > ETA_CLIMB_MODERATE_MAX_PERCENT) steep += ascent
        else moderate += ascent
    }
    return RemainingAscentByGrade(moderateMeters = moderate, steepMeters = steep)
}

fun RideSnapshot.nextPoiEtaField(
    displayMode: NextPoiEtaDisplayMode,
    resolvedSpeeds: ResolvedEtaSpeeds,
    nowMillis: Long = System.currentTimeMillis(),
    headerRemaining: String,
    headerArrival: String,
): NextPoiEtaFieldContent {
    val target = etaTarget() ?: return unavailableEta(headerRemaining)
    val route = route ?: return unavailableEta(headerRemaining)
    val ascent = remainingAscentByGrade(route, target.fromAlongRouteMeters, target.toAlongRouteMeters)
    val etaSeconds = estimateEtaSeconds(
        distanceMeters = target.distanceAheadMeters,
        moderateAscentMeters = ascent.moderateMeters,
        steepAscentMeters = ascent.steepMeters,
        flatSpeedMetersPerSecond = resolvedSpeeds.flatSpeedMetersPerSecond,
        moderateClimbVamMetersPerHour = resolvedSpeeds.moderateClimbVamMetersPerHour,
        steepClimbVamMetersPerHour = resolvedSpeeds.steepClimbVamMetersPerHour,
    )
    val fallbackHeader = when (displayMode) {
        NextPoiEtaDisplayMode.TIME_REMAINING -> headerRemaining
        NextPoiEtaDisplayMode.ARRIVAL_CLOCK -> headerArrival
    }
    val preposition = when (displayMode) {
        NextPoiEtaDisplayMode.TIME_REMAINING -> "in"
        NextPoiEtaDisplayMode.ARRIVAL_CLOCK -> "at"
    }
    val primaryText = when (displayMode) {
        NextPoiEtaDisplayMode.TIME_REMAINING -> formatEtaDuration(etaSeconds)
        NextPoiEtaDisplayMode.ARRIVAL_CLOCK -> formatEtaArrivalClock(etaSeconds, nowMillis)
    }
    return NextPoiEtaFieldContent(
        primaryText = primaryText,
        headerText = poiTileHeader(target.poiName, preposition, fallbackHeader),
        proximity = nextPoiProximity(target.distanceAheadMeters),
    )
}

private fun unavailableEta(headerRemaining: String): NextPoiEtaFieldContent {
    return NextPoiEtaFieldContent(
        primaryText = NEXT_POI_UNAVAILABLE,
        headerText = headerRemaining,
    )
}

private fun RideSnapshot.etaTarget(): EtaTarget? {
    val loadedRoute = route
    val remainingMeters = distanceToDestinationMeters
    if (loadedRoute == null) {
        if (remainingMeters == null) return null
        return EtaTarget(
            distanceAheadMeters = remainingMeters,
            fromAlongRouteMeters = 0.0,
            toAlongRouteMeters = remainingMeters,
            poiName = null,
        )
    }
    val next = nextPoiOnRoute()
    val positionAlong = positionAlongRouteMeters() ?: return null
    if (next != null) {
        val targetAlong = if (loadedRoute.reversed) {
            positionAlong - next.distanceMeters
        } else {
            positionAlong + next.distanceMeters
        }
        return EtaTarget(
            distanceAheadMeters = next.distanceMeters,
            fromAlongRouteMeters = positionAlong,
            toAlongRouteMeters = targetAlong,
            poiName = next.poi.name,
        )
    }
    val remaining = distanceToDestinationMeters ?: return null
    val targetAlong = if (loadedRoute.reversed) 0.0 else loadedRoute.distanceMeters
    return EtaTarget(
        distanceAheadMeters = remaining,
        fromAlongRouteMeters = positionAlong,
        toAlongRouteMeters = targetAlong,
        poiName = destinationFallbackName().takeIf { it.isNotBlank() },
    )
}

/** Current rider position as distance from the stored route start, in meters. */
internal fun RideSnapshot.positionAlongRouteMeters(): Double? {
    val loadedRoute = route ?: return null
    val remainingMeters = distanceToDestinationMeters
    val geometry = RouteGeometry.decode(loadedRoute.polyline)
    val gpsPositionAlong = position?.let { geometry?.scaledDistance(it, loadedRoute.distanceMeters) }
    if (loadedRoute.reversed) {
        return remainingMeters?.coerceIn(0.0, loadedRoute.distanceMeters) ?: gpsPositionAlong
    }
    if (remainingMeters != null) {
        return (loadedRoute.distanceMeters - remainingMeters)
            .coerceIn(0.0, loadedRoute.distanceMeters)
    }
    return gpsPositionAlong
}