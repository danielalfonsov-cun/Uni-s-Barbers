# Entorno Web — Santiago (Integrante 2 · Kotlin/JS)

- **Rama Git:** `Santiago` → Pull Request a `main` (revisa y fusiona Daniel)
- **Decisión de tecnología:** [ADR-004](../docs/adrs/ADR-004-web-en-kotlin-y-tema-visual-compartido.md) — Kotlin/JS (el docente pidió Kotlin, Java y Python).
- **Tema visual compartido:** [`../shared/theme`](../shared/theme) (colores únicos para Web, Escritorio y Móvil).
- **Contrato API:** Ver [`../docs/api-contract.md`](../docs/api-contract.md)

## Qué hace cada rol
| Rol | Secciones |
| :--- | :--- |
| Visitante | Ingresar o **registrarse** como cliente (`POST /auth/login`, `POST /auth/registro`). |
| CLIENTE | **Catálogo** (barberos y servicios con precio y duración) · **Agendar cita** (servicio → barbero → fecha → solo horas libres de ese barbero; no deja fechas ni horas pasadas) · **Mis citas** (solo las propias; cancelar las activas). |
| ADMIN | **Agenda del día** (todas las citas de una fecha, conteo por estado, ingresos, Confirmar / Marcar atendida / Cancelar) · **Barberos y servicios** (crear, editar, activar/desactivar barberos; crear y editar servicios). |

Todas las rutas de citas envían el token (`Authorization: Bearer`); si expira, la web vuelve al login y lo explica.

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
| `api/` | Clientes REST (`AuthApi`, `CatalogoApi`, `CitasApi`) detrás de la interfaz `ClienteHttp` (implementación real: Fetch API). |
| `sesion/` | Sesión y token Bearer en `localStorage` (`RepositorioSesion`). |
| `login/`, `registro/` | Validación y estado del acceso (`ControladorLogin`, `ControladorRegistro`). |
| `navegacion/` | Menú permitido para cada rol. |
| `catalogo/`, `citas/`, `gestion/` | Controladores de cada pantalla (estado con `StateFlow`, sin HTML) y reglas (`ReglasCita`). |
| `comun/` | Mensajes, validaciones, formato (pesos, hora 12 h, fechas en español) y fecha de Colombia. |
| `ui/` | Pantallas en Compose HTML; solo dibujan el estado. Colores desde `shared/theme`. |

## Pruebas (TDD, `kotlin.test` en Node)
```powershell
.\gradlew :shared:theme:allTests :web:jsNodeTest
```
