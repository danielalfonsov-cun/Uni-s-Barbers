"""Entidades y excepciones puras de la Capa de Dominio.

No importa FastAPI ni sqlite3: 100% independiente de infraestructura (G5.pdf).
"""

from dataclasses import dataclass
from datetime import timedelta, timezone
from typing import Dict, Optional, Set, Tuple

# Hora oficial de Colombia (UTC-5, sin horario de verano): la barbería opera en esta zona
# aunque el servidor (p. ej. Render) esté en UTC.
ZONA_HORARIA = timezone(timedelta(hours=-5), "America/Bogota")

HORAS_LABORALES: Tuple[str, ...] = (
    "09:00",
    "10:00",
    "11:00",
    "12:00",
    "13:00",
    "14:00",
    "15:00",
    "16:00",
    "17:00",
)

ESTADOS_VALIDOS: Set[str] = {"PENDIENTE", "CONFIRMADA", "ATENDIDA", "CANCELADA"}

TRANSICIONES_ESTADO: Dict[str, Set[str]] = {
    "PENDIENTE": {"CONFIRMADA", "CANCELADA"},
    "CONFIRMADA": {"ATENDIDA", "CANCELADA"},
    "ATENDIDA": set(),
    "CANCELADA": set(),
}


class ErrorDominio(Exception):
    """Excepción base para errores de negocio."""


class ReglaNegocioError(ErrorDominio):
    """Violación de una regla de negocio o dato inválido (HTTP 400)."""


class CredencialesInvalidasError(ErrorDominio):
    """Credenciales o token de autenticación inválidos (HTTP 401)."""


class AccesoDenegadoError(ErrorDominio):
    """El usuario autenticado no tiene el rol requerido (HTTP 403)."""


class RecursoNoEncontradoError(ErrorDominio):
    """Entidad solicitada inexistente (HTTP 404)."""


class ConflictoRecursoError(ErrorDominio):
    """Conflicto por recurso duplicado, como correo ya registrado (HTTP 409)."""


class ConflictoHorarioError(ConflictoRecursoError):
    """Intento de solapar una cita en una franja ya ocupada (HTTP 409)."""


@dataclass
class Usuario:
    id: int
    nombre: str
    email: str
    password_hash: str
    rol: str


@dataclass
class Barbero:
    id: int
    nombre: str
    especialidad: str
    activo: bool = True


@dataclass
class Servicio:
    id: int
    nombre: str
    duracion_min: int
    precio: int


@dataclass
class Cita:
    id: int
    cliente_nombre: str
    cliente_telefono: str
    barbero_id: int
    servicio_id: int
    fecha: str
    hora: str
    estado: str = "PENDIENTE"
    barbero_nombre: str = ""
    servicio_nombre: str = ""
    servicio_precio: int = 0
    usuario_id: Optional[int] = None  # usuario que pidió la cita


@dataclass(frozen=True)
class Solicitante:
    """Usuario autenticado que hace una petición (datos tomados de su token)."""

    usuario_id: int
    rol: str

    @property
    def es_admin(self) -> bool:
        return self.rol == "ADMIN"


@dataclass
class ResumenDiario:
    fecha: str
    total_citas: int
    pendientes: int
    confirmadas: int
    atendidas: int
    canceladas: int
    ingresos_atendidos: int
    ingresos_proyectados: int
