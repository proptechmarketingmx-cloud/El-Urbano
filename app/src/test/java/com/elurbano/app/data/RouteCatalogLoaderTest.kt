package com.elurbano.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RouteCatalogLoaderTest {

    private fun loadCatalogJsonFile(): String {
        val candidates = listOf(
            File("src/main/assets/catalogo_rutas.json"),
            File("app/src/main/assets/catalogo_rutas.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("No se encontró app/src/main/assets/catalogo_rutas.json")
        return file.readText(Charsets.UTF_8)
    }

    @Test
    fun parsesFifteenOfficialCoatzacoalcosRoutesWithZonesAndReferencePoints() {
        val routes = RouteCatalogLoader.parseCatalogJson(loadCatalogJsonFile())

        assertEquals(15, routes.size)
        routes.forEach { route ->
            assertTrue(route.routeId.matches(Regex("^R(0[1-9]|1[0-5])$")))
            assertTrue(route.name.isNotBlank())
            assertTrue(route.zone.isNotBlank())
            assertTrue(route.referencePoints.size >= 2)
        }
    }

    @Test
    fun searchByReferencePointsReturnsRoutesPassingThroughUvCampusAndMalecon() {
        val routes = RouteCatalogLoader.parseCatalogJson(loadCatalogJsonFile())

        val uvRoutes = routes.filter { it.matchesQuery("UV Campus") }
        val maleconRoutes = routes.filter { it.matchesQuery("Malecón") }

        assertTrue("Debe haber rutas que pasen por UV Campus", uvRoutes.isNotEmpty())
        assertTrue("Debe haber rutas que pasen por Malecón", maleconRoutes.isNotEmpty())
        assertTrue(uvRoutes.any { it.routeId == "R03" })
        assertTrue(maleconRoutes.any { it.routeId == "R06" })
    }

    @Test
    fun routeColorsAreDeterministicRegardlessOfJsonOrder() {
        val originalRoutes = RouteCatalogLoader.parseCatalogJson(loadCatalogJsonFile())
        val reorderedJson = """
            {
              "routes": [
                {"route_id": "R08", "name": "Zaragoza – Quevedo – Olmeca", "zone": "Olmeca-Costa", "reference_points": ["Zaragoza", "Olmeca"]},
                {"route_id": "R01", "name": "Hidalgo – Central – Tesoro", "zone": "Centro-Poniente", "reference_points": ["Hidalgo", "Tesoro"]}
              ]
            }
        """.trimIndent()
        val reorderedRoutes = RouteCatalogLoader.parseCatalogJson(reorderedJson)

        val originalR01 = originalRoutes.first { it.routeId == "R01" }
        val originalR08 = originalRoutes.first { it.routeId == "R08" }
        val reorderedR01 = reorderedRoutes.first { it.routeId == "R01" }
        val reorderedR08 = reorderedRoutes.first { it.routeId == "R08" }

        assertEquals(originalR01.letreroBgColorHex, reorderedR01.letreroBgColorHex)
        assertEquals(originalR08.letreroBgColorHex, reorderedR08.letreroBgColorHex)
    }
}
