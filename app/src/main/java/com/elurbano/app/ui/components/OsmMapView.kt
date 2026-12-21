package com.elurbano.app.ui.components

import android.graphics.Color as AndroidColor
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.elurbano.app.model.COATZACOALCOS_REFERENCE_POINT
import com.elurbano.app.model.GeoPointData
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

private const val DEFAULT_MAP_ZOOM = 13.8
private const val USER_GPS_ZOOM = 15.6

@Composable
fun OsmMapView(
    routeTrace: List<GeoPointData>,
    userPoint: GeoPointData,
    isUsingRealLocation: Boolean,
    centerOnUserTrigger: Int,
    onReferenceMarkerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember(context) {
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
            mapView.overlays.clear()
            mapView.onDetach()
        }
    }

    LaunchedEffect(routeTrace, userPoint, isUsingRealLocation, centerOnUserTrigger) {
        updateTrackingMapOverlays(
            mapView = mapView,
            routeTrace = routeTrace,
            userPoint = userPoint,
            isUsingRealLocation = isUsingRealLocation,
            centerOnUser = centerOnUserTrigger > 0,
            onReferenceMarkerClick = onReferenceMarkerClick
        )
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier
    )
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
