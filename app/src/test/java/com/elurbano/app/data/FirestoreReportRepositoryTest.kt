package com.elurbano.app.data

import com.elurbano.app.model.HourlyPseudonymizer
import com.elurbano.app.model.RouteReportType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestoreReportRepositoryTest {

    @Test
    fun payloadContainsOnlyAllowedSchemaFieldsWithoutRawGps() {
        val pseudonym = HourlyPseudonymizer.create("device-test-01", 1_700_000_000_000L)
        val payload = FirestoreReportRepository.buildValidatedPayload(
            routeId = "R01",
            reportType = RouteReportType.JUST_PASSED,
            hourlyPseudonym = pseudonym,
            timestampMillis = 1_700_000_005_000L
        )

        val map = payload.toFirestoreMap()
        assertEquals(LiveReportPayload.ALLOWED_KEYS, map.keys)
        assertEquals("R01", map[LiveReportPayload.KEY_ROUTE_ID])
        assertEquals("JUST_PASSED", map[LiveReportPayload.KEY_REPORT_TYPE])
        assertEquals(pseudonym, map[LiveReportPayload.KEY_HOURLY_PSEUDONYM])
        assertEquals(1_700_000_005_000L, map[LiveReportPayload.KEY_TIMESTAMP])

        val forbiddenKeys = listOf("lat", "lon", "latitude", "longitude", "accuracy", "deviceId", "gps")
        forbiddenKeys.forEach { forbidden ->
            assertFalse("No debe incluir campo prohibido $forbidden", map.containsKey(forbidden))
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun payloadRejectsBlankRouteId() {
        val pseudonym = HourlyPseudonymizer.create("device-test-01", 1_700_000_000_000L)
        FirestoreReportRepository.buildValidatedPayload(
            routeId = "   ",
            reportType = RouteReportType.ON_BOARD,
            hourlyPseudonym = pseudonym,
            timestampMillis = 1_700_000_005_000L
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun payloadRejectsNonSha256Pseudonym() {
        FirestoreReportRepository.buildValidatedPayload(
            routeId = "R02",
            reportType = RouteReportType.ON_BOARD,
            hourlyPseudonym = "plain-device-id",
            timestampMillis = 1_700_000_005_000L
        )
    }

    @Test
    fun aggregateLiveSignalsFiltersExpiredAndOtherRouteReports() {
        val now = 1_700_000_900_000L
        val pseudonymA = HourlyPseudonymizer.create("device-a", now)
        val pseudonymB = HourlyPseudonymizer.create("device-b", now)

        val reports = listOf(
            LiveReportPayload("R01", "ON_BOARD", pseudonymA, now - 60_000L),
            LiveReportPayload("R01", "JUST_PASSED", pseudonymB, now - 120_000L),
            LiveReportPayload("R01", "JUST_PASSED", pseudonymA, now - 20 * 60_000L), // expirado
            LiveReportPayload("R02", "ON_BOARD", pseudonymB, now - 30_000L) // otra ruta
        )

        val state = FirestoreReportRepository.aggregateLiveSignals("R01", reports, now)
        assertTrue(state.hasLiveSignal)
        assertTrue(state.isSyncedWithCloud)
        assertFalse(state.isOfflineOrUnavailable)
        assertEquals(2, state.activeReportsCount)
        assertEquals(now - 60_000L, state.latestReportTimestampMillis)
    }
}
