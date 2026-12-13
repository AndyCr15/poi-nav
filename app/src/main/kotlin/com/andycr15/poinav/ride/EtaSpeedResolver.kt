package com.andycr15.poinav.ride

/** Blend weights when both flat windows are warm. */
const val ETA_FLAT_BLEND_2_MIN = 0.35
const val ETA_FLAT_BLEND_10_MIN = 0.35
const val ETA_FLAT_BLEND_PROFILE = 0.30

/** When both learned and user flat exist, weight of the user setting inside the profile mix. */
const val ETA_FLAT_PROFILE_USER_SHARE = 0.25

/** How far ride-flat blend may diverge from the cap anchor. */
const val ETA_FLAT_CAP_FRACTION = 0.20

/** Steep climb fallback relative to moderate when steep is unknown. */
const val ETA_STEEP_FROM_MODERATE_FACTOR = 0.75

/**
 * Chooses flat and climb pacing for ETA.
 *
 * Flat: blend this-ride 2- and 10-minute flat-only averages with a profile mix.
 * Profile always includes the user setting when set (small share alongside learned).
 * Result is clamped to ±[ETA_FLAT_CAP_FRACTION] of the cap anchor (learned → user → default).
 *
 * Climb: learned / user / default VAM per band — not live VAM extrapolated to the whole climb.
 */
fun resolveEtaSpeeds(
    snapshot: RideSnapshot,
    learned: LearnedEtaProfile,
    user: EtaUserSettings,
): ResolvedEtaSpeeds {
    val flat = resolveFlatSpeed(snapshot, learned, user)
    val moderate = resolveClimbVam(
        learnedValue = learned.moderateClimbVamMetersPerHour,
        learnedConfident = learned.moderateClimbConfident(),
        userValue = user.climbVamMetersPerHour,
        defaultValue = DEFAULT_CLIMB_VAM_METERS_PER_HOUR,
    )
    val steepDefault = moderate.value * ETA_STEEP_FROM_MODERATE_FACTOR
    val steep = resolveClimbVam(
        learnedValue = learned.steepClimbVamMetersPerHour,
        learnedConfident = learned.steepClimbConfident(),
        userValue = user.climbVamMetersPerHour?.let { it * ETA_STEEP_FROM_MODERATE_FACTOR },
        defaultValue = steepDefault,
    )
    return ResolvedEtaSpeeds(
        flatSpeedMetersPerSecond = flat.value,
        moderateClimbVamMetersPerHour = moderate.value,
        steepClimbVamMetersPerHour = steep.value,
        flatSource = flat.source,
        moderateClimbSource = moderate.source,
        steepClimbSource = steep.source,
    )
}

data class ResolvedFlatProfile(
    val value: Double,
    val source: EtaSpeedSource,
)

private data class ResolvedDimension(val value: Double, val source: EtaSpeedSource)

private fun resolveFlatSpeed(
    snapshot: RideSnapshot,
    learned: LearnedEtaProfile,
    user: EtaUserSettings,
): ResolvedDimension {
    val profile = resolveProfileFlat(learned, user)
    val capAnchor = resolveCapAnchorFlat(learned, user)
    val twoMin = snapshot.flatSpeed2MinMetersPerSecond?.takeIf { it >= MIN_USABLE_FLAT_SPEED_METERS_PER_SECOND }
    val tenMin = snapshot.flatSpeed10MinMetersPerSecond?.takeIf { it >= MIN_USABLE_FLAT_SPEED_METERS_PER_SECOND }

    val blended = when {
        twoMin != null && tenMin != null ->
            ETA_FLAT_BLEND_2_MIN * twoMin +
                ETA_FLAT_BLEND_10_MIN * tenMin +
                ETA_FLAT_BLEND_PROFILE * profile.value
        twoMin != null -> 0.55 * twoMin + 0.45 * profile.value
        tenMin != null -> 0.55 * tenMin + 0.45 * profile.value
        else -> null
    }

    if (blended == null) {
        return ResolvedDimension(profile.value, profile.source)
    }

    val minAllowed = capAnchor * (1.0 - ETA_FLAT_CAP_FRACTION)
    val maxAllowed = capAnchor * (1.0 + ETA_FLAT_CAP_FRACTION)
    val capped = blended.coerceIn(minAllowed, maxAllowed)
    return ResolvedDimension(capped, EtaSpeedSource.RIDE_FLAT)
}

/**
 * Profile flat always folds in the user setting when present (even after learning is confident).
 */
fun resolveProfileFlat(
    learned: LearnedEtaProfile,
    user: EtaUserSettings,
): ResolvedFlatProfile {
    val learnedFlat = learned.flatSpeedMetersPerSecond?.takeIf { learned.flatConfident() }
    val userFlat = user.flatSpeedMetersPerSecond
    return when {
        learnedFlat != null && userFlat != null -> ResolvedFlatProfile(
            value = (1.0 - ETA_FLAT_PROFILE_USER_SHARE) * learnedFlat +
                ETA_FLAT_PROFILE_USER_SHARE * userFlat,
            source = EtaSpeedSource.LEARNED,
        )
        learnedFlat != null -> ResolvedFlatProfile(learnedFlat, EtaSpeedSource.LEARNED)
        userFlat != null -> ResolvedFlatProfile(userFlat, EtaSpeedSource.USER_SETTING)
        else -> ResolvedFlatProfile(DEFAULT_FLAT_SPEED_METERS_PER_SECOND, EtaSpeedSource.DEFAULT)
    }
}

private fun resolveCapAnchorFlat(
    learned: LearnedEtaProfile,
    user: EtaUserSettings,
): Double {
    learned.flatSpeedMetersPerSecond?.takeIf { learned.flatConfident() }?.let { return it }
    user.flatSpeedMetersPerSecond?.let { return it }
    return DEFAULT_FLAT_SPEED_METERS_PER_SECOND
}

private fun resolveClimbVam(
    learnedValue: Double?,
    learnedConfident: Boolean,
    userValue: Double?,
    defaultValue: Double,
): ResolvedDimension {
    if (learnedConfident && learnedValue != null) {
        return ResolvedDimension(learnedValue, EtaSpeedSource.LEARNED)
    }
    if (userValue != null) {
        return ResolvedDimension(userValue, EtaSpeedSource.USER_SETTING)
    }
    return ResolvedDimension(defaultValue, EtaSpeedSource.DEFAULT)
}