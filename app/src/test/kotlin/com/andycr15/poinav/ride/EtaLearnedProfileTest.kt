package com.andycr15.poinav.ride

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EtaLearnedProfileTest {
    @Test
    fun mergeUpdatesFlatWhenSessionHasEnoughSamples() {
        val session = EtaSessionStats()
        repeat(12) {
            session.record(EtaSampleBucket.FLAT, 4.0, null, gradePercent = 0.0)
        }
        val merged = mergeSessionIntoLearned(LearnedEtaProfile(), session, nowMillis = 1_000L)

        assertEquals(4.0, merged.flatSpeedMetersPerSecond!!, 0.01)
        assertEquals(12, merged.flatSampleCount)
        assertEquals(1, merged.ridesContributed)
        assertEquals(1_000L, merged.lastUpdatedAtMillis)
    }

    @Test
    fun climbFromGradeWithoutVamStillRecords() {
        val session = EtaSessionStats()
        repeat(12) {
            // 10 km/h on 5% → 500 m/h VAM
            session.record(
                bucket = EtaSampleBucket.CLIMB_MODERATE,
                speedMetersPerSecond = 10.0 / 3.6,
                vamMetersPerHour = null,
                gradePercent = 5.0,
            )
        }
        val merged = mergeSessionIntoLearned(LearnedEtaProfile(), session)

        assertEquals(12, merged.moderateClimbSampleCount)
        assertEquals(500.0, merged.moderateClimbVamMetersPerHour!!, 1.0)
    }

    @Test
    fun steepClimbMergesSeparately() {
        val session = EtaSessionStats()
        repeat(12) {
            session.record(
                bucket = EtaSampleBucket.CLIMB_STEEP,
                speedMetersPerSecond = 8.0 / 3.6,
                vamMetersPerHour = null,
                gradePercent = 10.0,
            )
        }
        val merged = mergeSessionIntoLearned(LearnedEtaProfile(), session)

        assertEquals(12, merged.steepClimbSampleCount)
        assertTrue(merged.steepClimbVamMetersPerHour!! > 0.0)
        assertEquals(0, merged.moderateClimbSampleCount)
    }

    @Test
    fun mergeKeepsProfileWhenSessionTooSmall() {
        val session = EtaSessionStats()
        repeat(5) {
            session.record(EtaSampleBucket.FLAT, 4.0, null, gradePercent = 0.0)
        }
        val current = LearnedEtaProfile(flatSpeedMetersPerSecond = 3.0, flatSampleCount = 40)
        val merged = mergeSessionIntoLearned(current, session)

        assertEquals(current, merged)
    }
}