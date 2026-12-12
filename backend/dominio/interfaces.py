"""Interfaces de Repositorio (Inversión de Dependencias — SOLID D e I, G5.pdf)."""

from abc import ABC, abstractmethod
from typing import List, Optional

from dominio.entidades import Barbero, Cita, Servicio, Usuario


class IUsuarioRepository(ABC):
    @abstractmethod
    def buscar_por_email(self, email: str) -> Optional[Usuario]:
        """Retorna un usuario por correo electrónico o None si no existe."""

    @abstractmethod
    def crear(self, nombre: str, email: str, password_hash: str, rol: str) -> Usuario:
        """Persiste un nuevo usuario y lo retorna."""


class IBarberoRepository(ABC):
    @abstractmethod
    def listar_activos(self) -> List[Barbero]:
        """Retorna únicamente los barberos activos."""

    @abstractmethod
    def listar_todos(self) -> List[Barbero]:
        """Retorna todos los barberos (activos e inactivos)."""

    @abstractmethod
    def obtener_por_id(self, barbero_id: int) -> Optional[Barbero]:
        """Busca un barbero por su identificador."""

    @abstractmethod
    def crear(self, nombre: str, especialidad: str) -> Barbero:
        """Registra un nuevo barbero activo."""

    @abstractmethod
    def actualizar_estado(self, barbero_id: int, activo: bool) -> Barbero:
        """Activa o desactiva un barbero existente."""

    @abstractmethod
    def actualizar(self, barbero_id: int, nombre: str, especialidad: str) -> Barbero:
        """Actualiza nombre y especialidad de un barbero existente."""


class IServicioRepository(ABC):
    @abstractmethod
    def listar_todos(self) -> List[Servicio]:
        """Retorna el catálogo completo de servicios."""

    @abstractmethod
    def obtener_por_id(self, servicio_id: int) -> Optional[Servicio]:
        """Busca un servicio por su identificador."""

    @abstractmethod
    def crear(self, nombre: str, duracion_min: int, precio: int) -> Servicio:
        """Crea un nuevo servicio en el catálogo."""

    @abstractmethod
    def actualizar(
        self, servicio_id: int, nombre: str, duracion_min: int, precio: int
    ) -> Servicio:
        """Actualiza los datos de un servicio existente."""


class ICitaRepository(ABC):
    @abstractmethod
    def existe_cita_activa(self, barbero_id: int, fecha: str, hora: str) -> bool:
        """Verifica si ya existe una cita no cancelada en esa franja."""

    @abstractmethod
    def horas_ocupadas(self, barbero_id: int, fecha: str) -> List[str]:
        """Retorna las horas activas (no canceladas) de un barbero en una fecha."""

    @abstractmethod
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
        """Persiste una nueva cita en estado PENDIENTE (ligada al usuario que la pidió)."""

    @abstractmethod
    def listar(
        self,
        fecha: Optional[str] = None,
        barbero_id: Optional[int] = None,
        estado: Optional[str] = None,
        usuario_id: Optional[int] = None,
    ) -> List[Cita]:
        """Lista citas aplicando filtros opcionales (usuario_id: solo las de ese usuario)."""

    @abstractmethod
    def obtener_por_id(self, cita_id: int) -> Optional[Cita]:
        """Busca una cita por identificador."""

    @abstractmethod
    def actualizar_estado(self, cita_id: int, nuevo_estado: str) -> Cita:
        """Actualiza el estado de una cita existente."""
