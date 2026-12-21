package com.elurbano.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportTrustTest {
    @Test
    fun scoreStartsAtFiftyAndClampsValidatedAndContradictedOutcomes() {
        val validated = TrustScorePolicy.applyOutcome(
            TrustProfile(), "report-1", TrustOutcome.VALIDATED, 1_000L
        )
        assertEquals(55, validated.score)

        val maximum = TrustScorePolicy.applyOutcome(
            TrustProfile(score = 100), "report-2", TrustOutcome.VALIDATED, 1_000L
        )
        assertEquals(100, maximum.score)

        val minimum = TrustScorePolicy.applyOutcome(
            TrustProfile(score = 5), "report-3", TrustOutcome.CONTRADICTED, 1_000L
        )
        assertEquals(0, minimum.score)
    }

    @Test
    fun outcomeIsAppliedOnlyOncePerReport() {
        val first = TrustScorePolicy.applyOutcome(
            TrustProfile(), "report-1", TrustOutcome.VALIDATED, 1_000L
        )
        val duplicate = TrustScorePolicy.applyOutcome(
            first, "report-1", TrustOutcome.VALIDATED, 2_000L
        )

        assertEquals(55, duplicate.score)
    }

    @Test
    fun lowScoreBlocksForThirtyMinutes() {
        val now = 1_000_000L
        val profile = TrustScorePolicy.applyOutcome(
            TrustProfile(score = 25), "report-1", TrustOutcome.CONTRADICTED, now
        )

        assertEquals(15, profile.score)
        assertTrue(profile.isTemporarilyBlocked(now + 1L))
        assertFalse(profile.isTemporarilyBlocked(now + 30 * 60 * 1000L))
    }

    @Test
    fun scoreAtTwentyDoesNotTriggerTemporaryBlock() {
        val profile = TrustScorePolicy.applyOutcome(
            TrustProfile(score = 30), "report-1", TrustOutcome.CONTRADICTED, 1_000L
        )

        assertEquals(20, profile.score)
        assertFalse(profile.isTemporarilyBlocked(1_001L))
    }

    @Test
    fun crossValidationRequiresTwoIndependentVotesForSameCluster() {
        val report = RouteReportEvidence(
            id = "report-1",
            routeId = "R01",
            reportType = RouteReportType.ON_BOARD,
            reporterToken = "author-token",
            clusterId = "cluster-1",
            createdAtMillis = 1_000_000L
        )
        val votes = listOf(
            RouteReportVote("report-1", "R01", RouteReportType.ON_BOARD, "author-token", "cluster-1", ValidationVote.CONFIRM, 1_000_100L),
            RouteReportVote("report-1", "R01", RouteReportType.ON_BOARD, "voter-a", "cluster-1", ValidationVote.CONFIRM, 1_000_200L),
            RouteReportVote("report-1", "R01", RouteReportType.ON_BOARD, "voter-a", "cluster-1", ValidationVote.CONFIRM, 1_000_300L),
            RouteReportVote("report-1", "R01", RouteReportType.ON_BOARD, "voter-b", "cluster-1", ValidationVote.CONFIRM, 1_000_400L),
            RouteReportVote("report-1", "R02", RouteReportType.ON_BOARD, "voter-c", "cluster-1", ValidationVote.CONFIRM, 1_000_500L)
        )

        assertEquals(TrustOutcome.VALIDATED, ReportCrossValidator.evaluate(report, votes, 1_001_000L))
    }

    @Test
    fun crossValidationRemainsPendingWithoutClusterOrConsensus() {
        val report = RouteReportEvidence(
            id = "report-1",
            routeId = "R01",
            reportType = RouteReportType.JUST_PASSED,
            reporterToken = "author-token",
            clusterId = null,
            createdAtMillis = 1_000_000L
        )

        assertNull(ReportCrossValidator.evaluate(report, emptyList(), 1_001_000L))
    }

    @Test
    fun crossValidationAcceptsContradictionOnlyWithIndependentMajority() {
        val report = RouteReportEvidence(
            id = "report-1",
            routeId = "R01",
            reportType = RouteReportType.JUST_PASSED,
            reporterToken = "author-token",
            clusterId = "cluster-1",
            createdAtMillis = 1_000_000L
        )
        val votes = listOf(
            RouteReportVote("report-1", "R01", RouteReportType.JUST_PASSED, "voter-a", "cluster-1", ValidationVote.CONTRADICT, 1_000_100L),
            RouteReportVote("report-1", "R01", RouteReportType.JUST_PASSED, "voter-b", "cluster-1", ValidationVote.CONTRADICT, 1_000_200L),
            RouteReportVote("report-1", "R01", RouteReportType.JUST_PASSED, "voter-c", "cluster-1", ValidationVote.CONFIRM, 1_000_300L)
        )

        assertEquals(TrustOutcome.CONTRADICTED, ReportCrossValidator.evaluate(report, votes, 1_001_000L))
    }

    @Test
    fun routeTrustShowsInsufficientDataWhenFewerThanThreeReportsInLastHour() {
        val now = 2_000_000_000L
        val singleReport = listOf(
            TrustReportSample("R01", RouteReportType.ON_BOARD, "p1", now - 2 * 60_000L, "Centro-Poniente")
        )
        val stops = listOf(
            ConsecutiveStopObservation(0, now - 5 * 60_000L, 0.0),
            ConsecutiveStopObservation(1, now - 2 * 60_000L, 1.0)
        )

        val metrics = RouteTrustEngine.evaluateRoute(
            routeId = "R01",
            reports = singleReport,
            nowMillis = now,
            consecutiveStops = stops
        )

        assertFalse(metrics.hasSufficientData)
        assertNull(metrics.estimatedMinutes)
        assertEquals(1, metrics.activeUsersOnBoard)
        assertEquals("Sin datos suficientes", metrics.statusMessage)
    }

    @Test
    fun routeTrustCountsOnBoardWithinFifteenMinutesAndEstimatesEtaWithThreeReports() {
        val now = 2_000_000_000L
        val reports = listOf(
            TrustReportSample("R03", RouteReportType.ON_BOARD, "p1", now - 5 * 60_000L, "Poniente-Costa"),
            TrustReportSample("R03", RouteReportType.ON_BOARD, "p2", now - 10 * 60_000L, "Poniente-Costa"),
            TrustReportSample("R03", RouteReportType.ON_BOARD, "p3", now - 20 * 60_000L, "Poniente-Costa"),
            TrustReportSample("R03", RouteReportType.JUST_PASSED, "p4", now - 3 * 60_000L, "Poniente-Costa")
        )
        // 1.2 km en 3 min = 24 km/h -> siguiente parada a 1.2 km = 3 min
        val stops = listOf(
            ConsecutiveStopObservation(0, now - 6 * 60_000L, 0.0),
            ConsecutiveStopObservation(1, now - 3 * 60_000L, 1.2)
        )

        val metrics = RouteTrustEngine.evaluateRoute(
            routeId = "R03",
            reports = reports,
            nowMillis = now,
            consecutiveStops = stops,
            nextStopDistanceKm = 1.2
        )

        assertTrue(metrics.hasSufficientData)
        assertEquals(2, metrics.activeUsersOnBoard)
        assertEquals(4, metrics.reportsLastHourCount)
        assertEquals(3, metrics.estimatedMinutes)
        assertTrue(metrics.statusMessage.contains("3 min"))
    }

    @Test
    fun decayWeightDecreasesStrictlyAsMinutesAgoIncreases() {
        val now = 10_000_000L
        val w0 = RouteTrustEngine.decayWeight(now, now)
        val w1 = RouteTrustEngine.decayWeight(now - 60_000L, now)
        val w9 = RouteTrustEngine.decayWeight(now - 9 * 60_000L, now)

        assertEquals(1.0, w0, 1e-6)
        assertEquals(0.5, w1, 1e-6)
        assertEquals(0.1, w9, 1e-6)
    }

    @Test
    fun speedEstimatorFiltersAnomalousJumpsAboveBuildConfigThreshold() {
        val now = 10_000_000L
        // 5 km en 2 minutos = 150 km/h (> ANOMALY_SPEED_KMH = 70), debe descartarse
        val anomalousStops = listOf(
            ConsecutiveStopObservation(0, now - 2 * 60_000L, 0.0),
            ConsecutiveStopObservation(1, now, 5.0)
        )
        assertNull(RouteTrustEngine.estimateAverageSpeedKmh(anomalousStops, now))
    }
}
