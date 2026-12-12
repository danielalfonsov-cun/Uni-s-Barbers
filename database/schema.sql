-- ============================================================================
-- Sistema Multiplataforma: Generador de Citas para Barbería (ACA Final)
-- Motor: SQLite 3
-- Arquitectura: Capa de Repositorio / Persistencia (Temática 5 - G5)
-- ============================================================================

PRAGMA foreign_keys = ON;

-- 1. Tabla de Usuarios (Roles: ADMIN | CLIENTE)
CREATE TABLE IF NOT EXISTS usuarios (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre        TEXT NOT NULL,
    email         TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    rol           TEXT NOT NULL CHECK (rol IN ('ADMIN', 'CLIENTE')),
    creado_en     TEXT NOT NULL DEFAULT (datetime('now'))
);

-- 2. Tabla de Barberos
CREATE TABLE IF NOT EXISTS barberos (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre       TEXT NOT NULL,
    especialidad TEXT NOT NULL,
    activo       INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1))
);

-- 3. Tabla de Servicios
CREATE TABLE IF NOT EXISTS servicios (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre       TEXT NOT NULL,
    duracion_min INTEGER NOT NULL DEFAULT 60,
    precio       INTEGER NOT NULL CHECK (precio > 0)
);

-- 4. Tabla de Citas
CREATE TABLE IF NOT EXISTS citas (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    cliente_nombre   TEXT NOT NULL,
    cliente_telefono TEXT NOT NULL,
    barbero_id       INTEGER NOT NULL,
    servicio_id      INTEGER NOT NULL,
    fecha            TEXT NOT NULL, -- Formato ISO: YYYY-MM-DD
    hora             TEXT NOT NULL, -- Formato 24h: HH:MM (bloques 09:00..17:00)
    estado           TEXT NOT NULL DEFAULT 'PENDIENTE'
                     CHECK (estado IN ('PENDIENTE', 'CONFIRMADA', 'ATENDIDA', 'CANCELADA')),
    creado_en        TEXT NOT NULL DEFAULT (datetime('now')),
    usuario_id       INTEGER, -- usuario que pidió la cita (CLIENTE en web/móvil o ADMIN en recepción)
    FOREIGN KEY (barbero_id)  REFERENCES barberos(id),
    FOREIGN KEY (servicio_id) REFERENCES servicios(id),
    FOREIGN KEY (usuario_id)  REFERENCES usuarios(id)
);

-- Consulta rápida de "Mis citas" por usuario.
CREATE INDEX IF NOT EXISTS idx_citas_usuario ON citas (usuario_id);

-- Regla de integridad en BD contra condiciones de carrera (Double Booking):
-- Un mismo barbero NO puede tener dos citas activas (no canceladas) en la misma fecha y hora.
CREATE UNIQUE INDEX IF NOT EXISTS idx_citas_barbero_slot_activo
    ON citas (barbero_id, fecha, hora)
    WHERE estado != 'CANCELADA';

-- ============================================================================
-- Datos semilla (Seed) para pruebas inmediatas en Web, Escritorio y Móvil
-- ============================================================================

-- Usuarios demo (contraseñas en SHA-256 para entorno académico):
-- admin@barberia.com   -> admin123
-- cliente@barberia.com -> cliente123
INSERT OR IGNORE INTO usuarios (id, nombre, email, password_hash, rol) VALUES
    (1, 'Administrador Recepción', 'admin@barberia.com',   '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'ADMIN'),
    (2, 'Juan Pérez (Cliente)',    'cliente@barberia.com', '09a31a7001e261ab1e056182a71d3cf57f582ca9a29cff5eb83be0f0549730a9', 'CLIENTE');

INSERT OR IGNORE INTO barberos (id, nombre, especialidad, activo) VALUES
    (1, 'Carlos Mendoza', 'Fade y Diseño Moderno', 1),
    (2, 'Andrés Ramírez', 'Corte Clásico y Barba', 1),
    (3, 'Mateo Torres',   'Perfilado y Ritual Barba', 1);

INSERT OR IGNORE INTO servicios (id, nombre, duracion_min, precio) VALUES
    (1, 'Corte Clásico',           60, 25000),
    (2, 'Corte Fade + Perfilado',  60, 32000),
    (3, 'Arreglo de Barba',        60, 18000),
    (4, 'Combo Corte + Barba',     60, 42000);
