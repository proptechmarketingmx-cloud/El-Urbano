package com.elurbano.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.elurbano.app.model.BusRoute
import com.elurbano.app.model.RouteReportType
import com.elurbano.app.model.TrustProfile
import com.elurbano.app.ui.viewmodel.ElUrbanoViewModel

@Composable
fun HomeScreen(viewModel: ElUrbanoViewModel = viewModel()) {
    val allRoutes by viewModel.routes.collectAsStateWithLifecycle()
    val filteredRoutes by viewModel.filteredRoutes.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val availableZones by viewModel.availableZones.collectAsStateWithLifecycle()
    val selectedZone by viewModel.selectedZone.collectAsStateWithLifecycle()
    val hasConsentDecision by viewModel.hasConsentDecision.collectAsStateWithLifecycle()
    val privacyAccepted by viewModel.privacyAccepted.collectAsStateWithLifecycle()
    val showPrivacyDialog by viewModel.showPrivacyDialog.collectAsStateWithLifecycle()
    val trustProfile by viewModel.trustProfile.collectAsStateWithLifecycle()
    val cooldownRemainingSeconds by viewModel.cooldownRemainingSeconds.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val manuallyConfirmedRoute by viewModel.manuallyConfirmedRoute.collectAsStateWithLifecycle()
    val isCatalogLoading by viewModel.isCatalogLoading.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val pendingOfflineCount by viewModel.pendingReportsCount.collectAsStateWithLifecycle()

    var isTravelingInBus by remember { mutableStateOf(false) }
    var currentDetectedRoute by remember { mutableStateOf<BusRoute?>(null) }
    var showReportModal by remember { mutableStateOf(false) }
    var modalSuggestedRoute by remember { mutableStateOf<BusRoute?>(null) }
    var selectedRoute by remember { mutableStateOf<BusRoute?>(null) }

    val reportBlocked = trustProfile.isTemporarilyBlocked(System.currentTimeMillis())

    if (selectedRoute != null) {
        BackHandler {
            selectedRoute = null
        }
    }

    val activeRoute = selectedRoute
    if (activeRoute != null) {
        val liveRoute = allRoutes.firstOrNull { it.routeId == activeRoute.routeId } ?: activeRoute
        RouteTrackingScreen(
            route = liveRoute,
            isOnline = isOnline,
            onBack = { selectedRoute = null },
            onOpenPrivacy = { viewModel.openPrivacyDialog() },
            reportBlocked = reportBlocked,
            cooldownRemainingSeconds = cooldownRemainingSeconds,
            pendingOfflineCount = pendingOfflineCount,
            userReportSuccessMessage = feedbackMessage,
            onClearSuccessMessage = { viewModel.clearFeedbackMessage() },
            onSendReport = { reportType -> viewModel.sendReport(liveRoute, reportType) },
            reportRepository = viewModel.reportRepository
        )
    } else {
        RouteListScreen(
            searchQuery = searchQuery,
            onSearchQueryChange = viewModel::updateSearchQuery,
            availableZones = availableZones,
            selectedZone = selectedZone,
            onSelectZone = viewModel::selectZone,
            allRoutesCount = allRoutes.size,
            filteredRoutes = filteredRoutes,
            isCatalogLoading = isCatalogLoading,
            isOnline = isOnline,
            pendingOfflineCount = pendingOfflineCount,
            privacyAccepted = privacyAccepted,
            trustProfile = trustProfile,
            reportBlocked = reportBlocked,
            cooldownRemainingSeconds = cooldownRemainingSeconds,
            isTravelingInBus = isTravelingInBus,
            currentDetectedRoute = currentDetectedRoute,
            onToggleSimulation = {
                isTravelingInBus = !isTravelingInBus
                currentDetectedRoute = if (isTravelingInBus) allRoutes.firstOrNull() else null
            },
            manuallyConfirmedRoute = manuallyConfirmedRoute,
            onFinalizeManualConfirmation = viewModel::finalizeManualConfirmation,
            userReportSuccessMessage = feedbackMessage,
            onClearSuccessMessage = viewModel::clearFeedbackMessage,
            onOpenPrivacy = viewModel::openPrivacyDialog,
            onRouteSelected = { selectedRoute = it },
            onQuickSawRoute = { route -> viewModel.sendReport(route, RouteReportType.JUST_PASSED) },
            onOpenReportModal = {
                if (!privacyAccepted) {
                    viewModel.openPrivacyDialog()
                } else if (!reportBlocked && cooldownRemainingSeconds == 0 && allRoutes.isNotEmpty()) {
                    modalSuggestedRoute = currentDetectedRoute
                    showReportModal = true
                }
            }
        )
    }

    if (showPrivacyDialog) {
        PrivacyConsentDialog(
            required = !hasConsentDecision,
            accepted = privacyAccepted,
            onAccept = viewModel::acceptPrivacy,
            onDecline = viewModel::declinePrivacy,
            onDismiss = viewModel::dismissPrivacyDialog
        )
    }

    if (showReportModal && allRoutes.isNotEmpty()) {
        ReportModalDialog(
            routes = allRoutes,
            suggestedRoute = modalSuggestedRoute,
            onDismiss = { showReportModal = false },
            onSendReport = { selectedReportRoute, reportType ->
                showReportModal = false
                viewModel.sendReport(selectedReportRoute, reportType)
            }
        )
    }
}

