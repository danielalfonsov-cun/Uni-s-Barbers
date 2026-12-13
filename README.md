# Generador de Citas para Barbería — Sistema Multiplataforma (ACA Final)

Sistema multiplataforma desarrollado para la asignatura **Arquitectura de Software (`ISP04`) — Ingeniería de Sistemas (CUN)**. La API REST centraliza las citas de la barbería. Web, Desktop y Android comparten la agenda mediante la API REST. Los clientes reservan y cancelan citas desde Web y Android. Recepción gestiona la agenda desde Web y Desktop.

---

## Arquitectura del Sistema

* **Modelo Arquitectónico (Cap. 2.1):** Modelo **4+1 Vistas de Philippe Kruchten (1995)** con diagramas UML ([ADR-002](docs/adrs/ADR-002-modelo-4-mas-1-vistas-kruchten.md)).
* **Tipo de Arquitectura (Cap. 2.2):** **Modelo Híbrido: Cliente-Servidor Multicliente (API REST v1) + Arquitectura en 3 Capas (`presentacion`, `dominio`, `repositorio`)** con Inversión de Dependencias SOLID ([ADR-001](docs/adrs/ADR-001-estilo-hibrido-cliente-servidor-capas.md)).
* **Calidad y Pruebas:** **TDD (*Red–Green–Refactor*)** con `PyTest` en la Capa de Dominio ([ADR-003](docs/adrs/ADR-003-persistencia-sqlite-y-tdd-en-dominio.md)).

---

## Estructura del Monorepo y Distribución de Roles (4 Integrantes)

| Carpeta | Tecnología | Integrante y Rol Responsable | Rama Git |
| :--- | :--- | :--- | :--- |
| `/backend` y `/database` | Python 3.11+, FastAPI, SQLite, PyTest | **Daniel** — Integrante 1 (Arquitecto & Backend Lead) | `Daniel` |
| `/web` y `/shared/theme` | Kotlin/JS (compila a HTML/CSS/JS), Gradle, `kotlin.test` ([ADR-004](docs/adrs/ADR-004-web-en-kotlin-y-tema-visual-compartido.md)) | **Santiago** — Integrante 2 (Frontend Web & IEEE Lead) | `Santiago` |
| `/desktop` | Java 17+, Swing, `HttpClient`, Gson (`.jar`) | **Jonathan** — Integrante 3 (Desktop & Diagramas 4+1 Lead) | `Jonathan` |
| `/mobile` | Kotlin, Android Studio, Retrofit (`.apk`) | **Brian** — Integrante 4 (Mobile & QA/Video Lead) | `Brian` |
| `/docs` | Contrato API, ADRs, Diagramas UML 4+1 | Compartido (ADRs: Daniel · Diagramas 4+1: Jonathan) | Pull Requests a `main` |
| `/releases` | Instaladores compilados (`.jar` y `.apk`) | **Jonathan** (`.jar`) y **Brian** (`.apk`) | Pull Requests a `main` |

> **Ramas personales ya creadas en el repositorio:** `Daniel`, `Brian`, `Santiago` y `Jonathan`.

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

### Ejecutar la entrega Desktop

Con la API iniciada en el puerto 8000, abre otra terminal en la raíz del repositorio y ejecuta el [JAR de recepción](releases/barberia-desktop.jar) con Java 17 o superior.

```powershell
java -jar releases/barberia-desktop.jar
```

La prueba de entrega verificó que una cita creada en Web y confirmada en Swing aparece como **Confirmada** en **Mis citas**. Consulta los [pasos y el resultado de la prueba](desktop/README.md#comprobar-la-agenda-compartida).

---

## Flujo de Trabajo en GitHub (Obligatorio — 40% de la Nota)

1. Cada integrante clona el repositorio y se cambia a **su rama personal ya creada** (`Daniel`, `Brian`, `Santiago` o `Jonathan`):
   ```bash
   git clone https://github.com/danielalfonsov-cun/Uni-s-Barbers.git
   cd Uni-s-Barbers
   git checkout Daniel    # cambiar por Brian, Santiago o Jonathan según corresponda
   ```
2. Cada integrante realiza commits frecuentes desde **su propia cuenta de GitHub** (mínimo 2 por semana) y sube a su rama:
   ```bash
   git add .
   git commit -m "feat: descripción clara del avance"
   git push origin Daniel # cambiar por tu rama personal
   ```
3. Al completar un avance, abre un **Pull Request** en GitHub desde su rama hacia `main`.
   * **Regla de gobernanza:** **Únicamente Daniel (`danielalfonsov-cun`, Arquitecto / Líder Técnico) revisa y realiza los merges hacia `main`.** Ningún otro integrante debe hacer `push` directo ni `merge` a `main`.
4. Antes de empezar una nueva sesión de trabajo, sincroniza los cambios ya aprobados por Daniel en `main`:
   ```bash
   git pull origin main
   ```
5. Consultar siempre el contrato congelado en [`docs/api-contract.md`](docs/api-contract.md) antes de modificar cualquier campo JSON.
