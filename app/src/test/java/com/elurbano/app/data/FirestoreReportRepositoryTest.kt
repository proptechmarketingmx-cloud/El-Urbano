package com.elurbano.app.data

import com.elurbano.app.model.HourlyPseudonymizer
import com.elurbano.app.model.RouteReportType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestoreReportRepositoryTest {

    @Test
    fun payloadContainsExactFiveRequiredFieldsWithoutRawGps() {
        val pseudonym = HourlyPseudonymizer.create("uuid-install-01", 1_700_000_000_000L)
        val payload = FirestoreReportRepository.buildValidatedPayload(
            routeId = "R03",
            reportType = RouteReportType.JUST_PASSED,
            hourlyPseudonym = pseudonym,
            timestampMillis = 1_700_000_005_000L,
            zone = "Poniente-Costa"
        )

        val map = payload.toFirestoreMap()
        assertEquals(5, map.size)
        assertEquals(LiveReportPayload.ALLOWED_KEYS, map.keys)
        assertEquals("R03", map[LiveReportPayload.KEY_ROUTE_ID])
        assertEquals("JUST_PASSED", map[LiveReportPayload.KEY_REPORT_TYPE])
        assertEquals(pseudonym, map[LiveReportPayload.KEY_HOURLY_PSEUDONYM])
        assertEquals(1_700_000_005_000L, map[LiveReportPayload.KEY_TIMESTAMP])
        assertEquals("Poniente-Costa", map[LiveReportPayload.KEY_ZONE])

        val forbiddenKeys = listOf("lat", "lon", "lng", "location", "latitude", "longitude", "accuracy", "deviceId", "gps")
        forbiddenKeys.forEach { forbidden ->
            assertFalse("No debe incluir campo prohibido $forbidden", map.containsKey(forbidden))
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun payloadRejectsBlankRouteId() {
        val pseudonym = HourlyPseudonymizer.create("uuid-install-01", 1_700_000_000_000L)
        FirestoreReportRepository.buildValidatedPayload(
            routeId = "   ",
            reportType = RouteReportType.ON_BOARD,
            hourlyPseudonym = pseudonym,
            timestampMillis = 1_700_000_005_000L,
            zone = "Centro-Poniente"
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun payloadRejectsBlankZone() {
        val pseudonym = HourlyPseudonymizer.create("uuid-install-01", 1_700_000_000_000L)
        FirestoreReportRepository.buildValidatedPayload(
            routeId = "R01",
            reportType = RouteReportType.ON_BOARD,
            hourlyPseudonym = pseudonym,
            timestampMillis = 1_700_000_005_000L,
            zone = " "
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun payloadRejectsNonSha256Pseudonym() {
        FirestoreReportRepository.buildValidatedPayload(
            routeId = "R02",
            reportType = RouteReportType.ON_BOARD,
            hourlyPseudonym = "plain-device-id",
            timestampMillis = 1_700_000_005_000L,
            zone = "Centro-Poniente"
        )
    }

    @Test
    fun routeIdValidationChecksOfficialCatalogIds() {
        val catalogIds = setOf("R01", "R03", "R15")
        assertTrue(FirestoreReportRepository.isValidRouteId("R01", catalogIds))
        assertFalse(FirestoreReportRepository.isValidRouteId("R99", catalogIds))
        assertFalse(FirestoreReportRepository.isValidRouteId("R99"))
        assertTrue(FirestoreReportRepository.isValidRouteId("R15"))
    }
}
