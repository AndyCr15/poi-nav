package com.andycr15.poinav.ride

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EtaSpeedResolverTest {
    @Test
    fun profileAlwaysIncludesUserWhenLearnedExists() {
        val learned = LearnedEtaProfile(
            flatSpeedMetersPerSecond = 6.0, // 21.6 km/h
            flatSampleCount = ETA_LEARNED_MIN_SAMPLE_COUNT,
        )
        val user = EtaUserSettings(flatSpeedMetersPerSecond = 6.67) // 24 km/h
        val profile = resolveProfileFlat(learned, user)

        // 75% learned + 25% user
        val expected = 0.75 * 6.0 + 0.25 * 6.67
        assertEquals(expected, profile.value, 0.001)
        assertEquals(EtaSpeedSource.LEARNED, profile.source)
    }

    @Test
    fun rideFlatBlendPreferredOverRawTenSecondSpeed() {
        val snapshot = RideSnapshot(
            smoothedSpeedMetersPerSecond = 2.0,
            flatSpeed2MinMetersPerSecond = 6.0,
            flatSpeed10MinMetersPerSecond = 6.5,
        )
        val learned = LearnedEtaProfile(
            flatSpeedMetersPerSecond = 6.67,
            flatSampleCount = ETA_LEARNED_MIN_SAMPLE_COUNT,
        )
        val user = EtaUserSettings(flatSpeedMetersPerSecond = 6.67)
        val resolved = resolveEtaSpeeds(snapshot, learned, user)

        assertEquals(EtaSpeedSource.RIDE_FLAT, resolved.flatSource)
        assertTrue(resolved.flatSpeedMetersPerSecond in 5.5..7.5)
    }

    @Test
    fun flatBlendIsCappedAgainstLearnedAnchor() {
        val snapshot = RideSnapshot(
            flatSpeed2MinMetersPerSecond = 12.0,
            flatSpeed10MinMetersPerSecond = 12.0,
        )
        val learned = LearnedEtaProfile(
            flatSpeedMetersPerSecond = 6.0,
            flatSampleCount = ETA_LEARNED_MIN_SAMPLE_COUNT,
        )
        val user = EtaUserSettings(flatSpeedMetersPerSecond = 6.0)
        val resolved = resolveEtaSpeeds(snapshot, learned, user)

        assertEquals(EtaSpeedSource.RIDE_FLAT, resolved.flatSource)
        assertEquals(6.0 * (1.0 + ETA_FLAT_CAP_FRACTION), resolved.flatSpeedMetersPerSecond, 0.001)
    }

    @Test
    fun learnedBeatsUserAloneWhenWindowsMissingButUserStillMixedIn() {
        val snapshot = RideSnapshot()
        val learned = LearnedEtaProfile(
            flatSpeedMetersPerSecond = 4.5,
            flatSampleCount = ETA_LEARNED_MIN_SAMPLE_COUNT,
            moderateClimbVamMetersPerHour = 380.0,
            moderateClimbSampleCount = ETA_LEARNED_MIN_SAMPLE_COUNT,
        )
        val user = EtaUserSettings(flatSpeedMetersPerSecond = 5.0, climbVamMetersPerHour = 450.0)
        val resolved = resolveEtaSpeeds(snapshot, learned, user)

        assertEquals(EtaSpeedSource.LEARNED, resolved.flatSource)
        assertEquals(0.75 * 4.5 + 0.25 * 5.0, resolved.flatSpeedMetersPerSecond, 0.001)
        assertEquals(EtaSpeedSource.LEARNED, resolved.moderateClimbSource)
    }

    @Test
    fun userBeatsDefaultWhenLearnedNotConfident() {
        val snapshot = RideSnapshot()
        val learned = LearnedEtaProfile(flatSampleCount = 5)
        val user = EtaUserSettings(flatSpeedMetersPerSecond = 5.5, climbVamMetersPerHour = 420.0)
        val resolved = resolveEtaSpeeds(snapshot, learned, user)

        assertEquals(EtaSpeedSource.USER_SETTING, resolved.flatSource)
        assertEquals(5.5, resolved.flatSpeedMetersPerSecond, 0.001)
        assertEquals(EtaSpeedSource.USER_SETTING, resolved.moderateClimbSource)
    }

    @Test
    fun defaultsWhenNothingElseAvailable() {
        val resolved = resolveEtaSpeeds(RideSnapshot(), LearnedEtaProfile(), EtaUserSettings())

        assertEquals(EtaSpeedSource.DEFAULT, resolved.flatSource)
        assertEquals(DEFAULT_FLAT_SPEED_METERS_PER_SECOND, resolved.flatSpeedMetersPerSecond, 0.001)
        assertEquals(EtaSpeedSource.DEFAULT, resolved.moderateClimbSource)
        assertEquals(DEFAULT_CLIMB_VAM_METERS_PER_HOUR, resolved.moderateClimbVamMetersPerHour, 0.001)
        assertTrue(resolved.steepClimbVamMetersPerHour < resolved.moderateClimbVamMetersPerHour)
    }

    @Test
    fun liveTenSecondSpeedDoesNotDriveFlatAlone() {
        val snapshot = RideSnapshot(smoothedSpeedMetersPerSecond = 3.0)
        val user = EtaUserSettings(flatSpeedMetersPerSecond = 6.67)
        val resolved = resolveEtaSpeeds(snapshot, LearnedEtaProfile(), user)

        assertEquals(EtaSpeedSource.USER_SETTING, resolved.flatSource)
        assertEquals(6.67, resolved.flatSpeedMetersPerSecond, 0.001)
    }
}