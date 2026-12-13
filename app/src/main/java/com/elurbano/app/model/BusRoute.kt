package com.elurbano.app.model

data class BusRoute(
    val id: String,
    val letrero: String,
    val name: String,
    val routeType: String,
    val origin: String,
    val destination: String,
    val activeBusesCount: Int,
    val estimatedMinutes: Int,
    val distanceKm: Double,
    val hasLiveSignal: Boolean,
    val letreroBgColorHex: Long = 0xFFFFEB3B,
    val letreroTextColorHex: Long = 0xFF000000
)

val sampleRoutes = listOf(
    BusRoute(
        id = "R01",
        letrero = "MINA DIRECTO",
        name = "Coatzacoalcos - Minatitlán",
        routeType = "Pista Directo",
        origin = "Centro Coatzacoalcos",
        destination = "Central Minatitlán",
        activeBusesCount = 4,
        estimatedMinutes = 6,
        distanceKm = 1.8,
        hasLiveSignal = true,
        letreroBgColorHex = 0xFFFFD600,
        letreroTextColorHex = 0xFF000000
    ),
    BusRoute(
        id = "R02",
        letrero = "CENTRO - LOMAS",
        name = "Lomas de Barrillas por Av. Universidad",
        routeType = "Av. Universidad",
        origin = "Centro",
        destination = "Lomas de Barrillas",
        activeBusesCount = 3,
        estimatedMinutes = 11,
        distanceKm = 3.2,
        hasLiveSignal = true,
        letreroBgColorHex = 0xFF00E676,
        letreroTextColorHex = 0xFF000000
    ),
    BusRoute(
        id = "R03",
        letrero = "ALLENDE PASO",
        name = "Coatzacoalcos - Villa Allende",
        routeType = "Paso por Túnel / Pajaritos",
        origin = "Paso de Lanchas",
        destination = "Ferry Villa Allende",
        activeBusesCount = 2,
        estimatedMinutes = 15,
        distanceKm = 4.5,
        hasLiveSignal = false,
        letreroBgColorHex = 0xFFFF5722,
        letreroTextColorHex = 0xFFFFFFFF
    ),
    BusRoute(
        id = "R04",
        letrero = "JURÍDICO - TENECHAPA",
        name = "Ruta Olmecas - Ciudad Jurídica",
        routeType = "Av. John Spark",
        origin = "Ciudad Jurídica",
        destination = "Fracc. Ciudad Olmecas",
        activeBusesCount = 1,
        estimatedMinutes = 22,
        distanceKm = 7.1,
        hasLiveSignal = true,
        letreroBgColorHex = 0xFF29B6F6,
        letreroTextColorHex = 0xFF000000
    )
)
