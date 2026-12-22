package com.elurbano.app.data

import android.content.Context
import com.elurbano.app.model.BusRoute
import com.elurbano.app.model.parseJsonValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Carga y cachea en memoria (`StateFlow`) el catálogo oficial de rutas desde
 * `app/src/main/assets/catalogo_rutas.json` en `Dispatchers.IO`.
 */
class RouteCatalogLoader(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private val _routes = MutableStateFlow<List<BusRoute>>(emptyList())
    val routes: StateFlow<List<BusRoute>> = _routes.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError.asStateFlow()

    @Volatile
    private var loaded = false

    fun preload() {
        if (loaded) return
        scope.launch {
            ensureLoaded()
        }
    }

    suspend fun ensureLoaded(): List<BusRoute> {
        if (loaded && _routes.value.isNotEmpty()) {
            return _routes.value
        }
        return withContext(ioDispatcher) {
            if (loaded && _routes.value.isNotEmpty()) {
                return@withContext _routes.value
            }
            _isLoading.value = true
            runCatching {
                val jsonText = appContext.assets.open(CATALOG_ASSET_FILE)
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                parseCatalogJson(jsonText)
            }.onSuccess { parsed ->
                _routes.value = parsed
                _loadError.value = null
                loaded = true
            }.onFailure { error ->
                _routes.value = emptyList()
                _loadError.value = error.message ?: "No se pudo cargar el catálogo de rutas"
            }
            _isLoading.value = false
            _routes.value
        }
    }

    fun validRouteIds(): Set<String> = _routes.value.mapTo(linkedSetOf()) { it.routeId }

    fun availableZones(): List<String> = _routes.value.map { it.zone }.distinct()

    companion object {
        private const val CATALOG_ASSET_FILE = "catalogo_rutas.json"

        @Volatile
        private var instance: RouteCatalogLoader? = null

        fun getInstance(context: Context): RouteCatalogLoader =
            instance ?: synchronized(this) {
                instance ?: RouteCatalogLoader(context.applicationContext).also { instance = it }
            }

        private val ROUTE_COLORS_HEX = listOf(
            0xFFFFD600L, 0xFF00E676L, 0xFFFF5722L, 0xFF29B6F6L,
            0xFFAB47BCL, 0xFFFF7043L, 0xFF26A69AL, 0xFFEC407AL,
            0xFF7E57C2L, 0xFF8D6E63L, 0xFF78909CL, 0xFF66BB6AL,
            0xFFFFA726L, 0xFF26C6DAL, 0xFFD4E157L
        )

        private val DARK_BG_COLORS = setOf(0xFFFF5722L, 0xFFAB47BCL, 0xFF7E57C2L)

        fun parseCatalogJson(jsonText: String): List<BusRoute> {
            val root = parseJsonValue(jsonText) as? Map<*, *>
                ?: throw IllegalArgumentException("JSON raíz inválido en catalogo_rutas.json")
            val routesArray = root["routes"] as? List<*>
                ?: throw IllegalArgumentException("Campo 'routes' faltante en catalogo_rutas.json")
            val result = ArrayList<BusRoute>(routesArray.size)

            for ((i, routeObj) in routesArray.withIndex()) {
                val obj = routeObj as? Map<*, *>
                    ?: throw IllegalArgumentException("Ruta inválida en índice $i")
                val routeId = (obj["route_id"] as? String)?.trim().orEmpty()
                val name = (obj["name"] as? String)?.trim().orEmpty()
                val zone = (obj["zone"] as? String)?.trim().orEmpty()
                val rawPoints = obj["reference_points"] as? List<*>
                    ?: throw IllegalArgumentException("reference_points faltante en $routeId")
                val points = rawPoints.mapNotNull { pointObj ->
                    (pointObj as? String)?.trim()?.takeIf { it.isNotEmpty() }
                }

                require(routeId.isNotEmpty()) { "route_id vacío en índice $i" }
                require(name.isNotEmpty()) { "name vacío en $routeId" }
                require(zone.isNotEmpty()) { "zone vacío en $routeId" }
                require(points.size >= 2) { "reference_points insuficientes en $routeId" }

                val letrero = "${points.first().uppercase()} - ${points.last().uppercase()}"
                val colorIndex = (routeId.hashCode() and Int.MAX_VALUE) % ROUTE_COLORS_HEX.size
                val bgColor = ROUTE_COLORS_HEX[colorIndex]
                val textColor = if (bgColor in DARK_BG_COLORS) 0xFFFFFFFFL else 0xFF000000L

                result.add(
                    BusRoute(
                        routeId = routeId,
                        name = name,
                        zone = zone,
                        referencePoints = points,
                        letrero = letrero,
                        origin = points.first(),
                        destination = points.last(),
                        letreroBgColorHex = bgColor,
                        letreroTextColorHex = textColor
                    )
                )
            }
            return result
        }
    }
}
