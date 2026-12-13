package com.andycr15.poinav.ride

import io.hammerhead.karooext.models.OnNavigationState
import io.hammerhead.karooext.models.Symbol

internal fun OnNavigationState.NavigationState.toLoadedRoute(): LoadedRoute? {
    return when (this) {
        OnNavigationState.NavigationState.Idle -> null
        is OnNavigationState.NavigationState.NavigatingToDestination -> toPinNavigationRoute()
        is OnNavigationState.NavigationState.NavigatingRoute -> LoadedRoute(
            name = name,
            distanceMeters = routeDistance,
            reversed = reversed,
            pois = pois.map { it.toRidePoi() },
            polyline = routePolyline,
            rejoinDistanceMeters = rejoinDistance,
            routeElevationPolyline = routeElevationPolyline,
            climbs = climbs.map { it.toRouteClimb() },
        )
    }
}

private fun OnNavigationState.NavigationState.NavigatingToDestination.toPinNavigationRoute(): LoadedRoute {
    val destinationPoi = destination.toRidePoi()
    val geometry = RouteGeometry.decode(polyline)
    val pathMeters = geometry?.lengthMeters?.takeIf { it > 0.0 } ?: 0.0
    return LoadedRoute(
        name = destinationPoi.name?.takeIf { it.isNotBlank() } ?: destinationPoi.id,
        distanceMeters = pathMeters,
        reversed = false,
        pois = listOf(destinationPoi),
        polyline = polyline,
        rejoinDistanceMeters = null,
        routeElevationPolyline = elevationPolyline,
        climbs = climbs.map { it.toRouteClimb() },
        pinNavigation = true,
    )
}

private fun OnNavigationState.NavigationState.Climb.toRouteClimb(): RouteClimb {
    return RouteClimb(
        startDistanceMeters = startDistance,
        lengthMeters = length,
        grade = grade,
        totalElevationMeters = totalElevation,
    )
}

private fun Symbol.POI.toRidePoi(): Poi {
    return Poi(
        id = id,
        name = name,
        latitude = lat,
        longitude = lng,
        type = type,
        distancesAlongRouteMeters = distancesAlongRoute,
    )
}