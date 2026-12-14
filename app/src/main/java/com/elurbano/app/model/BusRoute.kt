package com.elurbano.app.model

import android.content.Context
import org.json.JSONObject

data class BusRoute(
    val id: String,
    val letrero: String,
    val name: String,
    val referenceLabels: List<String>,
    val origin: String,
    val destination: String,
    val activeBusesCount: Int,
    val estimatedMinutes: Int,
    val distanceKm: Double,
    val hasLiveSignal: Boolean,
    val letreroBgColorHex: Long = 0xFFFFD600,
    val letreroTextColorHex: Long = 0xFF000000
)

fun loadRoutesFromAssets(context: Context): List<BusRoute> {
    val jsonString = try {
        context.assets.open("catalogo_rutas.json").bufferedReader().use { it.readText() }
    } catch (e: Exception) {
        return sampleRoutes
    }

    val root = JSONObject(jsonString)
    val routesArray = root.getJSONArray("routes")
    val list = mutableListOf<BusRoute>()

    val colorsHex = listOf(
        0xFFFFD600L, 0xFF00E676L, 0xFFFF5722L, 0xFF29B6F6L,
        0xFFAB47BCL, 0xFFFF7043L, 0xFF26A69AL, 0xFFEC407AL,
        0xFF7E57C2L, 0xFF8D6E63L, 0xFF78909CL, 0xFF66BB6AL,
        0xFFFFA726L, 0xFF26C6DAL, 0xFFD4E157L
    )

    for (i in 0 until routesArray.length()) {
        val obj = routesArray.getJSONObject(i)
        val id = obj.getString("id")
        val name = obj.getString("name")
        val labelsArray = obj.getJSONArray("reference_labels")
        val labels = mutableListOf<String>()
        for (j in 0 until labelsArray.length()) {
            labels.add(labelsArray.getString(j))
        }

        val letreroName = if (labels.size >= 2) "${labels.first().uppercase()} - ${labels.last().uppercase()}" else name.uppercase()
        val originName = labels.firstOrNull() ?: "Inicio"
        val destName = labels.lastOrNull() ?: "Fin"

        list.add(
            BusRoute(
                id = id,
                letrero = letreroName,
                name = name,
                referenceLabels = labels,
                origin = originName,
                destination = destName,
                activeBusesCount = (i % 4) + 1,
                estimatedMinutes = 5 + (i * 3) % 20,
                distanceKm = 1.2 + (i * 0.8),
                hasLiveSignal = (i % 2 == 0),
                letreroBgColorHex = colorsHex[i % colorsHex.size],
                letreroTextColorHex = if (colorsHex[i % colorsHex.size] == 0xFFFF5722L || colorsHex[i % colorsHex.size] == 0xFFAB47BCL || colorsHex[i % colorsHex.size] == 0xFF7E57C2L) 0xFFFFFFFFL else 0xFF000000L
            )
        )
    }

    return list
}

val sampleRoutes = listOf(
    BusRoute(
        id = "R01",
        letrero = "HIDALGO - TESORO",
        name = "Hidalgo – Central – Tesoro",
        referenceLabels = listOf("Hidalgo", "Central", "Tesoro"),
        origin = "Hidalgo",
        destination = "Tesoro",
        activeBusesCount = 4,
        estimatedMinutes = 6,
        distanceKm = 1.8,
        hasLiveSignal = true,
        letreroBgColorHex = 0xFFFFD600,
        letreroTextColorHex = 0xFF000000
    )
)
