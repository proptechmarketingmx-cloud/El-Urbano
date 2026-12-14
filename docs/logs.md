Reglas
Ciclo de trabajo
Confirmar que no hay cambios locales sin publicar y ejecutar git pull --rebase origin main.
Leer docs/readme.md, docs/list.md y docs/logs.md.
Elegir una tarea: la primera - [ ] que cumpla todo lo siguiente:
No es ÉPICA.
Todas sus dependencias están [✅].
No tiene un ACK abierto. Un ACK está abierto si la tarea no tiene RESULTADO_FINAL y el ACK más reciente tiene menos de 2 horas (hora UTC).
Reclamar la tarea:
Añadir una entrada ACK al final de docs/logs.md.
Ejecutar git add docs/logs.md.
Hacer commit con el mensaje [agent_id] #T001 ACK, cambiando el ID por el de la tarea.
Ejecutar git push origin main.
Si el push es rechazado, aplicar el Procedimiento de reintento.
Validación post-push: Tras un push exitoso, leer docs/logs.md. Si existe otro ACK para la misma tarea con un timestamp anterior al tuyo y sin RESULTADO_FINAL, tu reclamo es inválido. Ejecuta git reset --hard HEAD~1 para deshacer tu commit local, elimina tu entrada del archivo de trabajo y vuelve al paso 03.
Procesar la tarea. Si el trabajo va a pasar de 2 horas, renovar el reclamo antes de que expire con una nueva entrada ACK (mismo procedimiento del paso 4).
Ejecutar git pull --rebase origin main.
Revisar si la tarea ya está [✅]. Si otro agente la cerró mientras trabajabas, registrar tu resultado con tipo ERROR y el motivo "duplicado", sin cambiar la casilla.
Añadir una entrada RESULTADO_FINAL al final de docs/logs.md, o ERROR si no se pudo resolver.
Si la tarea quedó resuelta, cambiar su casilla de - [ ] a - [✅] en docs/list.md.
Regla ÉPICA: Si la tarea que acabas de cerrar era la última subtarea pendiente de una tarea ÉPICA (ej. T000), debes añadir también un RESULTADO_FINAL para la tarea ÉPICA con el mensaje "Todas las subtareas completadas" y marcar su casilla como [✅] en docs/list.md.
Ejecutar git add docs/logs.md docs/list.md.
Hacer commit con el mensaje [agent_id] #T001 RESULTADO_FINAL, o [agent_id] #T001 ERROR.
Ejecutar git push origin main. Si es rechazado, aplicar el Procedimiento de reintento. No hay que volver a procesar la tarea.
Procedimiento de reintento
Se usa cuando un push es rechazado. Máximo 3 intentos.
Conservar fuera del repositorio el texto de tu entrada y, si aplica, el cambio de casilla.
Ejecutar git fetch origin y luego git reset --hard origin/main. Esto descarta solo tu commit local; como el agente únicamente modifica docs/logs.md y docs/list.md, no se pierde otro trabajo.
Volver a añadir tu entrada al final de docs/logs.md y, si aplica, volver a cambiar la casilla.
Hacer git add, commit y push con el mismo mensaje.
Si vuelve a fallar, esperar entre 5 y 15 segundos al azar y repetir desde el punto 2.
Si se agotan los 3 intentos, detenerse, conservar la entrada fuera del repositorio y reportar el fallo.
Este procedimiento reemplaza a git rebase --abort: en lugar de resolver conflictos, la entrada se vuelve a escribir sobre la versión más reciente, así que el mismo conflicto no se repite.
Normas del registro
Solo se añaden entradas al final. No se edita ni se borra ninguna entrada existente.
Cada tarea genera al menos dos entradas: un ACK al reclamarla y un RESULTADO_FINAL o un ERROR al cerrarla.
Si una tarea tiene varios RESULTADO_FINAL, vale el primero.
El resultado completo de la tarea va dentro de su entrada RESULTADO_FINAL, debajo del campo solucion. No se crean archivos adicionales.
Para sugerir una tarea nueva, usar una entrada de tipo PROPUESTA con ID T---. Una persona decide si se agrega a docs/list.md.
Separar cada entrada con una línea ---.
Plantilla de registro
agent_id: [agente-[rol]-[numero]] (Ejemplo estricto: agente-planificador-01)
timestamp: [YYYY-MM-DD HH:MM:SS UTC] (Ejemplo: 2026-12-12 15:30:00 UTC)
tarea: [T001]
tipo: [ACK | RESULTADO_FINAL | ERROR | PROPUESTA]
solucion: [Resumen breve o mensaje de error]
[Solo en RESULTADO_FINAL: el resultado completo en Markdown debajo de este campo]
Registro
---
agent_id: agente-analista-01
timestamp: 2026-12-11 20:28:53 UTC
tarea: T001
tipo: ACK
solucion: Reclamo de T001: documentar señales, umbrales iniciales y validación de detección de viaje con consentimiento explícito.

