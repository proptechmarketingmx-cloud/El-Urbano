# 🚌 El Urbano — Aplicación Móvil Colaborativa de Rutas Urbanas

Aplicación Android gratuita (**Kotlin + Jetpack Compose + OSMDroid**) para consultar rutas de camiones urbanos y tiempos estimados de llegada en **Coatzacoalcos, Minatitlán y Allende (Veracruz, México)** mediante crowdsourcing respetuoso de la privacidad.

Este repositorio adopta la estructura de gobernanza y calidad móvil de [`proptechmarketingmx-cloud/Reglas-ia`](https://github.com/proptechmarketingmx-cloud/Reglas-ia).

---

## 📂 Gobernanza y Documentación de Referencia

- [AGENTS.md](AGENTS.md) — Reglas globales de desarrollo móvil, límites, privacidad y reglas geoespaciales de Veracruz. **Léelo primero**.
- [Orchestrator.md](Orchestrator.md) — Reglas de delegación en 3 fases, prioridades y aprobaciones humanas.
- [AI_GUIDELINES.md](AI_GUIDELINES.md) — Estándares de arquitectura MVVM/Clean, rendimiento en gama baja, pruebas unitarias y commits.
- [CLAUDE.md](CLAUDE.md) — Resumen operativo de contexto móvil para asistentes de IA.
- [SKILL.md](SKILL.md) — Flujo paso a paso para crear componentes y pantallas Compose.
- [.env.example](.env.example) — Plantilla de variables de entorno (copiar a `.env` localmente; nunca versionar `.env`).
- [docs/readme.md](docs/readme.md), [docs/list.md](docs/list.md) y [docs/logs.md](docs/logs.md) — Especificación funcional, cola de tareas y bitácora validada por CI.

---

## 🛠️ Requisitos y Comandos de Desarrollo

- **Stack:** Android `minSdk 26` / `targetSdk 35`, Kotlin, Jetpack Compose BOM, Material 3, OSMDroid, JDK 21, Gradle `8.10.2`.
- **Configuración inicial:**
  1. Copiar variables de entorno locales si aplica: `cp .env.example .env`
  2. Configurar `sdk.dir` en `local.properties` (no versionado).
- **Ejecutar pruebas unitarias y compilación Debug:**
  ```bash
  gradle testDebugUnitTest assembleDebug --no-daemon
  ```
- **CI / Quality Gate:** `.github/workflows/agent-quality-gate.yml` valida consistencia entre `docs/data/catalogo_rutas.json` y `app/src/main/assets/catalogo_rutas.json`, verifica que los `route_id` en `demo_routes.geojson` existan en el catálogo oficial, valida `docs/list.md` vs `docs/logs.md`, protege contra `ACCESS_BACKGROUND_LOCATION` y ejecuta compilación/tests Android.

> **Nota:** `app/src/main/assets/demo_routes.geojson` contiene actualmente trazos de demostración (mock/sintéticos) para 4 rutas piloto (R01, R03, R06, R13) con fines de desarrollo UI, cumpliendo la restricción de la T010 de no redistribuir trazos GPS protegidos de terceros sin autorización.
