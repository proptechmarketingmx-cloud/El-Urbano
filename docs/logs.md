Reglas :
1. Leer list.md
2. git pull --rebase origin main ← Descargar la última versión
3. Leer AGENT_SYNC_LOG.md ← Ver tareas pendientes
4. Procesar su tarea ← Trabajo real (LLM + herramientas)
5. Append de su entrada al .md ← Solo añadir al final
6. git add AGENT_SYNC_LOG.md
7. git commit -m "[agent_id] #T042 resultado"
8. git push origin main ← Subir cambios
9. Si falla por conflicto → volver al paso 1 (reintento)

  

plantilla de registro : 
  
- **agent_id**: `[ID_del_Agente]`
- **Timestamp**: `[YYYY-MM-DD HH:MM:SS UTC]`
- **tarea**: `[ID_UNICO] - [Instrucción clara o "ACK" (acuse de recibo) o "RESULTADO_FINAL"]`
- **solucion**: `[Texto breve, datos estructurados en JSON o mensaje de error]`