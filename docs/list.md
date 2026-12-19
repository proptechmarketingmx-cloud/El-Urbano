# Reglas

- `- [ ]` (corchetes con un espacio dentro): tarea pendiente.
- `- [✅]`: tarea finalizada.
- Cada tarea tiene un ID único de tres dígitos: T000, T001, T002, etc.
- Una tarea solo se marca `[✅]` cuando su entrada RESULTADO_FINAL está en `docs/logs.md`.
- Una tarea solo se puede reclamar cuando todas sus dependencias están `[✅]`.
- Las tareas marcadas como ÉPICA no se reclaman directamente. Un agente las marcará como `[✅]` automáticamente en el momento en que complete la última de sus subtareas, dejando un registro RESULTADO_FINAL en `docs/logs.md` que indique "ÉPICA cerrada por completitud de subtareas".
- Las casillas son lo único que un agente puede cambiar en este archivo. Las tareas nuevas se proponen en `docs/logs.md` con una entrada PROPUESTA, y una persona decide si las agrega aquí.

---

# Tareas

- [✅] T000 - ÉPICA: ¿Cómo rastrear un camión de pasajeros en tiempo real?
  - Subtareas: T001 a T009.
  - Obstáculos críticos (aplican a todas las subtareas):
    01. El camión no cuenta con GPS.
    02. El conductor no reporta su ubicación.
    03. No hay terminal de camiones centralizada.
    04. Los camiones no salen a horas exactas.
    05. Los camiones no siempre toman las mismas rutas secundarias.
    06. Los camiones no cuentan con Wi-Fi ni Bluetooth.
    07. No contamos con cámaras públicas o privadas con reconocimiento.
    08. No contamos con registro de matrículas.
    09. No contamos con chat o monitoreo activo en redes sociales.
    10. No se trabaja con empresas transportistas.
    11. No se trabaja con sindicatos.
    12. No hay sistema de pago por código QR.
- [✅] T001 - Detección de viaje desde el teléfono.
  - Descripción: distinguir si el usuario va en camión, camina o va en auto, usando solo los sensores del teléfono.
  - Depende de: ninguna.
  - Obstáculos: en el tráfico, un camión y un auto se mueven igual; los taxis colectivos se parecen al camión; los teléfonos de gama baja tienen sensores limitados.
  - Terminado cuando: se documentan las señales usadas (velocidad, paradas, acelerómetro, etc.), los umbrales propuestos y cómo validarlos.
- [✅] T002 - Agrupar a los usuarios que van en el mismo camión.
  - Descripción: decidir cuándo varios usuarios viajan en el mismo vehículo y calcular desde ellos la posición del camión.
  - Depende de: T001.
  - Obstáculos: el GPS es impreciso en la ciudad; dos camiones pueden ir juntos; los usuarios suben y bajan.
  - Terminado cuando: se documenta el criterio para decir "mismo vehículo" y el método para obtener una posición única del camión.
- [✅] T003 - Aprendizaje de rutas a partir de los trayectos.
  - Descripción: construir los corredores reales de cada ruta y sus variantes a partir de los trayectos acumulados.
  - Depende de: T001, T002.
  - Obstáculos: las rutas secundarias cambian; al inicio habrá pocos trayectos; hay que asociar cada trayecto a un nombre de ruta.
  - Terminado cuando: se documenta cómo se forman los corredores, cómo se representan las variantes y su probabilidad.
- [✅] T004 - Reporte activo del usuario.
  - Descripción: permitir que el usuario indique con un toque "voy en la ruta X" o "acaba de pasar la ruta X", identificando la ruta por el letrero del parabrisas.
  - Depende de: ninguna.
  - Obstáculos: los letreros no son uniformes; el usuario puede equivocarse; reportar debe tomar segundos.
  - Terminado cuando: se documenta el flujo de reporte y cómo se combina con la detección de T001.
- [✅] T005 - Estimación de distancia y tiempo de llegada.
  - Descripción: calcular a qué distancia y en cuántos minutos llega un camión a la parada del usuario.
  - Depende de: T002, T003.
  - Obstáculos: puede no haber nadie a bordo; el tráfico cambia; los datos en vivo y los históricos tienen confiabilidad distinta.
  - Terminado cuando: se documenta el cálculo con datos en vivo, el respaldo con historial ("suele pasar cada X minutos") y cómo se distinguen ambos ante el usuario.
