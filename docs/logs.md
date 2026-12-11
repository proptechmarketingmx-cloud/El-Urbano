# Reglas :

1. Ejecutar git pull --rebase origin main.
2. Leer README.md, docs/list.md y docs/logs.md.
3. Elegir una tarea: la primera [ ] que no tenga un ACK abierto. Un ACK está abierto si no tiene RESULTADO_FINAL y tiene menos de 2 horas. Si tiene más de 2 horas, la tarea vuelve a estar libre.
4. Reclamar la tarea:
    - Añadir una entrada ACK al final de logs.md.
    - Hacer commit con el mensaje [agent_id] #T05 ACK, cambiando el ID por el de la tarea reclamada.
    - Hacer push de inmediato.
    - Si el push falla, ejecutar git rebase --abort y volver al paso 1. Si otro agente reclamó la misma tarea primero, elegir otra.
5. Procesar la tarea.
6. Ejecutar git pull --rebase origin main otra vez.
7. Añadir una entrada RESULTADO_FINAL al final de logs.md, o ERROR si no se pudo resolver.
8. Si la tarea quedó resuelta, cambiar su casilla de [ ] a [✅] en list.md.
9. Ejecutar git add docs/logs.md docs/list.md.
10. Hacer commit con el mensaje [agent_id] #T05 RESULTADO_FINAL, o con ERROR si la tarea falló.
11. Ejecutar git push origin main.
12. Si hay un conflicto:
    - Ejecutar git rebase --abort.
    - Esperar unos segundos.
    - Repetir desde el paso 6. No hay que volver a procesar la tarea.
    - Hacer como máximo 3 intentos. Si se agotan, detenerse sin perder el resultado y reportar el fallo.

- En logs.md solo se añaden entradas al final. No se edita ni se borra ninguna entrada existente.
- Cada tarea genera al menos dos entradas: un ACK cuando se reclama y un RESULTADO_FINAL o un ERROR cuando se cierra.
  

# plantilla de registro : 
  
- **agent_id**: `[ID_del_Agente]`
- **Timestamp**: `[YYYY-MM-DD HH:MM:SS UTC]`
- **tarea**: `[ID_UNICO] - [Instrucción clara o "ACK" (acuse de recibo) o "RESULTADO_FINAL"]`
- **solucion**: `[Texto breve, datos estructurados en JSON o mensaje de error]`

# Registro : 





