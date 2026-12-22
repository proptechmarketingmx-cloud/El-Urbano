package com.elurbano.app.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.elurbano.app.data.FirestoreReportRepository
import com.elurbano.app.data.LiveRouteSignalState
import com.elurbano.app.data.ReportRepository
import com.elurbano.app.data.ReportSendResult
import com.elurbano.app.data.RouteCatalogLoader
import com.elurbano.app.data.local.NetworkConnectivityMonitor
import com.elurbano.app.model.BusRoute
import com.elurbano.app.model.PrivacyConsentStore
import com.elurbano.app.model.RouteReportType
import com.elurbano.app.model.RouteTrustEngine
import com.elurbano.app.model.TrustProfile
import com.elurbano.app.model.TrustReportSample
import com.elurbano.app.model.TrustScoreStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val REPORT_COOLDOWN_SECONDS = 30

@Immutable
data class RouteListUiState(
    val searchQuery: String = "",
    val availableZones: List<String> = emptyList(),
    val selectedZone: String? = null,
    val allRoutesCount: Int = 0,
    val filteredRoutes: List<BusRoute> = emptyList(),
    val isCatalogLoading: Boolean = false,
    val isOnline: Boolean = true,
    val pendingOfflineCount: Int = 0,
    val privacyAccepted: Boolean = false,
    val trustProfile: TrustProfile = TrustProfile(),
    val reportBlocked: Boolean = false,
    val cooldownRemainingSeconds: Int = 0,
    val isTravelingInBus: Boolean = false,
    val currentDetectedRoute: BusRoute? = null,
    val manuallyConfirmedRoute: BusRoute? = null,
    val feedbackMessage: String? = null
)

@Immutable
data class RouteListActions(
    val onSearchQueryChange: (String) -> Unit,
    val onSelectZone: (String?) -> Unit,
    val onToggleSimulation: () -> Unit,
    val onFinalizeManualConfirmation: () -> Unit,
    val onClearFeedbackMessage: () -> Unit,
    val onOpenPrivacy: () -> Unit,
    val onRouteSelected: (BusRoute) -> Unit,
    val onQuickSawRoute: (BusRoute) -> Unit,
    val onOpenReportModal: () -> Unit
)

@OptIn(ExperimentalCoroutinesApi::class)
class ElUrbanoViewModel(application: Application) : AndroidViewModel(application) {

    private val catalogLoader = RouteCatalogLoader.getInstance(application)
    private val privacyConsentStore = PrivacyConsentStore(application)
    private val trustScoreStore = TrustScoreStore(application)
    private val connectivityMonitor = NetworkConnectivityMonitor(application)
    val reportRepository: ReportRepository = FirestoreReportRepository(application)

    private val _searchQuery = MutableStateFlow("")
    private val _selectedZone = MutableStateFlow<String?>(null)
    private val _hasConsentDecision = MutableStateFlow(privacyConsentStore.hasDecision())
    val hasConsentDecision: StateFlow<Boolean> = _hasConsentDecision.asStateFlow()

    private val _privacyAccepted = MutableStateFlow(privacyConsentStore.isAccepted())
    val privacyAccepted: StateFlow<Boolean> = _privacyAccepted.asStateFlow()

    private val _showPrivacyDialog = MutableStateFlow(!privacyConsentStore.hasDecision())
    val showPrivacyDialog: StateFlow<Boolean> = _showPrivacyDialog.asStateFlow()

    private val _trustProfile = MutableStateFlow(trustScoreStore.load())
    private val _cooldownRemainingSeconds = MutableStateFlow(0)
    val cooldownRemainingSeconds: StateFlow<Int> = _cooldownRemainingSeconds.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _manuallyConfirmedRoute = MutableStateFlow<BusRoute?>(null)
    private val _isTravelingInBus = MutableStateFlow(false)

