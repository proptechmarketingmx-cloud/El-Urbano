package com.elurbano.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoRouteTraceTest {
    @Test
    fun parsesLineStringCoordinatesConvertingLonLatToLatLon() {
        val geoJson = """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "properties": { "route_id": "R01" },
                  "geometry": {
                    "type": "LineString",
                    "coordinates": [[-94.4152, 18.1488], [-94.4692, 18.1346]]
                  }
                }
              ]
            }
        """.trimIndent()

        val traces = parseDemoRouteTraces(geoJson)
        val r01 = traces["R01"] ?: error("Expected R01 trace")

        assertEquals(2, r01.size)
        assertEquals(18.1488, r01[0].latitude, 1e-6)
        assertEquals(-94.4152, r01[0].longitude, 1e-6)
        assertEquals(18.1346, r01[1].latitude, 1e-6)
        assertEquals(-94.4692, r01[1].longitude, 1e-6)
    }

    @Test
    fun ignoresNonLineStringOrMissingRouteId() {
        val geoJson = """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "properties": { "name": "Sin ID" },
                  "geometry": { "type": "LineString", "coordinates": [[-94.4, 18.1]] }
                },
                {
                  "type": "Feature",
                  "properties": { "route_id": "R02" },
                  "geometry": { "type": "Point", "coordinates": [-94.4, 18.1] }
                }
              ]
            }
        """.trimIndent()

        val traces = parseDemoRouteTraces(geoJson)
        assertTrue(traces.isEmpty())
    }
}