- [✅] T006 - Privacidad y seguridad del usuario.
  - Descripción: definir qué datos se recolectan, cómo se anonimizan y qué se muestra públicamente.
  - Depende de: ninguna.
  - Obstáculos: se rastrea la ubicación de personas; la ley mexicana de protección de datos personales exige un aviso de privacidad.
  - Terminado cuando: se documentan los datos mínimos, la anonimización, la regla de mostrar solo la posición del camión y nunca la de personas, y los puntos que debe cubrir el aviso de privacidad.
- [✅] T007 - Arranque en frío e incentivos.
  - Descripción: conseguir suficientes usuarios por ruta para que haya datos en tiempo real.
  - Depende de: ninguna.
  - Obstáculos: sin usuarios no hay datos, y sin datos nadie usa la app; el beneficio de compartir es para otros.
  - Terminado cuando: se documentan las rutas piloto recomendadas, la estrategia de lanzamiento y el mecanismo de reciprocidad.
- [✅] T008 - Detección de datos falsos y reputación.
  - Descripción: filtrar reportes erróneos o malintencionados.
  - Depende de: T002, T004.
  - Obstáculos: reportes falsos a propósito; confusiones con taxis colectivos o autos.
  - Terminado cuando: se documentan las reglas de coincidencia entre reportes y el sistema de reputación.
- [✅] T009 - Consumo de batería y datos móviles.
  - Descripción: reducir el gasto de batería y de datos para usuarios con planes de prepago.
  - Depende de: T001.
  - Obstáculos: el GPS continuo agota la batería; iOS y Android limitan la ubicación en segundo plano.
  - Terminado cuando: se documenta la estrategia de muestreo adaptativo y las limitaciones de cada plataforma. 
- [✅] T010 - Definición de catálogo base de rutas y puntos de referencia (Arranque en frío).
  - Descripción: Crear un catálogo ligero con los nombres oficiales de las 15 rutas de Coatzacoalcos y 2-3 puntos de referencia generales por ruta (ej. "UV Campus", "Malecón"), sin incluir trazos GPS detallados ni datos protegidos de terceros.
  - Depende de: ninguna.
  - Obstáculos: Evitar la infracción de términos de servicio de sitios web de terceros; la información debe ser de conocimiento público general.
  - Terminado cuando: Se genera un archivo `docs/data/catalogo_rutas.json` que solo contiene IDs, nombres de rutas y etiquetas de zonas generales, listo para que los usuarios lo seleccionen en la T004.
- [✅] T011 - Integración del catálogo de 15 rutas base en la aplicación Android.
  - Descripción: Cargar y desplegar dinámicamente el catálogo oficial de 15 rutas de Coatzacoalcos (`catalogo_rutas.json`) en la aplicación Android, permitiendo búsquedas por zonas de referencia y selección en reportes.
  - Depende de: T010.
  - Obstáculos: Manejo eficiente de assets JSON y actualización reactiva de la interfaz en Jetpack Compose.
  - Terminado cuando: Se agregan las 15 rutas a la app Android, cargadas desde `catalogo_rutas.json`, con soporte de búsqueda por referencia y comprobación en emulador.
- [✅] T016 - Corrección de interacción y navegación en el listado de rutas.
  - Descripción: Habilitar la selección táctil de una ruta en la pantalla principal (`HomeScreen`) y configurar la navegación para pasar el objeto o ID de la ruta seleccionada a la pantalla de mapa.
  - Depende de: T011.
  - Obstáculos: Manejo correcto del estado de navegación en Jetpack Compose (Navigation Compose); evitar que la UI se congele o no responda al tocar la tarjeta de la ruta.
  - Terminado cuando: Al tocar una tarjeta de ruta en la lista, la aplicación navega exitosamente a la pantalla de mapa correspondiente, pasando los datos de la ruta sin errores de runtime.
