package com.andycr15.poinav.ride

/** Minimum ground speed to count a sample (about 2 km/h). */
const val ETA_SAMPLE_MIN_SPEED_METERS_PER_SECOND = 0.555

/** Flat terrain for learning and ride flat windows: |grade| ≤ this percent. */
const val ETA_FLAT_GRADE_MAX_PERCENT = 2.0

/** Moderate climb: 3% inclusive through 8% inclusive. */
const val ETA_CLIMB_MODERATE_MIN_PERCENT = 3.0
const val ETA_CLIMB_MODERATE_MAX_PERCENT = 8.0

/** VAM fallback when grade stream is missing (m/h). */
const val ETA_FLAT_VAM_MAX_METERS_PER_HOUR = 120.0
const val ETA_CLIMB_MODERATE_VAM_MIN_METERS_PER_HOUR = 300.0
const val ETA_CLIMB_STEEP_VAM_MIN_METERS_PER_HOUR = 600.0

enum class EtaSampleBucket {
    FLAT,
    CLIMB_MODERATE,
    CLIMB_STEEP,
}

/**
 * Classifies a sample for learning. Descents steeper than −[ETA_FLAT_GRADE_MAX_PERCENT]%
 * and the 2–3% gap return null (not flat, not climb).
 */
fun classifyEtaSample(gradePercent: Double?, verticalSpeedMetersPerHour: Double?): EtaSampleBucket? {
    if (gradePercent != null && gradePercent.isFinite()) {
        return when {
            gradePercent in -ETA_FLAT_GRADE_MAX_PERCENT..ETA_FLAT_GRADE_MAX_PERCENT -> EtaSampleBucket.FLAT
            gradePercent in ETA_CLIMB_MODERATE_MIN_PERCENT..ETA_CLIMB_MODERATE_MAX_PERCENT ->
                EtaSampleBucket.CLIMB_MODERATE
            gradePercent > ETA_CLIMB_MODERATE_MAX_PERCENT -> EtaSampleBucket.CLIMB_STEEP
            else -> null
        }
    }
    val vam = verticalSpeedMetersPerHour?.takeIf { it.isFinite() } ?: return null
    return when {
        vam < ETA_FLAT_VAM_MAX_METERS_PER_HOUR -> EtaSampleBucket.FLAT
        vam >= ETA_CLIMB_STEEP_VAM_MIN_METERS_PER_HOUR -> EtaSampleBucket.CLIMB_STEEP
        vam >= ETA_CLIMB_MODERATE_VAM_MIN_METERS_PER_HOUR -> EtaSampleBucket.CLIMB_MODERATE
        else -> null
    }
}

/** Vertical m/h from road speed and grade % (positive climb). */
fun vamFromSpeedAndGrade(speedMetersPerSecond: Double, gradePercent: Double): Double? {
    if (gradePercent <= 0.0 || speedMetersPerSecond <= 0.0) return null
    return speedMetersPerSecond * (gradePercent / 100.0) * 3_600.0
}