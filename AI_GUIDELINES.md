# Estándares de Calidad para Código Móvil — El Urbano

> *Adaptado de [`Reglas-ia/AI_GUIDELINES.md`](https://github.com/proptechmarketingmx-cloud/Reglas-ia).*

## 1. Arquitectura (Android / Jetpack Compose)
- Separa claramente la UI (`app/src/main/java/com/elurbano/app/ui/`) de la lógica de negocio y persistencia (`model/` / `domain/` / `data/`).
- Los `@Composable` deben ser lo más **"tontos" (stateless / dumb components)** posible: reciben `UiState` inmutable y emiten eventos mediante lambdas (`onRouteSelected`, `onSendReport`), delegando carga de assets, GPS y preferencias a `ViewModel` o repositorios fuera de la vista.
- Mantén operaciones de lectura de assets (`catalogo_rutas.json`, `demo_routes.geojson`), red y cálculos geoespaciales fuera del hilo principal (`Dispatchers.IO` / `Dispatchers.Default`).

## 2. Rendimiento (Gama Baja & OSMDroid)
- Evita recomposiciones innecesarias usando tipos inmutables y `remember` / `derivedStateOf`.
- Usa renderizado virtualizado (`LazyColumn` / `LazyRow` con parámetro `key = { it.id }`) para listas de rutas o paradas.
- Libera recursos, listeners y controladores en el ciclo de vida: cancela `CancellationSignal`, remueve `LifecycleEventObserver` y ejecuta `mapView.onDetach()` dentro de `DisposableEffect`.

## 3. Pruebas Unitarias y Mocks
- Todo servicio, validador geoespacial, seudonimización (`Privacy.kt`) o regla de confianza (`ReportTrust.kt`) debe contar con pruebas unitarias en `app/src/test/java/com/elurbano/app/`.
- Usa fakes/mocks o inyección de reloj/dependencias (`nowMillis`, interfaces de `LocationProvider` / `RouteRepository`) para que las pruebas sean deterministas y sin red real.
- Cada corrección de bug geoespacial o de privacidad debe incluir su test de regresión correspondiente.

## 4. Convenciones de Commit
- `feat:` nueva funcionalidad móvil (ej. `feat: agregar filtro de zonas offline en catálogo`).
- `fix:` corrección de bug (crashes, UI, cálculos de velocidad/confianza o permisos).
- `refactor:` mejora estructural sin cambiar comportamiento (ej. extraer `ViewModel`).
- `chore:` documentación, pruebas o configuración aprobada de build.
