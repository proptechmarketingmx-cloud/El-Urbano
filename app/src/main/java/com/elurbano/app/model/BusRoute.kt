package com.elurbano.app.model

/**
 * Modelo de ruta oficial del catálogo dinámico (`catalogo_rutas.json`).
 * Sin datos duros ni trazos GPS embebidos.
 */
data class BusRoute(
    val routeId: String,
    val name: String,
    val zone: String,
    val referencePoints: List<String>,
    val letrero: String,
    val origin: String,
    val destination: String,
    val activeUsersOnBoard: Int = 0,
    val estimatedMinutes: Int? = null,
    val trustStatusLabel: String = "Sin datos suficientes",
    val hasLiveSignal: Boolean = false,
    val letreroBgColorHex: Long = 0xFFFFD600,
    val letreroTextColorHex: Long = 0xFF000000
) {
    val id: String
        get() = routeId

    val referenceLabels: List<String>
        get() = referencePoints

    fun matchesQuery(query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true
        return routeId.contains(trimmed, ignoreCase = true) ||
            name.contains(trimmed, ignoreCase = true) ||
            zone.contains(trimmed, ignoreCase = true) ||
            letrero.contains(trimmed, ignoreCase = true) ||
            referencePoints.any { it.contains(trimmed, ignoreCase = true) }
    }
}
