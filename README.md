# Generador de Citas para Barbería — Sistema Multiplataforma (ACA Final)

Sistema multiplataforma integrado desarrollado para la asignatura **Arquitectura de Software (`ISP04`) — Ingeniería de Sistemas (CUN)**, compuesto por un servidor central API REST y tres entornos clientes conectados en tiempo real: **Sitio Web**, **Software de Escritorio (`.jar`)** y **Aplicación Móvil (`.apk`)**.

---

## Arquitectura del Sistema

* **Modelo Arquitectónico (Cap. 2.1):** Modelo **4+1 Vistas de Philippe Kruchten (1995)** con diagramas UML ([ADR-002](docs/adrs/ADR-002-modelo-4-mas-1-vistas-kruchten.md)).
* **Tipo de Arquitectura (Cap. 2.2):** **Modelo Híbrido: Cliente-Servidor Multicliente (API REST v1) + Arquitectura en 3 Capas (`presentacion`, `dominio`, `repositorio`)** con Inversión de Dependencias SOLID ([ADR-001](docs/adrs/ADR-001-estilo-hibrido-cliente-servidor-capas.md)).
* **Calidad y Pruebas:** **TDD (*Red–Green–Refactor*)** con `PyTest` en la Capa de Dominio ([ADR-003](docs/adrs/ADR-003-persistencia-sqlite-y-tdd-en-dominio.md)).

---

## Estructura del Monorepo y Distribución de Roles (4 Integrantes)

| Carpeta | Tecnología | Rol Responsable | Rama Git |
| :--- | :--- | :--- | :--- |
| `/backend` y `/database` | Python 3.11+, FastAPI, SQLite, PyTest | **Integrante 1** (Arquitecto & Backend Lead) | `feat/backend` |
| `/web` | HTML5, CSS3, JavaScript (Fetch API) | **Integrante 2** (Frontend Web & IEEE Lead) | `feat/web` |
| `/desktop` | Java 17+, Swing, `HttpClient`, Gson (`.jar`) | **Integrante 3** (Desktop & Diagramas 4+1 Lead) | `feat/desktop` |
| `/mobile` | Kotlin, Android Studio, Retrofit (`.apk`) | **Integrante 4** (Mobile & QA/Video Lead) | `feat/mobile` |
| `/docs` | Contrato API, ADRs, Diagramas UML 4+1 | Compartido (ver matriz de roles) | Pull Requests a `main` |
| `/releases` | Instaladores compilados (`.jar` y `.apk`) | Integrantes 3 y 4 | Pull Requests a `main` |

---

## Guía Rápida de Ejecución (Día 1 — Backend + Pruebas TDD)

### 1. Instalar dependencias del Backend (Python)
```powershell
cd backend
pip install -r requirements.txt
```

### 2. Ejecutar las pruebas unitarias TDD (`PyTest`)
```powershell
cd backend
pytest -v
```

### 3. Levantar el servidor API REST
```powershell
cd backend
uvicorn main:app --reload --host 0.0.0.0 --port 8000
```
* **Swagger UI (probar los 7 endpoints en navegador):** `http://127.0.0.1:8000/docs`
* **Verificación de estado:** `http://127.0.0.1:8000/api/v1/health`

### Usuarios Demo Precargados (`database/schema.sql`)
| Rol | Correo | Contraseña |
| :--- | :--- | :--- |
| **ADMIN** (Recepción / Escritorio) | `admin@barberia.com` | `admin123` |
| **CLIENTE** (Web / Móvil) | `cliente@barberia.com` | `cliente123` |

---

## Flujo de Trabajo en GitHub (Obligatorio — 40% de la Nota)

1. Cada integrante clona el repo y crea su propia rama desde `main`:
   ```bash
   git checkout -b feat/backend   # o feat/web, feat/desktop, feat/mobile
   ```
2. Cada integrante realiza commits frecuentes desde **su propia cuenta de GitHub** (mínimo 2 por semana).
3. Al completar un avance, abre un **Pull Request** hacia `main` para revisión e integración.
4. Consultar siempre el contrato congelado en [`docs/api-contract.md`](docs/api-contract.md) antes de modificar cualquier campo JSON.
