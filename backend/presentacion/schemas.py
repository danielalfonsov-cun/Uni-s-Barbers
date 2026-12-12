"""DTOs (Data Transfer Objects) validados por Pydantic para el contrato API v1."""

from typing import List, Optional
from pydantic import BaseModel, Field


class LoginRequest(BaseModel):
    email: str = Field(..., examples=["admin@barberia.com"])
    password: str = Field(..., examples=["admin123"])


class RegisterRequest(BaseModel):
    nombre: str = Field(..., min_length=2, examples=["Carlos Gómez"])
    email: str = Field(..., examples=["carlos.gomez@correo.com"])
    password: str = Field(..., min_length=6, examples=["clave123"])


class LoginResponse(BaseModel):
    usuario_id: int
    nombre: str
    email: str
    rol: str
    token: str


class ServicioOut(BaseModel):
    id: int
    nombre: str
    duracion_min: int
    precio: int


class CrearServicioRequest(BaseModel):
    nombre: str = Field(..., min_length=3, examples=["Corte + Mascarilla"])
    duracion_min: int = Field(default=60, ge=1, le=240, examples=[60])
    precio: int = Field(..., gt=0, examples=[38000])


class BarberoOut(BaseModel):
    id: int
    nombre: str
    especialidad: str
    activo: bool


class CrearBarberoRequest(BaseModel):
    nombre: str = Field(..., min_length=2, examples=["Sebastián Gil"])
    especialidad: str = Field(..., min_length=3, examples=["Fade y Navaja"])


class CambiarEstadoBarberoRequest(BaseModel):
    activo: bool = Field(..., examples=[False])


class DisponibilidadOut(BaseModel):
    barbero_id: int
    fecha: str
    horas_disponibles: List[str]


class CrearCitaRequest(BaseModel):
    cliente_nombre: str = Field(..., min_length=2, examples=["Juan Pérez"])
    cliente_telefono: str = Field(..., min_length=7, examples=["3001234567"])
    barbero_id: int = Field(..., ge=1, examples=[1])
    servicio_id: int = Field(..., ge=1, examples=[2])
    fecha: str = Field(..., examples=["2026-12-18"])
    hora: str = Field(..., examples=["12:00"])


class CambiarEstadoRequest(BaseModel):
    estado: str = Field(..., examples=["CONFIRMADA"])


class CitaOut(BaseModel):
    id: int
    cliente_nombre: str
    cliente_telefono: str
    barbero_id: int
    barbero_nombre: str
    servicio_id: int
    servicio_nombre: str
    servicio_precio: int
    fecha: str
    hora: str
    estado: str
    usuario_id: Optional[int] = None


class ResumenDiarioOut(BaseModel):
    fecha: str
    total_citas: int
    pendientes: int
    confirmadas: int
    atendidas: int
    canceladas: int
    ingresos_atendidos: int
    ingresos_proyectados: int
