"""Pruebas unitarias TDD (Red-Green-Refactor) sobre la Capa de Dominio (Temática 6 - G6).

Usa repositorios en memoria (Mocks/Fakes) gracias a la Inversión de Dependencias (SOLID D):
no toca SQLite ni levanta FastAPI.
"""

from datetime import date
from typing import List, Optional
import pytest

from dominio.entidades import (
    Barbero,
    Cita,
    ConflictoHorarioError,
    RecursoNoEncontradoError,
    ReglaNegocioError,
    Servicio,
)
from dominio.interfaces import IBarberoRepository, ICitaRepository, IServicioRepository
from dominio.servicios import AgendamientoService, GeneradorDisponibilidadService


class FakeBarberoRepository(IBarberoRepository):
    def __init__(self) -> None:
        self._barberos = {
            1: Barbero(id=1, nombre="Carlos Mendoza", especialidad="Fade", activo=True),
            2: Barbero(id=2, nombre="Inactivo", especialidad="Clásico", activo=False),
        }

    def listar_activos(self) -> List[Barbero]:
        return [b for b in self._barberos.values() if b.activo]

    def obtener_por_id(self, barbero_id: int) -> Optional[Barbero]:
        return self._barberos.get(barbero_id)


class FakeServicioRepository(IServicioRepository):
    def __init__(self) -> None:
        self._servicios = {
            1: Servicio(id=1, nombre="Corte Clásico", duracion_min=60, precio=25000)
        }

    def listar_todos(self) -> List[Servicio]:
        return list(self._servicios.values())

    def obtener_por_id(self, servicio_id: int) -> Optional[Servicio]:
        return self._servicios.get(servicio_id)


class FakeCitaRepository(ICitaRepository):
    def __init__(self) -> None:
        self._citas: List[Cita] = []

    def existe_cita_activa(self, barbero_id: int, fecha: str, hora: str) -> bool:
        return any(
            c.barbero_id == barbero_id
            and c.fecha == fecha
            and c.hora == hora
            and c.estado != "CANCELADA"
            for c in self._citas
        )

    def horas_ocupadas(self, barbero_id: int, fecha: str) -> List[str]:
        return [
            c.hora
            for c in self._citas
            if c.barbero_id == barbero_id and c.fecha == fecha and c.estado != "CANCELADA"
        ]

    def crear(
        self,
        cliente_nombre: str,
        cliente_telefono: str,
        barbero_id: int,
        servicio_id: int,
        fecha: str,
        hora: str,
    ) -> Cita:
        nueva = Cita(
            id=len(self._citas) + 1,
            cliente_nombre=cliente_nombre,
            cliente_telefono=cliente_telefono,
            barbero_id=barbero_id,
            servicio_id=servicio_id,
            fecha=fecha,
            hora=hora,
            estado="PENDIENTE",
            barbero_nombre="Carlos Mendoza",
            servicio_nombre="Corte Clásico",
            servicio_precio=25000,
        )
        self._citas.append(nueva)
        return nueva

    def listar(
        self,
        fecha: Optional[str] = None,
        barbero_id: Optional[int] = None,
        estado: Optional[str] = None,
    ) -> List[Cita]:
        return list(self._citas)

    def obtener_por_id(self, cita_id: int) -> Optional[Cita]:
        return next((c for c in self._citas if c.id == cita_id), None)

    def actualizar_estado(self, cita_id: int, nuevo_estado: str) -> Cita:
        cita = self.obtener_por_id(cita_id)
        assert cita is not None
        cita.estado = nuevo_estado
        return cita


def _crear_servicios_prueba():
    hoy_fijo = lambda: date(2026, 12, 10)
    barbero_repo = FakeBarberoRepository()
    servicio_repo = FakeServicioRepository()
    cita_repo = FakeCitaRepository()
    agendamiento = AgendamientoService(cita_repo, barbero_repo, servicio_repo, hoy_fn=hoy_fijo)
    disponibilidad = GeneradorDisponibilidadService(barbero_repo, cita_repo, hoy_fn=hoy_fijo)
    return agendamiento, disponibilidad


def test_no_puede_registrar_cita_sin_nombre_cliente():
    agendamiento, _ = _crear_servicios_prueba()
    with pytest.raises(ReglaNegocioError, match="nombre del cliente"):
        agendamiento.generar_cita("   ", "3001234567", 1, 1, "2026-12-15", "10:00")


def test_no_puede_registrar_cita_en_fecha_pasada():
    agendamiento, _ = _crear_servicios_prueba()
    with pytest.raises(ReglaNegocioError, match="fecha pasada"):
        agendamiento.generar_cita("Juan Pérez", "3001234567", 1, 1, "2026-12-09", "10:00")


def test_no_puede_registrar_cita_fuera_de_horario_laboral():
    agendamiento, _ = _crear_servicios_prueba()
    with pytest.raises(ReglaNegocioError, match="horario laboral"):
        agendamiento.generar_cita("Juan Pérez", "3001234567", 1, 1, "2026-12-15", "22:00")


def test_no_puede_registrar_cita_con_barbero_inexistente_o_inactivo():
    agendamiento, _ = _crear_servicios_prueba()
    with pytest.raises(RecursoNoEncontradoError):
        agendamiento.generar_cita("Juan Pérez", "3001234567", 99, 1, "2026-12-15", "10:00")
    with pytest.raises(RecursoNoEncontradoError):
        agendamiento.generar_cita("Juan Pérez", "3001234567", 2, 1, "2026-12-15", "10:00")


def test_no_puede_solapar_dos_citas_mismo_barbero_misma_hora():
    agendamiento, _ = _crear_servicios_prueba()
    cita1 = agendamiento.generar_cita("Juan Pérez", "3001111111", 1, 1, "2026-12-15", "11:00")
    assert cita1.estado == "PENDIENTE"

    with pytest.raises(ConflictoHorarioError):
        agendamiento.generar_cita("Pedro Gómez", "3002222222", 1, 1, "2026-12-15", "11:00")


def test_generador_disponibilidad_descuenta_ocupadas_y_libera_canceladas():
    agendamiento, disponibilidad = _crear_servicios_prueba()
    cita = agendamiento.generar_cita("Juan Pérez", "3001111111", 1, 1, "2026-12-15", "14:00")

    libres_antes = disponibilidad.obtener_horas_disponibles(1, "2026-12-15")
    assert "14:00" not in libres_antes
    assert len(libres_antes) == 8

    agendamiento.cambiar_estado(cita.id, "CANCELADA")
    libres_despues = disponibilidad.obtener_horas_disponibles(1, "2026-12-15")
    assert "14:00" in libres_despues
    assert len(libres_despues) == 9


def test_transiciones_de_estado_validas_e_invalidas():
    agendamiento, _ = _crear_servicios_prueba()
    cita = agendamiento.generar_cita("Juan Pérez", "3001111111", 1, 1, "2026-12-15", "15:00")

    # No puede saltar de PENDIENTE directo a ATENDIDA
    with pytest.raises(ReglaNegocioError):
        agendamiento.cambiar_estado(cita.id, "ATENDIDA")

    confirmada = agendamiento.cambiar_estado(cita.id, "CONFIRMADA")
    assert confirmada.estado == "CONFIRMADA"

    atendida = agendamiento.cambiar_estado(cita.id, "ATENDIDA")
    assert atendida.estado == "ATENDIDA"

    # Estado final no permite cambios
    with pytest.raises(ReglaNegocioError):
        agendamiento.cambiar_estado(cita.id, "CANCELADA")
