package com.elurbano.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.elurbano.app.data.FirestoreReportRepository
import com.elurbano.app.data.ReportSendResult
import com.elurbano.app.model.BusRoute
import com.elurbano.app.model.PrivacyConsentStore
import com.elurbano.app.model.RouteReportType
import com.elurbano.app.model.TrustProfile
import com.elurbano.app.model.TrustScoreStore
import com.elurbano.app.model.loadRoutesFromAssets

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val privacyConsentStore = remember(context) { PrivacyConsentStore(context) }
    var hasConsentDecision by remember { mutableStateOf(privacyConsentStore.hasDecision()) }
    var privacyAccepted by remember { mutableStateOf(privacyConsentStore.isAccepted()) }
    var showPrivacyDialog by remember { mutableStateOf(!hasConsentDecision) }

    val trustScoreStore = remember(context) { TrustScoreStore(context) }
    val reportRepository = remember(context) { FirestoreReportRepository(context.applicationContext) }
    val coroutineScope = rememberCoroutineScope()
    var trustProfile by remember { mutableStateOf(trustScoreStore.load()) }
    var trustClock by remember { mutableStateOf(System.currentTimeMillis()) }

    val allRoutes = remember { loadRoutesFromAssets(context) }
    var searchQuery by remember { mutableStateOf("") }

    // T001: Simulador de viaje
    var isTravelingInBus by remember { mutableStateOf(false) }
    var currentDetectedRoute by remember { mutableStateOf<BusRoute?>(null) }

    // T004: Reporte activo
    var manuallyConfirmedRoute by remember { mutableStateOf<BusRoute?>(null) }
    var showReportModal by remember { mutableStateOf(false) }
    var modalSuggestedRoute by remember { mutableStateOf<BusRoute?>(null) }
    var userReportSuccessMessage by remember { mutableStateOf<String?>(null) }

    // Navegación entre las 2 pantallas
    var selectedRoute by remember { mutableStateOf<BusRoute?>(null) }

    val reportBlocked = trustProfile.isTemporarilyBlocked(trustClock)

    LaunchedEffect(trustProfile.blockedUntilMillis) {
        val remainingMillis = trustProfile.blockedUntilMillis - System.currentTimeMillis()
        if (trustProfile.score < 20 && remainingMillis > 0) {
            delay(remainingMillis)
            trustProfile = trustScoreStore.load()
            trustClock = System.currentTimeMillis()
        }
    }

    val handlePrivacyDecline = {
        privacyConsentStore.setAccepted(false)
        privacyAccepted = false
        hasConsentDecision = true
        trustScoreStore.clear()
        trustProfile = TrustProfile()
        trustClock = System.currentTimeMillis()
        manuallyConfirmedRoute = null
        showReportModal = false
        showPrivacyDialog = false
        userReportSuccessMessage = "Consulta disponible; participación y reportes desactivados."
    }

    val handlePrivacyAccept = {
        privacyConsentStore.setAccepted(true)
        privacyAccepted = true
        hasConsentDecision = true
        showPrivacyDialog = false
    }

    val submitReport: (BusRoute, RouteReportType) -> Unit = { route, reportType ->
        if (!privacyAccepted) {
            showPrivacyDialog = true
        } else {
            val currentProfile = trustScoreStore.load()
            trustProfile = currentProfile
            trustClock = System.currentTimeMillis()
            if (currentProfile.isTemporarilyBlocked(trustClock)) {
                userReportSuccessMessage = "Reportes pausados temporalmente por el puntaje de confianza."
            } else {
                if (reportType == RouteReportType.ON_BOARD) {
                    manuallyConfirmedRoute = route
                }
                userReportSuccessMessage = "Enviando reporte '${reportType.label}' para ${route.letrero}..."
                coroutineScope.launch {
                    userReportSuccessMessage = when (reportRepository.sendReport(route.id, reportType)) {
                        is ReportSendResult.SentToCloud ->
                            "Reporte '${reportType.label}' enviado en tiempo real para ${route.letrero} (sin GPS)."
                        is ReportSendResult.SavedLocallyOnly ->
                            "Reporte '${reportType.label}' registrado localmente para ${route.letrero}. Sin conexión a la nube; no se compartió GPS."
                        is ReportSendResult.Error ->
                            "No se pudo enviar el reporte para ${route.letrero}. Intenta de nuevo."
                    }
                }
            }
        }
    }

    val openReportDialogFor: (BusRoute?) -> Unit = { suggested ->
        if (!privacyAccepted) {
            showPrivacyDialog = true
        } else {
            val currentProfile = trustScoreStore.load()
            trustProfile = currentProfile
            trustClock = System.currentTimeMillis()
            if (currentProfile.isTemporarilyBlocked(trustClock)) {
                userReportSuccessMessage = "Reportes pausados temporalmente por el puntaje de confianza."
            } else {
                modalSuggestedRoute = suggested
                showReportModal = true
            }
        }
    }

    if (selectedRoute != null) {
        BackHandler {
            selectedRoute = null
        }
    }

    val activeRoute = selectedRoute
    if (activeRoute != null) {
        RouteTrackingScreen(
            route = activeRoute,
            onBack = { selectedRoute = null },
            onOpenPrivacy = { showPrivacyDialog = true },
            reportBlocked = reportBlocked,
            userReportSuccessMessage = userReportSuccessMessage,
            onClearSuccessMessage = { userReportSuccessMessage = null },
            onOpenReportDialog = { openReportDialogFor(activeRoute) },
            reportRepository = reportRepository
        )
    } else {
        RouteListScreen(
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            allRoutes = allRoutes,
            privacyAccepted = privacyAccepted,
            trustProfile = trustProfile,
            reportBlocked = reportBlocked,
            isTravelingInBus = isTravelingInBus,
            currentDetectedRoute = currentDetectedRoute,
            onToggleSimulation = {
                isTravelingInBus = !isTravelingInBus
                currentDetectedRoute = if (isTravelingInBus) allRoutes.firstOrNull() else null
            },
            manuallyConfirmedRoute = manuallyConfirmedRoute,
            onFinalizeManualConfirmation = { manuallyConfirmedRoute = null },
            userReportSuccessMessage = userReportSuccessMessage,
            onClearSuccessMessage = { userReportSuccessMessage = null },
            onOpenPrivacy = { showPrivacyDialog = true },
            onRouteSelected = { selectedRoute = it },
            onQuickSawRoute = { route -> submitReport(route, RouteReportType.JUST_PASSED) },
            onOpenReportModal = { openReportDialogFor(currentDetectedRoute) }
        )
    }

    if (showPrivacyDialog) {
        PrivacyConsentDialog(
            required = !hasConsentDecision,
            accepted = privacyAccepted,
            onAccept = handlePrivacyAccept,
            onDecline = handlePrivacyDecline,
            onDismiss = { if (hasConsentDecision) showPrivacyDialog = false }
        )
    }

    if (showReportModal) {
        ReportModalDialog(
            routes = allRoutes,
            suggestedRoute = modalSuggestedRoute,
            onDismiss = { showReportModal = false },
            onSendReport = { selectedReportRoute, reportType ->
                showReportModal = false
                submitReport(selectedReportRoute, reportType)
            }
        )
    }
}

