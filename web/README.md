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

## Levantar la web (desde la raíz del repositorio)
1. Backend encendido en `http://127.0.0.1:8000` (ver `README.md` principal).
2. Servidor de desarrollo de la web:
   ```powershell
   .\gradlew :web:jsBrowserDevelopmentRun --continuous
   ```
3. Abrir **http://localhost:8080** — usuarios demo: `cliente@barberia.com` / `cliente123`, `admin@barberia.com` / `admin123`.

## Estructura (capas, G5)
| Paquete | Responsabilidad |
| :--- | :--- |
| `api/` | Cliente REST (`AuthApi`) detrás de la interfaz `ClienteHttp` (implementación real: Fetch API). |
| `sesion/` | Sesión y token Bearer en `localStorage` (`RepositorioSesion`). |
| `login/` | Validación del formulario y estado de la pantalla (`ValidadorLogin`, `ControladorLogin`), sin HTML. |
| `ui/` | Pantallas en Compose HTML; solo dibujan el estado. Colores desde `shared/theme`. |

## Pruebas (TDD, `kotlin.test` en Node)
```powershell
.\gradlew :shared:theme:allTests :web:jsNodeTest
```
