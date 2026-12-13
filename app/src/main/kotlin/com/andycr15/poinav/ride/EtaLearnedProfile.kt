package com.andycr15.poinav.ride

import android.content.Context

/** Total samples required before learned values are used for ETA. */
const val ETA_LEARNED_MIN_SAMPLE_COUNT = 30

private const val PREFS_NAME = "eta_learned_profile"
private const val KEY_FLAT_SPEED = "flat_speed_mps"
private const val KEY_FLAT_SAMPLES = "flat_sample_count"
private const val KEY_CLIMB_VAM = "climb_vam_mph" // legacy → moderate
private const val KEY_CLIMB_SAMPLES = "climb_sample_count" // legacy → moderate
private const val KEY_MODERATE_VAM = "moderate_climb_vam_mph"
private const val KEY_MODERATE_SAMPLES = "moderate_climb_sample_count"
private const val KEY_STEEP_VAM = "steep_climb_vam_mph"
private const val KEY_STEEP_SAMPLES = "steep_climb_sample_count"
private const val KEY_RIDES = "rides_contributed"
private const val KEY_UPDATED_AT = "updated_at_millis"

/** Session needs at least this many bucket samples to contribute to the profile. */
const val ETA_SESSION_MIN_BUCKET_SAMPLES = 10

/** Weight of the latest ride session when merging into the running profile. */
const val ETA_LEARNED_SESSION_ALPHA = 0.35

data class LearnedEtaProfile(
    val flatSpeedMetersPerSecond: Double? = null,
    val flatSampleCount: Int = 0,
    val moderateClimbVamMetersPerHour: Double? = null,
    val moderateClimbSampleCount: Int = 0,
    val steepClimbVamMetersPerHour: Double? = null,
    val steepClimbSampleCount: Int = 0,
    val ridesContributed: Int = 0,
    val lastUpdatedAtMillis: Long = 0L,
) {
    fun flatConfident(): Boolean =
        flatSampleCount >= ETA_LEARNED_MIN_SAMPLE_COUNT && flatSpeedMetersPerSecond != null

    fun moderateClimbConfident(): Boolean =
        moderateClimbSampleCount >= ETA_LEARNED_MIN_SAMPLE_COUNT && moderateClimbVamMetersPerHour != null

    fun steepClimbConfident(): Boolean =
        steepClimbSampleCount >= ETA_LEARNED_MIN_SAMPLE_COUNT && steepClimbVamMetersPerHour != null

    /** Back-compat alias used by older call sites / diagnostics. */
    val climbVamMetersPerHour: Double? get() = moderateClimbVamMetersPerHour
    val climbSampleCount: Int get() = moderateClimbSampleCount
    fun climbConfident(): Boolean = moderateClimbConfident()
}

class EtaSessionStats {
    var flatSpeedSum: Double = 0.0
        private set
    var flatSampleCount: Int = 0
        private set
    var moderateClimbVamSum: Double = 0.0
        private set
    var moderateClimbSampleCount: Int = 0
        private set
    var steepClimbVamSum: Double = 0.0
        private set
    var steepClimbSampleCount: Int = 0
        private set

    fun record(
        bucket: EtaSampleBucket,
        speedMetersPerSecond: Double,
        vamMetersPerHour: Double?,
        gradePercent: Double?,
    ) {
        when (bucket) {
            EtaSampleBucket.FLAT -> {
                flatSpeedSum += speedMetersPerSecond
                flatSampleCount++
            }
            EtaSampleBucket.CLIMB_MODERATE -> {
                val vam = resolveClimbVam(vamMetersPerHour, speedMetersPerSecond, gradePercent) ?: return
                moderateClimbVamSum += vam
                moderateClimbSampleCount++
            }
            EtaSampleBucket.CLIMB_STEEP -> {
                val vam = resolveClimbVam(vamMetersPerHour, speedMetersPerSecond, gradePercent) ?: return
                steepClimbVamSum += vam
                steepClimbSampleCount++
            }
        }
    }

    fun hadSamples(): Boolean =
        flatSampleCount > 0 || moderateClimbSampleCount > 0 || steepClimbSampleCount > 0
}

private fun resolveClimbVam(
    vamMetersPerHour: Double?,
    speedMetersPerSecond: Double,
    gradePercent: Double?,
): Double? {
    vamMetersPerHour?.takeIf { it >= MIN_USABLE_VAM_METERS_PER_HOUR }?.let { return it }
    val grade = gradePercent?.takeIf { it > 0.0 } ?: return null
    return vamFromSpeedAndGrade(speedMetersPerSecond, grade)
        ?.takeIf { it >= MIN_USABLE_VAM_METERS_PER_HOUR }
}

