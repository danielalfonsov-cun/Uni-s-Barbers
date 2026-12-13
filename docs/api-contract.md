# Contrato de API REST v1 — Uni's Barbers (Generador de Citas)

> **Propósito (Regla Contract-First):** Este documento congela las rutas, formatos JSON, códigos HTTP y reglas de seguridad para que **Web (Kotlin/JS)**, **Escritorio (Java Swing `.jar`)** y **Móvil (Kotlin `.apk`)** trabajen **en paralelo** contra el mismo backend.

- **URL Base (Nube — Render):** `https://uni-s-barbers.onrender.com/api/v1` *(Swagger público: `https://uni-s-barbers.onrender.com/docs`)*
- **URL Base (Local):** `http://127.0.0.1:8000/api/v1`
- **URL Base (Emulador Android / Kotlin):** `http://10.0.2.2:8000/api/v1`
- **Swagger UI interactivo local:** `http://127.0.0.1:8000/docs` *(incluye botón **Authorize** para probar rutas protegidas con Bearer Token)*
- **Cómo conectar cada cliente a Render sin romper el modo local:**
  - **Escritorio (`.jar`):** `java "-Dbarberia.apiBase=https://uni-s-barbers.onrender.com/api/v1" -jar releases/barberia-desktop.jar`
  - **Web (local contra Render):** `http://localhost:8080/?api=https://uni-s-barbers.onrender.com/api/v1` *(en dominio público apunta a Render automáticamente)*
  - **Móvil (`.apk` contra Render):** `cd mobile && .\gradlew.bat assembleDebug -PAPI_BASE_URL=https://uni-s-barbers.onrender.com/api/v1/`
- **Formato:** `Content-Type: application/json`
- **Estándar de fechas, horas y estados:**
  - `fecha`: `"YYYY-MM-DD"` (ej. `"2026-12-18"`)
  - `hora`: `"HH:MM"` en bloques de 1 hora entre `"09:00"` y `"17:00"`
  - `estado`: `"PENDIENTE"` | `"CONFIRMADA"` | `"ATENDIDA"` | `"CANCELADA"`
  - **Zona horaria:** las fechas y horas se interpretan en hora de Colombia (`America/Bogota`, UTC-5), aunque el servidor esté en UTC.

---

## Seguridad (RBAC con Token Bearer HMAC-SHA256)
* Los endpoints marcados con **`[AUTH]`** exigen un token de **cualquier rol** (`CLIENTE` o `ADMIN`); sin token o con token inválido → **`401 Unauthorized`**. Lo que se puede hacer depende del rol (ver cada endpoint).
* Los endpoints marcados con **`[ADMIN]`** exigen el encabezado:
  ```http
  Authorization: Bearer <token_devuelto_por_login>
  ```
* Sin token o con token inválido → **`401 Unauthorized`**.
* Con token de rol `CLIENTE` → **`403 Forbidden`**.

---

## 1. Salud del Servicio

### `GET /api/v1/health`
**Response `200 OK`:**
```json
{ "status": "ok", "service": "barberia-citas-api", "version": "1.1.0" }
```

---

## 2. Autenticación y Registro

### `POST /api/v1/auth/login`
**Request:**
```json
{
  "email": "admin@barberia.com",
  "password": "admin123"
}
```
*(Cliente demo precargado: `cliente@barberia.com` / `cliente123`)*

