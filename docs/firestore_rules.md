# 🔥 Configuración, Reglas de Seguridad e Índices de Cloud Firestore (`T022`)

Este documento describe la configuración de Firebase Firestore para **El Urbano**, alineada con [firestore.rules](../firestore.rules) y [firestore.indexes.json](../firestore.indexes.json).

---

## 1. Obtención de `app/google-services.json`

1. Ingresa a [Firebase Console](https://console.firebase.google.com/) y crea/selecciona el proyecto **El Urbano**.
2. Registra la app Android con package name `com.elurbano.app`.
3. Descarga `google-services.json` y colócalo en `app/google-services.json`.
4. Al detectar `app/google-services.json`, `app/build.gradle.kts` activa automáticamente el plugin `com.google.gms.google-services`. Mientras no exista el archivo, la app compila y encola los reportes en Room localmente sin fallar en CI.

---

## 2. Esquema Estricto del Documento (`reports/{report_id}`)

Cada documento enviado por `FirestoreReportRepository` contiene **exactamente 5 campos** (sin coordenadas GPS crudas ni PII):

| Campo | Tipo | Descripción |
| :--- | :--- | :--- |
| `route_id` | `string` | ID oficial de la ruta (`R01`–`R15`) validado contra catálogo y reglas |
| `report_type` | `string` | `"ON_BOARD"` o `"JUST_PASSED"` |
| `hourly_pseudonym` | `string` | Hash `SHA-256` hexadecimal de 64 caracteres (`UUID_instalación + hora`) |
| `timestamp` | `number` | Epoch milisegundos del reporte |
| `zone` | `string` | Zona operativa de la ruta (ej. `"Poniente-Costa"`, `"Las Dunas"`) |

---

## 3. Reglas de Seguridad y Rate Limit (`firestore.rules`)

- Despliega [firestore.rules](../firestore.rules) en la consola o vía Firebase CLI (`firebase deploy --only firestore:rules`).
- Garantiza:
  1. Escritura permitida **únicamente** si el documento tiene **exactamente** los 5 campos anteriores (`keys().hasOnly(...) && keys().size() == 5`), bloqueando inyección de `location` o campos extra.
  2. `hourly_pseudonym` obligatorio y de 64 caracteres hexadecimales SHA-256.
  3. `route_id` validado contra la lista oficial `R01`–`R15`.
  4. **Rate limit de máximo 10 writes por `hourly_pseudonym` por hora** usando transacción atómica contra `rate_limits/{hourly_pseudonym}` y `request.time` (`getAfter`).

---

## 4. Índice Compuesto (`firestore.indexes.json`)

Despliega [firestore.indexes.json](../firestore.indexes.json) (`firebase deploy --only firestore:indexes`) para habilitar consultas en tiempo real sobre `reports` con `(zone ASC, route_id ASC, timestamp DESC)` y `(zone ASC, timestamp DESC)`.
