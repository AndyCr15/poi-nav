package com.andycr15.poinav.extension

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FittedDistanceSizeTest {
    @Test
    fun longerDistancesUseASmallerSize() {
        val base = 40f
        val short = fittedDistanceSizeSp(base, "9.5")
        val medium = fittedDistanceSizeSp(base, "35.99")
        val long = fittedDistanceSizeSp(base, "1234.5")

        assertTrue(medium < short)
        assertTrue(long < medium)
        assertEquals(12f, fittedDistanceSizeSp(10f, "35.99"), 0.001f)
    }
}
