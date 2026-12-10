# Contrato de API REST v1 — Generador de Citas para Barbería

> **Propósito (Regla Contract-First):** Este documento congela las rutas, formatos JSON y códigos HTTP para que **Web (HTML/JS)**, **Escritorio (Java Swing `.jar`)** y **Móvil (Kotlin `.apk`)** puedan desarrollarse **en paralelo** desde el Día 1 sin esperar cambios de último minuto en el Backend.

- **URL Base (Local):** `http://127.0.0.1:8000/api/v1`
- **URL Base (Emulador Android / Kotlin):** `http://10.0.2.2:8000/api/v1`
- **Documentación interactiva (Swagger UI):** `http://127.0.0.1:8000/docs`
- **Formato de datos:** `Content-Type: application/json`
- **Estándar de fechas y horas:**
  - `fecha`: `"YYYY-MM-DD"` (ejemplo: `"2026-12-18"`)
  - `hora`: `"HH:MM"` en bloques de 1 hora entre `"09:00"` y `"17:00"` (9 franjas diarias)
  - `estado`: `"PENDIENTE"` | `"CONFIRMADA"` | `"ATENDIDA"` | `"CANCELADA"`

---

## 1. `POST /api/v1/auth/login` — Iniciar sesión

**Request:**
```json
{
  "email": "admin@barberia.com",
  "password": "admin123"
}
```
*(Cliente demo: `cliente@barberia.com` / `cliente123`)*

**Response `200 OK`:**
```json
{
  "usuario_id": 1,
  "nombre": "Administrador Recepción",
  "email": "admin@barberia.com",
  "rol": "ADMIN",
  "token": "demo-token-admin-1"
}
```

**Error `401 Unauthorized`:**
```json
{ "detail": "Credenciales inválidas" }
```

---

## 2. `GET /api/v1/servicios` — Listar servicios

**Response `200 OK`:**
```json
[
  { "id": 1, "nombre": "Corte Clásico", "duracion_min": 60, "precio": 25000 },
  { "id": 2, "nombre": "Corte Fade + Perfilado", "duracion_min": 60, "precio": 32000 },
  { "id": 3, "nombre": "Arreglo de Barba", "duracion_min": 60, "precio": 18000 },
  { "id": 4, "nombre": "Combo Corte + Barba", "duracion_min": 60, "precio": 42000 }
]
```

---

## 3. `GET /api/v1/barberos` — Listar barberos activos

**Response `200 OK`:**
```json
[
  { "id": 1, "nombre": "Carlos Mendoza", "especialidad": "Fade y Diseño Moderno", "activo": true },
  { "id": 2, "nombre": "Andrés Ramírez", "especialidad": "Corte Clásico y Barba", "activo": true },
  { "id": 3, "nombre": "Mateo Torres", "especialidad": "Perfilado y Ritual Barba", "activo": true }
]
```

---

## 4. `GET /api/v1/disponibilidad` — Consultar horas libres de un barbero

**Query Params obligatorios:**
- `barbero_id` (int)
- `fecha` (string `YYYY-MM-DD`)

**Ejemplo:** `GET /api/v1/disponibilidad?barbero_id=1&fecha=2026-12-18`

**Response `200 OK`:**
```json
{
  "barbero_id": 1,
  "fecha": "2026-12-18",
  "horas_disponibles": [
    "09:00",
    "10:00",
    "11:00",
    "13:00",
    "14:00",
    "15:00",
    "16:00",
    "17:00"
  ]
}
```
*(En el ejemplo, `"12:00"` ya estaba ocupada y fue filtrada por la Capa de Dominio).*

**Errores posibles:**
- `400 Bad Request`: Fecha con formato inválido o fecha pasada.
- `404 Not Found`: El barbero no existe o está inactivo.

---

## 5. `POST /api/v1/citas` — Generar una nueva cita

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
  "estado": "PENDIENTE"
}
```

**Errores posibles (validados en Capa de Dominio):**
- `400 Bad Request`: Campos vacíos, fecha pasada u hora fuera de horario laboral (`09:00`–`17:00`).
- `404 Not Found`: Barbero o servicio inexistente.
- `409 Conflict`: El barbero ya tiene una cita activa en esa fecha y hora (*regla anti-solapamiento*).

---

## 6. `GET /api/v1/citas` — Listar citas (con filtros opcionales)

**Query Params opcionales:**
- `fecha` (string `YYYY-MM-DD`)
- `barbero_id` (int)
- `estado` (`PENDIENTE` | `CONFIRMADA` | `ATENDIDA` | `CANCELADA`)

**Ejemplo:** `GET /api/v1/citas?fecha=2026-12-18`

**Response `200 OK`:**
```json
[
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
    "estado": "PENDIENTE"
  }
]
```

---

## 7. `PATCH /api/v1/citas/{id}/estado` — Cambiar estado de una cita

**Request:**
```json
{
  "estado": "CONFIRMADA"
}
```

**Transiciones permitidas (regla de Dominio):**
- `PENDIENTE` → `CONFIRMADA` | `CANCELADA`
- `CONFIRMADA` → `ATENDIDA` | `CANCELADA`
- `ATENDIDA` y `CANCELADA` son estados finales (no permiten cambios posteriores).

**Response `200 OK`:** Devuelve el objeto completo de la cita con el nuevo `estado`.

**Errores posibles:**
- `400 Bad Request`: Estado inválido o transición no permitida.
- `404 Not Found`: Cita no encontrada.

---

## 8. `GET /api/v1/health` — Verificación rápida de servicio

**Response `200 OK`:**
```json
{ "status": "ok", "service": "barberia-citas-api", "version": "1.0.0" }
```
