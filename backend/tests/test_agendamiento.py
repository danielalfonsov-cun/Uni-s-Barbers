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

    def listar_todos(self) -> List[Barbero]:
        return list(self._barberos.values())

    def obtener_por_id(self, barbero_id: int) -> Optional[Barbero]:
        return self._barberos.get(barbero_id)

    def crear(self, nombre: str, especialidad: str) -> Barbero:
        nuevo_id = max(self._barberos.keys(), default=0) + 1
        barbero = Barbero(id=nuevo_id, nombre=nombre, especialidad=especialidad, activo=True)
        self._barberos[nuevo_id] = barbero
        return barbero

    def actualizar_estado(self, barbero_id: int, activo: bool) -> Barbero:
        barbero = self._barberos[barbero_id]
        barbero.activo = activo
        return barbero

    def actualizar(self, barbero_id: int, nombre: str, especialidad: str) -> Barbero:
        barbero = self._barberos[barbero_id]
        barbero.nombre, barbero.especialidad = nombre, especialidad
        return barbero


class FakeServicioRepository(IServicioRepository):
    def __init__(self) -> None:
        self._servicios = {
            1: Servicio(id=1, nombre="Corte Clásico", duracion_min=60, precio=25000),
            2: Servicio(id=2, nombre="Combo Corte + Barba", duracion_min=60, precio=42000),
        }

    def listar_todos(self) -> List[Servicio]:
        return list(self._servicios.values())

    def obtener_por_id(self, servicio_id: int) -> Optional[Servicio]:
        return self._servicios.get(servicio_id)

    def crear(self, nombre: str, duracion_min: int, precio: int) -> Servicio:
        nuevo_id = max(self._servicios.keys(), default=0) + 1
        servicio = Servicio(id=nuevo_id, nombre=nombre, duracion_min=duracion_min, precio=precio)
        self._servicios[nuevo_id] = servicio
        return servicio

    def actualizar(
        self, servicio_id: int, nombre: str, duracion_min: int, precio: int
    ) -> Servicio:
        servicio = Servicio(id=servicio_id, nombre=nombre, duracion_min=duracion_min, precio=precio)
        self._servicios[servicio_id] = servicio
        return servicio


class FakeCitaRepository(ICitaRepository):
    def __init__(self, servicio_repo: FakeServicioRepository) -> None:
        self._citas: List[Cita] = []
        self._servicio_repo = servicio_repo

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
        usuario_id: Optional[int] = None,
    ) -> Cita:
        servicio = self._servicio_repo.obtener_por_id(servicio_id)
        precio = servicio.precio if servicio else 25000
        nombre_srv = servicio.nombre if servicio else "Corte Clásico"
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
            servicio_nombre=nombre_srv,
            servicio_precio=precio,
            usuario_id=usuario_id,
        )
        self._citas.append(nueva)
        return nueva

    def listar(
        self,
        fecha: Optional[str] = None,
        barbero_id: Optional[int] = None,
        estado: Optional[str] = None,
        usuario_id: Optional[int] = None,
    ) -> List[Cita]:
        resultado = list(self._citas)
        if fecha is not None:
            resultado = [c for c in resultado if c.fecha == fecha]
        if barbero_id is not None:
            resultado = [c for c in resultado if c.barbero_id == barbero_id]
        if estado is not None:
            resultado = [c for c in resultado if c.estado == estado]
        if usuario_id is not None:
            resultado = [c for c in resultado if c.usuario_id == usuario_id]
        return resultado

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
    cita_repo = FakeCitaRepository(servicio_repo)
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

    with pytest.raises(ReglaNegocioError):
        agendamiento.cambiar_estado(cita.id, "ATENDIDA")

    confirmada = agendamiento.cambiar_estado(cita.id, "CONFIRMADA")
    assert confirmada.estado == "CONFIRMADA"

    atendida = agendamiento.cambiar_estado(cita.id, "ATENDIDA")
    assert atendida.estado == "ATENDIDA"

    with pytest.raises(ReglaNegocioError):
        agendamiento.cambiar_estado(cita.id, "CANCELADA")


def test_resumen_diario_calcula_conteos_e_ingresos_correctamente():
    agendamiento, _ = _crear_servicios_prueba()
    c1 = agendamiento.generar_cita("Ana", "3001111111", 1, 1, "2026-12-15", "09:00")  # 25000
    c2 = agendamiento.generar_cita("Luis", "3002222222", 1, 2, "2026-12-15", "10:00")  # 42000
    c3 = agendamiento.generar_cita("Sofía", "3003333333", 1, 1, "2026-12-15", "11:00")  # cancelada

    agendamiento.cambiar_estado(c1.id, "CONFIRMADA")
    agendamiento.cambiar_estado(c1.id, "ATENDIDA")
    agendamiento.cambiar_estado(c2.id, "CONFIRMADA")
    agendamiento.cambiar_estado(c3.id, "CANCELADA")

    resumen = agendamiento.obtener_resumen_diario("2026-12-15")
    assert resumen.total_citas == 3
    assert resumen.pendientes == 0
    assert resumen.confirmadas == 1
    assert resumen.atendidas == 1
    assert resumen.canceladas == 1
    assert resumen.ingresos_atendidos == 25000
    assert resumen.ingresos_proyectados == 67000
