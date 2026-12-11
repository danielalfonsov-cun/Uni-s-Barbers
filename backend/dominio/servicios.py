"""Servicios de la Capa de Dominio (lógica de negocio pura, apta para TDD - G6.pdf)."""

from datetime import date, datetime
from typing import Callable, List, Optional

from dominio.entidades import (
    AccesoDenegadoError,
    Barbero,
    Cita,
    ConflictoHorarioError,
    ConflictoRecursoError,
    CredencialesInvalidasError,
    ESTADOS_VALIDOS,
    HORAS_LABORALES,
    RecursoNoEncontradoError,
    ReglaNegocioError,
    ResumenDiario,
    Servicio,
    Solicitante,
    TRANSICIONES_ESTADO,
    Usuario,
    ZONA_HORARIA,
)
from dominio.interfaces import (
    IBarberoRepository,
    ICitaRepository,
    IServicioRepository,
    IUsuarioRepository,
)
from dominio.seguridad import hash_password


def _validar_formato_fecha(fecha_str: str) -> date:
    try:
        return date.fromisoformat(fecha_str)
    except ValueError as exc:
        raise ReglaNegocioError(
            "Formato de fecha inválido. Use YYYY-MM-DD (ej. 2026-12-18)."
        ) from exc


def _validar_fecha_no_pasada(fecha_str: str, hoy_fn: Callable[[], date]) -> None:
    fecha_obj = _validar_formato_fecha(fecha_str)
    if fecha_obj < hoy_fn():
        raise ReglaNegocioError("No se puede consultar ni agendar en una fecha pasada.")


def ahora_colombia() -> datetime:
    return datetime.now(ZONA_HORARIA)


def hoy_colombia() -> date:
    return ahora_colombia().date()


def _hora_ya_paso(fecha_str: str, hora: str, hoy: date, ahora: datetime) -> bool:
    """Una franja de hoy ya no se puede tomar si su hora de inicio no es posterior a la actual."""
    if date.fromisoformat(fecha_str) != hoy:
        return False
    return hora <= ahora.strftime("%H:%M")


class AuthService:
    def __init__(self, usuario_repo: IUsuarioRepository) -> None:
        self._usuario_repo = usuario_repo

    def autenticar(self, email: str, password: str) -> Usuario:
        email_limpio = email.strip().lower()
        usuario = self._usuario_repo.buscar_por_email(email_limpio)
        if usuario is None:
            raise CredencialesInvalidasError("Credenciales inválidas")

        if usuario.password_hash != hash_password(password):
            raise CredencialesInvalidasError("Credenciales inválidas")

        return usuario

    def registrar_cliente(self, nombre: str, email: str, password: str) -> Usuario:
        nombre_limpio = nombre.strip()
        email_limpio = email.strip().lower()

        if len(nombre_limpio) < 2:
            raise ReglaNegocioError("El nombre debe tener al menos 2 caracteres.")
        if "@" not in email_limpio or "." not in email_limpio.split("@")[-1]:
            raise ReglaNegocioError("El correo electrónico no tiene un formato válido.")
        if len(password) < 6:
            raise ReglaNegocioError("La contraseña debe tener al menos 6 caracteres.")

        if self._usuario_repo.buscar_por_email(email_limpio) is not None:
            raise ConflictoRecursoError("Ya existe una cuenta registrada con ese correo.")

        return self._usuario_repo.crear(
            nombre=nombre_limpio,
            email=email_limpio,
            password_hash=hash_password(password),
            rol="CLIENTE",
        )


