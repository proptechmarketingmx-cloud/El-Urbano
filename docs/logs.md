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
