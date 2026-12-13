package com.andycr15.poinav.ride

import android.content.Context
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.LaunchPinDrop
import io.hammerhead.karooext.models.OnGlobalPOIs
import io.hammerhead.karooext.models.OnLocationChanged
import io.hammerhead.karooext.models.OnNavigationState
import io.hammerhead.karooext.models.OnStreamState
import io.hammerhead.karooext.models.RideState
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.Symbol
import io.hammerhead.karooext.models.UserProfile

class KarooRideClient(
    context: Context,
    private val store: RideSnapshotStore,
) {
    private val appContext = context.applicationContext
    private val karoo = KarooSystemService(appContext)
    private val etaSampler = EtaRideSampler(appContext)
    private val consumerIds = mutableListOf<String>()
    private var started = false
    private var activelyRecording = false

    fun start() {
        if (started) return
        started = true

        DiagnosticLog.i("KarooRideClient start")
        consumerIds += karoo.addConsumer { event: OnGlobalPOIs ->
            val saved = event.pois.map { it.toPoi() }
            DiagnosticLog.i("OnGlobalPOIs count=${saved.size}")
            store.update { snapshot ->
                snapshot.copy(savedPois = saved)
            }
        }
        consumerIds += karoo.addConsumer { event: OnNavigationState ->
            val loadedRoute = event.state.toLoadedRoute()
            when (event.state) {
                OnNavigationState.NavigationState.Idle -> {
                    DiagnosticLog.i("OnNavigationState Idle")
                }
                is OnNavigationState.NavigationState.NavigatingToDestination -> {
                    DiagnosticLog.i(
                        "OnNavigationState NavigatingToDestination dest=${loadedRoute?.name} " +
                            "pathM=${loadedRoute?.distanceMeters} polyline=${loadedRoute?.polyline?.length ?: 0}",
                    )
                }
                is OnNavigationState.NavigationState.NavigatingRoute -> {
                    DiagnosticLog.i(
                        "OnNavigationState NavigatingRoute name=${loadedRoute?.name} " +
                            "pois=${loadedRoute?.pois?.size} polyline=${loadedRoute?.polyline?.length} " +
                            "rejoin=${loadedRoute?.rejoinDistanceMeters} reversed=${loadedRoute?.reversed}",
                    )
                }
            }
            store.update { snapshot ->
                snapshot.copy(route = loadedRoute)
            }
        }
        consumerIds += karoo.addConsumer { event: OnLocationChanged ->
            store.update { snapshot ->
                snapshot.copy(position = GeoPoint(event.lat, event.lng))
            }
        }
        consumerIds += karoo.addConsumer { event: UserProfile ->
            val units = event.preferredUnit.toPreferredUnits()
            DiagnosticLog.i("UserProfile distanceUnit=${units.distance}")
            store.update { snapshot ->
                snapshot.copy(preferredUnits = units)
            }
        }
        consumerIds += karoo.addConsumer<OnStreamState>(
            OnStreamState.StartStreaming(DataType.Type.DISTANCE_TO_DESTINATION),
        ) { event ->
            val progress = event.state.toProgress()
            if (event.state !is StreamState.Streaming) {
                DiagnosticLog.i("Distance stream ${event.state::class.simpleName}")
            }
            store.update { snapshot ->
                snapshot.copy(
                    distanceToDestinationMeters = progress.distanceToDestinationMeters,
                    onRoute = progress.onRoute,
                )
            }
        }
        consumerIds += karoo.addConsumer<OnStreamState>(
            OnStreamState.StartStreaming(DataType.Type.SMOOTHED_10S_AVERAGE_SPEED),
        ) { event ->
            val speed = event.state.toSpeedMetersPerSecond()
            val pace = etaSampler.onSpeedSample(speed, activelyRecording)
            store.update { snapshot ->
                snapshot.copy(
                    smoothedSpeedMetersPerSecond = speed,
                    flatSpeed2MinMetersPerSecond = pace.flatSpeed2MinMetersPerSecond,
                    flatSpeed10MinMetersPerSecond = pace.flatSpeed10MinMetersPerSecond,
                )
            }
        }
        consumerIds += karoo.addConsumer<OnStreamState>(
            OnStreamState.StartStreaming(DataType.Type.VERTICAL_SPEED),
        ) { event ->
            val vam = event.state.toVerticalSpeedMetersPerHour()
            etaSampler.onVerticalSpeedMetersPerHour(vam)
            store.update { snapshot ->
                snapshot.copy(verticalSpeedMetersPerHour = vam)
            }
        }
        consumerIds += karoo.addConsumer<OnStreamState>(
            OnStreamState.StartStreaming(DataType.Type.ELEVATION_GRADE),
        ) { event ->
            etaSampler.onGradePercent(event.state.toGradePercent())
        }
        consumerIds += karoo.addConsumer<RideState> { rideState ->
            activelyRecording = rideState is RideState.Recording
            etaSampler.onRideState(rideState)
            val active = rideInterceptsFieldTaps(rideState)
            val paused = rideState is RideState.Paused
            DiagnosticLog.i("RideState ${rideState::class.simpleName} interceptTaps=$active paused=$paused")
            store.update { snapshot ->
                snapshot.copy(rideRecordingActive = active, ridePaused = paused)
            }
        }
        karoo.connect()
        DiagnosticLog.i("KarooSystemService connect requested")
    }

    fun stop() {
        if (!started) return
        DiagnosticLog.i("KarooRideClient stop")
        consumerIds.forEach(karoo::removeConsumer)
        consumerIds.clear()
        karoo.disconnect()
        started = false
    }

    fun launchPin(poi: Poi): Boolean {
        val ok = karoo.dispatch(LaunchPinDrop(poi.toSymbol()))
        DiagnosticLog.i("LaunchPinDrop id=${poi.id} type=${poi.type} ok=$ok")
        return ok
    }
}

