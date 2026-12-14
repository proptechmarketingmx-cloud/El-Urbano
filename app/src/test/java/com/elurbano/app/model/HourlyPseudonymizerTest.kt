package com.elurbano.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HourlyPseudonymizerTest {
    @Test
    fun tokenIsStableWithinTheSameHour() {
        val firstMinute = 1_700_000_000_000L
        val laterMinute = firstMinute + 45 * 60 * 1000L

        assertEquals(
            HourlyPseudonymizer.create("local-device-id", firstMinute),
            HourlyPseudonymizer.create("local-device-id", laterMinute)
        )
    }

    @Test
    fun tokenRotatesAtTheNextHour() {
        val timestamp = 1_700_000_000_000L
        val nextHour = timestamp + 60 * 60 * 1000L

        assertNotEquals(
            HourlyPseudonymizer.create("local-device-id", timestamp),
            HourlyPseudonymizer.create("local-device-id", nextHour)
        )
    }

    @Test
    fun tokenContainsOnlySha256HexAndNotTheInputId() {
        val deviceId = "local-device-id"
        val token = HourlyPseudonymizer.create(deviceId, 1_700_000_000_000L)

        assertEquals(64, token.length)
        assertTrue(token.matches(Regex("[0-9a-f]{64}")))
        assertFalse(token.contains(deviceId))
    }
}
