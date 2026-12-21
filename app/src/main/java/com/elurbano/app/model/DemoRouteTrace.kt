package com.elurbano.app.model

import android.content.Context

data class GeoPointData(
    val latitude: Double,
    val longitude: Double
)

val COATZACOALCOS_REFERENCE_POINT = GeoPointData(
    latitude = 18.1333,
    longitude = -94.4167
)

fun loadDemoRouteTracesFromAssets(context: Context): Map<String, List<GeoPointData>> {
    val jsonString = runCatching {
        context.assets.open("demo_routes.geojson").bufferedReader().use { it.readText() }
    }.getOrNull() ?: return emptyMap()

    return runCatching { parseDemoRouteTraces(jsonString) }.getOrDefault(emptyMap())
}

fun parseDemoRouteTraces(geoJson: String): Map<String, List<GeoPointData>> {
    val root = parseJsonValue(geoJson) as? Map<*, *> ?: return emptyMap()
    val features = root["features"] as? List<*> ?: return emptyMap()

    val result = linkedMapOf<String, List<GeoPointData>>()
    for (featureObj in features) {
        val feature = featureObj as? Map<*, *> ?: continue
        val properties = feature["properties"] as? Map<*, *> ?: continue
        val routeId = (properties["route_id"] as? String)?.trim().orEmpty()
        if (routeId.isEmpty()) continue

        val geometry = feature["geometry"] as? Map<*, *> ?: continue
        if (geometry["type"] != "LineString") continue
        val rawCoordinates = geometry["coordinates"] as? List<*> ?: continue

        val points = rawCoordinates.mapNotNull { coordObj ->
            val pair = coordObj as? List<*> ?: return@mapNotNull null
            if (pair.size < 2) return@mapNotNull null
            val lon = (pair[0] as? Number)?.toDouble() ?: return@mapNotNull null
            val lat = (pair[1] as? Number)?.toDouble() ?: return@mapNotNull null
            GeoPointData(latitude = lat, longitude = lon)
        }

        if (points.isNotEmpty()) {
            result[routeId] = points
        }
    }
    return result
}

internal fun parseJsonValue(input: String): Any? = JsonCursor(input).parseValue()

private class JsonCursor(private val input: String) {
    private var index = 0

    fun parseValue(): Any? {
        skipWhitespace()
        if (index >= input.length) return null
        return when (val ch = input[index]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> parseLiteral("true", true)
            'f' -> parseLiteral("false", false)
            'n' -> parseLiteral("null", null)
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Unexpected character '$ch' at $index")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        index++ // '{'
        val map = linkedMapOf<String, Any?>()
        skipWhitespace()
        if (index < input.length && input[index] == '}') {
            index++
            return map
        }
        while (index < input.length) {
            skipWhitespace()
            val key = parseString()
            skipWhitespace()
            expect(':')
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            if (index < input.length && input[index] == ',') {
                index++
                continue
            }
            expect('}')
            break
        }
        return map
    }

    private fun parseArray(): List<Any?> {
        index++ // '['
        val list = mutableListOf<Any?>()
        skipWhitespace()
        if (index < input.length && input[index] == ']') {
            index++
            return list
        }
        while (index < input.length) {
            list.add(parseValue())
            skipWhitespace()
            if (index < input.length && input[index] == ',') {
                index++
                continue
            }
            expect(']')
            break
        }
        return list
    }

    private fun parseString(): String {
        expect('"')
        val sb = StringBuilder()
        while (index < input.length) {
            val ch = input[index++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (index >= input.length) break
                    when (val esc = input[index++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val hex = input.substring(index, (index + 4).coerceAtMost(input.length))
                            sb.append(hex.toInt(16).toChar())
                            index += 4
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(ch)
            }
        }
        throw IllegalArgumentException("Unterminated string")
    }

    private fun parseNumber(): Double {
        val start = index
        if (input[index] == '-') index++
        while (index < input.length && input[index] in '0'..'9') index++
        if (index < input.length && input[index] == '.') {
            index++
            while (index < input.length && input[index] in '0'..'9') index++
        }
        if (index < input.length && (input[index] == 'e' || input[index] == 'E')) {
            index++
            if (index < input.length && (input[index] == '+' || input[index] == '-')) index++
            while (index < input.length && input[index] in '0'..'9') index++
        }
        return input.substring(start, index).toDouble()
    }

    private fun parseLiteral(literal: String, value: Any?): Any? {
        if (!input.startsWith(literal, index)) {
            throw IllegalArgumentException("Expected '$literal' at $index")
        }
        index += literal.length
        return value
    }

    private fun skipWhitespace() {
        while (index < input.length && input[index].isWhitespace()) index++
    }

    private fun expect(expected: Char) {
        if (index >= input.length || input[index] != expected) {
            throw IllegalArgumentException("Expected '$expected' at $index")
        }
        index++
    }
}
