package com.elurbano.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.elurbano.app.data.FirestoreReportRepository
import com.elurbano.app.data.LiveRouteSignalState
import com.elurbano.app.data.ReportRepository
import com.elurbano.app.model.BusRoute
import com.elurbano.app.model.COATZACOALCOS_REFERENCE_POINT
import com.elurbano.app.model.GeoPointData
import com.elurbano.app.model.loadDemoRouteTracesFromAssets
import com.elurbano.app.ui.components.AdBanner
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File

private const val DEFAULT_MAP_ZOOM = 13.8
private const val USER_GPS_ZOOM = 15.6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteTrackingScreen(
    route: BusRoute,
    onBack: () -> Unit,
    onOpenPrivacy: () -> Unit,
    reportBlocked: Boolean,
    userReportSuccessMessage: String?,
    onClearSuccessMessage: () -> Unit,
    onOpenReportDialog: () -> Unit,
    reportRepository: ReportRepository? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activeRepository = remember(context, reportRepository) {
        reportRepository ?: FirestoreReportRepository(context.applicationContext)
    }
    val liveSignalState by remember(route.id, activeRepository) {
        activeRepository.observeLiveReports(route.id)
    }.collectAsState(initial = LiveRouteSignalState())

    val demoTraces = remember(context) { loadDemoRouteTracesFromAssets(context) }
    val routeTrace = remember(route.id, demoTraces) { demoTraces[route.id].orEmpty() }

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

    val mapView = remember(context) {
        configureOsmdroid(context.applicationContext)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(DEFAULT_MAP_ZOOM)
            controller.setCenter(
                GeoPoint(
                    COATZACOALCOS_REFERENCE_POINT.latitude,
                    COATZACOALCOS_REFERENCE_POINT.longitude
                )
            )
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    LaunchedEffect(route.id, routeTrace, userPoint, isUsingRealLocation, centerOnUserTrigger) {
        updateTrackingMapOverlays(
            mapView = mapView,
            routeTrace = routeTrace,
            userPoint = userPoint,
            isUsingRealLocation = isUsingRealLocation,
            centerOnUser = centerOnUserTrigger > 0,
            onReferenceMarkerClick = requestUserLocation
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mapa de Ruta") },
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
                AndroidView(
                    factory = { mapView },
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
                                    "Ubicación GPS activa"
                                } else {
                                    "Parada de referencia (toca para usar tu ubicación)"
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
                        onOpenReportDialog = onOpenReportDialog,
                        onBack = onBack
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
    onOpenReportDialog: () -> Unit,
    onBack: () -> Unit
) {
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
                    .background(Color(0xFFCBD5E1), RoundedCornerShape(2.dp))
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
                    liveSignalState.hasLiveSignal ->
                        "En vivo • ${liveSignalState.activeReportsCount} reporte(s)"
                    liveSignalState.isOfflineOrUnavailable ->
                        "Modo local (sin conexión nube)"
                    else ->
                        "Sin reportes recientes"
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
                text = "${route.id} • ${route.name}",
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
                Text(
                    text = if (hasDemoTrace) {
                        "Sin reportes recientes para esta ruta. Trazo de demostración (Fase 1)."
                    } else {
                        "Sin reportes recientes para esta ruta. Sin trazo demo cargado; centrado en Coatzacoalcos."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF475569)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Volver")
                }

                Button(
                    onClick = onOpenReportDialog,
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (reportBlocked) Color(0xFF64748B) else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.ThumbUp,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (reportBlocked) "Reportes pausados" else "Reportar esta ruta")
                }
            }
        }
    }
}

private fun configureOsmdroid(appContext: Context) {
    val config = Configuration.getInstance()
    config.userAgentValue = appContext.packageName
    val basePath = File(appContext.cacheDir, "osmdroid").apply { mkdirs() }
    val tileCache = File(basePath, "tiles").apply { mkdirs() }
    config.osmdroidBasePath = basePath
    config.osmdroidTileCache = tileCache
}

private fun updateTrackingMapOverlays(
    mapView: MapView,
    routeTrace: List<GeoPointData>,
    userPoint: GeoPointData,
    isUsingRealLocation: Boolean,
    centerOnUser: Boolean,
    onReferenceMarkerClick: () -> Unit
) {
    mapView.overlays.clear()

    val traceGeoPoints = routeTrace.map { GeoPoint(it.latitude, it.longitude) }
    if (traceGeoPoints.isNotEmpty()) {
        val polyline = Polyline(mapView).apply {
            setPoints(traceGeoPoints)
            outlinePaint.color = AndroidColor.parseColor("#1E88E5")
            outlinePaint.strokeWidth = 10f
            outlinePaint.strokeCap = Paint.Cap.ROUND
            outlinePaint.strokeJoin = Paint.Join.ROUND
        }
        mapView.overlays.add(polyline)
    }

    val userGeoPoint = GeoPoint(userPoint.latitude, userPoint.longitude)
    val userMarker = Marker(mapView).apply {
        position = userGeoPoint
        title = if (isUsingRealLocation) "Tu ubicación" else "Parada de referencia"
        snippet = if (isUsingRealLocation) {
            "Ubicación GPS actual"
        } else {
            "Parada de referencia (toca para usar tu ubicación)"
        }
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        setOnMarkerClickListener { marker, _ ->
            marker.showInfoWindow()
            if (!isUsingRealLocation) {
                onReferenceMarkerClick()
            }
            true
        }
    }
    mapView.overlays.add(userMarker)

    mapView.post {
        if (centerOnUser) {
            mapView.controller.setZoom(if (isUsingRealLocation) USER_GPS_ZOOM else DEFAULT_MAP_ZOOM)
            mapView.controller.animateTo(userGeoPoint)
        } else if (traceGeoPoints.size >= 2) {
            val boundingPoints = traceGeoPoints + userGeoPoint
            val bbox = BoundingBox.fromGeoPoints(boundingPoints)
            mapView.zoomToBoundingBox(bbox, false, 96)
        } else {
            mapView.controller.setZoom(DEFAULT_MAP_ZOOM)
            mapView.controller.setCenter(userGeoPoint)
        }
    }
    mapView.invalidate()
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
