# Habilidad: Creación de Componente o Pantalla Compose — El Urbano

> *Adaptado de [`Reglas-ia/SKILL.md`](https://github.com/proptechmarketingmx-cloud/Reglas-ia) para Jetpack Compose.*

## Cuándo usarla
Cuando se solicite crear una nueva pantalla, modal, hoja inferior (Bottom Sheet) o componente reutilizable en `app/src/main/java/com/elurbano/app/ui/`.

## Pasos a seguir
1. **Definir Contrato:** Declarar una data class de estado inmutable (`UiState`) y lambdas de eventos explícitos para mantener el `@Composable` libre de dependencias de `Context`, `SharedPreferences` o `LocationManager`.
2. **Generar Código:** Escribir el `@Composable` en `PascalCase` con tipado estricto, Material Design 3, `contentDescription` para accesibilidad y textos en Español (México). Si renderiza listas dinámicas, usar `LazyColumn`/`LazyRow` con `key`.
3. **Manejo de Estados y Ciclo de Vida:** Cubrir explícitamente `Cargando`, `Éxito`, `Error`, `Sin Conexión` y rechazo de permisos; liberar recursos externos (ej. OSMDroid `MapView`, `CancellationSignal`) en `DisposableEffect`.
4. **Pruebas:** Añadir pruebas unitarias en `app/src/test/java/com/elurbano/app/` para el `ViewModel`, validador o transformación de estado asociada al componente.
5. **Verificación y Registro:** Confirmar que `catalogo_rutas.json` siga sincronizado si aplica, ejecutar `gradle testDebugUnitTest assembleDebug --no-daemon` y registrar evidencia en `docs/logs.md`.
