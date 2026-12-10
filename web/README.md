# Entorno Web — Santiago (Integrante 2 · Kotlin/JS)

- **Rama Git:** `Santiago` → Pull Request a `main` (revisa y fusiona Daniel)
- **Decisión de tecnología:** [ADR-004](../docs/adrs/ADR-004-web-en-kotlin-y-tema-visual-compartido.md) — Kotlin/JS (el docente pidió Kotlin, Java y Python).
- **Tema visual compartido:** [`../shared/theme`](../shared/theme) (colores únicos para Web, Escritorio y Móvil).
- **Contrato API:** Ver [`../docs/api-contract.md`](../docs/api-contract.md)
- **Pantallas MVP (3 vistas):**
  1. Catálogo de barberos y servicios (`GET /api/v1/barberos`, `GET /api/v1/servicios`).
  2. Generador de cita (`GET /api/v1/disponibilidad` + `POST /api/v1/citas`).
  3. Consulta y cancelación de citas (`GET /api/v1/citas`, `PATCH /api/v1/citas/{id}/estado`).

## Requisitos
- **JDK 17 o superior** (por ejemplo Temurin 21). Gradle no hace falta instalarlo: se usa `gradlew`.

## Pruebas del tema (desde la raíz del repositorio)
```powershell
.\gradlew :shared:theme:allTests
```