fun mergeSessionIntoLearned(
    current: LearnedEtaProfile,
    session: EtaSessionStats,
    alpha: Double = ETA_LEARNED_SESSION_ALPHA,
    nowMillis: Long = System.currentTimeMillis(),
): LearnedEtaProfile {
    if (!session.hadSamples()) return current
    var next = current
    if (session.flatSampleCount >= ETA_SESSION_MIN_BUCKET_SAMPLES) {
        val sessionAvg = session.flatSpeedSum / session.flatSampleCount
        next = next.copy(
            flatSpeedMetersPerSecond = ema(current.flatSpeedMetersPerSecond, sessionAvg, alpha),
            flatSampleCount = current.flatSampleCount + session.flatSampleCount,
        )
    }
    if (session.moderateClimbSampleCount >= ETA_SESSION_MIN_BUCKET_SAMPLES) {
        val sessionAvg = session.moderateClimbVamSum / session.moderateClimbSampleCount
        next = next.copy(
            moderateClimbVamMetersPerHour = ema(current.moderateClimbVamMetersPerHour, sessionAvg, alpha),
            moderateClimbSampleCount = current.moderateClimbSampleCount + session.moderateClimbSampleCount,
        )
    }
    if (session.steepClimbSampleCount >= ETA_SESSION_MIN_BUCKET_SAMPLES) {
        val sessionAvg = session.steepClimbVamSum / session.steepClimbSampleCount
        next = next.copy(
            steepClimbVamMetersPerHour = ema(current.steepClimbVamMetersPerHour, sessionAvg, alpha),
            steepClimbSampleCount = current.steepClimbSampleCount + session.steepClimbSampleCount,
        )
    }
    if (next == current) return current
    return next.copy(
        ridesContributed = current.ridesContributed + 1,
        lastUpdatedAtMillis = nowMillis,
    )
}

private fun ema(previous: Double?, sessionAverage: Double, alpha: Double): Double {
    if (previous == null || !previous.isFinite()) return sessionAverage
    return alpha * sessionAverage + (1.0 - alpha) * previous
}

object EtaLearnedProfileStore {
    fun load(context: Context): LearnedEtaProfile {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val flat = prefs.getFloat(KEY_FLAT_SPEED, Float.NaN).toDouble()
        val moderate = prefs.getFloat(KEY_MODERATE_VAM, Float.NaN).let { stored ->
            if (stored.isFinite()) stored.toDouble()
            else prefs.getFloat(KEY_CLIMB_VAM, Float.NaN).toDouble()
        }
        val moderateSamples = prefs.getInt(KEY_MODERATE_SAMPLES, -1).let { stored ->
            if (stored >= 0) stored else prefs.getInt(KEY_CLIMB_SAMPLES, 0)
        }
        val steep = prefs.getFloat(KEY_STEEP_VAM, Float.NaN).toDouble()
        return LearnedEtaProfile(
            flatSpeedMetersPerSecond = flat.takeIf { it.isFinite() },
            flatSampleCount = prefs.getInt(KEY_FLAT_SAMPLES, 0),
            moderateClimbVamMetersPerHour = moderate.takeIf { it.isFinite() },
            moderateClimbSampleCount = moderateSamples,
            steepClimbVamMetersPerHour = steep.takeIf { it.isFinite() },
            steepClimbSampleCount = prefs.getInt(KEY_STEEP_SAMPLES, 0),
            ridesContributed = prefs.getInt(KEY_RIDES, 0),
            lastUpdatedAtMillis = prefs.getLong(KEY_UPDATED_AT, 0L),
        )
    }

    fun save(context: Context, profile: LearnedEtaProfile) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_FLAT_SPEED, profile.flatSpeedMetersPerSecond?.toFloat() ?: Float.NaN)
            .putInt(KEY_FLAT_SAMPLES, profile.flatSampleCount)
            .putFloat(KEY_MODERATE_VAM, profile.moderateClimbVamMetersPerHour?.toFloat() ?: Float.NaN)
            .putInt(KEY_MODERATE_SAMPLES, profile.moderateClimbSampleCount)
            .putFloat(KEY_STEEP_VAM, profile.steepClimbVamMetersPerHour?.toFloat() ?: Float.NaN)
            .putInt(KEY_STEEP_SAMPLES, profile.steepClimbSampleCount)
            // Keep legacy keys in sync so older builds still see moderate climb.
            .putFloat(KEY_CLIMB_VAM, profile.moderateClimbVamMetersPerHour?.toFloat() ?: Float.NaN)
            .putInt(KEY_CLIMB_SAMPLES, profile.moderateClimbSampleCount)
            .putInt(KEY_RIDES, profile.ridesContributed)
            .putLong(KEY_UPDATED_AT, profile.lastUpdatedAtMillis)
            .apply()
    }
}