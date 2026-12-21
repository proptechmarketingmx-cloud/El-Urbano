package com.elurbano.app.model

import android.content.Context
import com.elurbano.app.BuildConfig
import kotlin.math.roundToInt

private const val VALIDATION_WINDOW_MILLIS = 3 * 60 * 1000L
private const val MAX_REPORT_AGE_MILLIS = 5 * 60 * 1000L
private const val TEMPORARY_BLOCK_MILLIS = 30 * 60 * 1000L
private const val MAX_PROCESSED_REPORT_IDS = 500

private const val ON_BOARD_ACTIVE_WINDOW_MILLIS = 15 * 60 * 1000L
private const val TRUST_LOOKBACK_WINDOW_MILLIS = 60 * 60 * 1000L
private const val MIN_REPORTS_FOR_ETA = 3
private const val MIN_CONSECUTIVE_STOPS_FOR_ETA = 2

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

data class SpeedHeuristicsConfig(
    val maxBusSpeedKmh: Int = BuildConfig.MAX_BUS_SPEED_KMH,
    val anomalySpeedKmh: Int = BuildConfig.ANOMALY_SPEED_KMH,
    val staticSpeedThresholdKmh: Int = BuildConfig.STATIC_SPEED_THRESHOLD_KMH,
    val staticWindowMinutes: Int = BuildConfig.STATIC_WINDOW_MINUTES
) {
    init {
        require(staticSpeedThresholdKmh > 0) { "staticSpeedThresholdKmh debe ser > 0" }
        require(maxBusSpeedKmh > staticSpeedThresholdKmh) {
            "maxBusSpeedKmh ($maxBusSpeedKmh) debe ser > staticSpeedThresholdKmh ($staticSpeedThresholdKmh)"
        }
        require(anomalySpeedKmh >= maxBusSpeedKmh) {
            "anomalySpeedKmh ($anomalySpeedKmh) debe ser >= maxBusSpeedKmh ($maxBusSpeedKmh)"
        }
        require(staticWindowMinutes > 0) { "staticWindowMinutes debe ser > 0" }
    }
}

data class TrustReportSample(
    val routeId: String,
    val reportType: RouteReportType,
    val hourlyPseudonym: String,
    val timestampMillis: Long,
    val zone: String,
    val stopIndex: Int? = null
)

data class ConsecutiveStopObservation(
    val stopIndex: Int,
    val timestampMillis: Long,
    val distanceFromPreviousKm: Double
)

data class RouteTrustMetrics(
    val routeId: String,
    val activeUsersOnBoard: Int,
    val reportsLastHourCount: Int,
    val weightedConfidenceScore: Double,
    val hasSufficientData: Boolean,
    val estimatedMinutes: Int?,
    val averageSpeedKmh: Double?,
    val statusMessage: String
)

/**
 * Motor de confianza, decaimiento temporal y cálculo conservador de ETA (Módulo 4).
 * Toda métrica se recalcula desde el stream vivo de Firestore sin caché stale.
 */
object RouteTrustEngine {

    fun decayWeight(reportTimestampMillis: Long, nowMillis: Long): Double {
        val elapsedMillis = (nowMillis - reportTimestampMillis).coerceAtLeast(0L)
        val minutesAgo = elapsedMillis / 60_000.0
        return 1.0 / (1.0 + minutesAgo)
    }

