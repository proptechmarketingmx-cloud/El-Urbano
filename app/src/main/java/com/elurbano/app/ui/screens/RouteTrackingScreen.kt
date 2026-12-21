package com.elurbano.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elurbano.app.data.FirestoreReportRepository
import com.elurbano.app.data.LiveRouteSignalState
import com.elurbano.app.data.ReportRepository
import com.elurbano.app.model.BusRoute
import com.elurbano.app.model.COATZACOALCOS_REFERENCE_POINT
import com.elurbano.app.model.GeoPointData
import com.elurbano.app.model.RouteReportType
import com.elurbano.app.model.loadDemoRouteTracesFromAssets
import com.elurbano.app.ui.components.AdBanner
import com.elurbano.app.ui.components.OsmMapView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteTrackingScreen(
    route: BusRoute,
    onBack: () -> Unit,
    onOpenPrivacy: () -> Unit,
    reportBlocked: Boolean,
    cooldownRemainingSeconds: Int,
    pendingOfflineCount: Int,
    userReportSuccessMessage: String?,
    onClearSuccessMessage: () -> Unit,
    onSendReport: (RouteReportType) -> Unit,
    reportRepository: ReportRepository? = null
) {
    val context = LocalContext.current
    val activeRepository = remember(context, reportRepository) {
        reportRepository ?: FirestoreReportRepository(context.applicationContext)
    }

    // Se pausa automáticamente cuando la app pasa a background (ON_STOP)
    val liveSignalState by remember(route.routeId, activeRepository) {
        activeRepository.observeLiveReports(route.routeId)
    }.collectAsStateWithLifecycle(
        initialValue = LiveRouteSignalState(),
        minActiveState = Lifecycle.State.STARTED
    )

    val demoTraces = remember(context) { loadDemoRouteTracesFromAssets(context) }
    val routeTrace = remember(route.routeId, demoTraces) { demoTraces[route.routeId].orEmpty() }

    var userPoint by remember { mutableStateOf(COATZACOALCOS_REFERENCE_POINT) }
    var isUsingRealLocation by remember { mutableStateOf(false) }
    var locationNotice by remember { mutableStateOf<String?>(null) }
    var centerOnUserTrigger by remember { mutableIntStateOf(0) }
    val cancellationSignal = remember { mutableStateOf<CancellationSignal?>(null) }

    val resolveDeviceLocation: () -> Unit = {
        cancellationSignal.value?.cancel()
        val signal = CancellationSignal()
        cancellationSignal.value = signal
        fetchDeviceLocation(
            context = context,
            cancellationSignal = signal,
            onSuccess = { realPoint ->
                userPoint = realPoint
                isUsingRealLocation = true
                locationNotice = null
                centerOnUserTrigger++
            },
            onUnavailable = {
                isUsingRealLocation = false
                userPoint = COATZACOALCOS_REFERENCE_POINT
                locationNotice = "No se pudo obtener señal GPS ahora. Mostrando parada de referencia."
                centerOnUserTrigger++
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            resolveDeviceLocation()
        } else {
            isUsingRealLocation = false
            userPoint = COATZACOALCOS_REFERENCE_POINT
            locationNotice = "Permiso de ubicación denegado. Mostrando parada de referencia."
            centerOnUserTrigger++
        }
    }

    val requestUserLocation: () -> Unit = {
        if (hasLocationPermission(context)) {
            resolveDeviceLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cancellationSignal.value?.cancel()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Mapa de Ruta • ${route.routeId}")
                        Text(
                            text = "Zona: ${route.zone}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a rutas")
                    }
                },
                actions = {
                    IconButton(onClick = onOpenPrivacy) {
                        Icon(Icons.Default.Lock, contentDescription = "Privacidad")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                OsmMapView(
                    routeTrace = routeTrace,
                    userPoint = userPoint,
                    isUsingRealLocation = isUsingRealLocation,
                    centerOnUserTrigger = centerOnUserTrigger,
                    onReferenceMarkerClick = requestUserLocation,
                    modifier = Modifier.fillMaxSize()
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.95f),
                        shadowElevation = 4.dp,
                        modifier = Modifier.clickable(onClick = requestUserLocation)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isUsingRealLocation) Icons.Default.MyLocation else Icons.Default.Place,
                                contentDescription = null,
                                tint = if (isUsingRealLocation) Color(0xFF10B981) else Color(0xFF1E88E5),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isUsingRealLocation) {
                                    "Ubicación GPS local activa"
                                } else {
                                    "Parada de referencia (toca para centrar)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF1E293B)
                            )
                        }
                    }

                    locationNotice?.let { notice ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFEF3C7),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { locationNotice = null }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOff,
                                    contentDescription = null,
                                    tint = Color(0xFFB45309),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = notice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF92400E)
                                )
                            }
                        }
                    }

                    userReportSuccessMessage?.let { msg ->
                        ReportFeedbackBanner(message = msg, onClick = onClearSuccessMessage)
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        FloatingActionButton(
                            onClick = requestUserLocation,
                            containerColor = Color.White,
                            contentColor = if (isUsingRealLocation) Color(0xFF10B981) else Color(0xFF1E88E5)
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = "Mi ubicación")
                        }
                    }

                    TrackingBottomSheetCard(
                        route = route,
                        hasDemoTrace = routeTrace.isNotEmpty(),
                        liveSignalState = liveSignalState,
                        reportBlocked = reportBlocked,
                        cooldownRemainingSeconds = cooldownRemainingSeconds,
                        pendingOfflineCount = pendingOfflineCount,
                        onSendReport = onSendReport
                    )
                }
            }

            AdBanner(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun TrackingBottomSheetCard(
    route: BusRoute,
    hasDemoTrace: Boolean,
    liveSignalState: LiveRouteSignalState,
    reportBlocked: Boolean,
    cooldownRemainingSeconds: Int,
    pendingOfflineCount: Int,
    onSendReport: (RouteReportType) -> Unit
) {
    val buttonsEnabled = !reportBlocked && cooldownRemainingSeconds == 0

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = Color.White,
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(40.dp)
                    .height(4.dp)
                    .let { mod ->
                        mod.then(
                            Modifier
                        )
                    }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(route.letreroBgColorHex),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = route.letrero,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = Color(route.letreroTextColorHex),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                val badgeContainerColor = when {
                    liveSignalState.hasLiveSignal -> Color(0xFFDCFCE7)
                    liveSignalState.isOfflineOrUnavailable -> Color(0xFFFEF3C7)
                    else -> Color(0xFFF1F5F9)
                }
                val badgeTextColor = when {
                    liveSignalState.hasLiveSignal -> Color(0xFF166534)
                    liveSignalState.isOfflineOrUnavailable -> Color(0xFF92400E)
                    else -> Color(0xFF475569)
                }
                val badgeText = when {
                    liveSignalState.hasSufficientData && liveSignalState.estimatedMinutes != null ->
                        "ETA ~${liveSignalState.estimatedMinutes} min • ${liveSignalState.activeUsersOnBoard} a bordo"
                    liveSignalState.activeUsersOnBoard > 0 ->
                        "${liveSignalState.activeUsersOnBoard} usuario(s) a bordo (15m)"
                    liveSignalState.isOfflineOrUnavailable ->
                        "Modo offline"
                    else ->
                        "Sin datos suficientes"
                }

                Surface(
                    color = badgeContainerColor,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeTextColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "${route.routeId} • ${route.name}",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = Color(0xFF0F172A)
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                val subtitle = buildString {
                    append(liveSignalState.statusLabel)
                    if (!hasDemoTrace) {
                        append(" • Mapa centrado en Coatzacoalcos")
                    }
                    if (pendingOfflineCount > 0) {
                        append(" • $pendingOfflineCount en cola offline")
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF475569)
                )
            }

            if (cooldownRemainingSeconds > 0) {
                Text(
                    text = "Reporte enviado. Puedes volver a reportar en ${cooldownRemainingSeconds}s.",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF047857),
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Dos botones grandes obligatorios: ON_BOARD y JUST_PASSED
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onSendReport(RouteReportType.ON_BOARD) },
                    enabled = buttonsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsBus,
                        contentDescription = "Reportar voy a bordo",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (cooldownRemainingSeconds > 0) {
                            "Espera ${cooldownRemainingSeconds}s"
                        } else {
                            "ON_BOARD\nVoy a bordo"
                        },
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                FilledTonalButton(
                    onClick = { onSendReport(RouteReportType.JUST_PASSED) },
                    enabled = buttonsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ThumbUp,
                        contentDescription = "Reportar acaba de pasar",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (cooldownRemainingSeconds > 0) {
                            "Espera ${cooldownRemainingSeconds}s"
                        } else {
                            "JUST_PASSED\nAcaba de pasar"
                        },
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun fetchDeviceLocation(
    context: Context,
    cancellationSignal: CancellationSignal,
    onSuccess: (GeoPointData) -> Unit,
    onUnavailable: () -> Unit
) {
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (locationManager == null) {
        onUnavailable()
        return
    }

    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    val lastKnown = providers
        .mapNotNull { provider ->
            runCatching {
                @Suppress("MissingPermission")
                locationManager.getLastKnownLocation(provider)
            }.getOrNull()
        }
        .maxByOrNull(Location::getTime)

    if (lastKnown != null) {
        onSuccess(GeoPointData(lastKnown.latitude, lastKnown.longitude))
        return
    }

    val activeProvider = providers.firstOrNull { provider ->
        runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)
    } ?: LocationManager.GPS_PROVIDER

    runCatching {
        @Suppress("MissingPermission")
        LocationManagerCompat.getCurrentLocation(
            locationManager,
            activeProvider,
            cancellationSignal,
            ContextCompat.getMainExecutor(context)
        ) { location ->
            if (location != null) {
                onSuccess(GeoPointData(location.latitude, location.longitude))
            } else {
                onUnavailable()
            }
        }
    }.onFailure {
        onUnavailable()
    }
}
