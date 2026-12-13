package com.andycr15.poinav.ride

enum class EtaSpeedSource {
    /** Blended this-ride flat windows (2 / 10 min), optionally capped to the anchor. */
    RIDE_FLAT,
    LEARNED,
    USER_SETTING,
    DEFAULT,
}

data class ResolvedEtaSpeeds(
    val flatSpeedMetersPerSecond: Double,
    val moderateClimbVamMetersPerHour: Double,
    val steepClimbVamMetersPerHour: Double,
    val flatSource: EtaSpeedSource,
    val moderateClimbSource: EtaSpeedSource,
    val steepClimbSource: EtaSpeedSource,
) {
    /** Prefer moderate for single-VAM call sites / diagnostics. */
    val verticalSpeedMetersPerHour: Double get() = moderateClimbVamMetersPerHour
    val climbSource: EtaSpeedSource get() = moderateClimbSource
}