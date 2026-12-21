package com.elurbano.app.data

import android.content.Context
import com.elurbano.app.data.local.ElUrbanoDatabase
import com.elurbano.app.data.local.NetworkConnectivityMonitor
import com.elurbano.app.data.local.PendingReportDao
import com.elurbano.app.data.local.PendingReportEntity
import com.elurbano.app.model.ConsecutiveStopObservation
import com.elurbano.app.model.HourlyPseudonymizer
import com.elurbano.app.model.RouteReportType
import com.elurbano.app.model.RouteTrustEngine
import com.elurbano.app.model.RouteTrustMetrics
import com.elurbano.app.model.TrustReportSample
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

private const val COLLECTION_REPORTS = "reports"
private const val COLLECTION_RATE_LIMITS = "rate_limits"
private const val ONE_HOUR_MILLIS = 60 * 60 * 1000L
private const val MAX_WRITES_PER_HOUR = 10L
private val SHA256_HEX_REGEX = Regex("^[0-9a-f]{64}$")
private val OFFICIAL_ROUTE_ID_REGEX = Regex("^R(0[1-9]|1[0-5])$")

/**
 * Payload estricto enviado a Cloud Firestore (`reports/{report_id}`).
 * Exactamente 5 campos: route_id, report_type, hourly_pseudonym, timestamp, zone.
 * Prohibido incluir coordenadas GPS crudas o PII.
 */
data class LiveReportPayload(
    val routeId: String,
    val reportType: String,
    val hourlyPseudonym: String,
    val timestamp: Long,
    val zone: String
) {
    init {
        require(routeId.isNotBlank()) { "route_id no puede estar vacío" }
        require(reportType == RouteReportType.ON_BOARD.name || reportType == RouteReportType.JUST_PASSED.name) {
            "report_type inválido: $reportType"
        }
        require(SHA256_HEX_REGEX.matches(hourlyPseudonym)) {
            "hourly_pseudonym debe ser un hash SHA-256 hexadecimal de 64 caracteres"
        }
        require(timestamp > 0L) { "timestamp debe ser positivo" }
        require(zone.isNotBlank()) { "zone no puede estar vacío" }
    }

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        KEY_ROUTE_ID to routeId,
        KEY_REPORT_TYPE to reportType,
        KEY_HOURLY_PSEUDONYM to hourlyPseudonym,
        KEY_TIMESTAMP to timestamp,
        KEY_ZONE to zone
    )

    companion object {
        const val KEY_ROUTE_ID = "route_id"
        const val KEY_REPORT_TYPE = "report_type"
        const val KEY_HOURLY_PSEUDONYM = "hourly_pseudonym"
        const val KEY_TIMESTAMP = "timestamp"
        const val KEY_ZONE = "zone"

        val ALLOWED_KEYS: Set<String> = setOf(
            KEY_ROUTE_ID,
            KEY_REPORT_TYPE,
            KEY_HOURLY_PSEUDONYM,
            KEY_TIMESTAMP,
            KEY_ZONE
        )
    }
}

data class LiveRouteSignalState(
    val activeUsersOnBoard: Int = 0,
    val reportsLastHourCount: Int = 0,
    val estimatedMinutes: Int? = null,
    val hasSufficientData: Boolean = false,
    val statusLabel: String = "Sin datos suficientes",
    val hasLiveSignal: Boolean = false,
    val isSyncedWithCloud: Boolean = false,
    val isOfflineOrUnavailable: Boolean = false
)

sealed interface ReportSendResult {
    data class SentToCloud(val payload: LiveReportPayload) : ReportSendResult
    data class QueuedOffline(val payload: LiveReportPayload, val reason: String) : ReportSendResult
    data class Error(val reason: String) : ReportSendResult
}

interface ReportRepository {
    suspend fun sendReport(
        routeId: String,
        reportType: RouteReportType,
        zone: String
    ): ReportSendResult

    suspend fun flushPendingReports(): Int

    fun observePendingReportsCount(): Flow<Int>

    fun observeReportsByZone(zone: String): Flow<Map<String, List<TrustReportSample>>>