**Response `200 OK`:**
```json
{
  "usuario_id": 1,
  "nombre": "Administrador Recepción",
  "email": "admin@barberia.com",
  "rol": "ADMIN",
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

### `POST /api/v1/auth/register` — Registrar cliente nuevo (Web / Móvil)
**Request:**
```json
{
  "nombre": "Carlos Gómez",
  "email": "carlos.gomez@correo.com",
  "password": "clave123"
}
```
**Response `201 Created`:** Mismo formato que `LoginResponse` con `"rol": "CLIENTE"` y token firmado.
* Errores: `400 Bad Request` (datos inválidos / clave < 6 caracteres), `409 Conflict` (correo ya registrado).

---

## 3. Catálogo de Servicios

### `GET /api/v1/servicios`
**Response `200 OK`:**
```json
[
  { "id": 1, "nombre": "Corte Clásico", "duracion_min": 60, "precio": 25000 },
  { "id": 2, "nombre": "Corte Fade + Perfilado", "duracion_min": 60, "precio": 32000 }
]
```

### `POST /api/v1/servicios` **`[ADMIN]`**
**Request:**
```json
{ "nombre": "Corte + Mascarilla", "duracion_min": 60, "precio": 38000 }
```
**Response `201 Created`:** Objeto `ServicioOut`.

### `PUT /api/v1/servicios/{servicio_id}` **`[ADMIN]`**
**Request:** Igual a `POST /servicios`.
**Response `200 OK`:** Objeto `ServicioOut` actualizado (`404` si no existe).

---

## 4. Catálogo de Barberos

### `GET /api/v1/barberos`
- Query param opcional: `incluir_inactivos=true` (por defecto `false`, devuelve solo activos).

**Response `200 OK`:**
```json
[
  { "id": 1, "nombre": "Carlos Mendoza", "especialidad": "Fade y Diseño Moderno", "activo": true }
]
```

### `POST /api/v1/barberos` **`[ADMIN]`**
**Request:**
```json
{ "nombre": "Sebastián Gil", "especialidad": "Fade y Navaja" }
```
**Response `201 Created`:** Objeto `BarberoOut`.

### `PUT /api/v1/barberos/{barbero_id}` **`[ADMIN]`**
**Request:** Igual a `POST /barberos`.
```json
{ "nombre": "Sebastián Gil", "especialidad": "Fade, Navaja y Barba" }
```
**Response `200 OK`:** Objeto `BarberoOut` actualizado (conserva su estado `activo`; `404` si no existe).

### `PATCH /api/v1/barberos/{barbero_id}/estado` **`[ADMIN]`**
**Request:**
```json
{ "activo": false }
```
**Response `200 OK`:** Objeto `BarberoOut` actualizado (`404` si no existe).

---

## 5. Disponibilidad y Citas

### `GET /api/v1/disponibilidad?barbero_id=1&fecha=2026-12-18`
**Response `200 OK`:**
```json
{
  "barbero_id": 1,
  "fecha": "2026-12-18",
  "horas_disponibles": ["09:00", "10:00", "11:00", "13:00", "14:00", "15:00", "16:00", "17:00"]
}
```
* Si `fecha` es **hoy**, solo se devuelven las horas **posteriores a la hora actual** (a las 10:30 la primera hora disponible es `"11:00"`).
* Errores: `400 Bad Request` (fecha pasada o formato inválido), `404 Not Found` (barbero inexistente/inactivo).

### `POST /api/v1/citas` **`[AUTH]`** — Generar una nueva cita
La cita queda ligada al usuario del token (`usuario_id`). Un `CLIENTE` agenda para sí mismo; un `ADMIN` puede registrar citas presenciales (recepción).

**Request:**
```json
{
  "cliente_nombre": "Juan Pérez",
  "cliente_telefono": "3001234567",
  "barbero_id": 1,
  "servicio_id": 2,
  "fecha": "2026-12-18",
  "hora": "12:00"
}
```
**Response `201 Created`:**
```json
{
  "id": 1,
  "cliente_nombre": "Juan Pérez",
  "cliente_telefono": "3001234567",
  "barbero_id": 1,
  "barbero_nombre": "Carlos Mendoza",
  "servicio_id": 2,
  "servicio_nombre": "Corte Fade + Perfilado",
  "servicio_precio": 32000,
  "fecha": "2026-12-18",
  "hora": "12:00",
  "estado": "PENDIENTE",
  "usuario_id": 2
}
```
* `usuario_id`: usuario que pidió la cita (`null` en citas creadas antes de la v1.2).
* Errores: `400` (campos vacíos, fecha pasada, hora de hoy que ya pasó, hora fuera de horario), `404` (barbero/servicio inexistente), **`409 Conflict`** (el barbero ya tiene cita activa en esa fecha y hora).

### `GET /api/v1/citas` **`[AUTH]`**
- Query params opcionales: `fecha=YYYY-MM-DD`, `barbero_id=1`, `estado=PENDIENTE`.
- `CLIENTE`: devuelve **solo sus citas** ("Mis citas"). `ADMIN`: devuelve todas (agenda de recepción).
- **Response `200 OK`:** Lista de objetos `CitaOut`.

### `PATCH /api/v1/citas/{id}/estado` **`[AUTH]`**
**Request:**
```json
{ "estado": "CONFIRMADA" }
```
* Transiciones permitidas: `PENDIENTE -> CONFIRMADA | CANCELADA`, `CONFIRMADA -> ATENDIDA | CANCELADA`.
* `ADMIN`: cualquier transición permitida sobre cualquier cita.
* `CLIENTE`: solo puede pasar **sus** citas a `CANCELADA` (otro estado → `403`; cita de otro usuario → `404`, como si no existiera).
* **Response `200 OK`:** Objeto `CitaOut` actualizado.

### `GET /api/v1/citas/resumen?fecha=2026-12-18` **`[ADMIN]`** — Resumen de Recepción (Escritorio)
**Response `200 OK`:**
```json
{
  "fecha": "2026-12-18",
  "total_citas": 3,
  "pendientes": 1,
  "confirmadas": 1,
  "atendidas": 1,
  "canceladas": 0,
  "ingresos_atendidos": 25000,
  "ingresos_proyectados": 99000
}
```
