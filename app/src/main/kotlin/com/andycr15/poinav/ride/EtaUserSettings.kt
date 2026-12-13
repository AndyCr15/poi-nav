package com.andycr15.poinav.ride

import android.content.Context

data class EtaUserSettings(
    val flatSpeedMetersPerSecond: Double? = null,
    val climbVamMetersPerHour: Double? = null,
)

object EtaUserSettingsStore {
    private const val PREFS_NAME = "next_poi_eta"
    private const val KEY_USER_FLAT_MPS = "user_flat_speed_mps"
    private const val KEY_USER_CLIMB_VAM = "user_climb_vam_mph"

    fun load(context: Context): EtaUserSettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val flat = prefs.getFloat(KEY_USER_FLAT_MPS, Float.NaN).toDouble()
        val climb = prefs.getFloat(KEY_USER_CLIMB_VAM, Float.NaN).toDouble()
        return EtaUserSettings(
            flatSpeedMetersPerSecond = flat.takeIf { it.isFinite() && it > 0 },
            climbVamMetersPerHour = climb.takeIf { it.isFinite() && it > 0 },
        )
    }

    fun saveFlatSpeed(context: Context, metersPerSecond: Double?) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_USER_FLAT_MPS, metersPerSecond?.toFloat() ?: Float.NaN)
            .apply()
    }

    fun saveClimbVam(context: Context, metersPerHour: Double?) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_USER_CLIMB_VAM, metersPerHour?.toFloat() ?: Float.NaN)
            .apply()
    }
}

/** Display helpers: Karoo stores speed streams in m/s; users edit in km/h or mph. */
fun flatSpeedDisplayValue(metersPerSecond: Double?, metric: Boolean): String {
    val mps = metersPerSecond ?: return ""
    return if (metric) {
        String.format(java.util.Locale.US, "%.1f", mps * 3.6)
    } else {
        String.format(java.util.Locale.US, "%.1f", mps * 2.236936)
    }
}

fun parseFlatSpeedInput(text: String, metric: Boolean): Double? {
    val value = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
    if (value <= 0) return null
    return if (metric) value / 3.6 else value / 2.236936
}

/**
 * Users enter road speed on a typical hill; ETA still uses vertical ascent rate (VAM) internally.
 * At grade g%, VAM (m/h) ≈ road speed (m/s) × (g/100) × 3600.
 */
const val ETA_USER_CLIMB_GRADE_PERCENT = 5.0

fun vamFromClimbGroundSpeedMetersPerSecond(
    metersPerSecond: Double,
    gradePercent: Double = ETA_USER_CLIMB_GRADE_PERCENT,
): Double {
    return metersPerSecond * (gradePercent / 100.0) * 3_600.0
}

fun climbGroundSpeedMetersPerSecondFromVam(
    vamMetersPerHour: Double,
    gradePercent: Double = ETA_USER_CLIMB_GRADE_PERCENT,
): Double {
    val gradeFraction = gradePercent / 100.0
    if (gradeFraction <= 0.0) return 0.0
    return vamMetersPerHour / (gradeFraction * 3_600.0)
}

/** Show stored VAM as road speed at [ETA_USER_CLIMB_GRADE_PERCENT]% grade. */
fun climbGroundSpeedDisplayFromVam(
    vamMetersPerHour: Double?,
    metric: Boolean,
    gradePercent: Double = ETA_USER_CLIMB_GRADE_PERCENT,
): String {
    val vam = vamMetersPerHour ?: return ""
    val roadMps = climbGroundSpeedMetersPerSecondFromVam(vam, gradePercent)
    return flatSpeedDisplayValue(roadMps, metric)
}

/** Parse user road-speed input on a typical grade; returns VAM for storage. */
fun parseClimbGroundSpeedInput(
    text: String,
    metric: Boolean,
    gradePercent: Double = ETA_USER_CLIMB_GRADE_PERCENT,
): Double? {
    val roadMps = parseFlatSpeedInput(text, metric) ?: return null
    return vamFromClimbGroundSpeedMetersPerSecond(roadMps, gradePercent)
}

fun learnedClimbSummary(vamMetersPerHour: Double?, metric: Boolean): String {
    val speed = climbGroundSpeedDisplayFromVam(vamMetersPerHour, metric)
    if (speed.isEmpty()) return ""
    val unit = if (metric) "km/h" else "mph"
    return "$speed $unit @ ~${ETA_USER_CLIMB_GRADE_PERCENT.toInt()}%"
}