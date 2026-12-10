"""Implementaciones concretas de los repositorios sobre SQLite 3."""

from pathlib import Path
import sqlite3
from typing import List, Optional

from dominio.entidades import Barbero, Cita, ConflictoHorarioError, Servicio, Usuario
from dominio.interfaces import (
    IBarberoRepository,
    ICitaRepository,
    IServicioRepository,
    IUsuarioRepository,
)
from repositorio.db import DEFAULT_DB_PATH, obtener_conexion


class SqliteUsuarioRepository(IUsuarioRepository):
    def __init__(self, db_path: Path = DEFAULT_DB_PATH) -> None:
        self._db_path = db_path

    def buscar_por_email(self, email: str) -> Optional[Usuario]:
        conn = obtener_conexion(self._db_path)
        try:
            row = conn.execute(
                "SELECT id, nombre, email, password_hash, rol FROM usuarios WHERE LOWER(email) = ?",
                (email.lower(),),
            ).fetchone()
            if row is None:
                return None
            return Usuario(
                id=row["id"],
                nombre=row["nombre"],
                email=row["email"],
                password_hash=row["password_hash"],
                rol=row["rol"],
            )
        finally:
            conn.close()


class SqliteBarberoRepository(IBarberoRepository):
    def __init__(self, db_path: Path = DEFAULT_DB_PATH) -> None:
        self._db_path = db_path

    def listar_activos(self) -> List[Barbero]:
        conn = obtener_conexion(self._db_path)
        try:
            rows = conn.execute(
                "SELECT id, nombre, especialidad, activo FROM barberos WHERE activo = 1 ORDER BY id"
            ).fetchall()
            return [
                Barbero(
                    id=r["id"],
                    nombre=r["nombre"],
                    especialidad=r["especialidad"],
                    activo=bool(r["activo"]),
                )
                for r in rows
            ]
        finally:
            conn.close()

    def obtener_por_id(self, barbero_id: int) -> Optional[Barbero]:
        conn = obtener_conexion(self._db_path)
        try:
            r = conn.execute(
                "SELECT id, nombre, especialidad, activo FROM barberos WHERE id = ?",
                (barbero_id,),
            ).fetchone()
            if r is None:
                return None
            return Barbero(
                id=r["id"],
                nombre=r["nombre"],
                especialidad=r["especialidad"],
                activo=bool(r["activo"]),
            )
        finally:
            conn.close()


class SqliteServicioRepository(IServicioRepository):
    def __init__(self, db_path: Path = DEFAULT_DB_PATH) -> None:
        self._db_path = db_path

    def listar_todos(self) -> List[Servicio]:
        conn = obtener_conexion(self._db_path)
        try:
            rows = conn.execute(
                "SELECT id, nombre, duracion_min, precio FROM servicios ORDER BY id"
            ).fetchall()
            return [
                Servicio(
                    id=r["id"],
                    nombre=r["nombre"],
                    duracion_min=r["duracion_min"],
                    precio=r["precio"],
                )
                for r in rows
            ]
        finally:
            conn.close()

    def obtener_por_id(self, servicio_id: int) -> Optional[Servicio]:
        conn = obtener_conexion(self._db_path)
        try:
            r = conn.execute(
                "SELECT id, nombre, duracion_min, precio FROM servicios WHERE id = ?",
                (servicio_id,),
            ).fetchone()
            if r is None:
                return None
            return Servicio(
                id=r["id"],
                nombre=r["nombre"],
                duracion_min=r["duracion_min"],
                precio=r["precio"],
            )
        finally:
            conn.close()


