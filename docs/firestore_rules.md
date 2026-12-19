# 🔥 Configuración y Reglas de Seguridad de Cloud Firestore (`T022`)

Este documento describe la configuración de Firebase Firestore para **El Urbano** y las reglas mínimas obligatorias para permitir reportes ciudadanos anónimos sin exponer PII ni coordenadas GPS.

---

## 1. Obtención de `app/google-services.json`

El archivo `app/google-services.json` **no se versiona si contiene claves privadas sensibles** o bien debe generarse desde la consola de Firebase del proyecto:
1. Ingresa a [Firebase Console](https://console.firebase.google.com/) y crea/selecciona el proyecto **El Urbano**.
2. Registra la app Android con package name `com.elurbano.app`.
3. Descarga `google-services.json` y colócalo en `app/google-services.json`.
4. Al detectar `app/google-services.json`, `app/build.gradle.kts` activa automáticamente el plugin `com.google.gms.google-services`. Mientras no exista el archivo, la app compila y opera en modo local/offline seguro sin fallar en CI.

---

## 2. Esquema Estricto del Documento (`/reports/{doc}`)

Cada documento enviado por `FirestoreReportRepository` contiene **exclusivamente** 4 campos (sin GPS crudo, nombre ni teléfono):

| Campo | Tipo | Descripción |
| :--- | :--- | :--- |
| `routeId` | `string` | ID oficial de la ruta (`R01`–`R15`) |
| `reportType` | `string` | `"ON_BOARD"` o `"JUST_PASSED"` |
| `hourlyPseudonym` | `string` | Hash `SHA-256` horario (64 hex chars, de `HourlyPseudonymizer`) |
| `timestamp` | `number` | Epoch milisegundos del reporte |

---

## 3. Reglas de Seguridad Recomendadas (`firestore.rules`)

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /reports/{doc} {
      allow create: if request.resource.data.keys().hasOnly([
                        'routeId',
                        'reportType',
                        'hourlyPseudonym',
                        'timestamp'
                      ])
                    && request.resource.data.routeId is string
                    && request.resource.data.routeId.size() > 0
                    && request.resource.data.reportType in ['ON_BOARD', 'JUST_PASSED']
                    && request.resource.data.hourlyPseudonym is string
                    && request.resource.data.hourlyPseudonym.matches('^[0-9a-f]{64}$')
                    && request.resource.data.timestamp is int
                    && request.resource.data.timestamp > (request.time.toMillis() - 60000)
                    && request.resource.data.timestamp <= (request.time.toMillis() + 60000);

      allow read: if true;
      allow update, delete: if false;
    }
  }
}
```