- [✅] T017 - Implementación de la Pantalla de Mapa en Vivo (UI y renderizado).
  - Descripción: Crear la pantalla de mapa que recibe la ruta seleccionada, renderiza el mapa base (OSMDroid), dibuja el corredor probable de la ruta y muestra un panel inferior deslizable (Bottom Sheet) con la información de la ruta y el botón de reporte activo.
  - Depende de: T016.
  - Obstáculos: Renderizado eficiente del mapa en dispositivos de gama baja; manejo de permisos de ubicación para centrar el mapa en el usuario; degradación elegante si no hay datos en vivo.
  - Terminado cuando: La pantalla de mapa se muestra correctamente al navegar desde la lista, centra la vista en la zona de la ruta seleccionada, muestra el marcador de posición del usuario y renderiza el panel inferior con los datos de la ruta y el CTA de reporte.
- [✅] T020 - Publicación del Aviso de Privacidad en GitHub Pages.
  - Descripción: Crear el archivo `docs/privacy_policy.md` con el aviso de privacidad adaptado a la LFPDPPP de México y configurar GitHub Pages mediante `.github/workflows/pages.yml`.
  - Depende de: ninguna.
  - Obstáculos: Confirmar habilitación de Source "GitHub Actions" en Settings → Pages del repositorio remoto.
  - Terminado cuando: Existe `docs/privacy_policy.md` con [Responsable, Finalidad, Datos, Derechos ARCO, Vigencia] y workflow de publicación hacia `privacy_policy.html`.
- [✅] T021 - Sincronización del campo `schema_version` entre el catálogo de docs y el asset de Android.
  - Descripción: Verificar que `schema_version: "1.0"` sea idéntico entre `docs/data/catalogo_rutas.json` y `app/src/main/assets/catalogo_rutas.json`.
  - Depende de: ninguna.
  - Obstáculos: Ninguno.
  - Terminado cuando: La validación `catalog == asset_catalog` en `.github/workflows/agent-quality-gate.yml` pasa sin errores.
- [✅] T022 - Integración de Firebase Firestore y flujo de reporte en tiempo real (T004 + Backend).
  - Descripción: Configurar Firebase Firestore y conectar `FirestoreReportRepository` en `HomeScreen.kt` y `RouteTrackingScreen.kt` enviando únicamente `routeId`, `reportType`, `hourlyPseudonym` y `timestamp` (sin GPS crudo).
  - Depende de: T004, T006, T011, T020.
  - Obstáculos: `app/google-services.json` pendiente de agregarse por el usuario; plugin `google-services` aplicado condicionalmente y fallback offline seguro documentado en `docs/firestore_rules.md`.
  - Terminado cuando: `FirestoreReportRepository.kt`, pruebas unitarias, integración en `HomeScreen.kt` / `RouteTrackingScreen.kt` y `docs/firestore_rules.md` compilan y pasan pruebas unitarias.
- [✅] T023 - Integración de Google AdMob con un banner inferior en la pantalla de mapa.
  - Descripción: Integrar `play-services-ads` y mostrar un único banner (`AdBanner.kt`) en la parte inferior de `RouteTrackingScreen.kt`, fuera del área del mapa y debajo del Bottom Sheet, usando el ID de prueba durante desarrollo.
  - Depende de: T017, T020.
  - Obstáculos: Reemplazar App ID y Ad Unit ID de prueba por los de producción antes del release.
  - Terminado cuando: Compilación exitosa y `AdBanner` integrado sin superponerse al mapa ni al panel inferior.
- [✅] T024 - Alineación de privacidad sin permisos de ubicación en Manifest y validación cruzada de GeoJSON en CI.
  - Descripción: Eliminar `ACCESS_FINE_LOCATION` y `ACCESS_COARSE_LOCATION` de `AndroidManifest.xml` (T006), cruzar los `route_id` de `demo_routes.geojson` contra `catalogo_rutas.json` en `agent-quality-gate.yml` y documentar en `README.md` y `docs/logs.md` que los trazos demo son sintéticos (T010/T021).
  - Depende de: T006, T010, T021.
  - Obstáculos: Ninguno.
  - Terminado cuando: `AndroidManifest.xml` sin permisos de ubicación, `agent-quality-gate.yml` validando `geojson_route_ids <= catalog_route_ids`, `assembleDebug` y `testDebugUnitTest` pasando.