class CatalogoService:
    """Gestiona barberos y servicios con validaciones de dominio."""

    def __init__(
        self,
        barbero_repo: IBarberoRepository,
        servicio_repo: IServicioRepository,
    ) -> None:
        self._barbero_repo = barbero_repo
        self._servicio_repo = servicio_repo

    def listar_barberos(self, incluir_inactivos: bool = False) -> List[Barbero]:
        if incluir_inactivos:
            return self._barbero_repo.listar_todos()
        return self._barbero_repo.listar_activos()

    def crear_barbero(self, nombre: str, especialidad: str) -> Barbero:
        self._validar_datos_barbero(nombre, especialidad)
        return self._barbero_repo.crear(nombre.strip(), especialidad.strip())

    def actualizar_barbero(self, barbero_id: int, nombre: str, especialidad: str) -> Barbero:
        self._validar_datos_barbero(nombre, especialidad)
        if self._barbero_repo.obtener_por_id(barbero_id) is None:
            raise RecursoNoEncontradoError("El barbero solicitado no existe.")
        return self._barbero_repo.actualizar(barbero_id, nombre.strip(), especialidad.strip())

    @staticmethod
    def _validar_datos_barbero(nombre: str, especialidad: str) -> None:
        if not nombre or len(nombre.strip()) < 2:
            raise ReglaNegocioError("El nombre del barbero es obligatorio.")
        if not especialidad or len(especialidad.strip()) < 3:
            raise ReglaNegocioError("La especialidad del barbero es obligatoria.")

    def cambiar_estado_barbero(self, barbero_id: int, activo: bool) -> Barbero:
        barbero = self._barbero_repo.obtener_por_id(barbero_id)
        if barbero is None:
            raise RecursoNoEncontradoError("El barbero solicitado no existe.")
        return self._barbero_repo.actualizar_estado(barbero_id, activo)

    def listar_servicios(self) -> List[Servicio]:
        return self._servicio_repo.listar_todos()

    def crear_servicio(self, nombre: str, duracion_min: int, precio: int) -> Servicio:
        self._validar_datos_servicio(nombre, duracion_min, precio)
        return self._servicio_repo.crear(nombre.strip(), duracion_min, precio)

    def actualizar_servicio(
        self, servicio_id: int, nombre: str, duracion_min: int, precio: int
    ) -> Servicio:
        self._validar_datos_servicio(nombre, duracion_min, precio)
        existente = self._servicio_repo.obtener_por_id(servicio_id)
        if existente is None:
            raise RecursoNoEncontradoError("El servicio solicitado no existe.")
        return self._servicio_repo.actualizar(servicio_id, nombre.strip(), duracion_min, precio)

    @staticmethod
    def _validar_datos_servicio(nombre: str, duracion_min: int, precio: int) -> None:
        if not nombre or len(nombre.strip()) < 3:
            raise ReglaNegocioError("El nombre del servicio debe tener al menos 3 caracteres.")
        if duracion_min <= 0 or duracion_min > 240:
            raise ReglaNegocioError("La duración debe estar entre 1 y 240 minutos.")
        if precio <= 0:
            raise ReglaNegocioError("El precio del servicio debe ser mayor a cero.")


class GeneradorDisponibilidadService:
    def __init__(
        self,
        barbero_repo: IBarberoRepository,
        cita_repo: ICitaRepository,
        hoy_fn: Callable[[], date] = hoy_colombia,
        ahora_fn: Callable[[], datetime] = ahora_colombia,
    ) -> None:
        self._barbero_repo = barbero_repo
        self._cita_repo = cita_repo
        self._hoy_fn = hoy_fn
        self._ahora_fn = ahora_fn

    def obtener_horas_disponibles(self, barbero_id: int, fecha: str) -> List[str]:
        _validar_fecha_no_pasada(fecha, self._hoy_fn)

        barbero = self._barbero_repo.obtener_por_id(barbero_id)
        if barbero is None or not barbero.activo:
            raise RecursoNoEncontradoError("El barbero seleccionado no existe o está inactivo.")

        ocupadas = set(self._cita_repo.horas_ocupadas(barbero_id, fecha))
        hoy, ahora = self._hoy_fn(), self._ahora_fn()
        return [
            hora
            for hora in HORAS_LABORALES
            if hora not in ocupadas and not _hora_ya_paso(fecha, hora, hoy, ahora)
        ]


