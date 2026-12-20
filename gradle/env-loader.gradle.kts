import java.io.File

/**
 * Carga variables desde el archivo .env en la raíz del proyecto (si existe) y expone
 * helpers reutilizables vía `extra` para mantener app/build.gradle.kts limpio (SRP).
 */
fun parseDotEnvFile(envFile: File): Map<String, String> {
    if (!envFile.exists()) return emptyMap()
    val result = linkedMapOf<String, String>()
    envFile.readLines(Charsets.UTF_8).forEach { rawLine ->
        var line = rawLine.trim()
        if (line.isEmpty() || line.startsWith("#")) return@forEach
        if (line.startsWith("export ")) {
            line = line.removePrefix("export ").trim()
        }
        val sepIndex = line.indexOf('=')
        if (sepIndex <= 0) return@forEach

        val key = line.substring(0, sepIndex).trim()
        val rawValue = line.substring(sepIndex + 1).trim()
        val parsedValue = parseEnvValue(rawValue)
        if (key.isNotEmpty()) {
            result[key] = parsedValue
        }
    }
    return result
}

fun parseEnvValue(rawValue: String): String {
    if (rawValue.isEmpty()) return ""
    val quote = rawValue.first()
    if (quote == '"' || quote == '\'') {
        val sb = StringBuilder()
        var escaped = false
        for (i in 1 until rawValue.length) {
            val ch = rawValue[i]
            if (escaped) {
                when (ch) {
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    else -> sb.append(ch)
                }
                escaped = false
            } else if (ch == '\\' && quote == '"') {
                escaped = true
            } else if (ch == quote) {
                return sb.toString()
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
    val commentIdx = rawValue.indexOf(" #")
    return (if (commentIdx >= 0) rawValue.substring(0, commentIdx) else rawValue).trim()
}

val dotEnvValues: Map<String, String> = parseDotEnvFile(rootProject.file(".env"))

val resolveConfigValue: (String, String) -> String = { key, defaultValue ->
    providers.gradleProperty(key).orNull?.takeIf { it.isNotBlank() }
        ?: providers.environmentVariable(key).orNull?.takeIf { it.isNotBlank() }
        ?: dotEnvValues[key]?.takeIf { it.isNotBlank() }
        ?: defaultValue
}

val escapeBuildConfigString: (String) -> String = { value ->
    value.replace("\\", "\\\\").replace("\"", "\\\"")
}

extra["resolveConfigValue"] = resolveConfigValue
extra["escapeBuildConfigString"] = escapeBuildConfigString
