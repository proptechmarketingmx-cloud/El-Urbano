package com.elurbano.app.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class LocationPermissionController(
    val requestLocation: () -> Unit
)

/**
 * Gestiona la solicitud de permisos de ubicación en tiempo de ejecución con diálogo
 * de explicación previa (rationale) y redirección a Ajustes si se deniega permanentemente.
 * En Fase 1 (sin permisos GPS en el manifiesto) degrada de forma segura sin fallar en silencio.
 */
@Composable
fun rememberLocationPermissionController(
    onPermissionGranted: () -> Unit,
    onPermissionDenied: (message: String) -> Unit
): LocationPermissionController {
    val context = LocalContext.current
    var showRationaleDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var hasRequestedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onPermissionGranted()
        } else {
            val activity = context.findActivity()
            val canAskAgain = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            if (hasRequestedOnce && !canAskAgain) {
                showSettingsDialog = true
            }
            onPermissionDenied("Permiso de ubicación denegado. Mostrando parada de referencia.")
        }
    }

    val requestLocation: () -> Unit = {
        when {
            !isLocationPermissionDeclaredInManifest(context) -> {
                onPermissionDenied(
                    "Modo Fase 1 sin permiso GPS: mostrando parada de referencia en Coatzacoalcos."
                )
            }
            hasAnyLocationPermission(context) -> {
                onPermissionGranted()
            }
            else -> {
                val activity = context.findActivity()
                val shouldShowRationale = activity != null &&
                    ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    )
                if (shouldShowRationale) {
                    showRationaleDialog = true
                } else {
                    hasRequestedOnce = true
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            }
        }
    }

    if (showRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showRationaleDialog = false },
            title = { Text("Ubicación necesaria") },
            text = {
                Text("Necesitamos tu ubicación para mostrarte las rutas cercanas y centrar el mapa en tu parada.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRationaleDialog = false
                        hasRequestedOnce = true
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showRationaleDialog = false
                        onPermissionDenied("Permiso de ubicación omitido. Mostrando parada de referencia.")
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Permiso denegado") },
            text = {
                Text("El permiso de ubicación fue denegado permanentemente. Puedes habilitarlo desde Ajustes para centrar el mapa en tu posición.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSettingsDialog = false
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        runCatching { context.startActivity(intent) }
                    }
                ) {
                    Text("Ir a Ajustes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    return remember(requestLocation) { LocationPermissionController(requestLocation) }
}

fun hasAnyLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun isLocationPermissionDeclaredInManifest(context: Context): Boolean =
    runCatching {
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val perms = info.requestedPermissions?.toSet().orEmpty()
        Manifest.permission.ACCESS_FINE_LOCATION in perms ||
            Manifest.permission.ACCESS_COARSE_LOCATION in perms
    }.getOrDefault(false)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