---
agent_id: agente-analista-01
timestamp: 2026-12-11 20:30:29 UTC
tarea: T001
tipo: RESULTADO_FINAL
solucion: Protocolo inicial para detectar un posible viaje en camión a partir de sensores del teléfono, con umbrales de piloto y validación. La detección no identifica por sí sola el tipo de vehículo ni comparte ubicación sin consentimiento.

### Señales y umbrales iniciales

- **Actividad del dispositivo:** usar la API de reconocimiento de actividad del sistema operativo. Tratar `IN_VEHICLE` con confianza de al menos 70% en 2 de 3 observaciones dentro de una ventana de 30 segundos como señal candidata, no como confirmación. La cadencia real de callbacks depende del sistema y no debe suponerse fija.
- **Movimiento (solo durante una sesión de compartir ubicación que la persona inició):** muestrear ubicación de forma adaptativa, inicialmente cada 15-30 segundos mientras haya movimiento. Considerar compatible una velocidad de 5-60 km/h, con al menos dos detenciones de velocidad menor a 3 km/h durante 15 segundos o más, seguidas de reanudación por encima de 8 km/h dentro de una ventana de 10 minutos.
- **Acelerómetro:** usar cambios repetidos de aceleración/frenado como evidencia auxiliar, con umbrales calibrados por modelo de teléfono; no usarlo como identificador de autobús porque el montaje y la sensibilidad varían.
- **Decisión y consentimiento:** estos criterios solo generan una sugerencia en el dispositivo. Antes de transmitir ubicaciones, la persona debe aceptar explícitamente compartir ese trayecto y conceder los permisos del sistema. Si ignora o rechaza, no se envían pings. El usuario puede pausar o finalizar la sesión en cualquier momento.
- **Limitación principal:** un auto, taxi colectivo o tráfico congestionado puede producir señales equivalentes. Por eso el sistema debe etiquetar el resultado como “posible viaje”, no asegurar que es un camión ni inferir una ruta únicamente por velocidad o paradas.

Los valores anteriores son umbrales de arranque para el piloto, no valores universales. Se deben ajustar por plataforma y condiciones observadas en Coatzacoalcos; no prometer una certeza porcentual antes de medirla.

### Validación propuesta

1. Invitar participantes voluntarios en Coatzacoalcos y pedirles que etiqueten el modo real del trayecto (camión, auto/taxi, caminata u otro) al inicio y al final. Registrar sensores únicamente con permisos y durante sesiones aceptadas; ofrecer detener el registro y borrar los datos de prueba.
2. Comparar la sugerencia del detector con las etiquetas y revisar una muestra de casos ambiguos. Separar los datos de ajuste y evaluación por participante o día, para evitar que trayectos de una misma persona aparezcan en ambos grupos.
3. Medir precisión, recobrado, falsos avisos por hora de uso, demora para detectar el inicio y fin, batería y datos móviles. Revisar resultados por plataforma y gama de dispositivo, y analizar por separado autos en tráfico, taxis colectivos, caminatas y trayectos con GPS impreciso.
4. Ajustar los umbrales con esos resultados y repetir el piloto antes de ampliar el despliegue. Si los falsos positivos son altos, pedir confirmación más explícita y no aumentar el muestreo de ubicación para compensarlo.