    fun observeLiveReports(routeId: String): Flow<LiveRouteSignalState>
}

class FirestoreReportRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val nowMillisProvider: () -> Long = { System.currentTimeMillis() },
    private val pseudonymProvider: (Context, Long) -> String = { appContext, nowMillis ->
        HourlyPseudonymizer.createForCurrentDevice(appContext, nowMillis)
    },
    private val pendingReportDao: PendingReportDao = ElUrbanoDatabase.getInstance(context).pendingReportDao(),
    private val validRouteIdsProvider: () -> Set<String> = {
        RouteCatalogLoader.getInstance(context).validRouteIds()
    },
    private val isOnlineProvider: () -> Boolean = {
        NetworkConnectivityMonitor(context).isOnline()
    },
    private val firestoreProvider: (Context) -> FirebaseFirestore? = { appContext ->
        resolveFirestoreSafely(appContext)
    }
) : ReportRepository {

    private val appContext: Context = context.applicationContext

    override suspend fun sendReport(
        routeId: String,
        reportType: RouteReportType,
        zone: String
    ): ReportSendResult = withContext(ioDispatcher) {
        val nowMillis = nowMillisProvider()
        val trimmedRouteId = routeId.trim()
        val validIds = validRouteIdsProvider()
        if (!isValidRouteId(trimmedRouteId, validIds)) {
            return@withContext ReportSendResult.Error("route_id inválido fuera del catálogo oficial: $trimmedRouteId")
        }

        val payload = runCatching {
            buildValidatedPayload(
                routeId = trimmedRouteId,
                reportType = reportType,
                hourlyPseudonym = pseudonymProvider(appContext, nowMillis),
                timestampMillis = nowMillis,
                zone = zone
            )
        }.getOrElse { error ->
            return@withContext ReportSendResult.Error(error.message ?: "Payload de reporte inválido")
        }

        if (!isOnlineProvider()) {
            enqueueOffline(payload)
            return@withContext ReportSendResult.QueuedOffline(
                payload = payload,
                reason = "Sin conexión. Reporte encolado en Room para reintento automático."
            )
        }

        val firestore = firestoreProvider(appContext)
        if (firestore == null) {
            enqueueOffline(payload)
            return@withContext ReportSendResult.QueuedOffline(
                payload = payload,
                reason = "Firebase no configurado (falta google-services.json). Reporte encolado localmente."
            )
        }

        runCatching {
            awaitWriteWithRateLimit(firestore, payload, nowMillis)
            ReportSendResult.SentToCloud(payload)
        }.getOrElse { error ->
            enqueueOffline(payload)
            ReportSendResult.QueuedOffline(
                payload = payload,
                reason = error.message ?: "Error de red al enviar a Firestore; encolado en Room."
            )
        }
    }

    override suspend fun flushPendingReports(): Int = withContext(ioDispatcher) {
        if (!isOnlineProvider()) return@withContext 0
        val firestore = firestoreProvider(appContext) ?: return@withContext 0
        val pending = pendingReportDao.getAllPending()
        if (pending.isEmpty()) return@withContext 0

        var sentCount = 0
        for (item in pending) {
            val payload = runCatching {
                LiveReportPayload(
                    routeId = item.routeId,
                    reportType = item.reportType,
                    hourlyPseudonym = item.hourlyPseudonym,
                    timestamp = nowMillisProvider(),
                    zone = item.zone
                )
            }.getOrNull()

            if (payload == null || !isValidRouteId(item.routeId, validRouteIdsProvider())) {
                pendingReportDao.deleteById(item.id)
                continue
            }

            val success = runCatching {
                awaitWriteWithRateLimit(firestore, payload, payload.timestamp)
            }.isSuccess

            if (success) {
                pendingReportDao.deleteById(item.id)
                sentCount++
            } else {
                break
            }
        }
        sentCount
    }

    override fun observePendingReportsCount(): Flow<Int> = pendingReportDao.observePendingCount()

    override fun observeReportsByZone(zone: String): Flow<Map<String, List<TrustReportSample>>> {
        if (zone.isBlank()) return flowOf(emptyMap())
        val firestore = firestoreProvider(appContext) ?: return flowOf(emptyMap())
        val cutoffMillis = nowMillisProvider() - ONE_HOUR_MILLIS

        return callbackFlow {
            val registration = firestore.collection(COLLECTION_REPORTS)
                .whereEqualTo(LiveReportPayload.KEY_ZONE, zone)
                .whereGreaterThanOrEqualTo(LiveReportPayload.KEY_TIMESTAMP, cutoffMillis)
                .orderBy(LiveReportPayload.KEY_TIMESTAMP, Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        trySend(emptyMap())
                        return@addSnapshotListener
                    }

                    val grouped = snapshot.documents
                        .mapNotNull { doc -> parseSample(doc.data) }
                        .groupBy { it.routeId }
                    trySend(grouped)
                }

            awaitClose { registration.remove() }
        }
    }

    override fun observeLiveReports(routeId: String): Flow<LiveRouteSignalState> {
        if (routeId.isBlank()) {
            return flowOf(LiveRouteSignalState(isOfflineOrUnavailable = true))
        }

        val firestore = firestoreProvider(appContext)
            ?: return flowOf(
                LiveRouteSignalState(
                    isSyncedWithCloud = false,
                    isOfflineOrUnavailable = true
                )
            )

        return callbackFlow {
            val registration = firestore.collection(COLLECTION_REPORTS)
                .whereEqualTo(LiveReportPayload.KEY_ROUTE_ID, routeId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        trySend(
                            LiveRouteSignalState(
                                isSyncedWithCloud = false,
                                isOfflineOrUnavailable = true
                            )
                        )
                        return@addSnapshotListener
                    }

                    val samples = snapshot.documents.mapNotNull { doc -> parseSample(doc.data) }
                    val metrics = RouteTrustEngine.evaluateRoute(
                        routeId = routeId,
                        reports = samples,
                        nowMillis = nowMillisProvider(),
                        consecutiveStops = buildStopObservationsFromReports(samples)
                    )
                    trySend(metrics.toLiveRouteSignalState(isSyncedWithCloud = true, isOffline = false))
                }

            awaitClose { registration.remove() }
        }
    }

    private suspend fun enqueueOffline(payload: LiveReportPayload) {
        pendingReportDao.insert(
            PendingReportEntity(
                routeId = payload.routeId,
                reportType = payload.reportType,
                hourlyPseudonym = payload.hourlyPseudonym,
                timestamp = payload.timestamp,
                zone = payload.zone,
                createdAtMillis = payload.timestamp
            )
        )
    }

    private fun parseSample(data: Map<String, Any>?): TrustReportSample? {
        if (data == null) return null
        val docRouteId = data[LiveReportPayload.KEY_ROUTE_ID] as? String ?: return null
        val docTypeStr = data[LiveReportPayload.KEY_REPORT_TYPE] as? String ?: return null
        val docPseudonym = data[LiveReportPayload.KEY_HOURLY_PSEUDONYM] as? String ?: return null
        val docTimestamp = (data[LiveReportPayload.KEY_TIMESTAMP] as? Number)?.toLong() ?: return null
        val docZone = data[LiveReportPayload.KEY_ZONE] as? String ?: return null
        val reportType = runCatching { RouteReportType.valueOf(docTypeStr) }.getOrNull() ?: return null
        if (!SHA256_HEX_REGEX.matches(docPseudonym) || docRouteId.isBlank() || docZone.isBlank()) return null

        return TrustReportSample(
            routeId = docRouteId,
            reportType = reportType,
            hourlyPseudonym = docPseudonym,
            timestampMillis = docTimestamp,
            zone = docZone
        )
    }

    private fun buildStopObservationsFromReports(samples: List<TrustReportSample>): List<ConsecutiveStopObservation> {
        val justPassed = samples
            .filter { it.reportType == RouteReportType.JUST_PASSED && it.stopIndex != null }
            .sortedBy { it.stopIndex }
        return justPassed.mapIndexed { idx, sample ->
            ConsecutiveStopObservation(
                stopIndex = sample.stopIndex ?: idx,
                timestampMillis = sample.timestampMillis,
                distanceFromPreviousKm = if (idx == 0) 0.0 else 0.8
            )
        }
    }

    private suspend fun awaitWriteWithRateLimit(
        firestore: FirebaseFirestore,
        payload: LiveReportPayload,
        nowMillis: Long
    ) {
        suspendCancellableCoroutine<Unit> { continuation ->
            val rateLimitRef = firestore.collection(COLLECTION_RATE_LIMITS).document(payload.hourlyPseudonym)
            val reportRef = firestore.collection(COLLECTION_REPORTS).document()

            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(rateLimitRef)
                val existingWindowStart = snapshot.getLong("window_start")
                val existingCount = snapshot.getLong("count") ?: 0L

                val (newCount, newWindowStart) = if (
                    existingWindowStart != null &&
                    (nowMillis - existingWindowStart) < ONE_HOUR_MILLIS
                ) {
                    if (existingCount >= MAX_WRITES_PER_HOUR) {
                        throw IllegalStateException("Límite de 10 reportes por hora alcanzado")
                    }
                    (existingCount + 1L) to existingWindowStart
                } else {
                    1L to nowMillis
                }

                transaction.set(
                    rateLimitRef,
                    mapOf(
                        "count" to newCount,
                        "window_start" to newWindowStart
                    )
                )
                transaction.set(reportRef, payload.toFirestoreMap())
            }.addOnSuccessListener {
                if (continuation.isActive) continuation.resume(Unit)
            }.addOnFailureListener { exception ->
                if (continuation.isActive) {
                    continuation.resumeWith(Result.failure(exception))
                }
            }
        }
    }

    companion object {
        fun isValidRouteId(routeId: String, catalogRouteIds: Set<String> = emptySet()): Boolean {
            if (routeId.isBlank()) return false
            return if (catalogRouteIds.isNotEmpty()) {
                routeId in catalogRouteIds
            } else {
                OFFICIAL_ROUTE_ID_REGEX.matches(routeId)
            }
        }

        fun buildValidatedPayload(
            routeId: String,
            reportType: RouteReportType,
            hourlyPseudonym: String,
            timestampMillis: Long,
            zone: String
        ): LiveReportPayload = LiveReportPayload(
            routeId = routeId.trim(),
            reportType = reportType.name,
            hourlyPseudonym = hourlyPseudonym,
            timestamp = timestampMillis,
            zone = zone.trim()
        )

        fun aggregateByRouteForZone(
            routeIds: List<String>,
            reports: List<TrustReportSample>,
            nowMillis: Long
        ): Map<String, RouteTrustMetrics> {
            val grouped = reports.groupBy { it.routeId }
            return routeIds.associateWith { routeId ->
                RouteTrustEngine.evaluateRoute(
                    routeId = routeId,
                    reports = grouped[routeId].orEmpty(),
                    nowMillis = nowMillis
                )
            }
        }

        private fun resolveFirestoreSafely(context: Context): FirebaseFirestore? =
            runCatching {
                val app = FirebaseApp.getApps(context).firstOrNull()
                    ?: FirebaseApp.initializeApp(context)
                app?.let { FirebaseFirestore.getInstance(it) }
            }.getOrNull()
    }
}

fun RouteTrustMetrics.toLiveRouteSignalState(
    isSyncedWithCloud: Boolean,
    isOffline: Boolean
): LiveRouteSignalState = LiveRouteSignalState(
    activeUsersOnBoard = activeUsersOnBoard,
    reportsLastHourCount = reportsLastHourCount,
    estimatedMinutes = estimatedMinutes,
    hasSufficientData = hasSufficientData,
    statusLabel = statusMessage,
    hasLiveSignal = activeUsersOnBoard > 0 || (hasSufficientData && estimatedMinutes != null),
    isSyncedWithCloud = isSyncedWithCloud,
    isOfflineOrUnavailable = isOffline
)
