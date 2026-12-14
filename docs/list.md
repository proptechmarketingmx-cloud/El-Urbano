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

- T000 - ÉPICA: ¿Cómo rastrear un camión de pasajeros en tiempo real?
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
- T003 - Aprendizaje de rutas a partir de los trayectos.
  - Descripción: construir los corredores reales de cada ruta y sus variantes a partir de los trayectos acumulados.
  - Depende de: T001, T002.
  - Obstáculos: las rutas secundarias cambian; al inicio habrá pocos trayectos; hay que asociar cada trayecto a un nombre de ruta.
  - Terminado cuando: se documenta cómo se forman los corredores, cómo se representan las variantes y su probabilidad.
- [✅] T004 - Reporte activo del usuario.
  - Descripción: permitir que el usuario indique con un toque "voy en la ruta X" o "acaba de pasar la ruta X", identificando la ruta por el letrero del parabrisas.
  - Depende de: ninguna.
  - Obstáculos: los letreros no son uniformes; el usuario puede equivocarse; reportar debe tomar segundos.
  - Terminado cuando: se documenta el flujo de reporte y cómo se combina con la detección de T001.
- T005 - Estimación de distancia y tiempo de llegada.
  - Descripción: calcular a qué distancia y en cuántos minutos llega un camión a la parada del usuario.
  - Depende de: T002, T003.
  - Obstáculos: puede no haber nadie a bordo; el tráfico cambia; los datos en vivo y los históricos tienen confiabilidad distinta.
  - Terminado cuando: se documenta el cálculo con datos en vivo, el respaldo con historial ("suele pasar cada X minutos") y cómo se distinguen ambos ante el usuario.
- T006 - Privacidad y seguridad del usuario.
  - Descripción: definir qué datos se recolectan, cómo se anonimizan y qué se muestra públicamente.
  - Depende de: ninguna.
  - Obstáculos: se rastrea la ubicación de personas; la ley mexicana de protección de datos personales exige un aviso de privacidad.
  - Terminado cuando: se documentan los datos mínimos, la anonimización (que debe realizarse **en el dispositivo antes de enviar al servidor** mediante hash SHA-256), la regla de mostrar solo la posición del camión y nunca la de personas, los puntos que debe cubrir el aviso de privacidad, y la implementación de un **modal obligatorio de consentimiento al primer inicio** de la app.
- T007 - Arranque en frío e incentivos.
  - Descripción: conseguir suficientes usuarios por ruta para que haya datos en tiempo real.
  - Depende de: ninguna.
  - Obstáculos: sin usuarios no hay datos, y sin datos nadie usa la app; el beneficio de compartir es para otros.
  - Terminado cuando: se documentan las rutas piloto recomendadas, la estrategia de lanzamiento, y se implementa un sistema de **gamificación ligera** (insignias por hitos, contador visible de personas ayudadas, frases motivacionales de impacto social) para incentivar la adopción orgánica.
- [✅] T008 - Detección de datos falsos y reputación.
  - Descripción: filtrar reportes erróneos o malintencionados.
  - Depende de: T002, T004.
  - Obstáculos: reportes falsos a propósito; confusiones con taxis colectivos o autos.
  - Terminado cuando: se documentan las reglas de coincidencia entre reportes y se implementa un sistema de **Trust Score (Puntaje de Confianza 0-100)** con validación cruzada: inicia en 50, sube +5 con reportes validados, baja -10 con reportes contradichos, y bloquea temporalmente a usuarios con score < 20.
- T009 - Consumo de batería y datos móviles.
  - Descripción: reducir el gasto de batería y de datos para usuarios con planes de prepago.
  - Depende de: T001.
  - Obstáculos: el GPS continuo agota la batería; iOS y Android limitan la ubicación en segundo plano.
  - Terminado cuando: se documenta la estrategia de muestreo adaptativo usando **API de "Significant Location Change"** (notificaciones solo al moverse 500m) y **geocercas** para activar GPS de alta precisión solo en paradas clave, con fallback a GPS continuo únicamente cuando el usuario activa manualmente el "Modo Reporte Activo".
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
- T012 - Configuración de Firebase Realtime Database para datos en tiempo real.
  - Descripción: Implementar la infraestructura de backend usando Firebase Realtime Database para recibir y procesar los "pings" de ubicación de los usuarios en tiempo real.
  - Depende de: ninguna.
  - Obstáculos: Configurar las reglas de seguridad de Firebase para evitar acceso no autorizado; optimizar la estructura de datos para consultas eficientes.
  - Terminado cuando: Se configura el proyecto en Firebase Console, se implementan las reglas de seguridad, se integra el SDK en la app Android, y se documenta la estructura de datos (nodos `users/`, `routes/`, `locations/`).
- T013 - Implementación de almacenamiento local con Room + WorkManager para sincronización offline.
  - Descripción: Crear un sistema offline-first que almacene localmente los "pings" de ubicación cuando no hay conexión, y los sincronice en lote (batch) al recuperar la señal.
  - Depende de: T012.
  - Obstáculos: Gestionar el ciclo de vida de Room Database; manejar conflictos de sincronización; optimizar el tamaño de la base de datos local.
  - Terminado cuando: Se implementa Room Database con entidades `LocationPing`, se configura WorkManager para sincronización periódica, y se prueba el flujo completo de recuperación de conexión.
- T014 - Integración de OSMDroid (OpenStreetMap) para visualización de mapas offline.
  - Descripción: Integrar la librería OSMDroid en la app Android para mostrar mapas interactivos sin costos de licencia, con soporte para mapas descargables.
  - Depende de: T012, T013.
  - Obstáculos: Configurar el cache de tiles para funcionamiento offline; optimizar el rendimiento en dispositivos de gama baja.
  - Terminado cuando: Se integra OSMDroid, se configura el cache de tiles, se implementa un componente `MapView` reutilizable, y se documenta la descarga de mapas offline para las 3 zonas de operación.
- T015 - Implementación de Foreground Service con notificación persistente para rastreo en segundo plano.
  - Descripción: Crear un Foreground Service en Android que mantenga la app activa en segundo plano durante el rastreo, mostrando una notificación persistente que evite que el sistema mate el proceso.
  - Depende de: T009, T013.
  - Obstáculos: Cumplir con las políticas de Google Play; gestionar el ciclo de vida del servicio; manejar permisos de notificación en Android 13+.
  - Terminado cuando: Se implementa `LocationTrackingService` como Foreground Service, se muestra la notificación persistente, se permite detener el servicio desde la notificación, y se documenta el manejo de permisos.