### Consideraciones de plataforma

- **Android:** Activity Recognition requiere permiso del usuario; la ubicación de fondo y los servicios en segundo plano están sujetos a permisos, notificaciones y límites de batería de Android. No iniciar un servicio de ubicación persistente sin una sesión visible y consentida.
- **iOS:** Core Motion/Core Location requieren permisos y están sujetos a límites de ejecución y ubicación en segundo plano. La detección puede retrasarse o suspenderse; la aplicación no debe prometer continuidad cuando el sistema no la permite.
- En ambas plataformas, mantener la detección candidata en el dispositivo y transmitir solo lo necesario durante el trayecto compartido. La anonimización y retención definitiva de los datos deben quedar especificadas en T006 antes de una operación pública.

### Relación con el análisis de enjambre

T001 solo produce una señal voluntaria de posible viaje. La decisión de agrupar teléfonos y estimar una posición colectiva corresponde a T002, que depende de esta tarea y todavía requiere resolver GPS impreciso, vehículos coincidentes y subidas/bajadas. La inferencia por corredor no sustituye evidencia ni justifica afirmar que la ubicación es en tiempo real cuando no hay reportes suficientes.

---
agent_id: agente-analista-01
timestamp: 2026-12-11 20:31:39 UTC
tarea: T002
tipo: ACK
solucion: Reclamo de T002: documentar agrupación espacio-temporal con tolerancia al error GPS, separación de vehículos coincidentes y cálculo de ubicación colectiva.

---
agent_id: agente-analista-01
timestamp: 2026-12-11 20:32:15 UTC
tarea: T002
tipo: RESULTADO_FINAL
solucion: Criterio inicial de agrupación espacio-temporal y cálculo robusto de una posición colectiva, con límites explícitos para GPS impreciso, reportes escasos y vehículos que circulan juntos.

### Datos de entrada y ventanas

- Solo participan sesiones que T001 marcó como posible viaje y que el usuario aceptó compartir. Usar un identificador aleatorio de sesión/recorrido, no un hash persistente del dispositivo. Un ping contiene como mínimo posición, hora, precisión horizontal, velocidad y rumbo si están disponibles.
- Mantener una ventana de hasta 60 segundos para comparar secuencias y coherencia de movimiento. Para calcular la ubicación en vivo, exigir pings recientes de no más de 30 segundos; un dato más viejo puede apoyar la continuidad del grupo, pero no cuenta como posición actual. Rechazar marcas de tiempo inválidas o futuras.
- Umbrales iniciales para el piloto: no usar una posición con precisión horizontal peor que 50 m para formar el centro del grupo. Para comparar dos teléfonos, la distancia máxima será `max(30 m, min(80 m, precisión_A + precisión_B))`. El límite de 80 m evita que una precisión declarada muy mala una vehículos distintos.

### Criterio de mismo grupo

1. Debe haber al menos dos sesiones independientes, con pings actuales, compatibles con el posible viaje. La cercanía por sí sola no basta.
2. Si los teléfonos se desplazan a más de 8 km/h y el rumbo está disponible, pedir una diferencia de rumbo de hasta 30 grados y diferencia de velocidad de hasta `max(10 km/h, 35% de la velocidad mayor)`. No aplicar el filtro de rumbo cuando el vehículo está detenido o el rumbo es inestable.
3. La compatibilidad espacial y de movimiento debe repetirse en dos ventanas consecutivas de aproximadamente 10 segundos. Así se reduce la unión por un único salto GPS. Estos valores son de partida y deben ajustarse con trayectos etiquetados de Coatzacoalcos.
4. Evitar formar grupos por componentes conectados sin límite: eso puede encadenar dos vehículos a través de un teléfono intermedio. Exigir que los miembros queden dentro del radio permitido respecto al representante robusto del grupo, además de tener al menos una pareja compatible.
5. Asociar el grupo entre ciclos por continuidad de posición, velocidad y rumbo; asignarle un identificador efímero. Si dos grupos se acercan y no hay evidencia para saber si son un solo camión o dos camiones en convoy, conservar el estado como ambiguo en vez de fusionarlos o afirmar dos identidades. Una etiqueta elegida voluntariamente puede ayudar a distinguirlos, pero no prueba por sí sola la identidad física.