// ============================================================================
// PANTALLA 1: Catálogo de todas las rutas
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteListScreen(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    allRoutes: List<BusRoute>,
    privacyAccepted: Boolean,
    trustProfile: TrustProfile,
    reportBlocked: Boolean,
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
    val filteredRoutes = remember(searchQuery, allRoutes) {
        if (searchQuery.isBlank()) {
            allRoutes
        } else {
            allRoutes.filter { route ->
                route.name.contains(searchQuery, ignoreCase = true) ||
                    route.letrero.contains(searchQuery, ignoreCase = true) ||
                    route.referenceLabels.any { it.contains(searchQuery, ignoreCase = true) }
            }
        }
    }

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
                            text = "Catálogo Oficial (15 Rutas Coatzacoalcos)",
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
                text = { Text(if (reportBlocked) "Reportes pausados" else "Reportar camión") },
                containerColor = if (reportBlocked) Color(0xFF64748B) else MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF1F5F9))
        ) {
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
                                "Reporte local; no se compartió tu ubicación.",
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
                placeholder = { Text("Buscar ruta o zona (ej. Hidalgo, Quevedo, Dunas...)") },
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Catálogo Base de Rutas (T010 / T011)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )
                Text(
                    text = "${filteredRoutes.size} de ${allRoutes.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B)
                )
            }

            LazyColumn(contentPadding = PaddingValues(bottom = 80.dp)) {
                items(filteredRoutes, key = { it.id }) { route ->
                    RouteCardItem(
                        route = route,
                        reportEnabled = privacyAccepted && !reportBlocked,
                        onClick = { onRouteSelected(route) },
                        onReportThisRoute = { onQuickSawRoute(route) }
                    )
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
                    if (reportBlocked) "Pausa temporal activa" else "Los reportes esperan validación cruzada",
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
                        text = "Ruta: ${detectedRoute.name} • Velocidad: 28 km/h",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF059669)
                    )
                }
            }
            if (!isTravelingInBus) {
                Text(
                    text = "Detección de viaje mediante sensores (T001) sincronizada con el catálogo oficial T010/T011.",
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
                        text = "${route.id} • ${route.name}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF1E293B)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${route.estimatedMinutes} min",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = Color(0xFF1E88E5)
                    )
                    Text(
                        text = "${String.format("%.1f", route.distanceKm)} km",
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
            Row(modifier = Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                route.referenceLabels.forEach { label ->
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
                        tint = if (route.hasLiveSignal) Color(0xFF10B981) else Color.Gray
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${route.activeBusesCount} camión(es) reportados",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (route.hasLiveSignal) Color(0xFF047857) else Color.Gray
                    )
                }
                OutlinedButton(
                    onClick = onReportThisRoute,
                    enabled = reportEnabled,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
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
        mutableStateOf(routes.firstOrNull { it.id == suggestedRoute?.id } ?: routes.first())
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
                    items(routes) { route ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedRoute = route }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = (route.id == selectedRoute.id), onClick = { selectedRoute = route })
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${route.id} - ${route.name}",
                                fontSize = 13.sp,
                                fontWeight = if (route.id == selectedRoute.id) FontWeight.Bold else FontWeight.Normal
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
                    "Este reporte queda en esta pantalla; no se envían ubicación ni datos al servidor.",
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
                Text("En esta versión no se recopila ni transmite ubicación GPS. La ruta y el tipo de reporte permanecen en la pantalla y no son visibles para otras personas. El puntaje y la decisión de consentimiento se guardan en este dispositivo.")
                Text("Un futuro envío en línea requeriría una acción explícita. Los campos previstos son ID de ruta, tipo de reporte, hora, seudónimo horario y, solo si se habilita aparte, ubicación aproximada. Se publicarían únicamente agregados de camiones, nunca la posición de una persona.")
                Text("El seudónimo previsto es SHA-256 del ID local del dispositivo y la hora redondeada; rota cada hora. El ID sin procesar no debe salir del dispositivo. El hash es seudónimo, no anonimización: permite vincular reportes de esa hora.")
                Text("Puedes retirar el consentimiento en cualquier momento. La aplicación no solicita permisos de ubicación mientras no implemente esa función.")
                Text("Aviso integral: antes de activar servicios en línea deben publicarse identidad y contacto del responsable, finalidades y base de tratamiento, datos tratados, destinatarios y transferencias, conservación, medidas de seguridad, derechos ARCO y mecanismos de revocación. Esos datos del responsable aún deben confirmarse.")
            }
        },
        confirmButton = { Button(onClick = onAccept) { Text(if (accepted) "Mantener participación" else "Aceptar participación") } },
        dismissButton = { TextButton(onClick = onDecline) { Text(if (accepted) "Retirar consentimiento" else "No aceptar") } }
    )
}