private fun Poi.toSymbol(): Symbol.POI {
    return Symbol.POI(
        id = id,
        lat = latitude,
        lng = longitude,
        type = type,
        name = name,
    )
}

private fun Symbol.POI.toPoi(): Poi {
    return Poi(
        id = id,
        name = name,
        latitude = lat,
        longitude = lng,
        type = type,
        distancesAlongRouteMeters = distancesAlongRoute,
    )
}

private fun UserProfile.PreferredUnit.toPreferredUnits(): PreferredUnits {
    return PreferredUnits(
        distance = distance.toUnitSystem(),
        elevation = elevation.toUnitSystem(),
        temperature = temperature.toUnitSystem(),
        weight = weight.toUnitSystem(),
    )
}

private fun UserProfile.PreferredUnit.UnitType.toUnitSystem(): UnitSystem {
    return when (this) {
        UserProfile.PreferredUnit.UnitType.METRIC -> UnitSystem.METRIC
        UserProfile.PreferredUnit.UnitType.IMPERIAL -> UnitSystem.IMPERIAL
    }
}

private data class NavigationProgress(
    val distanceToDestinationMeters: Double?,
    val onRoute: Boolean?,
)

private fun StreamState.toProgress(): NavigationProgress {
    val streaming = this as? StreamState.Streaming ?: return NavigationProgress(null, null)
    val values = streaming.dataPoint.values
    val onRoute = values[DataType.Field.ON_ROUTE]?.let { it > 0.0 }
    return NavigationProgress(
        distanceToDestinationMeters = values[DataType.Field.DISTANCE_TO_DESTINATION],
        onRoute = onRoute,
    )
}

private fun StreamState.toSpeedMetersPerSecond(): Double? {
    val streaming = this as? StreamState.Streaming ?: return null
    return normalizeFlatSpeed(
        streaming.dataPoint.values[DataType.Field.SMOOTHED_10S_AVERAGE_SPEED]
            ?: streaming.dataPoint.values[DataType.Field.SPEED],
    )
}

private fun StreamState.toVerticalSpeedMetersPerHour(): Double? {
    val streaming = this as? StreamState.Streaming ?: return null
    val vam = streaming.dataPoint.values[DataType.Field.VERTICAL_SPEED] ?: return null
    return if (vam.isFinite() && vam >= MIN_USABLE_VAM_METERS_PER_HOUR) vam else null
}

private fun StreamState.toGradePercent(): Double? {
    val streaming = this as? StreamState.Streaming ?: return null
    return streaming.dataPoint.values[DataType.Field.ELEVATION_GRADE]?.takeIf { it.isFinite() }
}
