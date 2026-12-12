"""Implementaciones concretas de los repositorios sobre SQLite 3."""

from pathlib import Path
import sqlite3
from typing import List, Optional

from dominio.entidades import (
    Barbero,
    Cita,
    ConflictoHorarioError,
    ConflictoRecursoError,
    Servicio,
    Usuario,
)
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

    def crear(self, nombre: str, email: str, password_hash: str, rol: str) -> Usuario:
        conn = obtener_conexion(self._db_path)
        try:
            cursor = conn.execute(
                "INSERT INTO usuarios (nombre, email, password_hash, rol) VALUES (?, ?, ?, ?)",
                (nombre, email.lower(), password_hash, rol),
            )
            conn.commit()
            return Usuario(
                id=cursor.lastrowid,
                nombre=nombre,
                email=email.lower(),
                password_hash=password_hash,
                rol=rol,
            )
        except sqlite3.IntegrityError as exc:
            conn.rollback()
            raise ConflictoRecursoError(
                "Ya existe una cuenta registrada con ese correo."
            ) from exc
        finally:
            conn.close()


class SqliteBarberoRepository(IBarberoRepository):
    def __init__(self, db_path: Path = DEFAULT_DB_PATH) -> None:
        self._db_path = db_path

    @staticmethod
    def _row_a_barbero(row: sqlite3.Row) -> Barbero:
        return Barbero(
            id=row["id"],
            nombre=row["nombre"],
            especialidad=row["especialidad"],
            activo=bool(row["activo"]),
        )

    def listar_activos(self) -> List[Barbero]:
        conn = obtener_conexion(self._db_path)
        try:
            rows = conn.execute(
                "SELECT id, nombre, especialidad, activo FROM barberos WHERE activo = 1 ORDER BY id"
            ).fetchall()
            return [self._row_a_barbero(r) for r in rows]
        finally:
            conn.close()

    def listar_todos(self) -> List[Barbero]:
        conn = obtener_conexion(self._db_path)
        try:
            rows = conn.execute(
                "SELECT id, nombre, especialidad, activo FROM barberos ORDER BY id"
            ).fetchall()
            return [self._row_a_barbero(r) for r in rows]
        finally:
            conn.close()

    def obtener_por_id(self, barbero_id: int) -> Optional[Barbero]:
        conn = obtener_conexion(self._db_path)
        try:
            row = conn.execute(
                "SELECT id, nombre, especialidad, activo FROM barberos WHERE id = ?",
                (barbero_id,),
            ).fetchone()
            return self._row_a_barbero(row) if row is not None else None
        finally:
            conn.close()

    def crear(self, nombre: str, especialidad: str) -> Barbero:
        conn = obtener_conexion(self._db_path)
        try:
            cursor = conn.execute(
                "INSERT INTO barberos (nombre, especialidad, activo) VALUES (?, ?, 1)",
                (nombre, especialidad),
            )
            conn.commit()
            return Barbero(
                id=cursor.lastrowid,
                nombre=nombre,
                especialidad=especialidad,
                activo=True,
            )
        finally:
            conn.close()

    def actualizar_estado(self, barbero_id: int, activo: bool) -> Barbero:
        conn = obtener_conexion(self._db_path)
        try:
            conn.execute(
                "UPDATE barberos SET activo = ? WHERE id = ?",
                (1 if activo else 0, barbero_id),
            )
            conn.commit()
            row = conn.execute(
                "SELECT id, nombre, especialidad, activo FROM barberos WHERE id = ?",
                (barbero_id,),
            ).fetchone()
            return self._row_a_barbero(row)
        finally:
            conn.close()


    def actualizar(self, barbero_id: int, nombre: str, especialidad: str) -> Barbero:
        conn = obtener_conexion(self._db_path)
        try:
            conn.execute(
                "UPDATE barberos SET nombre = ?, especialidad = ? WHERE id = ?",
                (nombre, especialidad, barbero_id),
            )
            conn.commit()
            row = conn.execute(
                "SELECT id, nombre, especialidad, activo FROM barberos WHERE id = ?",
                (barbero_id,),
            ).fetchone()
            return self._row_a_barbero(row)
        finally:
            conn.close()


class SqliteServicioRepository(IServicioRepository):
    def __init__(self, db_path: Path = DEFAULT_DB_PATH) -> None:
        self._db_path = db_path

    @staticmethod
    def _row_a_servicio(row: sqlite3.Row) -> Servicio:
        return Servicio(
            id=row["id"],
            nombre=row["nombre"],
            duracion_min=row["duracion_min"],
            precio=row["precio"],
        )

    def listar_todos(self) -> List[Servicio]:
        conn = obtener_conexion(self._db_path)
        try:
            rows = conn.execute(
                "SELECT id, nombre, duracion_min, precio FROM servicios ORDER BY id"
            ).fetchall()
            return [self._row_a_servicio(r) for r in rows]
        finally:
            conn.close()

    def obtener_por_id(self, servicio_id: int) -> Optional[Servicio]:
        conn = obtener_conexion(self._db_path)
        try:
            row = conn.execute(
                "SELECT id, nombre, duracion_min, precio FROM servicios WHERE id = ?",
                (servicio_id,),
            ).fetchone()
            return self._row_a_servicio(row) if row is not None else None
        finally:
            conn.close()

    def crear(self, nombre: str, duracion_min: int, precio: int) -> Servicio:
        conn = obtener_conexion(self._db_path)
        try:
            cursor = conn.execute(
                "INSERT INTO servicios (nombre, duracion_min, precio) VALUES (?, ?, ?)",
                (nombre, duracion_min, precio),
            )
            conn.commit()
            return Servicio(
                id=cursor.lastrowid,
                nombre=nombre,
                duracion_min=duracion_min,
                precio=precio,
            )
        finally:
            conn.close()

    def actualizar(
        self, servicio_id: int, nombre: str, duracion_min: int, precio: int
    ) -> Servicio:
        conn = obtener_conexion(self._db_path)
        try:
            conn.execute(
                "UPDATE servicios SET nombre = ?, duracion_min = ?, precio = ? WHERE id = ?",
                (nombre, duracion_min, precio, servicio_id),
            )
            conn.commit()
            row = conn.execute(
                "SELECT id, nombre, duracion_min, precio FROM servicios WHERE id = ?",
                (servicio_id,),
            ).fetchone()
            return self._row_a_servicio(row)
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
            c.estado,
            c.usuario_id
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
            usuario_id=row["usuario_id"],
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
        usuario_id: Optional[int] = None,
    ) -> Cita:
        conn = obtener_conexion(self._db_path)
        try:
            cursor = conn.execute(
                """
                INSERT INTO citas
                    (cliente_nombre, cliente_telefono, barbero_id, servicio_id, fecha, hora, estado, usuario_id)
                VALUES (?, ?, ?, ?, ?, ?, 'PENDIENTE', ?)
                """,
                (cliente_nombre, cliente_telefono, barbero_id, servicio_id, fecha, hora, usuario_id),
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
        usuario_id: Optional[int] = None,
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
        if usuario_id is not None:
            filtros.append("c.usuario_id = ?")
            params.append(usuario_id)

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
