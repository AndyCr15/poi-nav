package com.andycr15.poinav.ride

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EtaSampleBucketTest {
    @Test
    fun gradeClassifiesFlatModerateAndSteep() {
        assertEquals(EtaSampleBucket.FLAT, classifyEtaSample(1.0, null))
        assertEquals(EtaSampleBucket.FLAT, classifyEtaSample(-1.5, null))
        assertEquals(EtaSampleBucket.CLIMB_MODERATE, classifyEtaSample(5.0, null))
        assertEquals(EtaSampleBucket.CLIMB_STEEP, classifyEtaSample(10.0, null))
        assertNull(classifyEtaSample(-3.0, null))
        assertNull(classifyEtaSample(2.5, null))
    }

    @Test
    fun vamFallbackWhenGradeMissing() {
        assertEquals(EtaSampleBucket.FLAT, classifyEtaSample(null, 50.0))
        assertEquals(EtaSampleBucket.CLIMB_MODERATE, classifyEtaSample(null, 400.0))
        assertEquals(EtaSampleBucket.CLIMB_STEEP, classifyEtaSample(null, 700.0))
        assertNull(classifyEtaSample(null, 200.0))
    }
}