package com.andycr15.poinav.ride

const val ETA_FLAT_WINDOW_2_MIN_MS = 2 * 60_000L
const val ETA_FLAT_WINDOW_10_MIN_MS = 10 * 60_000L

/** Minimum samples before 2-minute flat window average is usable (~60s of ~1Hz updates). */
const val ETA_FLAT_2MIN_MIN_SAMPLES = 60

/** Minimum samples before 10-minute flat window average is usable (~180s of ~1Hz updates). */
const val ETA_FLAT_10MIN_MIN_SAMPLES = 180

/** @deprecated Use [ETA_FLAT_2MIN_MIN_SAMPLES] or [ETA_FLAT_10MIN_MIN_SAMPLES]. */
const val ETA_FLAT_WINDOW_MIN_SAMPLES = 15

/**
 * Rolling average of flat-terrain speeds over [windowMs].
 * Caller only adds samples that are already flat-gated and moving.
 */
class FlatSpeedWindow(
    private val windowMs: Long,
    private val minSamples: Int = ETA_FLAT_2MIN_MIN_SAMPLES,
) {
    private val samples = ArrayDeque<Pair<Long, Double>>()

    fun clear() {
        samples.clear()
    }

    fun add(nowMillis: Long, speedMetersPerSecond: Double) {
        samples.addLast(nowMillis to speedMetersPerSecond)
        trim(nowMillis)
    }

    fun averageMetersPerSecond(nowMillis: Long): Double? {
        trim(nowMillis)
        if (samples.size < minSamples) return null
        var sum = 0.0
        for (sample in samples) sum += sample.second
        return sum / samples.size
    }

    fun sampleCount(nowMillis: Long): Int {
        trim(nowMillis)
        return samples.size
    }

    private fun trim(nowMillis: Long) {
        val cutoff = nowMillis - windowMs
        while (samples.isNotEmpty() && samples.first().first < cutoff) {
            samples.removeFirst()
        }
    }
}