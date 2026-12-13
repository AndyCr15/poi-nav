package com.andycr15.poinav.extension

import com.andycr15.poinav.ride.rideInterceptsFieldTaps
import io.hammerhead.karooext.models.RideState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FieldCellTapsTest {
    @Test
    fun idleRideDoesNotInterceptTaps() {
        assertFalse(rideInterceptsFieldTaps(RideState.Idle))
    }

    @Test
    fun recordingRideInterceptsTaps() {
        assertTrue(rideInterceptsFieldTaps(RideState.Recording))
    }

    @Test
    fun pausedRideInterceptsTaps() {
        assertTrue(rideInterceptsFieldTaps(RideState.Paused(auto = false)))
        assertTrue(rideInterceptsFieldTaps(RideState.Paused(auto = true)))
    }
}