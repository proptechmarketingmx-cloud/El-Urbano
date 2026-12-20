# 🚌 AGENTS.md - Protocolo para Agentes de IA en "El Urbano"

> *Referencia base de gobernanza y estándares móviles adoptada de [`Reglas-ia`](https://github.com/proptechmarketingmx-cloud/Reglas-ia), adaptada al stack Android nativo y dominio geoespacial de **El Urbano**.*

---

## 1. Contexto y Stack del Proyecto
**El Urbano** es una aplicación gratuita (**Android Nativo: Kotlin + Jetpack Compose + Material 3 + OSMDroid**, `minSdk 26`, `targetSdk 35`, Java 21, Gradle `8.10.2`) que consulta y reporta rutas de camiones urbanos en tiempo real en **Coatzacoalcos, Minatitlán y Allende (Veracruz, México)**.
- **Entorno:** Hostil. No hay GPS oficial en vehículos, no hay horarios fijos ni cooperación de sindicatos.
- **Fuente de datos (Fase 1 vs Fase 2):**
  - **Fase 1 (Reportes ciudadanos + mapa local):** Reportes manuales y anónimos (`ON_BOARD` / `JUST_PASSED`) asociados al catálogo oficial de rutas y seudónimo horario `SHA-256`, sin transmitir ubicación GPS cruda a Firestore. `AndroidManifest.xml` declara únicamente `ACCESS_FINE_LOCATION` y `ACCESS_COARSE_LOCATION` en primer plano para centrar el mapa OSMDroid de forma opcional, solicitados en tiempo de ejecución (`RouteTrackingScreen.kt`) con degradación elegante si el usuario los rechaza (`ACCESS_BACKGROUND_LOCATION` sigue estrictamente prohibido).
  - **Fase 2 (Futura, requiere aprobación explícita):** Crowdsourcing activo con sensores del teléfono bajo consentimiento granular.
- **Objetivo del Agente:** Garantizar reportes confiables, reglas geoespaciales/de negocio consistentes, privacidad estricta (`T006`) y rendimiento fluido en dispositivos de gama baja sin intervención humana constante.

---

## 2. Convenciones y Estándares de Código (`Reglas-ia`)
- **Arquitectura:** Seguir **MVVM + Clean Architecture** (separar UI en `@Composable` "tontos" respecto a `ViewModel`, casos de uso en `model/`/`domain/` y fuentes de datos).
- **Nomenclatura:** `camelCase` para variables y funciones, `PascalCase` para clases, interfaces y `@Composable`.
- **Tipado:** Usar tipado estricto de Kotlin (`val` inmutable por defecto, tipos sellados/enums para estados). Evitar tipos genéricos o dinámicos sin justificación.
- **Idioma:** Todo copy de UI, comentarios y documentación en **Español (México)**.

## 3. Comandos de Referencia (Android / Gradle)
- **Pruebas unitarias:** `gradle testDebugUnitTest --no-daemon` (o `./gradlew testDebugUnitTest` si hay wrapper; en CI: `gradle -Dorg.gradle.java.home="$JAVA_HOME" testDebugUnitTest assembleDebug --no-daemon`).
- **Compilación Debug:** `gradle assembleDebug --no-daemon` (ejecuta `syncCatalogoRutas` automáticamente antes de `preBuild`).
- **Compilación Release:** `gradle assembleRelease -PADMOB_APP_ID=<APP_ID_REAL> --no-daemon`.
- **Gate de Calidad (Docs, Datos y Privacidad):** Validado automáticamente por `.github/workflows/agent-quality-gate.yml`.

---

## 4. Límites y Prohibiciones (No Negociables)
- ❌ **NO hardcodear secrets, API keys, tokens o umbrales configurables:** Usar variables de entorno / `.env` (`.env.example` como plantilla), `local.properties` o `.json` de configuración, y almacenamiento seguro (`EncryptedSharedPreferences` / Android Keystore) para datos sensibles.
- ❌ **NO modificar archivos de CI/CD (`.github/workflows/*`), configuración de build (`build.gradle.kts`, `gradle/libs.versions.toml`) ni permisos críticos (`AndroidManifest.xml`, especialmente `ACCESS_BACKGROUND_LOCATION`) sin aprobación humana explícita.**
- ❌ **NO ignorar warnings del compilador ni fallos de pruebas.**
- ❌ **NO generar código deprecado** o APIs obsoletas de Android/Compose.
- ❌ **NO confiar en datos crudos ni exponer PII:** Anonimizar IDs (`HourlyPseudonymizer` / SHA-256) y nunca loggear datos personales o ubicación cruda de usuarios.
- ❌ **NO bloquear el hilo principal (UI Thread):** Red, disco, JSON y cómputo geoespacial pesado deben ejecutarse fuera del hilo UI.
- ✅ **SIEMPRE incluir manejo de errores, estados de carga (`Cargando`, `Éxito`, `Error`, `Sin Conexión`) y degradación elegante** ante rechazo de permisos de ubicación.
- ✅ **Make corrections stick:** Si corriges un bug de lógica geoespacial, privacidad o confianza, añade un test unitario en `app/src/test/` para evitar regresiones.

---

## 5. Reglas Geoespaciales y de Negocio (Veracruz)
- **Límites de Velocidad:**
  - Un camión urbano en movimiento rara vez supera los **60 km/h**. Cualquier ping que implique una velocidad **> 70 km/h** entre dos puntos debe marcarse como `anomalía` o `error de GPS`.
  - Velocidades **< 6 km/h** de forma sostenida (**> 15 minutos**) indican un dispositivo estático (usuario en casa/trabajo), no un camión. Descartar del clúster de rutas activas.
- **Geofencing:** Solo procesar datos dentro de los polígonos bounding box de **Coatzacoalcos**, **Minatitlán** y **Allende**. *Cualquier dato fuera de estas zonas es ruido y debe descartarse silenciosamente.*
- **Map Matching:** Las trayectorias inferidas deben ajustarse a la red vial real (**OpenStreetMap / OSMDroid**). No generar rutas que atraviesen ríos (ej. Río Coatzacoalcos) o zonas sin vialidades.
- **Catálogo oficial:** `docs/data/catalogo_rutas.json` es la fuente única; la tarea Gradle `syncCatalogoRutas` lo copia automáticamente a `app/src/main/assets/catalogo_rutas.json` antes de `preBuild` (15 rutas, 2-3 `reference_labels` cada una, sin `coordinates`).

---

## 6. Protocolo de Trabajo y Trazabilidad (`docs/list.md` y `docs/logs.md`)
Sigue este flujo estrictamente para evitar colisiones y pasar `.github/workflows/agent-quality-gate.yml`:

1. **Reclamar (Claim):** Revisa `docs/list.md`, verifica dependencias `[✅]` y registra una entrada `ACK` en `docs/logs.md` antes de escribir código.
2. **Aislamiento:** Trabaja únicamente en los archivos necesarios para la tarea. Usa ramas o `git worktree` si hay trabajo paralelo.
3. **Planificación:** Antes de cambios amplios, genera un plan de 3 pasos (Modelo/Datos → Lógica/Servicios → UI/Compose) siguiendo `Orchestrator.md`.
4. **Nota de Traspaso (Handoff):** Si te detienes por error, límite de contexto o bloqueo, registra en `docs/logs.md`:
   - *Hecho:* Lo verificado con comandos.
   - *Descartado:* Qué se intentó y por qué falló.
   - *Siguiente paso:* Acción atómica y comando exacto para continuar.
5. **Entrega:** Ejecuta `testDebugUnitTest` y `assembleDebug`. Solo cuando pasen al 100%, registra `RESULTADO_FINAL` en `docs/logs.md` y marca `[✅]` la tarea en `docs/list.md`.

---

## 7. Cuándo Escalar al Humano (Interrupción Permitida)
NO preguntes al humano por nombres de variables o formato menor. Detente y solicita aprobación si:
1. Cambia el alcance (`scope`) de la tarea o requiere modificar `.github/`, `build.gradle.kts` o `AndroidManifest.xml` (ej. `ACCESS_BACKGROUND_LOCATION`).
2. Se requiere añadir o actualizar dependencias mayores o variables en `.env` / secrets.
3. Detectas que **> 40%** de los datos de una zona específica son inválidos.
4. Debes tomar una decisión arquitectónica **A/B** (presenta Opción A, Opción B y tu recomendación fundamentada).