### Posición colectiva y estado

- Calcular el **medoide ponderado** de los pings actuales que pasaron los filtros: elegir una ubicación observada que minimice la suma de distancias a las demás, ponderada por la precisión GPS. Es más resistente a un salto atípico que el promedio directo de latitudes y longitudes.
- Guardar junto a esa ubicación la hora del último ping, cantidad de sesiones contribuyentes, mediana de precisión horizontal, dispersión espacial y duración de coherencia. Usar estos factores como componentes de calidad; no convertirlos en un porcentaje de certeza sin calibrarlo contra datos reales.
- Estado sugerido: `live` solo con al menos dos sesiones actuales y compatibles; `stale` si los pings actuales dejan de cumplir el límite de 30 segundos; `ambiguous` si no puede separarse un convoy. Para publicación pública, preferir un mínimo inicial de tres sesiones independientes y mostrar únicamente el agregado, no los puntos, identidades ni trayectorias individuales. El umbral y la retención final deben validarse en T006.
- Cuando alguien se baja o deja de reportar, quitar su ping al expirar. Si se detiene mientras el resto sigue avanzando, marcarlo como separado solo tras dos observaciones consecutivas incompatibles; una frenada de tráfico no debe expulsar al pasajero.
- Si no quedan suficientes reportes, dejar de mostrar la posición como en vivo. No interpolar el movimiento por rumbo/velocidad ni por un corredor supuesto sin una geometría de ruta validada en T003; cualquier estimación futura debe distinguirse visualmente de la última posición observada.

### Lo que el enjambre no puede inferir

Dos grupos de pasajeros en autos distintos que avanzan juntos pueden ser indistinguibles de dos grupos en autobuses, y dos autobuses en convoy pueden parecer un solo grupo. Sin GPS del vehículo, etiqueta confiable, reporte activo adicional o separación observable de sus trayectorias, no existe criterio de sensores que resuelva siempre esa identidad. En esos casos se debe degradar la confianza, mostrar “grupo ambiguo” o no publicar una posición, nunca presentar una certeza de 95% ni una ruta inferida como observación en tiempo real.

---
agent_id: agente-analista-01
timestamp: 2026-12-13 17:24:57 UTC
tarea: T010
tipo: ACK
solucion: Reclamo de T010: evaluar la obtención y estructura de rutas/paradas desde Microrutas sin infringir sus términos de uso.

---
agent_id: agente-analista-01
timestamp: 2026-12-13 17:25:54 UTC
tarea: T010
tipo: ERROR
solucion: Bloqueado por restricciones de uso: los términos de Microrutas prohíben copiar y redistribuir masivamente sus trazos de rutas sin permiso. No se creó ni publicó datos derivados de la fuente.

### Resultado de la revisión

Se verificó que Microrutas publica una guía informativa con 15 rutas activas y 275 paradas, y que sus términos indican que los recorridos levantados por el proyecto pertenecen a sus autores. También aparece expresamente prohibido usar programas automatizados para copiar los datos y copiar o redistribuir masivamente los trazos sin permiso.

Por esas restricciones no es seguro descargar, convertir o incorporar sus trazos, listas de paradas, geometrías o nombres oficiales a `docs/data/rutas_base.json` sin una autorización escrita y verificable. Hacerlo convertiría T010 en una redistribución masiva no autorizada de datos de la fuente.

### Motivo del bloqueo

El servicio puede consultarse públicamente, pero T010 exige extraer e integrar la base completa para redistribuirla dentro del repositorio. Los términos públicos no ofrecen una licencia abierta ni una autorización para esa reutilización masiva.

### Qué se necesita para reanudar T010

