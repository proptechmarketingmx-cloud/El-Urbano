# Reglas del Orquestador — El Urbano

> *Adaptado de [`Reglas-ia/Orchestrator.md`](https://github.com/proptechmarketingmx-cloud/Reglas-ia) para la coordinación multi-agente de `com.elurbano.app`.*

## 1. Delegación en 3 Fases
Toda solicitud compleja en **El Urbano** debe dividirse secuencialmente en 3 fases con alcance bien acotado:
1. **Fase 1 — Modelo / Datos:** Entidades Kotlin inmutables, validación JSON/GeoJSON (`catalogo_rutas.json`, `demo_routes.geojson`), reglas de geofencing/velocidad y persistencia local segura.
2. **Fase 2 — Lógica de Negocio / Servicios:** Validación cruzada (`ReportCrossValidator`), seudonimización horaria (`HourlyPseudonymizer`), `ViewModel` y proveedores de ubicación asíncronos (sin bloquear UI Thread) + pruebas unitarias en `app/src/test/`.
3. **Fase 3 — UI / Componentes Compose:** Pantallas Material 3 (`HomeScreen`, `RouteTrackingScreen`), mapa OSMDroid con liberación en `DisposableEffect` y estados explícitos (`Cargando`, `Éxito`, `Error`, `Sin Conexión` / permiso denegado).

- Asignar cada fase a un sub-agente especializado cuando trabajen en paralelo, evitando que dos agentes editen el mismo archivo simultáneamente y registrando `ACK` / `RESULTADO_FINAL` en `docs/logs.md`.

## 2. Prioridades
1. **Privacidad y Seguridad:** Cero PII, seudonimización horaria SHA-256 (`Privacy.kt`), cero secrets hardcodeados y prohibición de `ACCESS_BACKGROUND_LOCATION` sin revisión.
2. **Funcionalidad Crítica y Prevención de Crashes:** Manejo seguro de permisos GPS, JSON/assets inválidos y rotación/ciclo de vida del `MapView`.
3. **Rendimiento en Gama Baja:** `LazyColumn` con `key`, cero I/O síncrono en el hilo principal, bajo consumo de batería y datos móviles.
4. **Estética UI/UX y Refactorización:** Material Design 3, accesibilidad y separación MVVM limpia.

## 3. Condiciones de Detención
- Detenerse inmediatamente si fallan `testDebugUnitTest`, `assembleDebug` o las validaciones de `.github/workflows/agent-quality-gate.yml` (sincronía de `catalogo_rutas.json`, `demo_routes.geojson`, `docs/list.md` vs `docs/logs.md`).
- Detenerse si los requisitos son ambiguos o > 40% de los datos de una zona resultan inválidos; pedir aclaración antes de asumir.

## 4. Aprobación Humana Requerida
- Cambios en la arquitectura de directorios o refactorizaciones mayores entre capas.
- Modificación de `build.gradle.kts`, `gradle/libs.versions.toml`, `.github/workflows/*` o `AndroidManifest.xml` (especialmente permisos como `ACCESS_BACKGROUND_LOCATION`).
- Actualización de dependencias mayores (Kotlin, Compose BOM, OSMDroid, AGP).
- Inclusión o modificación de variables en `.env` / secrets / llaves de firma.
