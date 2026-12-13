package com.andycr15.poinav.ride

import io.hammerhead.karooext.models.RideState

/** True while Karoo has a ride in progress (recording or paused). */
fun rideInterceptsFieldTaps(rideState: RideState): Boolean {
    return when (rideState) {
        RideState.Idle -> false
        RideState.Recording -> true
        is RideState.Paused -> true
    }
}