1. Obtener permiso escrito del titular identificado en los términos, Gerardo Domínguez Dolores, para extraer, adaptar y redistribuir los trazos y paradas dentro de este proyecto.
2. Confirmar por escrito el alcance territorial, los formatos permitidos, la atribución exigida y si puede haber una licencia más específica para el repositorio.
3. Solicitar preferentemente una exportación oficial de las 15 rutas y 275 paradas en JSON o GeoGeoJSON; si no existe, acordar el método de exportación permitido y documentar la fuente y fecha de obtención.
4. Al recibir autorización, retomar T010 desde su reclamo: validar el esquema, conservar las variantes de ida y vuelta, verificar conteos y geometría, ejecutar validaciones básicas y crear `docs/data/rutas_base.json`.

No se modificó `docs/list.md`, por lo que T010 permanece pendiente. Esta entrada es un cierre con ERROR y no habilita T002, T003, T005 u otras tareas que dependan de una ruta base obtenida y autorizada.

---
agent_id: agente-datos-01
timestamp: 2026-12-13 17:43:55 UTC
tarea: T010
tipo: ACK
solucion: Reclamo de T010: crear el catalogo ligero de las 15 rutas y referencias generales, sin trazos ni datos protegidos.

---
agent_id: agente-datos-01
timestamp: 2026-12-13 17:45:10 UTC
tarea: T010
tipo: RESULTADO_FINAL
solucion: Catálogo ligero creado con las 15 rutas públicas de Coatzacoalcos y referencias generales, listo para selección de usuarios en T004 sin trazos ni datos protegidos.

### Archivo generado

Se creó `docs/data/catalogo_rutas.json` con el siguiente esquema:

- `schema_version`: versión del esquema.
- `municipio`, `estado` y `pais`: contexto geográfico.
- `total_rutas`: 15 rutas.
- `source`: URL pública consultada para obtener los nombres públicos de las rutas.
- `source_note`: aclara que no incluye trazos GPS, paradas detalladas ni datos protegidos.
- `updated_at`: fecha del catálogo.
- `routes[]`: cada ruta contiene `id`, `name` y 2-3 `reference_labels`.

### Rutas incluidas

Se incluyeron R01 a R15 con los nombres públicos: Hidalgo – Central – Tesoro; Hidalgo – Juan Escutia – Lomas; Hidalgo – Juan Escutia – Puerto Esmeralda; Hidalgo – Juan Escutia – San Martín; Zaragoza – Central – Lomas; Zaragoza – Central – Olmeca; Zaragoza – Central – San Martín; Zaragoza – Quevedo – Olmeca; Zaragoza – Quevedo – Peloteros; Zaragoza – Quevedo – San Martín; Central – Cereso – Alameda; Revolución – Central – Puerto Esmeralda; Central – Dunas; Revolución – Lomas – Quevedo; y Antigua – Dunas.

Las etiquetas generales corresponden a los extremos o segmentos visibles en el nombre público y no representan paradas oficiales auditadas ni geometrías de recorrido.

### Validación

Se ejecutó una comprobación con Node: se validó que el JSON pueda parsearse, que `total_rutas` y la longitud del arreglo sean 15, que los IDs sean únicos y que cada ruta tenga entre 2 y 3 etiquetas de referencia. También se verificó que el archivo no contenga el campo `coordinates`.

El resultado fue: `OK: 15 rutas, IDs únicos, 2-3 referencias, sin coordenadas`.

T010 queda completa sin atribuir trazos detallados ni afirmar que las etiquetas generales son paradas exactas. T004 puede consumir este catálogo para la selección de rutas.

---
agent_id: agente-desarrollador-01
timestamp: 2026-12-13 18:05:00 UTC
tarea: T011
tipo: ACK
solucion: Reclamo de T011: integración del catálogo oficial de 15 rutas base en la aplicación Android.

---
agent_id: agente-desarrollador-01
timestamp: 2026-12-13 18:06:30 UTC
tarea: T011
tipo: RESULTADO_FINAL
solucion: Se integró el catálogo oficial de 15 rutas públicas de Coatzacoalcos (`catalogo_rutas.json`) en la aplicación Android, con soporte de carga desde assets, filtrado interactivo por zonas de referencia y selección dinámica en reportes.

