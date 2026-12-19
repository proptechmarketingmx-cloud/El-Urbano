package com.elurbano.app.data

import android.content.Context
import com.elurbano.app.model.HourlyPseudonymizer
import com.elurbano.app.model.RouteReportType
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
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
private const val LIVE_SIGNAL_WINDOW_MILLIS = 15 * 60 * 1000L
private val SHA256_HEX_REGEX = Regex("^[0-9a-f]{64}$")

/**
 * Payload estricto enviado a Cloud Firestore (T022).
 * Prohibido incluir coordenadas GPS crudas o identificadores personales sin hashear.
 */
data class LiveReportPayload(
    val routeId: String,
    val reportType: String,
    val hourlyPseudonym: String,
    val timestamp: Long
) {
    init {
        require(routeId.isNotBlank()) { "routeId no puede estar vacío" }
        require(reportType == RouteReportType.ON_BOARD.name || reportType == RouteReportType.JUST_PASSED.name) {
            "reportType inválido: $reportType"
        }
        require(SHA256_HEX_REGEX.matches(hourlyPseudonym)) {
            "hourlyPseudonym debe ser un hash SHA-256 hexadecimal de 64 caracteres"
        }
        require(timestamp > 0L) { "timestamp debe ser positivo" }
    }

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        KEY_ROUTE_ID to routeId,
        KEY_REPORT_TYPE to reportType,
        KEY_HOURLY_PSEUDONYM to hourlyPseudonym,
        KEY_TIMESTAMP to timestamp
    )

    companion object {
        const val KEY_ROUTE_ID = "routeId"
        const val KEY_REPORT_TYPE = "reportType"
        const val KEY_HOURLY_PSEUDONYM = "hourlyPseudonym"
        const val KEY_TIMESTAMP = "timestamp"

        val ALLOWED_KEYS: Set<String> = setOf(
            KEY_ROUTE_ID,
            KEY_REPORT_TYPE,
            KEY_HOURLY_PSEUDONYM,
            KEY_TIMESTAMP
        )
    }
}

data class LiveRouteSignalState(
    val activeReportsCount: Int = 0,
    val hasLiveSignal: Boolean = false,
    val latestReportTimestampMillis: Long? = null,
    val isSyncedWithCloud: Boolean = false,
    val isOfflineOrUnavailable: Boolean = false
)

sealed interface ReportSendResult {
    data class SentToCloud(val payload: LiveReportPayload) : ReportSendResult
    data class SavedLocallyOnly(val payload: LiveReportPayload, val reason: String) : ReportSendResult
    data class Error(val reason: String) : ReportSendResult
}

interface ReportRepository {
    suspend fun sendReport(routeId: String, reportType: RouteReportType): ReportSendResult
    fun observeLiveReports(routeId: String): Flow<LiveRouteSignalState>
}

class FirestoreReportRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val nowMillisProvider: () -> Long = { System.currentTimeMillis() },
    private val pseudonymProvider: (Context, Long) -> String = { appContext, nowMillis ->
        runCatching { HourlyPseudonymizer.createForCurrentDevice(appContext, nowMillis) }
            .getOrElse { HourlyPseudonymizer.create("local-ephemeral-session", nowMillis) }
    },
    private val firestoreProvider: (Context) -> FirebaseFirestore? = { appContext ->
        resolveFirestoreSafely(appContext)
    }
) : ReportRepository {

    private val appContext: Context = context.applicationContext

    override suspend fun sendReport(routeId: String, reportType: RouteReportType): ReportSendResult =
        withContext(ioDispatcher) {
            val nowMillis = nowMillisProvider()
            val payload = runCatching {
                buildValidatedPayload(
                    routeId = routeId,
                    reportType = reportType,
                    hourlyPseudonym = pseudonymProvider(appContext, nowMillis),
                    timestampMillis = nowMillis
                )
            }.getOrElse { error ->
                return@withContext ReportSendResult.Error(error.message ?: "Payload de reporte inválido")
            }

            val firestore = firestoreProvider(appContext)
                ?: return@withContext ReportSendResult.SavedLocallyOnly(
                    payload = payload,
                    reason = "Firebase no configurado (falta google-services.json)"
                )

            runCatching {
                awaitWrite(firestore, payload.toFirestoreMap())
                ReportSendResult.SentToCloud(payload)
            }.getOrElse { error ->
                ReportSendResult.SavedLocallyOnly(
                    payload = payload,
                    reason = error.message ?: "Sin conexión a Firestore"
                )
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

                    val records = snapshot.documents.mapNotNull { doc ->
                        val docRouteId = doc.getString(LiveReportPayload.KEY_ROUTE_ID) ?: return@mapNotNull null
                        val docType = doc.getString(LiveReportPayload.KEY_REPORT_TYPE) ?: return@mapNotNull null
                        val docPseudonym = doc.getString(LiveReportPayload.KEY_HOURLY_PSEUDONYM) ?: return@mapNotNull null
                        val docTimestamp = doc.getLong(LiveReportPayload.KEY_TIMESTAMP) ?: return@mapNotNull null
                        runCatching {
                            LiveReportPayload(
                                routeId = docRouteId,
                                reportType = docType,
                                hourlyPseudonym = docPseudonym,
                                timestamp = docTimestamp
                            )
                        }.getOrNull()
                    }

                    trySend(
                        aggregateLiveSignals(
                            routeId = routeId,
                            reports = records,
                            nowMillis = nowMillisProvider()
                        )
                    )
                }

            awaitClose {
                registration.remove()
            }
        }
    }

    private suspend fun awaitWrite(
        firestore: FirebaseFirestore,
        documentData: Map<String, Any>
    ) {
        suspendCancellableCoroutine<Unit> { continuation ->
            firestore.collection(COLLECTION_REPORTS)
                .add(documentData)
                .addOnSuccessListener {
                    if (continuation.isActive) continuation.resume(Unit)
                }
                .addOnFailureListener { exception ->
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.failure(exception))
                    }
                }
        }
    }

    companion object {
        fun buildValidatedPayload(
            routeId: String,
            reportType: RouteReportType,
            hourlyPseudonym: String,
            timestampMillis: Long
        ): LiveReportPayload = LiveReportPayload(
            routeId = routeId.trim(),
            reportType = reportType.name,
            hourlyPseudonym = hourlyPseudonym,
            timestamp = timestampMillis
        )

        fun aggregateLiveSignals(
            routeId: String,
            reports: List<LiveReportPayload>,
            nowMillis: Long,
            windowMillis: Long = LIVE_SIGNAL_WINDOW_MILLIS
        ): LiveRouteSignalState {
            val activeReports = reports.filter { report ->
                report.routeId == routeId &&
                    report.timestamp <= nowMillis &&
                    (nowMillis - report.timestamp) <= windowMillis
            }
            val latestTimestamp = activeReports.maxOfOrNull { it.timestamp }
            return LiveRouteSignalState(
                activeReportsCount = activeReports.size,
                hasLiveSignal = activeReports.isNotEmpty(),
                latestReportTimestampMillis = latestTimestamp,
                isSyncedWithCloud = true,
                isOfflineOrUnavailable = false
            )
        }

        private fun resolveFirestoreSafely(context: Context): FirebaseFirestore? =
            runCatching {
                val app = FirebaseApp.getApps(context).firstOrNull()
                    ?: FirebaseApp.initializeApp(context)
                app?.let { FirebaseFirestore.getInstance(it) }
            }.getOrNull()
    }
}
