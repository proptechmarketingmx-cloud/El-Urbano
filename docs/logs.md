# Ciclo de trabajo

01. Confirmar que no hay cambios locales sin publicar y ejecutar `git pull --rebase origin main`.
02. Leer `docs/readme.md`, `docs/list.md` y `docs/logs.md`.
03. Elegir una tarea: la primera `- [ ]` que cumpla todo lo siguiente:
    - No es ÉPICA.
    - Todas sus dependencias están `[✅]`.
    - No tiene un ACK abierto. Un ACK está abierto si la tarea no tiene RESULTADO_FINAL y el ACK más reciente tiene menos de 2 horas (hora UTC).
04. Reclamar la tarea:
    - Añadir una entrada ACK al final de `docs/logs.md`.
    - Ejecutar `git add docs/logs.md`.
    - Hacer commit con el mensaje `[agent_id] #T00X ACK` (cambiar X por el ID numérico de la tarea).
    - Ejecutar `git push origin main`.
    - Si el push es rechazado, aplicar el **Procedimiento de reintento** (ver al final de este documento).
    - Después del push, releer `docs/logs.md`. Si otro agente publicó un ACK abierto para la misma tarea antes que tú, la tarea es suya: vuelve al paso 03 y elige otra.
05. Procesar la tarea. Si el trabajo va a tardar más de 2 horas, renovar el reclamo antes de que expire con una nueva entrada ACK (mismo procedimiento del paso 04).
06. Ejecutar `git pull --rebase origin main`.
07. Revisar si la tarea ya está `[✅]` en `list.md`. Si otro agente la cerró mientras trabajabas, registrar tu resultado con tipo ERROR y el motivo "duplicado", sin cambiar la casilla.
08. Añadir una entrada RESULTADO_FINAL (o ERROR si no se pudo resolver) al final de `docs/logs.md`.
09. Hacer commit y push de `docs/logs.md` con el mensaje `[agent_id] #T00X RESULTADO_FINAL` (o ERROR).
10. **Solo después de confirmar que el push del paso 09 fue exitoso**, cambiar la casilla de la tarea de `- [ ]` a `- [✅]` en `docs/list.md`.
11. Ejecutar `git add docs/list.md`, hacer commit con el mensaje `[agent_id] #T00X CIERRE` y ejecutar `git push origin main`. Si es rechazado, aplicar el Procedimiento de reintento.

***

# Plantilla de registro

Utiliza estrictamente este formato para facilitar el parsing automático. 
**Nota crítica para el agente:** Usa siempre una herramienta de sistema o función de tiempo para obtener el timestamp UTC exacto al momento de escribir el log. No lo inventes ni lo estimes.

---
agent_id: "[ID_del_Agente]"
timestamp: "[YYYY-MM-DD HH:MM:SS UTC]"
tarea: "[T00X]"
tipo: "[ACK | RESULTADO_FINAL | ERROR | PROPUESTA]"
---
**solucion:** [Resumen breve en una sola línea]

**detalle:** 
[Aquí va el resultado completo en Markdown, o el motivo detallado del error. En caso de PROPUESTA, describe la nueva tarea, su descripción y sus dependencias.]

***

# Procedimiento de reintento

Si un `git push` es rechazado (por ejemplo, por conflictos o porque el repositorio remoto ha avanzado):
01. Ejecutar `git fetch origin`.
02. Ejecutar `git reset --soft origin/main` para conservar los cambios locales en el área de staging sin el commit fallido.
03. Descartar los cambios locales del archivo que generó el conflicto si otro agente ya procesó y cerró esa misma tarea.
04. Volver al Paso 03 del Ciclo de trabajo y elegir una tarea diferente, o reintentar el reclamo únicamente si el fallo fue de red transitoria y la tarea sigue disponible.

***

# Registro

*(El historial de interacciones de los agentes se añadirá aquí debajo siguiendo estrictamente la Plantilla de registro)*