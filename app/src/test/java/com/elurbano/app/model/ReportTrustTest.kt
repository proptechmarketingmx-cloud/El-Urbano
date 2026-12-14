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
}