    fun evaluateRoute(
        routeId: String,
        reports: List<TrustReportSample>,
        nowMillis: Long,
        consecutiveStops: List<ConsecutiveStopObservation> = emptyList(),
        nextStopDistanceKm: Double = 1.2,
        heuristics: SpeedHeuristicsConfig = SpeedHeuristicsConfig()
    ): RouteTrustMetrics {
        val validRecentReports = reports.filter { sample ->
            sample.routeId == routeId &&
                sample.hourlyPseudonym.isNotBlank() &&
                sample.timestampMillis <= nowMillis &&
                (nowMillis - sample.timestampMillis) <= TRUST_LOOKBACK_WINDOW_MILLIS
        }

        val activeUsersOnBoard = validRecentReports.count { sample ->
            sample.reportType == RouteReportType.ON_BOARD &&
                (nowMillis - sample.timestampMillis) <= ON_BOARD_ACTIVE_WINDOW_MILLIS
        }

        val weightedConfidence = validRecentReports.sumOf { sample ->
            decayWeight(sample.timestampMillis, nowMillis)
        }

        val reportsCount = validRecentReports.size
        if (reportsCount < MIN_REPORTS_FOR_ETA) {
            return RouteTrustMetrics(
                routeId = routeId,
                activeUsersOnBoard = activeUsersOnBoard,
                reportsLastHourCount = reportsCount,
                weightedConfidenceScore = weightedConfidence,
                hasSufficientData = false,
                estimatedMinutes = null,
                averageSpeedKmh = null,
                statusMessage = "Sin datos suficientes"
            )
        }

        val averageSpeed = estimateAverageSpeedKmh(
            observations = consecutiveStops,
            nowMillis = nowMillis,
            heuristics = heuristics
        )

        val etaMinutes = if (averageSpeed != null && nextStopDistanceKm > 0.0) {
            ((nextStopDistanceKm / averageSpeed) * 60.0).roundToInt().coerceAtLeast(1)
        } else {
            null
        }

        val status = when {
            etaMinutes != null -> "ETA estimado: ~$etaMinutes min"
            activeUsersOnBoard > 0 -> "$activeUsersOnBoard usuario(s) a bordo • Sin datos de tramo"
            else -> "Sin datos suficientes"
        }

        return RouteTrustMetrics(
            routeId = routeId,
            activeUsersOnBoard = activeUsersOnBoard,
            reportsLastHourCount = reportsCount,
            weightedConfidenceScore = weightedConfidence,
            hasSufficientData = true,
            estimatedMinutes = etaMinutes,
            averageSpeedKmh = averageSpeed,
            statusMessage = status
        )
    }

    fun estimateAverageSpeedKmh(
        observations: List<ConsecutiveStopObservation>,
        nowMillis: Long,
        heuristics: SpeedHeuristicsConfig = SpeedHeuristicsConfig()
    ): Double? {
        val recentOrdered = observations
            .filter { obs ->
                obs.timestampMillis <= nowMillis &&
                    (nowMillis - obs.timestampMillis) <= TRUST_LOOKBACK_WINDOW_MILLIS
            }
            .sortedBy { it.stopIndex }

        if (recentOrdered.size < MIN_CONSECUTIVE_STOPS_FOR_ETA) return null

        var weightedSpeedSum = 0.0
        var weightTotal = 0.0

        for (i in 1 until recentOrdered.size) {
            val prev = recentOrdered[i - 1]
            val curr = recentOrdered[i]
            if (curr.stopIndex != prev.stopIndex + 1) continue
            val deltaMillis = curr.timestampMillis - prev.timestampMillis
            if (deltaMillis <= 0L || curr.distanceFromPreviousKm <= 0.0) continue

            val deltaHours = deltaMillis / 3_600_000.0
            val rawSpeedKmh = curr.distanceFromPreviousKm / deltaHours

            // Filtrar saltos anómalos (> ANOMALY_SPEED_KMH) o dispositivos estáticos (< STATIC_SPEED_THRESHOLD_KMH)
            if (rawSpeedKmh > heuristics.anomalySpeedKmh) continue
            if (rawSpeedKmh < heuristics.staticSpeedThresholdKmh) continue

            val boundedSpeed = rawSpeedKmh.coerceAtMost(heuristics.maxBusSpeedKmh.toDouble())
            val weight = decayWeight(curr.timestampMillis, nowMillis)
            weightedSpeedSum += boundedSpeed * weight
            weightTotal += weight
        }

        if (weightTotal <= 0.0) return null
        return weightedSpeedSum / weightTotal
    }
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
