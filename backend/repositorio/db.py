"""Gestión de conexión e inicialización de SQLite desde database/schema.sql."""

import os
from pathlib import Path
import sqlite3

BASE_DIR = Path(__file__).resolve().parent.parent
PROJECT_ROOT = BASE_DIR.parent
DEFAULT_DB_PATH = Path(os.getenv("DB_PATH", str(BASE_DIR / "barberia.db")))
SCHEMA_SQL_PATH = PROJECT_ROOT / "database" / "schema.sql"


def obtener_conexion(db_path: Path = DEFAULT_DB_PATH) -> sqlite3.Connection:
    db_path.parent.mkdir(parents=True, exist_ok=True)
    conn = sqlite3.connect(str(db_path), check_same_thread=False)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON;")
    return conn


def inicializar_base_datos(
    db_path: Path = DEFAULT_DB_PATH,
    schema_path: Path = SCHEMA_SQL_PATH,
) -> None:
    sql = schema_path.read_text(encoding="utf-8")
    conn = obtener_conexion(db_path)
    try:
        _migrar_esquema(conn)
        conn.executescript(sql)
        conn.commit()
    finally:
        conn.close()


def _migrar_esquema(conn: sqlite3.Connection) -> None:
    """Actualiza bases creadas con versiones anteriores de schema.sql (sin perder datos).

    Se ejecuta ANTES de schema.sql, porque este crea índices sobre columnas nuevas.
    """
    columnas = {fila["name"] for fila in conn.execute("PRAGMA table_info(citas)")}
    if columnas and "usuario_id" not in columnas:
        conn.execute("ALTER TABLE citas ADD COLUMN usuario_id INTEGER REFERENCES usuarios(id)")
