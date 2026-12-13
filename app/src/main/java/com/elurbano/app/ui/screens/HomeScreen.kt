package com.elurbano.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.elurbano.app.model.BusRoute
import com.elurbano.app.model.sampleRoutes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    var routes by remember { mutableStateOf(sampleRoutes) }
    var isTravelingInBus by remember { mutableStateOf(false) }
    var currentDetectedRoute by remember { mutableStateOf<BusRoute?>(null) }
    var showReportModal by remember { mutableStateOf(false) }
    var userReportSuccessMessage by remember { mutableStateOf<String?>(null) }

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
                            text = "Coatzacoalcos • Minatitlán • Allende",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        isTravelingInBus = !isTravelingInBus
                        if (isTravelingInBus) {
                            currentDetectedRoute = routes.first()
                        } else {
                            currentDetectedRoute = null
                        }
                    }) {
                        Icon(
                            imageVector = if (isTravelingInBus) Icons.Default.DirectionsBus else Icons.Default.DirectionsWalk,
                            contentDescription = "Simular sensores T001",
                            tint = if (isTravelingInBus) Color(0xFF10B981) else Color.Gray
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showReportModal = true },
                icon = { Icon(Icons.Default.AddLocation, contentDescription = null) },
                text = { Text("Reportar Camión") },
                containerColor = MaterialTheme.colorScheme.primary,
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
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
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
                        Text(text = msg, color = Color.White, fontWeight = FontWeight.Medium)
                    }
                }
            }

            SensorTripStatusCard(
                isTravelingInBus = isTravelingInBus,
                detectedRoute = currentDetectedRoute,
                onToggleSimulation = {
                    isTravelingInBus = !isTravelingInBus
                    currentDetectedRoute = if (isTravelingInBus) routes.first() else null
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rutas Cercanas en Vivo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )
                Text(
                    text = "${routes.size} activas",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B)
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(routes) { route ->
                    RouteCardItem(
                        route = route,
                        onReportThisRoute = {
                            routes = routes.map {
                                if (it.id == route.id) it.copy(
                                    activeBusesCount = it.activeBusesCount + 1,
                                    estimatedMinutes = maxOf(1, it.estimatedMinutes - 2),
                                    hasLiveSignal = true
                                ) else it
                            }
                            userReportSuccessMessage = "¡Gracias! Reportaste el camión '${route.letrero}'"
                        }
                    )
                }
            }
        }
    }

    if (showReportModal) {
        ReportModalDialog(
            routes = routes,
            onDismiss = { showReportModal = false },
            onSendReport = { selectedRoute, reportType ->
                showReportModal = false
                routes = routes.map {
                    if (it.id == selectedRoute.id) it.copy(
                        activeBusesCount = it.activeBusesCount + 1,
                        hasLiveSignal = true,
                        estimatedMinutes = maxOf(1, it.estimatedMinutes - 3)
                    ) else it
                }
                userReportSuccessMessage = "Reporte '$reportType' enviado para ${selectedRoute.letrero}."
            }
        )
    }
}

@Composable
fun SensorTripStatusCard(
    isTravelingInBus: Boolean,
    detectedRoute: BusRoute?,
    onToggleSimulation: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isTravelingInBus) Color(0xFFECFDF5) else Color.White
        ),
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
                    Text(
                        text = if (isTravelingInBus) "Detener" else "Simular Viaje",
                        fontSize = 12.sp
                    )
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
                    Surface(
                        color = Color(detectedRoute!!.letreroBgColorHex),
                        shape = RoundedCornerShape(4.dp)
                    ) {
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
                        text = "Velocidad promedio: 28 km/h • Patrón de paradas detectado",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF059669)
                    )
                }
            }

            if (!isTravelingInBus) {
                Text(
                    text = "El teléfono usa acelerómetro y velocidad para detectar cuándo abordas un camión automáticamente (T001).",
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
    onReportThisRoute: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                        fontSize = 16.sp,
                        color = Color(route.letreroTextColorHex),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${route.estimatedMinutes} min",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = Color(0xFF1E88E5)
                    )
                    Text(
                        text = "${route.distanceKm} km de distancia",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = route.name,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color(0xFF1E293B)
            )

            Text(
                text = "${route.origin} ➔ ${route.destination}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B)
            )

            Spacer(modifier = Modifier.height(12.dp))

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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ThumbUp,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Lo vi pasar", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun ReportModalDialog(
    routes: List<BusRoute>,
    onDismiss: () -> Unit,
    onSendReport: (BusRoute, String) -> Unit
) {
    var selectedRoute by remember { mutableStateOf(routes.first()) }
    var reportType by remember { mutableStateOf("Voy a bordo") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Reportar Camión (T004)", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = "Selecciona el letrero del camión que ves o abordaste:",
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(12.dp))

                routes.forEach { route ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedRoute = route }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (route.id == selectedRoute.id),
                            onClick = { selectedRoute = route }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = Color(route.letreroBgColorHex),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = route.letrero,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(route.letreroTextColorHex),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(text = "Tipo de reporte:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = (reportType == "Voy a bordo"),
                        onClick = { reportType = "Voy a bordo" },
                        label = { Text("Voy a bordo") }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = (reportType == "Acaba de pasar"),
                        onClick = { reportType = "Acaba de pasar" },
                        label = { Text("Acaba de pasar") }
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSendReport(selectedRoute, reportType) }) {
                Text("Enviar Reporte")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