class AgendamientoService:
    def __init__(
        self,
        cita_repo: ICitaRepository,
        barbero_repo: IBarberoRepository,
        servicio_repo: IServicioRepository,
        hoy_fn: Callable[[], date] = hoy_colombia,
        ahora_fn: Callable[[], datetime] = ahora_colombia,
    ) -> None:
        self._cita_repo = cita_repo
        self._barbero_repo = barbero_repo
        self._servicio_repo = servicio_repo
        self._hoy_fn = hoy_fn
        self._ahora_fn = ahora_fn

    def generar_cita(
        self,
        cliente_nombre: str,
        cliente_telefono: str,
        barbero_id: int,
        servicio_id: int,
        fecha: str,
        hora: str,
        usuario_id: Optional[int] = None,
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

        if _hora_ya_paso(fecha, hora, self._hoy_fn(), self._ahora_fn()):
            raise ReglaNegocioError(f"La hora {hora} de hoy ya pasó; elige una hora posterior.")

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
            usuario_id=usuario_id,
        )

    def listar_citas(
        self,
        fecha: Optional[str] = None,
        barbero_id: Optional[int] = None,
        estado: Optional[str] = None,
        usuario_id: Optional[int] = None,
    ) -> List[Cita]:
        if fecha is not None:
            _validar_formato_fecha(fecha)
        if estado is not None and estado not in ESTADOS_VALIDOS:
            raise ReglaNegocioError(f"Estado inválido: {estado}.")
        return self._cita_repo.listar(
            fecha=fecha, barbero_id=barbero_id, estado=estado, usuario_id=usuario_id
        )

    def listar_citas_para(
        self,
        solicitante: Solicitante,
        fecha: Optional[str] = None,
        barbero_id: Optional[int] = None,
        estado: Optional[str] = None,
    ) -> List[Cita]:
        """El ADMIN ve todas las citas; un CLIENTE solo las que él pidió."""
        usuario_id = None if solicitante.es_admin else solicitante.usuario_id
        return self.listar_citas(
            fecha=fecha, barbero_id=barbero_id, estado=estado, usuario_id=usuario_id
        )

    def cambiar_estado_por(
        self, solicitante: Solicitante, cita_id: int, nuevo_estado: str
    ) -> Cita:
        """El ADMIN gestiona cualquier cita; un CLIENTE solo puede cancelar las suyas."""
        if not solicitante.es_admin:
            cita = self._cita_repo.obtener_por_id(cita_id)
            if cita is None or cita.usuario_id != solicitante.usuario_id:
                # Misma respuesta que si no existiera: no revela citas de otros clientes.
                raise RecursoNoEncontradoError("La cita solicitada no existe.")
            if nuevo_estado != "CANCELADA":
                raise AccesoDenegadoError("Como cliente solo puedes cancelar tus citas.")
        return self.cambiar_estado(cita_id, nuevo_estado)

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

    def obtener_resumen_diario(self, fecha: str) -> ResumenDiario:
        _validar_formato_fecha(fecha)
        citas = self._cita_repo.listar(fecha=fecha)

        pendientes = sum(1 for c in citas if c.estado == "PENDIENTE")
        confirmadas = sum(1 for c in citas if c.estado == "CONFIRMADA")
        atendidas = sum(1 for c in citas if c.estado == "ATENDIDA")
        canceladas = sum(1 for c in citas if c.estado == "CANCELADA")
        ingresos_atendidos = sum(c.servicio_precio for c in citas if c.estado == "ATENDIDA")
        ingresos_proyectados = sum(c.servicio_precio for c in citas if c.estado != "CANCELADA")

        return ResumenDiario(
            fecha=fecha,
            total_citas=len(citas),
            pendientes=pendientes,
            confirmadas=confirmadas,
            atendidas=atendidas,
            canceladas=canceladas,
            ingresos_atendidos=ingresos_atendidos,
            ingresos_proyectados=ingresos_proyectados,
        )
