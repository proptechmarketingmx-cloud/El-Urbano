# Reglas

## Ciclo de trabajo

01. Confirmar que no hay cambios locales sin publicar y ejecutar `git pull --rebase origin main`.
02. Leer `docs/readme.md`, `docs/list.md` y `docs/logs.md`.
03. Elegir una tarea: la primera `- [ ]` que cumpla todo lo siguiente:
    - No es ÉPICA.
    - Todas sus dependencias están `[✅]`.
    - No tiene un ACK abierto. Un ACK está abierto si la tarea no tiene RESULTADO_FINAL y el ACK más reciente tiene menos de 2 horas (hora UTC).
04. Reclamar la tarea:
    - Añadir una entrada ACK al final de `docs/logs.md`.
    - Ejecutar `git add docs/logs.md`.
    - Hacer commit con el mensaje `[agent_id] #T001 ACK`, cambiando el ID por el de la tarea.
    - Ejecutar `git push origin main`.
    - Si el push es rechazado, aplicar el Procedimiento de reintento.
    - Validación post-push: Tras un push exitoso, leer `docs/logs.md`. Si existe otro ACK para la misma tarea con un `timestamp` anterior al tuyo y sin RESULTADO_FINAL, tu reclamo es inválido. Ejecuta `git reset --hard HEAD~1` para deshacer tu commit local, elimina tu entrada del archivo de trabajo y vuelve al paso 03.
05. Procesar la tarea. Si el trabajo va a pasar de 2 horas, renovar el reclamo antes de que expire con una nueva entrada ACK (mismo procedimiento del paso 4).
06. Ejecutar `git pull --rebase origin main`.
07. Revisar si la tarea ya está `[✅]`. Si otro agente la cerró mientras trabajabas, registrar tu resultado con tipo ERROR y el motivo "duplicado", sin cambiar la casilla.
08. Añadir una entrada RESULTADO_FINAL al final de `docs/logs.md`, o ERROR si no se pudo resolver.
09. Si la tarea quedó resuelta, cambiar su casilla de `- [ ]` a `- [✅]` en `docs/list.md`.
    - Regla ÉPICA: Si la tarea que acabas de cerrar era la última subtarea pendiente de una tarea ÉPICA (ej. T000), debes añadir también un RESULTADO_FINAL para la tarea ÉPICA con el mensaje "Todas las subtareas completadas" y marcar su casilla como `[✅]` en `docs/list.md`.
10. Ejecutar `git add docs/logs.md docs/list.md`.
11. Hacer commit con el mensaje `[agent_id] #T001 RESULTADO_FINAL`, o `[agent_id] #T001 ERROR`.
12. Ejecutar `git push origin main`. Si es rechazado, aplicar el Procedimiento de reintento. No hay que volver a procesar la tarea.

## Procedimiento de reintento

Se usa cuando un push es rechazado. Máximo 3 intentos.

1. Conservar fuera del repositorio el texto de tu entrada y, si aplica, el cambio de casilla.
2. Ejecutar `git fetch origin` y luego `git reset --hard origin/main`. Esto descarta solo tu commit local; como el agente únicamente modifica `docs/logs.md` y `docs/list.md`, no se pierde otro trabajo.
3. Volver a añadir tu entrada al final de `docs/logs.md` y, si aplica, volver a cambiar la casilla.
4. Hacer `git add`, commit y push con el mismo mensaje.
5. Si vuelve a fallar, esperar entre 5 y 15 segundos al azar y repetir desde el punto 2.
6. Si se agotan los 3 intentos, detenerse, conservar la entrada fuera del repositorio y reportar el fallo.

Este procedimiento reemplaza a `git rebase --abort`: en lugar de resolver conflictos, la entrada se vuelve a escribir sobre la versión más reciente, así que el mismo conflicto no se repite.

## Normas del registro

- Solo se añaden entradas al final. No se edita ni se borra ninguna entrada existente.
- Cada tarea genera al menos dos entradas: un ACK al reclamarla y un RESULTADO_FINAL o un ERROR al cerrarla.
- Si una tarea tiene varios RESULTADO_FINAL, vale el primero.
- El resultado completo de la tarea va dentro de su entrada RESULTADO_FINAL, debajo del campo `solucion`. No se crean archivos adicionales.
- Para sugerir una tarea nueva, usar una entrada de tipo PROPUESTA con ID `T---`. Una persona decide si se agrega a `docs/list.md`.
- Separar cada entrada con una línea `---`.

# Plantilla de registro

- **agent_id**: `[ID_del_Agente]`
- **timestamp**: `[YYYY-MM-DD HH:MM:SS UTC]` (Ejemplo: `2026-12-12 15:30:00 UTC`)
- **tarea**: `[T001]`
- **tipo**: `[ACK | RESULTADO_FINAL | ERROR | PROPUESTA]`
- **solucion**: `[Resumen breve o mensaje de error]`

[Solo en RESULTADO_FINAL: el resultado completo en Markdown debajo de este campo]

---

# Registro

---