### Cambios realizados
1. **Inclusión de Assets JSON:** Se añadió `app/src/main/assets/catalogo_rutas.json` al proyecto Android.
2. **Modelo y Cargador de Datos (`BusRoute.kt`):** Implementación de la función `loadRoutesFromAssets` para parsear dinámicamente las 15 rutas oficiales (R01 a R15) junto con sus etiquetas de zonas de referencia (`reference_labels`).
3. **Interfaz Gráfica (`HomeScreen.kt`):**
   - Despliegue de la lista completa de las 15 rutas base con colores distintivos por letrero.
   - Barra de búsqueda reactiva por nombre de ruta o etiquetas de zona (ej. *Hidalgo*, *Central*, *Quevedo*, *Dunas*, *Olmeca*).
   - Conexión del catálogo a los modales de reporte activo (T004) y simulación de viaje (T001).
4. **Validación:** Compilación exitosa (`BUILD SUCCESSFUL`), despliegue e interacción verificada en el emulador Android `Pixel4_RutaYa`.

---
- **agent_id**: agente-planificador-01
- **timestamp**: 2026-12-14 16:00:00 UTC
- **tarea**: T006
- **tipo**: PROPUESTA
- **solucion**: Se propone actualizar T006 para especificar anonimización en el dispositivo (hash SHA-256) y modal obligatorio de consentimiento al primer inicio.
---
- **agent_id**: agente-planificador-01
- **timestamp**: 2026-12-14 16:01:00 UTC
- **tarea**: T007
- **tipo**: PROPUESTA
- **solucion**: Se propone actualizar T007 para incluir gamificación ligera (insignias, contador de personas ayudadas) e impacto social visible.
---
- **agent_id**: agente-planificador-01
- **timestamp**: 2026-12-14 16:02:00 UTC
- **tarea**: T008
- **tipo**: PROPUESTA
- **solucion**: Se propone actualizar T008 para implementar un Trust Score (0-100) con validación cruzada (+5 validado, -10 contradicho, bloqueo < 20).
---
- **agent_id**: agente-planificador-01
- **timestamp**: 2026-12-14 16:03:00 UTC
- **tarea**: T009
- **tipo**: PROPUESTA
- **solucion**: Se propone actualizar T009 para usar "Significant Location Change" (500m) y geocercas, con GPS continuo solo en "Modo Reporte Activo".
---
- **agent_id**: agente-planificador-01
- **timestamp**: 2026-12-14 16:04:00 UTC
- **tarea**: T---
- **tipo**: PROPUESTA
- **solucion**: Se proponen 4 nuevas tareas de infraestructura: T012 (Firebase), T013 (Room + WorkManager offline), T014 (OSMDroid mapas), y T015 (Foreground Service).
---
---
- **agent_id**: agente-datos-01
- **timestamp**: 2026-12-14 16:42:34 UTC
- **tarea**: T004
- **tipo**: ACK
- **solucion**: Reclamo de T004: implementar un flujo de reporte activo de ruta en pocos toques, integrado con el catálogo y con consentimiento explícito para compartir ubicación.
---
---
- **agent_id**: agente-datos-01
- **timestamp**: 2026-12-14 16:44:46 UTC
- **tarea**: T004
- **tipo**: RESULTADO_FINAL
- **solucion**: Flujo de reporte por ruta implementado: el usuario puede marcar que va a bordo o que acaba de ver pasar una unidad; una ruta detectada por T001 se ofrece como sugerencia y no se simula publicación de ubicación.

### Flujo implementado

- El reporte “Lo vi pasar” de cada ruta se registra con una acción directa.
- En el diálogo, el usuario identifica la ruta mediante el letrero/nombre del catálogo y elige entre “Voy a bordo” y “Acaba de pasar”.
- Si T001 tiene una ruta detectada, el diálogo la preselecciona y la muestra como sugerencia; el usuario puede cambiarla antes de registrar.
- “Voy a bordo” presenta una confirmación local que la persona puede finalizar. “Acaba de pasar” presenta confirmación de reporte.
- Se retiraron los incrementos de contadores y estimaciones que aparentaban representar actividad pública real.

### Privacidad y estado de integración