// ============================================================================
// PANTALLA 1: Catálogo dinámico de todas las rutas
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteListScreen(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    availableZones: List<String>,
    selectedZone: String?,
    onSelectZone: (String?) -> Unit,
    allRoutesCount: Int,
    filteredRoutes: List<BusRoute>,
    isCatalogLoading: Boolean,
    isOnline: Boolean,
    pendingOfflineCount: Int,
    privacyAccepted: Boolean,
    trustProfile: TrustProfile,
    reportBlocked: Boolean,
    cooldownRemainingSeconds: Int,
    isTravelingInBus: Boolean,
    currentDetectedRoute: BusRoute?,
    onToggleSimulation: () -> Unit,
    manuallyConfirmedRoute: BusRoute?,
    onFinalizeManualConfirmation: () -> Unit,
    userReportSuccessMessage: String?,
    onClearSuccessMessage: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onRouteSelected: (BusRoute) -> Unit,
    onQuickSawRoute: (BusRoute) -> Unit,
    onOpenReportModal: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "EL URBANO",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Catálogo Coatzacoalcos (${allRoutesCount} Rutas)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenPrivacy) {
                        Icon(Icons.Default.Lock, contentDescription = "Privacidad y consentimiento")
                    }
                    IconButton(onClick = onToggleSimulation) {
                        Icon(
                            imageVector = if (isTravelingInBus) Icons.Default.DirectionsBus else Icons.AutoMirrored.Filled.DirectionsWalk,
                            contentDescription = "Simular sensores T001",
                            tint = if (isTravelingInBus) Color(0xFF10B981) else Color.Gray
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenReportModal,
                icon = { Icon(Icons.Default.AddLocation, contentDescription = null) },
                text = {
                    Text(
                        when {
                            reportBlocked -> "Reportes pausados"
                            cooldownRemainingSeconds > 0 -> "Espera ${cooldownRemainingSeconds}s"
                            else -> "Reportar camión"
                        }
                    )
                },
                containerColor = if (reportBlocked || cooldownRemainingSeconds > 0) Color(0xFF64748B) else MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "⚠️ Datos de demostración (Fase 1)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (!isOnline || pendingOfflineCount > 0) {
                Surface(
                    color = Color(0xFFFEF3C7),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (!isOnline) {
                            "Sin conexión. Reportes pendientes en cola Room: $pendingOfflineCount"
                        } else {
                            "Sincronizando $pendingOfflineCount reporte(s) en cola Room..."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF92400E),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            userReportSuccessMessage?.let { msg ->
                ReportFeedbackBanner(message = msg, onClick = onClearSuccessMessage)
            }

            if (privacyAccepted) {
                TrustScoreSummary(trustProfile, reportBlocked)
            }

            SensorTripStatusCard(
                isTravelingInBus = isTravelingInBus,
                detectedRoute = currentDetectedRoute,
                onToggleSimulation = onToggleSimulation
            )

            manuallyConfirmedRoute?.let { route ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Confirmaste que vas a bordo", fontWeight = FontWeight.Bold)
                            Text(route.name, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Reporte ciudadano sin GPS crudo.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF475569)
                            )
                        }
                        TextButton(onClick = onFinalizeManualConfirmation) {
                            Text("Finalizar")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                placeholder = { Text("Buscar por ruta o referencia (ej. UV Campus, Malecón...)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                )
            )

            if (availableZones.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedZone == null,
                            onClick = { onSelectZone(null) },
                            label = { Text("Todas las zonas") }
                        )
                    }
                    items(availableZones, key = { it }) { zone ->
                        FilterChip(
                            selected = selectedZone == zone,
                            onClick = { onSelectZone(if (selectedZone == zone) null else zone) },
                            label = { Text(zone) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Catálogo Dinámico de Rutas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )
                Text(
                    text = "${filteredRoutes.size} de $allRoutesCount",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B)
                )
            }

            when {
                isCatalogLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                filteredRoutes.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No se encontraron rutas para \"$searchQuery\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF64748B)
                        )
                    }
                }
                else -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = 80.dp)) {
                        items(filteredRoutes, key = { it.routeId }) { route ->
                            RouteCardItem(
                                route = route,
                                reportEnabled = privacyAccepted && !reportBlocked && cooldownRemainingSeconds == 0,
                                onClick = { onRouteSelected(route) },
                                onReportThisRoute = { onQuickSawRoute(route) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// Componentes Auxiliares
// ============================================================================
@Composable
internal fun ReportFeedbackBanner(message: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color(0xFF10B981))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = message, color = Color.White, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun TrustScoreSummary(profile: TrustProfile, reportBlocked: Boolean) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Confianza de reportes", fontWeight = FontWeight.SemiBold)
                Text(
                    if (reportBlocked) "Pausa temporal activa" else "Validación ponderada en tiempo real",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reportBlocked) Color(0xFFB91C1C) else Color(0xFF64748B)
                )
            }
            Text("${profile.score}/100", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SensorTripStatusCard(isTravelingInBus: Boolean, detectedRoute: BusRoute?, onToggleSimulation: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (isTravelingInBus) Color(0xFFECFDF5) else Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isTravelingInBus) Color(0xFF10B981) else Color(0xFF94A3B8))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isTravelingInBus) "Sensor T001: Viaje Detectado" else "Estado del Usuario: En Parada",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (isTravelingInBus) Color(0xFF065F46) else Color(0xFF334155)
                    )
                }
                TextButton(onClick = onToggleSimulation) {
                    Text(text = if (isTravelingInBus) "Detener" else "Simular Viaje", fontSize = 12.sp)
                }
            }
            AnimatedVisibility(visible = isTravelingInBus && detectedRoute != null) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        text = "Vas a bordo de un camión de la ruta:",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF047857)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(color = Color(detectedRoute!!.letreroBgColorHex), shape = RoundedCornerShape(4.dp)) {
                        Text(
                            text = detectedRoute.letrero,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = Color(detectedRoute.letreroTextColorHex),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Ruta: ${detectedRoute.name} • Zona: ${detectedRoute.zone}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF059669)
                    )
                }
            }
            if (!isTravelingInBus) {
                Text(
                    text = "Catálogo dinámico cargado en memoria y señales en tiempo real por zona.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
fun RouteCardItem(
    route: BusRoute,
    reportEnabled: Boolean = true,
    onClick: () -> Unit,
    onReportThisRoute: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(color = Color(route.letreroBgColorHex), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = route.letrero,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = Color(route.letreroTextColorHex),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${route.routeId} • ${route.name}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF1E293B)
                    )
                    Text(
                        text = "Zona: ${route.zone}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = route.estimatedMinutes?.let { "~$it min" } ?: "Sin ETA",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = if (route.estimatedMinutes != null) Color(0xFF1E88E5) else Color(0xFF64748B)
                    )
                    Text(
                        text = route.trustStatusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B)
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Ver seguimiento",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(
                modifier = Modifier.padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(route.referencePoints, key = { "${route.routeId}-$it" }) { label ->
                    SuggestionChip(onClick = {}, label = { Text(label, fontSize = 11.sp) })
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DirectionsBus,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (route.activeUsersOnBoard > 0) Color(0xFF10B981) else Color.Gray
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${route.activeUsersOnBoard} usuario(s) a bordo (15m)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (route.activeUsersOnBoard > 0) Color(0xFF047857) else Color.Gray
                    )
                }
                OutlinedButton(
                    onClick = onReportThisRoute,
                    enabled = reportEnabled,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(imageVector = Icons.Default.ThumbUp, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Lo vi pasar", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ReportModalDialog(
    routes: List<BusRoute>,
    suggestedRoute: BusRoute?,
    onDismiss: () -> Unit,
    onSendReport: (BusRoute, RouteReportType) -> Unit
) {
    var selectedRoute by remember(routes, suggestedRoute) {
        mutableStateOf(routes.firstOrNull { it.routeId == suggestedRoute?.routeId } ?: routes.first())
    }
    var reportType by remember { mutableStateOf(RouteReportType.ON_BOARD) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Reportar camión", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                suggestedRoute?.let {
                    Text("Sugerencia de viaje: ${it.name}", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text("Elige la ruta que aparece en el letrero:", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.height(200.dp)) {
                    items(routes, key = { it.routeId }) { route ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable { selectedRoute = route }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = (route.routeId == selectedRoute.routeId), onClick = { selectedRoute = route })
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${route.routeId} - ${route.name}",
                                fontSize = 13.sp,
                                fontWeight = if (route.routeId == selectedRoute.routeId) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "¿Qué quieres reportar?", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = (reportType == RouteReportType.ON_BOARD),
                        onClick = { reportType = RouteReportType.ON_BOARD },
                        label = { Text(RouteReportType.ON_BOARD.label) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = (reportType == RouteReportType.JUST_PASSED),
                        onClick = { reportType = RouteReportType.JUST_PASSED },
                        label = { Text(RouteReportType.JUST_PASSED.label) }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Se enviarán únicamente ruta, tipo, zona, hora y seudónimo rotativo (sin GPS crudo).",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B)
                )
            }
        },
        confirmButton = { Button(onClick = { onSendReport(selectedRoute, reportType) }) { Text("Registrar reporte") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun PrivacyConsentDialog(
    required: Boolean,
    accepted: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!required) onDismiss() },
        title = { Text("Privacidad y participación") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Puedes consultar rutas sin aceptar. La participación y los reportes requieren tu consentimiento y puedes retirarlo desde el candado de esta pantalla.")
                Text("Los reportes ciudadanos envían únicamente route_id, report_type, hourly_pseudonym, timestamp y zone. No se recopila ni transmite ubicación GPS cruda.")
                Text("El seudónimo horario es SHA-256 de un UUID aleatorio guardado de forma cifrada (EncryptedSharedPreferences) más la hora redondeada; rota cada hora.")
                Text("Si no tienes conexión, el reporte se encola localmente en Room y se reintenta automáticamente al recuperar red.")
            }
        },
        confirmButton = { Button(onClick = onAccept) { Text(if (accepted) "Mantener participación" else "Aceptar participación") } },
        dismissButton = { TextButton(onClick = onDecline) { Text(if (accepted) "Retirar consentimiento" else "No aceptar") } }
    )
}
