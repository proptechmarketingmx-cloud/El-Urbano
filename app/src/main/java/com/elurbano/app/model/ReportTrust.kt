package com.elurbano.app.model

import android.content.Context

private const val VALIDATION_WINDOW_MILLIS = 3 * 60 * 1000L
private const val MAX_REPORT_AGE_MILLIS = 5 * 60 * 1000L
private const val TEMPORARY_BLOCK_MILLIS = 30 * 60 * 1000L
private const val MAX_PROCESSED_REPORT_IDS = 500

enum class RouteReportType(val label: String) {
    ON_BOARD("Voy a bordo"),
    JUST_PASSED("Acaba de pasar")
}

enum class ValidationVote {
    CONFIRM,
    CONTRADICT
}

enum class TrustOutcome {
    VALIDATED,
    CONTRADICTED
}

data class RouteReportEvidence(
    val id: String,
    val routeId: String,
    val reportType: RouteReportType,
    val reporterToken: String,
    val clusterId: String?,
    val createdAtMillis: Long
)

data class RouteReportVote(
    val reportId: String,
    val routeId: String,
    val reportType: RouteReportType,
    val voterToken: String,
    val clusterId: String?,
    val vote: ValidationVote,
    val createdAtMillis: Long
)

data class TrustProfile(
    val score: Int = 50,
    val blockedUntilMillis: Long = 0L,
    val processedReportIds: Set<String> = emptySet()
) {
    fun isTemporarilyBlocked(nowMillis: Long): Boolean =
        score < 20 && nowMillis < blockedUntilMillis
}

object ReportCrossValidator {
    fun evaluate(
        report: RouteReportEvidence,
        votes: List<RouteReportVote>,
        nowMillis: Long
    ): TrustOutcome? {
        val clusterId = report.clusterId ?: return null
        if (report.id.isBlank() || report.reporterToken.isBlank() || clusterId.isBlank()) return null
        if (report.createdAtMillis > nowMillis || nowMillis - report.createdAtMillis > MAX_REPORT_AGE_MILLIS) return null

        val independentVotes = votes
            .filter { vote ->
                vote.reportId == report.id &&
                    vote.routeId == report.routeId &&
                    vote.reportType == report.reportType &&
                    vote.clusterId == clusterId &&
                    vote.voterToken.isNotBlank() &&
                    vote.voterToken != report.reporterToken &&
                    vote.createdAtMillis >= report.createdAtMillis - VALIDATION_WINDOW_MILLIS &&
                    vote.createdAtMillis <= report.createdAtMillis + VALIDATION_WINDOW_MILLIS &&
                    vote.createdAtMillis <= nowMillis
            }
            .groupBy { it.voterToken }
            .mapNotNull { (_, voterVotes) -> voterVotes.maxByOrNull { it.createdAtMillis } }

        val confirmations = independentVotes.count { it.vote == ValidationVote.CONFIRM }
        val contradictions = independentVotes.count { it.vote == ValidationVote.CONTRADICT }

        return when {
            confirmations >= 2 && confirmations > contradictions -> TrustOutcome.VALIDATED
            contradictions >= 2 && contradictions > confirmations -> TrustOutcome.CONTRADICTED
            else -> null
        }
    }
}

object TrustScorePolicy {
    const val MIN_SCORE = 0
    const val MAX_SCORE = 100
    const val BLOCK_THRESHOLD = 20

    fun applyOutcome(
        profile: TrustProfile,
        reportId: String,
        outcome: TrustOutcome,
        nowMillis: Long
    ): TrustProfile {
        if (reportId.isBlank() || reportId in profile.processedReportIds) return profile

        val currentScore = profile.score.coerceIn(MIN_SCORE, MAX_SCORE)
        val adjustedScore = when (outcome) {
            TrustOutcome.VALIDATED -> (currentScore + 5).coerceAtMost(MAX_SCORE)
            TrustOutcome.CONTRADICTED -> (currentScore - 10).coerceAtLeast(MIN_SCORE)
        }
        val processedIds = LinkedHashSet(profile.processedReportIds)
        processedIds.add(reportId)
        while (processedIds.size > MAX_PROCESSED_REPORT_IDS) {
            processedIds.remove(processedIds.first())
        }

        return TrustProfile(
            score = adjustedScore,
            blockedUntilMillis = if (adjustedScore < BLOCK_THRESHOLD) {
                nowMillis + TEMPORARY_BLOCK_MILLIS
            } else {
                0L
            },
            processedReportIds = processedIds
        )
    }
}

class TrustScoreStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun clear() {
        preferences.edit().clear().apply()
    }

    fun load(): TrustProfile = TrustProfile(
        score = preferences.getInt(KEY_SCORE, 50).coerceIn(TrustScorePolicy.MIN_SCORE, TrustScorePolicy.MAX_SCORE),
        blockedUntilMillis = preferences.getLong(KEY_BLOCKED_UNTIL, 0L),
        processedReportIds = preferences.getStringSet(KEY_PROCESSED_REPORT_IDS, emptySet()).orEmpty().toSet()
    )

    @Synchronized
    fun applyOutcome(reportId: String, outcome: TrustOutcome, nowMillis: Long): TrustProfile {
        val updated = TrustScorePolicy.applyOutcome(load(), reportId, outcome, nowMillis)
        preferences.edit()
            .putInt(KEY_SCORE, updated.score)
            .putLong(KEY_BLOCKED_UNTIL, updated.blockedUntilMillis)
            .putStringSet(KEY_PROCESSED_REPORT_IDS, updated.processedReportIds.toMutableSet())
            .apply()
        return updated
    }

    private companion object {
        const val PREFERENCES_NAME = "report_trust"
        const val KEY_SCORE = "score"
        const val KEY_BLOCKED_UNTIL = "blocked_until"
        const val KEY_PROCESSED_REPORT_IDS = "processed_report_ids"
    }
}