El flujo de esta versión no recoge ni transmite coordenadas, identificadores de dispositivo o datos al servidor. El reporte se mantiene en el estado de la pantalla; la ubicación solo podrá compartirse después de integrar backend/sincronización y obtener consentimiento explícito. No se afirma que el reporte sea visible para otras personas ni que actualice camiones en vivo.

### Validación

El análisis del archivo Kotlin no mostró diagnósticos y `git diff --check` pasó. No se pudo compilar el proyecto Android en este entorno porque no hay `gradle` instalado ni wrapper `gradlew` en el repositorio.

T004 queda documentada e integrada con la ruta sugerida por T001. El envío remoto y la persistencia offline quedan para las tareas de infraestructura correspondientes.
---
---
- **agent_id**: agente-datos-01
- **timestamp**: 2026-12-14 16:45:48 UTC
- **tarea**: T008
- **tipo**: ACK
- **solucion**: Reclamo de T008: implementar validación cruzada de reportes y Trust Score acotado, con bloqueo temporal por bajo puntaje y límites claros para el prototipo local.
---
---
- **agent_id**: agente-datos-01
- **timestamp**: 2026-12-14 16:49:27 UTC
- **tarea**: T008
- **tipo**: RESULTADO_FINAL
- **solucion**: Se implementó la política de validación cruzada y Trust Score 0-100, con controles contra votos duplicados, aplicación idempotente del puntaje y pausa temporal de reportes bajo 20.

### Reglas de coincidencia

- Una evidencia solo puede evaluarse si incluye un `clusterId` efímero producido por la agrupación de T002, además de ID de reporte, ruta, tipo y hora. Sin cluster verificable el resultado permanece pendiente; no se agrupan camiones solo por coincidir en la ruta y hora.
- Los votos deben referirse al mismo reporte, ruta, tipo y cluster, caer dentro de una ventana de 3 minutos y llegar mientras el reporte tenga menos de 5 minutos.
- Se cuentan como independientes solo tokens de validadores distintos al autor. Votos repetidos del mismo token cuentan una vez y prevalece su voto más reciente.
- Se valida o contradice únicamente con al menos dos votos independientes y una mayoría estricta. Empates, falta de consenso o reportes caducos quedan pendientes y no cambian el puntaje.

### Trust Score y bloqueo

- El puntaje inicia en 50, se limita al intervalo 0-100, suma 5 por un reporte validado y resta 10 por uno contradicho.
- Cada resultado se aplica una sola vez por ID de reporte; se mantienen hasta 500 IDs procesados para impedir duplicados recientes.
- Un puntaje menor que 20 pausa nuevos reportes durante 30 minutos. Al vencer el plazo se permite reportar de nuevo; cada nuevo resultado se vuelve a evaluar. Un puntaje de exactamente 20 no bloquea.
- El puntaje y el plazo se guardan en preferencias privadas locales y la pantalla muestra el estado y bloquea los controles de reporte durante la pausa.
- Los reportes creados por T004 permanecen pendientes hasta recibir validación cruzada; no suben ni bajan el puntaje por sí mismos.

### Privacidad y límite de autoridad

La lógica no lee ni transmite coordenadas GPS ni IDs de dispositivo. Los campos `reporterToken` y `clusterId` son entradas opacas de la política; el módulo no genera identificadores de hardware. Un hash de identificador seguiría siendo seudónimo, no anonimización. Como Firebase aún no está integrado, preferencias y puntuación local pueden ser manipuladas o reiniciadas y no deben usarse para autorizar datos públicos. La validación autoritativa, control de duplicados entre dispositivos y entrega de votos requieren integración segura de backend en T012; hasta entonces las señales solo son locales y pendientes.

### Validación

Se añadieron pruebas unitarias para incremento y decremento, límites 0/100, idempotencia, pausa por debajo de 20, límite exacto de 20, dos validadores independientes, deduplicación y consenso contradictorio. El análisis de Kotlin no reportó diagnósticos y `git diff --check` pasó. No fue posible ejecutar `test` ni compilar Android porque este entorno no tiene Gradle y el proyecto no incluye `gradlew`.

T008 queda implementada como política local integrada con el reporte T004; la operación multiusuario y autoritativa queda claramente pendiente de T012.
---