class SqliteCitaRepository(ICitaRepository):
    _SELECT_BASE = """
        SELECT
            c.id,
            c.cliente_nombre,
            c.cliente_telefono,
            c.barbero_id,
            b.nombre AS barbero_nombre,
            c.servicio_id,
            s.nombre AS servicio_nombre,
            s.precio AS servicio_precio,
            c.fecha,
            c.hora,
            c.estado
        FROM citas c
        JOIN barberos b  ON b.id = c.barbero_id
        JOIN servicios s ON s.id = c.servicio_id
    """

    def __init__(self, db_path: Path = DEFAULT_DB_PATH) -> None:
        self._db_path = db_path

    @staticmethod
    def _row_a_cita(row: sqlite3.Row) -> Cita:
        return Cita(
            id=row["id"],
            cliente_nombre=row["cliente_nombre"],
            cliente_telefono=row["cliente_telefono"],
            barbero_id=row["barbero_id"],
            barbero_nombre=row["barbero_nombre"],
            servicio_id=row["servicio_id"],
            servicio_nombre=row["servicio_nombre"],
            servicio_precio=row["servicio_precio"],
            fecha=row["fecha"],
            hora=row["hora"],
            estado=row["estado"],
        )

    def existe_cita_activa(self, barbero_id: int, fecha: str, hora: str) -> bool:
        conn = obtener_conexion(self._db_path)
        try:
            row = conn.execute(
                """
                SELECT 1 FROM citas
                WHERE barbero_id = ? AND fecha = ? AND hora = ? AND estado != 'CANCELADA'
                LIMIT 1
                """,
                (barbero_id, fecha, hora),
            ).fetchone()
            return row is not None
        finally:
            conn.close()

    def horas_ocupadas(self, barbero_id: int, fecha: str) -> List[str]:
        conn = obtener_conexion(self._db_path)
        try:
            rows = conn.execute(
                """
                SELECT hora FROM citas
                WHERE barbero_id = ? AND fecha = ? AND estado != 'CANCELADA'
                ORDER BY hora
                """,
                (barbero_id, fecha),
            ).fetchall()
            return [r["hora"] for r in rows]
        finally:
            conn.close()

    def crear(
        self,
        cliente_nombre: str,
        cliente_telefono: str,
        barbero_id: int,
        servicio_id: int,
        fecha: str,
        hora: str,
    ) -> Cita:
        conn = obtener_conexion(self._db_path)
        try:
            cursor = conn.execute(
                """
                INSERT INTO citas (cliente_nombre, cliente_telefono, barbero_id, servicio_id, fecha, hora, estado)
                VALUES (?, ?, ?, ?, ?, ?, 'PENDIENTE')
                """,
                (cliente_nombre, cliente_telefono, barbero_id, servicio_id, fecha, hora),
            )
            conn.commit()
            cita_id = cursor.lastrowid
            row = conn.execute(f"{self._SELECT_BASE} WHERE c.id = ?", (cita_id,)).fetchone()
            return self._row_a_cita(row)
        except sqlite3.IntegrityError as exc:
            conn.rollback()
            raise ConflictoHorarioError(
                f"El barbero ya tiene una cita activa el {fecha} a las {hora}."
            ) from exc
        finally:
            conn.close()

    def listar(
        self,
        fecha: Optional[str] = None,
        barbero_id: Optional[int] = None,
        estado: Optional[str] = None,
    ) -> List[Cita]:
        filtros = []
        params = []
        if fecha is not None:
            filtros.append("c.fecha = ?")
            params.append(fecha)
        if barbero_id is not None:
            filtros.append("c.barbero_id = ?")
            params.append(barbero_id)
        if estado is not None:
            filtros.append("c.estado = ?")
            params.append(estado)

        where_sql = f" WHERE {' AND '.join(filtros)}" if filtros else ""
        query = f"{self._SELECT_BASE}{where_sql} ORDER BY c.fecha ASC, c.hora ASC"

        conn = obtener_conexion(self._db_path)
        try:
            rows = conn.execute(query, params).fetchall()
            return [self._row_a_cita(r) for r in rows]
        finally:
            conn.close()

    def obtener_por_id(self, cita_id: int) -> Optional[Cita]:
        conn = obtener_conexion(self._db_path)
        try:
            row = conn.execute(f"{self._SELECT_BASE} WHERE c.id = ?", (cita_id,)).fetchone()
            return self._row_a_cita(row) if row is not None else None
        finally:
            conn.close()

    def actualizar_estado(self, cita_id: int, nuevo_estado: str) -> Cita:
        conn = obtener_conexion(self._db_path)
        try:
            conn.execute(
                "UPDATE citas SET estado = ? WHERE id = ?",
                (nuevo_estado, cita_id),
            )
            conn.commit()
            row = conn.execute(f"{self._SELECT_BASE} WHERE c.id = ?", (cita_id,)).fetchone()
            return self._row_a_cita(row)
        finally:
            conn.close()
