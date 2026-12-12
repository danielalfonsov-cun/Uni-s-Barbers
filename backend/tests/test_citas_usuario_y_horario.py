"""TDD: cada cita queda ligada al usuario que la pidió y no se agendan horas ya pasadas."""

from datetime import date, datetime
import sqlite3

import pytest

from dominio.entidades import ReglaNegocioError, ZONA_HORARIA
from dominio.servicios import AgendamientoService, GeneradorDisponibilidadService
from repositorio.db import inicializar_base_datos
from repositorio.sqlite_repos import SqliteCitaRepository
from tests.test_agendamiento import (
    FakeBarberoRepository,
    FakeCitaRepository,
    FakeServicioRepository,
)

HOY = date(2026, 12, 10)


def _servicios(hora_actual: str = "10:30"):
    hh, mm = (int(p) for p in hora_actual.split(":"))
    ahora = lambda: datetime(2026, 12, 10, hh, mm, tzinfo=ZONA_HORARIA)
    barberos, servicios = FakeBarberoRepository(), FakeServicioRepository()
    citas = FakeCitaRepository(servicios)
    agendamiento = AgendamientoService(
        citas, barberos, servicios, hoy_fn=lambda: HOY, ahora_fn=ahora
    )
    disponibilidad = GeneradorDisponibilidadService(
        barberos, citas, hoy_fn=lambda: HOY, ahora_fn=ahora
    )
    return agendamiento, disponibilidad


# ---------------------------- Cita ligada al usuario ----------------------------


def test_la_cita_guarda_el_usuario_que_la_pidio():
    agendamiento, _ = _servicios()

    cita = agendamiento.generar_cita(
        "Juan Pérez", "3001234567", 1, 1, "2026-12-15", "10:00", usuario_id=7
    )

    assert cita.usuario_id == 7


def test_listar_citas_por_usuario_devuelve_solo_las_suyas():
    agendamiento, _ = _servicios()
    agendamiento.generar_cita("Ana", "3001111111", 1, 1, "2026-12-15", "09:00", usuario_id=7)
    agendamiento.generar_cita("Luis", "3002222222", 1, 1, "2026-12-15", "10:00", usuario_id=8)

    citas_de_7 = agendamiento.listar_citas(usuario_id=7)

    assert [c.cliente_nombre for c in citas_de_7] == ["Ana"]


# ---------------------------- Horas que ya pasaron ----------------------------


def test_no_puede_agendar_hoy_una_hora_que_ya_paso():
    agendamiento, _ = _servicios(hora_actual="10:30")

    with pytest.raises(ReglaNegocioError, match="ya pasó"):
        agendamiento.generar_cita("Juan", "3001234567", 1, 1, "2026-12-10", "10:00")


def test_puede_agendar_hoy_una_hora_futura():
    agendamiento, _ = _servicios(hora_actual="10:30")

    cita = agendamiento.generar_cita("Juan", "3001234567", 1, 1, "2026-12-10", "11:00")

    assert cita.hora == "11:00"


def test_disponibilidad_de_hoy_omite_las_horas_pasadas():
    _, disponibilidad = _servicios(hora_actual="10:30")

    horas = disponibilidad.obtener_horas_disponibles(1, "2026-12-10")

    assert horas[0] == "11:00"
    assert "10:00" not in horas


def test_una_hora_en_punto_ya_no_esta_disponible():
    _, disponibilidad = _servicios(hora_actual="11:00")

    assert "11:00" not in disponibilidad.obtener_horas_disponibles(1, "2026-12-10")


def test_las_fechas_futuras_conservan_todo_el_horario():
    _, disponibilidad = _servicios(hora_actual="16:59")

    assert len(disponibilidad.obtener_horas_disponibles(1, "2026-12-11")) == 9


# ---------------------------- Persistencia SQLite ----------------------------


def test_sqlite_guarda_y_filtra_citas_por_usuario(tmp_path):
    db = tmp_path / "citas.db"
    inicializar_base_datos(db)
    repo = SqliteCitaRepository(db)

    repo.crear("Ana", "3001111111", 1, 1, "2026-12-15", "09:00", usuario_id=2)
    repo.crear("Admin", "3002222222", 1, 1, "2026-12-15", "10:00", usuario_id=1)

    propias = repo.listar(usuario_id=2)
    assert len(propias) == 1
    assert propias[0].usuario_id == 2
    assert len(repo.listar()) == 2


def test_migra_una_base_existente_sin_columna_usuario_id(tmp_path):
    """Las bases creadas antes de este cambio reciben la columna sin perder sus citas."""
    db = tmp_path / "antigua.db"
    conn = sqlite3.connect(db)
    conn.executescript(
        """
        CREATE TABLE barberos (id INTEGER PRIMARY KEY, nombre TEXT, especialidad TEXT, activo INTEGER);
        CREATE TABLE servicios (id INTEGER PRIMARY KEY, nombre TEXT, duracion_min INTEGER, precio INTEGER);
        CREATE TABLE citas (
            id INTEGER PRIMARY KEY AUTOINCREMENT, cliente_nombre TEXT NOT NULL,
            cliente_telefono TEXT NOT NULL, barbero_id INTEGER NOT NULL, servicio_id INTEGER NOT NULL,
            fecha TEXT NOT NULL, hora TEXT NOT NULL, estado TEXT NOT NULL DEFAULT 'PENDIENTE',
            creado_en TEXT NOT NULL DEFAULT (datetime('now'))
        );
        INSERT INTO barberos VALUES (1, 'Carlos', 'Fade', 1);
        INSERT INTO servicios VALUES (1, 'Corte', 60, 25000);
        INSERT INTO citas (cliente_nombre, cliente_telefono, barbero_id, servicio_id, fecha, hora)
        VALUES ('Vieja', '3000000000', 1, 1, '2026-12-20', '09:00');
        """
    )
    conn.commit()
    conn.close()

    inicializar_base_datos(db)

    citas = SqliteCitaRepository(db).listar()
    assert [c.cliente_nombre for c in citas] == ["Vieja"]
    assert citas[0].usuario_id is None
