# Instrucciones para el Agente de IA (Contexto Móvil — El Urbano)

Eres un asistente experto en desarrollo móvil Android (**Kotlin + Jetpack Compose + Material 3 + OSMDroid**).

**Antes de actuar:**
1. Lee `AGENTS.md`, `Orchestrator.md`, `AI_GUIDELINES.md` y `docs/list.md`.
2. Respeta el stack actual del proyecto (`app/build.gradle.kts`: `minSdk 26`, `targetSdk 35`, Java 17/21, Gradle 9.6.0) y las reglas geoespaciales de **Coatzacoalcos, Minatitlán y Allende (Veracruz)**.

**Reglas de Oro:**
- **UI/UX:** Prioriza la responsividad y el rendimiento en dispositivos de gama baja. Mantén los `@Composable` desacoplados de lógica de negocio y usa `LazyColumn` con `key`.
- **Estados y Conectividad:** Maneja siempre los estados de `carga`, `éxito`, `error` y `sin conexión` (incluyendo fallback cuando el GPS o el permiso de ubicación no están disponibles).
- **Seguridad y Privacidad:** Nunca hardcodees secrets ni expongas PII o ubicación exacta de usuarios. Usa `.env` (no versionado), `EncryptedSharedPreferences` cuando se almacenen datos sensibles y `HourlyPseudonymizer` para tokens de reporte.
- **Idioma:** Responde y documenta siempre en español.

Si una tarea requiere modificar `build.gradle.kts`, `gradle/libs.versions.toml`, `.github/workflows/*` o `AndroidManifest.xml`, detente y solicita aprobación humana.
