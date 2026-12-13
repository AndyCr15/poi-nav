package com.andycr15.poinav.ride

/** Period while paused at lights etc. to flip between remaining and arrival without a tap. */
const val PAUSED_ETA_ALTERNATE_MS = 2_000L

fun flipNextPoiEtaDisplayMode(mode: NextPoiEtaDisplayMode): NextPoiEtaDisplayMode {
    return when (mode) {
        NextPoiEtaDisplayMode.TIME_REMAINING -> NextPoiEtaDisplayMode.ARRIVAL_CLOCK
        NextPoiEtaDisplayMode.ARRIVAL_CLOCK -> NextPoiEtaDisplayMode.TIME_REMAINING
    }
}

fun effectiveNextPoiEtaDisplayMode(
    preferred: NextPoiEtaDisplayMode,
    ridePaused: Boolean,
    pausedAlternateMode: NextPoiEtaDisplayMode?,
): NextPoiEtaDisplayMode {
    return if (ridePaused && pausedAlternateMode != null) pausedAlternateMode else preferred
}