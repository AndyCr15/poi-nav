package com.andycr15.poinav.ride

import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt

private const val EARTH_RADIUS_METERS = 6_371_000.0

/**
 * Route line decoded from a Google polyline, precision 5.
 * Distances are meters from the stored start of the line.
 */
internal class RouteGeometry private constructor(
    private val points: List<GeoPoint>,
    private val cumulativeMeters: DoubleArray,
) {
    val lengthMeters: Double
        get() = cumulativeMeters.last()

    /** Distance from the stored start, scaled onto [routeDistanceMeters]. */
    fun scaledDistance(point: GeoPoint, routeDistanceMeters: Double): Double? {
        if (lengthMeters <= 0.0 || routeDistanceMeters <= 0.0) return null
        val fraction = distanceAlong(point) / lengthMeters
        return (fraction * routeDistanceMeters).coerceIn(0.0, routeDistanceMeters)
    }

    fun distanceAlong(point: GeoPoint): Double {
        return nearest(point).alongMeters
    }

    fun distanceTo(point: GeoPoint): Double {
        return kotlin.math.sqrt(nearest(point).distanceSquared)
    }

    private fun nearest(point: GeoPoint): NearestOnRoute {
        var bestDistanceSquared = Double.POSITIVE_INFINITY
        var bestAlong = 0.0
        for (index in 0 until points.lastIndex) {
            val projection = projectOntoSegment(point, points[index], points[index + 1])
            if (projection.distanceSquared < bestDistanceSquared) {
                bestDistanceSquared = projection.distanceSquared
                val segmentMeters = cumulativeMeters[index + 1] - cumulativeMeters[index]
                bestAlong = cumulativeMeters[index] + projection.fraction * segmentMeters
            }
        }
        return NearestOnRoute(bestAlong, bestDistanceSquared)
    }

    private data class NearestOnRoute(
        val alongMeters: Double,
        val distanceSquared: Double,
    )

    companion object {
        fun decode(encoded: String): RouteGeometry? {
            if (encoded.isEmpty()) return null
            val points = try {
                decodePolyline(encoded)
            } catch (_: IndexOutOfBoundsException) {
                return null
            }
            if (points.size < 2) return null
            val cumulativeMeters = DoubleArray(points.size)
            for (index in 1 until points.size) {
                cumulativeMeters[index] = cumulativeMeters[index - 1] +
                    distanceMeters(points[index - 1], points[index])
            }
            if (cumulativeMeters.last() <= 0.0) return null
            return RouteGeometry(points, cumulativeMeters)
        }
    }
}

internal fun encodeDistanceElevationPolyline(
    points: List<DistanceElevationPoint>,
    precision: Int = 1,
): String {
    val factor = 10.0.pow(precision)
    var lastDistance = 0
    var lastElevation = 0
    val encoded = StringBuilder()
    for (point in points) {
        val distance = (point.distanceMeters * factor).roundToInt()
        val elevation = (point.elevationMeters * factor).roundToInt()
        encoded.appendPolylineDelta(distance - lastDistance)
        encoded.appendPolylineDelta(elevation - lastElevation)
        lastDistance = distance
        lastElevation = elevation
    }
    return encoded.toString()
}

internal fun encodePolyline(points: List<GeoPoint>, precision: Int = 5): String {
    val factor = 10.0.pow(precision)
    var lastLatitude = 0
    var lastLongitude = 0
    val encoded = StringBuilder()
    for (point in points) {
        val latitude = (point.latitude * factor).roundToInt()
        val longitude = (point.longitude * factor).roundToInt()
        encoded.appendPolylineDelta(latitude - lastLatitude)
        encoded.appendPolylineDelta(longitude - lastLongitude)
        lastLatitude = latitude
        lastLongitude = longitude
    }
    return encoded.toString()
}

internal data class DistanceElevationPoint(
    val distanceMeters: Double,
    val elevationMeters: Double,
)

/** Distance/elevation pairs from Karoo's route elevation polyline (precision 1). */
internal fun decodeDistanceElevationPolyline(encoded: String, precision: Int = 1): List<DistanceElevationPoint> {
    val factor = 10.0.pow(precision)
    val reader = PolylineReader(encoded)
    val points = ArrayList<DistanceElevationPoint>()
    var distance = 0
    var elevation = 0
    while (reader.hasNext()) {
        distance += reader.next()
        elevation += reader.next()
        points += DistanceElevationPoint(distance / factor, elevation / factor)
    }
    return points
}

private fun decodePolyline(encoded: String, precision: Int = 5): List<GeoPoint> {
    val factor = 10.0.pow(precision)
    val reader = PolylineReader(encoded)
    val points = ArrayList<GeoPoint>()
    var latitude = 0
    var longitude = 0
    while (reader.hasNext()) {
        latitude += reader.next()
        longitude += reader.next()
        points += GeoPoint(latitude / factor, longitude / factor)
    }
    return points
}

private class PolylineReader(private val encoded: String) {
    private var index = 0

    fun hasNext(): Boolean = index < encoded.length

    fun next(): Int {
        var result = 0
        var shift = 0
        var chunk: Int
        do {
            chunk = encoded[index++].code - 63
            result = result or ((chunk and 0x1f) shl shift)
            shift += 5
        } while (chunk >= 0x20)
        return if (result and 1 != 0) (result shr 1).inv() else result shr 1
    }
}

private fun StringBuilder.appendPolylineDelta(value: Int) {
    var remaining = if (value < 0) (value shl 1).inv() else value shl 1
    while (remaining >= 0x20) {
        append(((0x20 or (remaining and 0x1f)) + 63).toChar())
        remaining = remaining shr 5
    }
    append((remaining + 63).toChar())
}

private data class SegmentProjection(
    val fraction: Double,
    val distanceSquared: Double,
)

private fun projectOntoSegment(point: GeoPoint, start: GeoPoint, end: GeoPoint): SegmentProjection {
    val latitudeScale = cos(Math.toRadians((start.latitude + end.latitude) / 2.0))
    fun east(value: GeoPoint) = Math.toRadians(value.longitude) * latitudeScale * EARTH_RADIUS_METERS
    fun north(value: GeoPoint) = Math.toRadians(value.latitude) * EARTH_RADIUS_METERS
    val startEast = east(start)
    val startNorth = north(start)
    val segmentEast = east(end) - startEast
    val segmentNorth = north(end) - startNorth
    val lengthSquared = segmentEast * segmentEast + segmentNorth * segmentNorth
    val fraction = if (lengthSquared == 0.0) {
        0.0
    } else {
        val pointEast = east(point) - startEast
        val pointNorth = north(point) - startNorth
        ((pointEast * segmentEast + pointNorth * segmentNorth) / lengthSquared).coerceIn(0.0, 1.0)
    }
    val offsetEast = east(point) - (startEast + fraction * segmentEast)
    val offsetNorth = north(point) - (startNorth + fraction * segmentNorth)
    return SegmentProjection(fraction, offsetEast * offsetEast + offsetNorth * offsetNorth)
}
