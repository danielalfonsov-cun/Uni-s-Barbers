"""Servicios de la Capa de Dominio (lógica de negocio pura, apta para TDD - G6.pdf)."""

from datetime import date
import hashlib
from typing import Callable, List, Optional

from dominio.entidades import (
    Cita,
    ConflictoHorarioError,
    CredencialesInvalidasError,
    ESTADOS_VALIDOS,
    HORAS_LABORALES,
    RecursoNoEncontradoError,
    ReglaNegocioError,
    TRANSICIONES_ESTADO,
    Usuario,
)
from dominio.interfaces import (
    IBarberoRepository,
    ICitaRepository,
    IServicioRepository,
    IUsuarioRepository,
)


def _validar_fecha_no_pasada(fecha_str: str, hoy_fn: Callable[[], date]) -> None:
    try:
        fecha_obj = date.fromisoformat(fecha_str)
    except ValueError as exc:
        raise ReglaNegocioError(
            "Formato de fecha inválido. Use YYYY-MM-DD (ej. 2026-12-18)."
        ) from exc

    if fecha_obj < hoy_fn():
        raise ReglaNegocioError("No se puede consultar ni agendar en una fecha pasada.")


class AuthService:
    def __init__(self, usuario_repo: IUsuarioRepository) -> None:
        self._usuario_repo = usuario_repo

    def autenticar(self, email: str, password: str) -> Usuario:
        email_limpio = email.strip().lower()
        usuario = self._usuario_repo.buscar_por_email(email_limpio)
        if usuario is None:
            raise CredencialesInvalidasError("Credenciales inválidas")

        password_hash = hashlib.sha256(password.encode("utf-8")).hexdigest()
        if usuario.password_hash != password_hash:
            raise CredencialesInvalidasError("Credenciales inválidas")

        return usuario


class GeneradorDisponibilidadService:
    def __init__(
        self,
        barbero_repo: IBarberoRepository,
        cita_repo: ICitaRepository,
        hoy_fn: Callable[[], date] = date.today,
    ) -> None:
        self._barbero_repo = barbero_repo
        self._cita_repo = cita_repo
        self._hoy_fn = hoy_fn

    def obtener_horas_disponibles(self, barbero_id: int, fecha: str) -> List[str]:
        _validar_fecha_no_pasada(fecha, self._hoy_fn)

        barbero = self._barbero_repo.obtener_por_id(barbero_id)
        if barbero is None or not barbero.activo:
            raise RecursoNoEncontradoError("El barbero seleccionado no existe o está inactivo.")

        ocupadas = set(self._cita_repo.horas_ocupadas(barbero_id, fecha))
        return [hora for hora in HORAS_LABORALES if hora not in ocupadas]


class AgendamientoService:
    def __init__(
        self,
        cita_repo: ICitaRepository,
        barbero_repo: IBarberoRepository,
        servicio_repo: IServicioRepository,
        hoy_fn: Callable[[], date] = date.today,
    ) -> None:
        self._cita_repo = cita_repo
        self._barbero_repo = barbero_repo
        self._servicio_repo = servicio_repo
        self._hoy_fn = hoy_fn

    def generar_cita(
        self,
        cliente_nombre: str,
        cliente_telefono: str,
        barbero_id: int,
        servicio_id: int,
        fecha: str,
        hora: str,
    ) -> Cita:
        if not cliente_nombre or not cliente_nombre.strip():
            raise ReglaNegocioError("El nombre del cliente es obligatorio.")
        if not cliente_telefono or not cliente_telefono.strip():
            raise ReglaNegocioError("El teléfono del cliente es obligatorio.")

        _validar_fecha_no_pasada(fecha, self._hoy_fn)

        if hora not in HORAS_LABORALES:
            raise ReglaNegocioError(
                f"Hora fuera del horario laboral permitido ({HORAS_LABORALES[0]} a {HORAS_LABORALES[-1]})."
            )

        barbero = self._barbero_repo.obtener_por_id(barbero_id)
        if barbero is None or not barbero.activo:
            raise RecursoNoEncontradoError("El barbero seleccionado no existe o está inactivo.")

        servicio = self._servicio_repo.obtener_por_id(servicio_id)
        if servicio is None:
            raise RecursoNoEncontradoError("El servicio seleccionado no existe.")

        if self._cita_repo.existe_cita_activa(barbero_id, fecha, hora):
            raise ConflictoHorarioError(
                f"El barbero ya tiene una cita activa el {fecha} a las {hora}."
            )

        return self._cita_repo.crear(
            cliente_nombre=cliente_nombre.strip(),
            cliente_telefono=cliente_telefono.strip(),
            barbero_id=barbero_id,
            servicio_id=servicio_id,
            fecha=fecha,
            hora=hora,
        )

    def listar_citas(
        self,
        fecha: Optional[str] = None,
        barbero_id: Optional[int] = None,
        estado: Optional[str] = None,
    ) -> List[Cita]:
        if estado is not None and estado not in ESTADOS_VALIDOS:
            raise ReglaNegocioError(f"Estado inválido: {estado}.")
        return self._cita_repo.listar(fecha=fecha, barbero_id=barbero_id, estado=estado)

    def cambiar_estado(self, cita_id: int, nuevo_estado: str) -> Cita:
        if nuevo_estado not in ESTADOS_VALIDOS:
            raise ReglaNegocioError(f"Estado inválido: {nuevo_estado}.")

        cita = self._cita_repo.obtener_por_id(cita_id)
        if cita is None:
            raise RecursoNoEncontradoError("La cita solicitada no existe.")

        permitidos = TRANSICIONES_ESTADO.get(cita.estado, set())
        if nuevo_estado not in permitidos:
            raise ReglaNegocioError(
                f"No se permite cambiar el estado de '{cita.estado}' a '{nuevo_estado}'."
            )

        return self._cita_repo.actualizar_estado(cita_id, nuevo_estado)
