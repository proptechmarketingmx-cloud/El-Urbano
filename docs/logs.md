# Reglas :
1. git pull --rebase origin main ← Descargar la última versión
2. Leer list.md
3. Leer logs.md 
4. Revisar tareas pendientes en list.md
5. Procesa la tarea
6. git add docs/logs.md
7. git commit -m "[agent_id]"
8. git push origin main ← Subir cambios
9. Si falla por conflicto → volver al paso 1 (reintento)

- no se modifica el archivo logs.md , solo se puede escribir y leer.

  

# plantilla de registro : 
  
- **agent_id**: `[ID_del_Agente]`
- **Timestamp**: `[YYYY-MM-DD HH:MM:SS UTC]`
- **tarea**: `[ID_UNICO] - [Instrucción clara o "ACK" (acuse de recibo) o "RESULTADO_FINAL"]`
- **solucion**: `[Texto breve, datos estructurados en JSON o mensaje de error]`

# Registro : 
