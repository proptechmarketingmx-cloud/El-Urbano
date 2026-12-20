package com.elurbano.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildConfigTest {

    @Test
    fun buildConfigInjectsEnvironmentAndGeospatialDefaults() {
        assertTrue(BuildConfig.API_BASE_URL.startsWith("https://"))
        assertTrue(BuildConfig.API_TIMEOUT_MS > 0L)
        assertEquals(60, BuildConfig.MAX_BUS_SPEED_KMH)
        assertEquals(70, BuildConfig.ANOMALY_SPEED_KMH)
        assertEquals(6, BuildConfig.STATIC_SPEED_THRESHOLD_KMH)
        assertEquals(15, BuildConfig.STATIC_WINDOW_MINUTES)
        assertEquals("v1", BuildConfig.PRIVACY_SALT_VERSION)
    }
}
