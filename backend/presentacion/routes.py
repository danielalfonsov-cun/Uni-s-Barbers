"""Controladores HTTP REST v1 (Capa de Presentación — sin SQL directo)."""

from dataclasses import asdict
from typing import Dict, List, Optional

from fastapi import APIRouter, Depends, HTTPException, Query, Request, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from dominio.entidades import (
    AccesoDenegadoError,
    Solicitante,
    ConflictoHorarioError,
    ConflictoRecursoError,
    CredencialesInvalidasError,
    RecursoNoEncontradoError,
    ReglaNegocioError,
)
from dominio.seguridad import TokenService
from dominio.servicios import (
    AgendamientoService,
    AuthService,
    CatalogoService,
    GeneradorDisponibilidadService,
)
from presentacion.schemas import (
    BarberoOut,
    CambiarEstadoBarberoRequest,
    CambiarEstadoRequest,
    CitaOut,
    CrearBarberoRequest,
    CrearCitaRequest,
    CrearServicioRequest,
    DisponibilidadOut,
    LoginRequest,
    LoginResponse,
    RegisterRequest,
    ResumenDiarioOut,
    ServicioOut,
)

router = APIRouter(prefix="/api/v1", tags=["Barbería API v1"])
bearer_scheme = HTTPBearer(auto_error=False)


def _traducir_error_dominio(exc: Exception) -> HTTPException:
    if isinstance(exc, CredencialesInvalidasError):
        return HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail=str(exc))
    if isinstance(exc, AccesoDenegadoError):
        return HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=str(exc))
    if isinstance(exc, RecursoNoEncontradoError):
        return HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=str(exc))
    if isinstance(exc, (ConflictoHorarioError, ConflictoRecursoError)):
        return HTTPException(status_code=status.HTTP_409_CONFLICT, detail=str(exc))
    if isinstance(exc, ReglaNegocioError):
        return HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail=str(exc))
    return HTTPException(status_code=status.HTTP_500_INTERNAL_SERVER_ERROR, detail=str(exc))


def requerir_admin(
    request: Request,
    credentials: Optional[HTTPAuthorizationCredentials] = Depends(bearer_scheme),
) -> Dict:
    """Guardia RBAC: exige un token Bearer válido con rol ADMIN."""
    if credentials is None or not credentials.credentials:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Se requiere token Bearer de autenticación.",
        )

    token_service: TokenService = request.app.state.token_service
    try:
        payload = token_service.verificar_token(credentials.credentials)
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc

    if payload.get("rol") != "ADMIN":
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Acceso denegado: esta operación requiere rol ADMIN.",
        )
    return payload


def requerir_usuario(
    request: Request,
    credentials: Optional[HTTPAuthorizationCredentials] = Depends(bearer_scheme),
) -> Dict:
    """Guardia de autenticación: exige un token Bearer válido de cualquier rol."""
    if credentials is None or not credentials.credentials:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Se requiere token Bearer de autenticación.",
        )
    token_service: TokenService = request.app.state.token_service
    try:
        return token_service.verificar_token(credentials.credentials)
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


def _solicitante(payload: Dict) -> Solicitante:
    return Solicitante(usuario_id=int(payload["sub"]), rol=str(payload["rol"]))


@router.get("/health")
def health_check():
    return {"status": "ok", "service": "barberia-citas-api", "version": "1.1.0"}


# ========================== AUTENTICACIÓN ==========================


@router.post("/auth/login", response_model=LoginResponse)
def login(payload: LoginRequest, request: Request):
    auth_service: AuthService = request.app.state.auth_service
    token_service: TokenService = request.app.state.token_service
    try:
        usuario = auth_service.autenticar(payload.email, payload.password)
        token = token_service.generar_token(usuario.id, usuario.email, usuario.rol)
        return LoginResponse(
            usuario_id=usuario.id,
            nombre=usuario.nombre,
            email=usuario.email,
            rol=usuario.rol,
            token=token,
        )
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


@router.post("/auth/register", response_model=LoginResponse, status_code=status.HTTP_201_CREATED)
def registrar_cliente(payload: RegisterRequest, request: Request):
    auth_service: AuthService = request.app.state.auth_service
    token_service: TokenService = request.app.state.token_service
    try:
        usuario = auth_service.registrar_cliente(
            payload.nombre, payload.email, payload.password
        )
        token = token_service.generar_token(usuario.id, usuario.email, usuario.rol)
        return LoginResponse(
            usuario_id=usuario.id,
            nombre=usuario.nombre,
            email=usuario.email,
            rol=usuario.rol,
            token=token,
        )
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


# ========================== SERVICIOS ==========================


@router.get("/servicios", response_model=List[ServicioOut])
def listar_servicios(request: Request):
    catalogo_service: CatalogoService = request.app.state.catalogo_service
    servicios = catalogo_service.listar_servicios()
    return [ServicioOut(**asdict(s)) for s in servicios]


@router.post("/servicios", response_model=ServicioOut, status_code=status.HTTP_201_CREATED)
def crear_servicio(
    payload: CrearServicioRequest,
    request: Request,
    _admin: Dict = Depends(requerir_admin),
):
    catalogo_service: CatalogoService = request.app.state.catalogo_service
    try:
        servicio = catalogo_service.crear_servicio(
            payload.nombre, payload.duracion_min, payload.precio
        )
        return ServicioOut(**asdict(servicio))
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


