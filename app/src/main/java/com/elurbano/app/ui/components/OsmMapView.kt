package com.elurbano.app.ui.components

import android.graphics.Color as AndroidColor
import android.graphics.Paint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.elurbano.app.model.COATZACOALCOS_REFERENCE_POINT
import com.elurbano.app.model.GeoPointData
import kotlinx.coroutines.delay
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

private const val DEFAULT_MAP_ZOOM = 13.8
private const val USER_GPS_ZOOM = 15.6

private class OsmOverlayState {
    var polyline: Polyline? = null
    var userMarker: Marker? = null
}

@Composable
fun OsmMapView(
    routeTrace: List<GeoPointData>,
    userPoint: GeoPointData,
    isUsingRealLocation: Boolean,
    centerOnUserTrigger: Int,
    isOnline: Boolean,
    onReferenceMarkerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isInitialLoading by remember { mutableStateOf(true) }

    LaunchedEffect(isOnline) {
        if (!isOnline) {
            isInitialLoading = false
        } else {
            delay(1_200L)
            isInitialLoading = false
        }
    }

    val mapView = remember(context) {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            setUseDataConnection(isOnline)
            controller.setZoom(DEFAULT_MAP_ZOOM)
            controller.setCenter(
                GeoPoint(
                    COATZACOALCOS_REFERENCE_POINT.latitude,
                    COATZACOALCOS_REFERENCE_POINT.longitude
                )
            )
        }
    }

    val overlayState = remember(mapView) { OsmOverlayState() }

    LaunchedEffect(isOnline, mapView) {
        mapView.setUseDataConnection(isOnline)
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
            overlayState.polyline = null
            overlayState.userMarker = null
            mapView.overlays.clear()
            mapView.onDetach()
        }
    }

    LaunchedEffect(routeTrace, userPoint, isUsingRealLocation, centerOnUserTrigger) {
        updateTrackingMapOverlays(
            mapView = mapView,
            overlayState = overlayState,
            routeTrace = routeTrace,
            userPoint = userPoint,
            isUsingRealLocation = isUsingRealLocation,
            centerOnUser = centerOnUserTrigger > 0,
            onReferenceMarkerClick = onReferenceMarkerClick
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
        )

        if (!isOnline) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Sin conexión. Mostrando rutas en modo offline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        } else if (isInitialLoading) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Cargando mapa de la ruta...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private fun updateTrackingMapOverlays(
    mapView: MapView,
    overlayState: OsmOverlayState,
    routeTrace: List<GeoPointData>,
    userPoint: GeoPointData,
    isUsingRealLocation: Boolean,
    centerOnUser: Boolean,
    onReferenceMarkerClick: () -> Unit
) {
    val traceGeoPoints = routeTrace.map { GeoPoint(it.latitude, it.longitude) }
    if (traceGeoPoints.isNotEmpty()) {
        val polyline = overlayState.polyline ?: Polyline(mapView).apply {
            outlinePaint.color = AndroidColor.parseColor("#1565C0")
            outlinePaint.strokeWidth = 10f
            outlinePaint.strokeCap = Paint.Cap.ROUND
            outlinePaint.strokeJoin = Paint.Join.ROUND
        }.also { created ->
            overlayState.polyline = created
            mapView.overlays.add(created)
        }
        polyline.setPoints(traceGeoPoints)
    } else {
        overlayState.polyline?.let { existing ->
            mapView.overlays.remove(existing)
            overlayState.polyline = null
        }
    }

    val userGeoPoint = GeoPoint(userPoint.latitude, userPoint.longitude)
    val userMarker = overlayState.userMarker ?: Marker(mapView).apply {
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
    }.also { created ->
        overlayState.userMarker = created
        mapView.overlays.add(created)
    }
    userMarker.position = userGeoPoint
    userMarker.title = if (isUsingRealLocation) "Tu ubicación" else "Parada de referencia"
    userMarker.snippet = if (isUsingRealLocation) {
        "Ubicación GPS actual"
    } else {
        "Parada de referencia (toca para centrar)"
    }
    userMarker.setOnMarkerClickListener { marker, _ ->
        marker.showInfoWindow()
        if (!isUsingRealLocation) {
            onReferenceMarkerClick()
        }
        true
    }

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
