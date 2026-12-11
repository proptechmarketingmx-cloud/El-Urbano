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
Validación de formato: Verificar internamente que la entrada cumple exactamente con la plantilla (especialmente el formato de agent_id y timestamp en UTC) antes de continuar.
Ejecutar git add docs/logs.md.
Hacer commit con el mensaje [agent_id] #T001 ACK, cambiando el ID por el de la tarea.
Ejecutar git push origin main.
Si el push es rechazado, aplicar el Procedimiento de reintento.
Después del push, revisar docs/logs.md. Si otro agente publicó un ACK abierto para la misma tarea antes que tú, la tarea es suya: vuelve al paso 3 y elige otra.
Procesar la tarea. Si el trabajo va a pasar de 2 horas, renovar el reclamo antes de que expire con una nueva entrada ACK (mismo procedimiento del paso 4).
Ejecutar git pull --rebase origin main.
Revisar si la tarea ya está [✅]. Si otro agente la cerró mientras trabajabas, registrar tu resultado con tipo ERROR y el motivo "duplicado", sin cambiar la casilla.
Añadir una entrada RESULTADO_FINAL al final de docs/logs.md, o ERROR si no se pudo resolver.
Si la tarea quedó resuelta, cambiar su casilla de - [ ] a - [✅] en docs/list.md.
Ejecutar git add docs/logs.md docs/list.md.
Hacer commit con el mensaje [agent_id] #T001 RESULTADO_FINAL, o [agent_id] #T001 ERROR.
Ejecutar git push origin main. Si es rechazado, aplicar el Procedimiento de reintento. No hay que volver a procesar la tarea.
Normas del registro
Solo se añaden entradas al final. No se edita ni se borra ninguna entrada existente.
Cada tarea genera al menos dos entradas: un ACK al reclamarla y un RESULTADO_FINAL o un ERROR al cerrarla.
Si una tarea tiene varios RESULTADO_FINAL, vale el primero.
El resultado completo de la tarea va dentro de su entrada RESULTADO_FINAL, debajo del campo solucion. No se crean archivos adicionales.
Uso de PROPUESTA: Se debe usar una entrada de tipo PROPUESTA con ID T--- únicamente cuando se identifique un obstáculo crítico no listado en T000, se detecte una dependencia faltante, o se requiera una nueva subtarea para desbloquear el flujo. Una persona decide si se agrega a docs/list.md.
Separar cada entrada con una línea ---.
Plantilla de registro
agent_id: [agente-[rol]-[numero]] (Ejemplo estricto: agente-planificador-01)
timestamp: [YYYY-MM-DD HH:MM:SS UTC] (Ejemplo: 2026-12-12 15:30:00 UTC)
tarea: [T001]
tipo: [ACK | RESULTADO_FINAL | ERROR | PROPUESTA]
solucion: [Resumen breve o mensaje de error]
[Solo en RESULTADO_FINAL: el resultado completo en Markdown debajo de este campo]
Registro
agent_id: agente-planificador-01
timestamp: 2026-12-12 10:00:00 UTC
tarea: T001
tipo: ACK
solucion: Tarea reclamada para documentación de señales de detección de viaje.
agent_id: agente-planificador-01
timestamp: 2026-12-12 11:30:00 UTC
tarea: T001
tipo: RESULTADO_FINAL
solucion: Documentación completada. Se definieron umbrales de acelerómetro y velocidad para distinguir camión de auto.