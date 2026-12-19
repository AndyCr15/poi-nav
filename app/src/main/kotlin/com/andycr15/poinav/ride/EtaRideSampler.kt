package com.andycr15.poinav.ride

import android.content.Context
import io.hammerhead.karooext.models.RideState

data class EtaSamplerPace(
    val flatSpeed2MinMetersPerSecond: Double? = null,
    val flatSpeed10MinMetersPerSecond: Double? = null,
)

/**
 * Collects per-ride bucket averages while recording (survives pause) and commits on [RideState.Idle].
 * Also maintains flat-only 2- and 10-minute rolling windows for ETA blending.
 */
class EtaRideSampler(context: Context) {
    private val appContext = context.applicationContext
    private var session = EtaSessionStats()
    private var latestGradePercent: Double? = null
    private var latestVamMetersPerHour: Double? = null
    private var previousRideState: RideState? = null
    private val flat2Min = FlatSpeedWindow(ETA_FLAT_WINDOW_2_MIN_MS, ETA_FLAT_2MIN_MIN_SAMPLES)
    private val flat10Min = FlatSpeedWindow(ETA_FLAT_WINDOW_10_MIN_MS, ETA_FLAT_10MIN_MIN_SAMPLES)

    fun onRideState(rideState: RideState) {
        when (rideState) {
            is RideState.Recording -> {
                // New activity only: Idle → Recording. Pause → Recording keeps samples.
                if (previousRideState is RideState.Idle || previousRideState == null) {
                    session = EtaSessionStats()
                    flat2Min.clear()
                    flat10Min.clear()
                    latestGradePercent = null
                    latestVamMetersPerHour = null
                }
            }
            is RideState.Idle -> commitSession()
            is RideState.Paused -> { /* keep session; ignore samples while paused */ }
        }
        previousRideState = rideState
    }

    fun onGradePercent(grade: Double?) {
        latestGradePercent = grade?.takeIf { it.isFinite() }
    }

    fun onVerticalSpeedMetersPerHour(vam: Double?) {
        latestVamMetersPerHour = vam?.takeIf { it.isFinite() }
    }

    fun onSpeedSample(
        speedMetersPerSecond: Double?,
        recording: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
    ): EtaSamplerPace {
        if (!recording) {
            return currentPace(nowMillis)
        }
        val speed = normalizeFlatSpeed(speedMetersPerSecond) ?: return currentPace(nowMillis)
        if (speed < ETA_SAMPLE_MIN_SPEED_METERS_PER_SECOND) {
            return currentPace(nowMillis)
        }
        val bucket = classifyEtaSample(latestGradePercent, latestVamMetersPerHour)
        if (bucket != null) {
            session.record(bucket, speed, latestVamMetersPerHour, latestGradePercent)
        }
        if (bucket == EtaSampleBucket.FLAT) {
            flat2Min.add(nowMillis, speed)
            flat10Min.add(nowMillis, speed)
        }
        return currentPace(nowMillis)
    }

    fun currentPace(nowMillis: Long = System.currentTimeMillis()): EtaSamplerPace {
        return EtaSamplerPace(
            flatSpeed2MinMetersPerSecond = flat2Min.averageMetersPerSecond(nowMillis),
            flatSpeed10MinMetersPerSecond = flat10Min.averageMetersPerSecond(nowMillis),
        )
    }

    private fun commitSession() {
        if (!session.hadSamples()) return
        val previous = EtaLearnedProfileStore.load(appContext)
        val merged = mergeSessionIntoLearned(previous, session)
        session = EtaSessionStats()
        flat2Min.clear()
        flat10Min.clear()
        if (merged == previous) return
        EtaLearnedProfileStore.save(appContext, merged)
        val flatLabel = merged.flatSpeedMetersPerSecond?.let {
            String.format(java.util.Locale.US, "%.2f m/s", it)
        }
        val modLabel = merged.moderateClimbVamMetersPerHour?.let {
            String.format(java.util.Locale.US, "%.0f m/h", it)
        }
        val steepLabel = merged.steepClimbVamMetersPerHour?.let {
            String.format(java.util.Locale.US, "%.0f m/h", it)
        }
        DiagnosticLog.i(
            "ETA profile updated rides=${merged.ridesContributed} flat=$flatLabel n=${merged.flatSampleCount} " +
                "modClimb=$modLabel n=${merged.moderateClimbSampleCount} " +
                "steepClimb=$steepLabel n=${merged.steepClimbSampleCount}",
        )
    }
}