    val isOnline: StateFlow<Boolean> = connectivityMonitor.observeIsOnline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), connectivityMonitor.isOnline())

    val pendingReportsCount: StateFlow<Int> = reportRepository.observePendingReportsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val availableZones: StateFlow<List<String>> = combine(catalogLoader.routes) { (routes) ->
        routes.map { it.zone }.distinct()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val zoneReportsFlow: Flow<Map<String, List<TrustReportSample>>> =
        combine(_selectedZone, catalogLoader.routes) { chosenZone, routes ->
            chosenZone ?: routes.firstOrNull()?.zone
        }.flatMapLatest { activeZone ->
            if (activeZone.isNullOrBlank()) {
                flowOf(emptyMap())
            } else {
                reportRepository.observeReportsByZone(activeZone)
            }
        }

    val routes: StateFlow<List<BusRoute>> = combine(
        catalogLoader.routes,
        zoneReportsFlow
    ) { catalogRoutes, reportsByRoute ->
        val nowMillis = System.currentTimeMillis()
        catalogRoutes.map { route ->
            val samples = reportsByRoute[route.routeId].orEmpty()
            val metrics = RouteTrustEngine.evaluateRoute(
                routeId = route.routeId,
                reports = samples,
                nowMillis = nowMillis
            )
            route.copy(
                activeUsersOnBoard = metrics.activeUsersOnBoard,
                estimatedMinutes = metrics.estimatedMinutes,
                trustStatusLabel = metrics.statusMessage,
                hasLiveSignal = metrics.activeUsersOnBoard > 0 ||
                    (metrics.hasSufficientData && metrics.estimatedMinutes != null)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val filteredRoutes: Flow<List<BusRoute>> = combine(
        routes,
        _searchQuery,
        _selectedZone
    ) { allRoutes, query, zone ->
        allRoutes.filter { route ->
            val matchesZone = zone == null || route.zone == zone
            matchesZone && route.matchesQuery(query)
        }
    }

    private data class FilterSlice(
        val searchQuery: String,
        val availableZones: List<String>,
        val selectedZone: String?,
        val allRoutes: List<BusRoute>,
        val filteredRoutes: List<BusRoute>
    )

    private data class StatusSlice(
        val isCatalogLoading: Boolean,
        val isOnline: Boolean,
        val pendingOfflineCount: Int,
        val privacyAccepted: Boolean,
        val trustProfile: TrustProfile
    )

    private data class InteractionSlice(
        val cooldownRemainingSeconds: Int,
        val isTravelingInBus: Boolean,
        val manuallyConfirmedRoute: BusRoute?,
        val feedbackMessage: String?
    )

    private val filterSliceFlow = combine(
        _searchQuery,
        availableZones,
        _selectedZone,
        routes,
        filteredRoutes
    ) { query, zones, selectedZone, allRoutes, filtered ->
        FilterSlice(query, zones, selectedZone, allRoutes, filtered)
    }

    private val statusSliceFlow = combine(
        catalogLoader.isLoading,
        isOnline,
        pendingReportsCount,
        _privacyAccepted,
        _trustProfile
    ) { loading, online, pendingCount, accepted, profile ->
        StatusSlice(loading, online, pendingCount, accepted, profile)
    }

    private val interactionSliceFlow = combine(
        _cooldownRemainingSeconds,
        _isTravelingInBus,
        _manuallyConfirmedRoute,
        _feedbackMessage
    ) { cooldown, traveling, confirmedRoute, message ->
        InteractionSlice(cooldown, traveling, confirmedRoute, message)
    }

    val routeListUiState: StateFlow<RouteListUiState> = combine(
        filterSliceFlow,
        statusSliceFlow,
        interactionSliceFlow
    ) { filterSlice, statusSlice, interactionSlice ->
        val blocked = statusSlice.trustProfile.isTemporarilyBlocked(System.currentTimeMillis())
        RouteListUiState(
            searchQuery = filterSlice.searchQuery,
            availableZones = filterSlice.availableZones,
            selectedZone = filterSlice.selectedZone,
            allRoutesCount = filterSlice.allRoutes.size,
            filteredRoutes = filterSlice.filteredRoutes,
            isCatalogLoading = statusSlice.isCatalogLoading,
            isOnline = statusSlice.isOnline,
            pendingOfflineCount = statusSlice.pendingOfflineCount,
            privacyAccepted = statusSlice.privacyAccepted,
            trustProfile = statusSlice.trustProfile,
            reportBlocked = blocked,
            cooldownRemainingSeconds = interactionSlice.cooldownRemainingSeconds,
            isTravelingInBus = interactionSlice.isTravelingInBus,
            currentDetectedRoute = if (interactionSlice.isTravelingInBus) {
                filterSlice.allRoutes.firstOrNull()
            } else {
                null
            },
            manuallyConfirmedRoute = interactionSlice.manuallyConfirmedRoute,
            feedbackMessage = interactionSlice.feedbackMessage
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RouteListUiState())

    private var cooldownJob: Job? = null

    init {
        viewModelScope.launch {
            catalogLoader.ensureLoaded()
        }
        viewModelScope.launch {
            isOnline.collect { online ->
                if (online) {
                    val flushed = reportRepository.flushPendingReports()
                    if (flushed > 0) {
                        _feedbackMessage.value = "Conexión recuperada: $flushed reporte(s) pendiente(s) enviados."
                    }
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectZone(zone: String?) {
        _selectedZone.value = zone
    }

    fun toggleSimulation() {
        _isTravelingInBus.value = !_isTravelingInBus.value
    }

    fun openPrivacyDialog() {
        _showPrivacyDialog.value = true
    }

    fun dismissPrivacyDialog() {
        if (_hasConsentDecision.value) {
            _showPrivacyDialog.value = false
        }
    }

    fun acceptPrivacy() {
        privacyConsentStore.setAccepted(true)
        _privacyAccepted.value = true
        _hasConsentDecision.value = true
        _showPrivacyDialog.value = false
    }

    fun declinePrivacy() {
        privacyConsentStore.setAccepted(false)
        _privacyAccepted.value = false
        _hasConsentDecision.value = true
        trustScoreStore.clear()
        _trustProfile.value = TrustProfile()
        _manuallyConfirmedRoute.value = null
        _showPrivacyDialog.value = false
        _feedbackMessage.value = "Consulta disponible; participación y reportes desactivados."
    }

    fun finalizeManualConfirmation() {
        _manuallyConfirmedRoute.value = null
    }

    fun clearFeedbackMessage() {
        _feedbackMessage.value = null
    }

    fun observeRouteLiveState(routeId: String): Flow<LiveRouteSignalState> =
        reportRepository.observeLiveReports(routeId)

    fun sendReport(route: BusRoute, reportType: RouteReportType) {
        if (!_privacyAccepted.value) {
            _showPrivacyDialog.value = true
            return
        }
        if (_cooldownRemainingSeconds.value > 0) {
            _feedbackMessage.value = "Espera ${_cooldownRemainingSeconds.value}s antes de enviar otro reporte."
            return
        }

        val currentProfile = trustScoreStore.load()
        _trustProfile.value = currentProfile
        if (currentProfile.isTemporarilyBlocked(System.currentTimeMillis())) {
            _feedbackMessage.value = "Reportes pausados temporalmente por el puntaje de confianza."
            return
        }

        if (reportType == RouteReportType.ON_BOARD) {
            _manuallyConfirmedRoute.value = route
        }

        startCooldown()

        viewModelScope.launch {
            _feedbackMessage.value = when (
                val result = reportRepository.sendReport(
                    routeId = route.routeId,
                    reportType = reportType,
                    zone = route.zone
                )
            ) {
                is ReportSendResult.SentToCloud ->
                    "Reporte enviado (${reportType.label}) para ${route.letrero}."
                is ReportSendResult.QueuedOffline ->
                    "Reporte enviado (encolado offline para ${route.letrero}). Se sincronizará al recuperar red."
                is ReportSendResult.Error ->
                    "Error al procesar reporte: ${result.reason}"
            }
        }
    }

    private fun startCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (remaining in REPORT_COOLDOWN_SECONDS downTo 1) {
                _cooldownRemainingSeconds.value = remaining
                delay(1_000L)
            }
            _cooldownRemainingSeconds.value = 0
        }
    }
}