@router.put("/servicios/{servicio_id}", response_model=ServicioOut)
def actualizar_servicio(
    servicio_id: int,
    payload: CrearServicioRequest,
    request: Request,
    _admin: Dict = Depends(requerir_admin),
):
    catalogo_service: CatalogoService = request.app.state.catalogo_service
    try:
        servicio = catalogo_service.actualizar_servicio(
            servicio_id, payload.nombre, payload.duracion_min, payload.precio
        )
        return ServicioOut(**asdict(servicio))
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


# ========================== BARBEROS ==========================


@router.get("/barberos", response_model=List[BarberoOut])
def listar_barberos(
    request: Request,
    incluir_inactivos: bool = Query(default=False),
):
    catalogo_service: CatalogoService = request.app.state.catalogo_service
    barberos = catalogo_service.listar_barberos(incluir_inactivos=incluir_inactivos)
    return [BarberoOut(**asdict(b)) for b in barberos]


@router.post("/barberos", response_model=BarberoOut, status_code=status.HTTP_201_CREATED)
def crear_barbero(
    payload: CrearBarberoRequest,
    request: Request,
    _admin: Dict = Depends(requerir_admin),
):
    catalogo_service: CatalogoService = request.app.state.catalogo_service
    try:
        barbero = catalogo_service.crear_barbero(payload.nombre, payload.especialidad)
        return BarberoOut(**asdict(barbero))
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


@router.put("/barberos/{barbero_id}", response_model=BarberoOut)
def actualizar_barbero(
    barbero_id: int,
    payload: CrearBarberoRequest,
    request: Request,
    _admin: Dict = Depends(requerir_admin),
):
    catalogo_service: CatalogoService = request.app.state.catalogo_service
    try:
        barbero = catalogo_service.actualizar_barbero(
            barbero_id, payload.nombre, payload.especialidad
        )
        return BarberoOut(**asdict(barbero))
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


@router.patch("/barberos/{barbero_id}/estado", response_model=BarberoOut)
def cambiar_estado_barbero(
    barbero_id: int,
    payload: CambiarEstadoBarberoRequest,
    request: Request,
    _admin: Dict = Depends(requerir_admin),
):
    catalogo_service: CatalogoService = request.app.state.catalogo_service
    try:
        barbero = catalogo_service.cambiar_estado_barbero(barbero_id, payload.activo)
        return BarberoOut(**asdict(barbero))
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


# ========================== DISPONIBILIDAD Y CITAS ==========================


@router.get("/disponibilidad", response_model=DisponibilidadOut)
def consultar_disponibilidad(
    request: Request,
    barbero_id: int = Query(..., ge=1),
    fecha: str = Query(..., description="Formato YYYY-MM-DD"),
):
    disponibilidad_service: GeneradorDisponibilidadService = (
        request.app.state.disponibilidad_service
    )
    try:
        horas = disponibilidad_service.obtener_horas_disponibles(barbero_id, fecha)
        return DisponibilidadOut(barbero_id=barbero_id, fecha=fecha, horas_disponibles=horas)
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


@router.get("/citas/resumen", response_model=ResumenDiarioOut)
def obtener_resumen_diario(
    request: Request,
    fecha: str = Query(..., description="Formato YYYY-MM-DD"),
    _admin: Dict = Depends(requerir_admin),
):
    agendamiento_service: AgendamientoService = request.app.state.agendamiento_service
    try:
        resumen = agendamiento_service.obtener_resumen_diario(fecha)
        return ResumenDiarioOut(**asdict(resumen))
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


@router.post("/citas", response_model=CitaOut, status_code=status.HTTP_201_CREATED)
def crear_cita(
    payload: CrearCitaRequest,
    request: Request,
    usuario: Dict = Depends(requerir_usuario),
):
    agendamiento_service: AgendamientoService = request.app.state.agendamiento_service
    try:
        cita = agendamiento_service.generar_cita(
            cliente_nombre=payload.cliente_nombre,
            cliente_telefono=payload.cliente_telefono,
            barbero_id=payload.barbero_id,
            servicio_id=payload.servicio_id,
            fecha=payload.fecha,
            hora=payload.hora,
            usuario_id=_solicitante(usuario).usuario_id,
        )
        return CitaOut(**asdict(cita))
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


@router.get("/citas", response_model=List[CitaOut])
def listar_citas(
    request: Request,
    fecha: Optional[str] = Query(default=None),
    barbero_id: Optional[int] = Query(default=None, ge=1),
    estado: Optional[str] = Query(default=None),
    usuario: Dict = Depends(requerir_usuario),
):
    agendamiento_service: AgendamientoService = request.app.state.agendamiento_service
    try:
        citas = agendamiento_service.listar_citas_para(
            _solicitante(usuario), fecha=fecha, barbero_id=barbero_id, estado=estado
        )
        return [CitaOut(**asdict(c)) for c in citas]
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


@router.patch("/citas/{cita_id}/estado", response_model=CitaOut)
def cambiar_estado_cita(
    cita_id: int,
    payload: CambiarEstadoRequest,
    request: Request,
    usuario: Dict = Depends(requerir_usuario),
):
    agendamiento_service: AgendamientoService = request.app.state.agendamiento_service
    try:
        cita = agendamiento_service.cambiar_estado_por(
            _solicitante(usuario), cita_id, payload.estado.upper()
        )
        return CitaOut(**asdict(cita))
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc
