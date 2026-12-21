# AVISO DE PRIVACIDAD — EL URBANO

**Última actualización y vigencia:** 19 de diciembre de 2026 (vigencia indefinida en tanto la aplicación permanezca disponible o hasta la publicación de una nueva versión en esta misma URL).

De conformidad con la **Ley Federal de Protección de Datos Personales en Posesión de los Particulares (LFPDPPP)** vigente en México, se emite el presente **AVISO DE PRIVACIDAD** aplicable a la aplicación móvil gratuita **El Urbano**.

---

## 1. Responsable del Tratamiento
- **Responsable:** Proptech Marketing MX
- **Correo electrónico de contacto:** [proptechmarketing.mx@gmail.com](mailto:proptechmarketing.mx@gmail.com)
- **Ámbito de operación:** Coatzacoalcos, Minatitlán y Allende, Veracruz, México.

---

## 2. Finalidad del Tratamiento
Los datos tratados se utilizan exclusivamente para las siguientes finalidades primarias:
1. Permitir la **consulta del catálogo de rutas** de transporte urbano y sus referencias de zona.
2. Procesar y mostrar **reportes ciudadanos colaborativos de avistamiento** ("Voy a bordo" / "Acaba de pasar") en tiempo real de forma agregada.
3. Aplicar filtros anti-abuso y validación cruzada entre reportes para mejorar la confiabilidad de la señal en vivo.

**Finalidades secundarias:** No utilizamos tus datos personales para perfiles comerciales individualizados ni venta de bases de datos a terceros. La aplicación muestra anuncios mediante **Google AdMob** bajo sus políticas estándar de privacidad y SDK de Google Play Services.

---

## 3. Datos Recabados y Tratamiento
Para operar la funcionalidad básica de consulta de rutas **no se recopilan datos personales**.

Al aceptar participar voluntariamente enviando reportes ciudadanos, únicamente se procesan y transmiten los siguientes 5 campos mínimos:
- **ID anónimo / seudónimo horario de sesión (`hourly_pseudonym`):** Hash criptográfico (`SHA-256`) generado localmente a partir de un UUID aleatorio por instalación almacenado de forma cifrada (`EncryptedSharedPreferences`) y la hora redondeada; **rota cada hora** para impedir el seguimiento continuo entre sesiones.
- **Identificador de ruta (`route_id`):** Ruta de camión seleccionada del catálogo oficial (`R01`–`R15`).
- **Tipo de reporte (`report_type`):** `"ON_BOARD"` (*Voy a bordo*) o `"JUST_PASSED"` (*Acaba de pasar*).
- **Marca de tiempo (`timestamp`):** Momento del reporte para calcular vigencia y decaimiento en la ventana de tiempo real.
- **Zona (`zone`):** Zona general de operación de la ruta (ej. `"Poniente-Costa"`, `"Las Dunas"`).

### Regla estricta sobre ubicación GPS y privacidad
- **No se recopila ni transmite ubicación GPS cruda** de las personas en los reportes ciudadanos enviados al servidor.
- El permiso opcional de ubicación en la pantalla de mapa se utiliza exclusivamente de forma local en el dispositivo para centrar el mapa en la zona del usuario; si el usuario rechaza el permiso, la aplicación continúa operando normalmente mostrando una parada de referencia.
- El consentimiento y puntaje local de confianza se almacenan únicamente en el dispositivo y se eliminan si el usuario retira su consentimiento desde el icono de candado dentro de la aplicación.

---

## 4. Derechos ARCO y Revocación del Consentimiento
Como titular, tienes derecho a ejercer en cualquier momento tus **Derechos ARCO** (Acceso, Rectificación, Cancelación y Oposición), así como revocar el consentimiento otorgado:
- **Vía aplicación móvil:** Toca el icono de **Privacidad (candado)** en la pantalla principal o en el mapa de ruta y selecciona *"Retirar consentimiento"*.
- **Vía correo electrónico:** Envía una solicitud a [proptechmarketing.mx@gmail.com](mailto:proptechmarketing.mx@gmail.com) con el asunto *"Derechos ARCO - El Urbano"*, indicando tu petición y el medio para comunicarte la respuesta en un plazo máximo de 20 días hábiles conforme a la LFPDPPP.

---

## 5. Transferencias y Terceros
- Los reportes agregados de rutas se almacenan en infraestructura de **Google Firebase (Cloud Firestore)** sin incluir nombres, correos, teléfonos ni coordenadas GPS personales.
- Para el despliegue de un banner informativo/publicitario en la pantalla de mapa se integra **Google AdMob**, sujeto al aviso y controles de privacidad de Google.

---

## 6. Cambios al Aviso de Privacidad
Cualquier modificación sustancial al presente **AVISO DE PRIVACIDAD** será publicada en esta misma dirección web y notificada dentro de la aplicación antes de entrar en vigor.
