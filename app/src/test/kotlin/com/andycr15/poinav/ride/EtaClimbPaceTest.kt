package com.andycr15.poinav.ride

import org.junit.Assert.assertEquals
import org.junit.Test

class EtaClimbPaceTest {
    @Test
    fun roadSpeedAtFivePercentConvertsToVamAndBack() {
        val roadMps = 10.0 / 3.6
        val vam = vamFromClimbGroundSpeedMetersPerSecond(roadMps)
        assertEquals(500.0, vam, 0.5)
        val back = climbGroundSpeedMetersPerSecondFromVam(vam)
        assertEquals(roadMps, back, 0.001)
    }

    @Test
    fun parseClimbInputStoresVam() {
        val vam = parseClimbGroundSpeedInput("12", metric = true)
        assertEquals(vamFromClimbGroundSpeedMetersPerSecond(12 / 3.6), vam!!, 0.5)
    }
}