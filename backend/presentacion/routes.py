"""Controladores HTTP REST v1 (Capa de Presentación — sin SQL directo)."""

from dataclasses import asdict
from typing import List, Optional

from fastapi import APIRouter, HTTPException, Query, Request, status

from dominio.entidades import (
    ConflictoHorarioError,
    CredencialesInvalidasError,
    RecursoNoEncontradoError,
    ReglaNegocioError,
)
from dominio.servicios import (
    AgendamientoService,
    AuthService,
    GeneradorDisponibilidadService,
)
from presentacion.schemas import (
    BarberoOut,
    CambiarEstadoRequest,
    CitaOut,
    CrearCitaRequest,
    DisponibilidadOut,
    LoginRequest,
    LoginResponse,
    ServicioOut,
)

router = APIRouter(prefix="/api/v1", tags=["Barbería API v1"])


def _traducir_error_dominio(exc: Exception) -> HTTPException:
    if isinstance(exc, CredencialesInvalidasError):
        return HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail=str(exc))
    if isinstance(exc, RecursoNoEncontradoError):
        return HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=str(exc))
    if isinstance(exc, ConflictoHorarioError):
        return HTTPException(status_code=status.HTTP_409_CONFLICT, detail=str(exc))
    if isinstance(exc, ReglaNegocioError):
        return HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail=str(exc))
    return HTTPException(status_code=status.HTTP_500_INTERNAL_SERVER_ERROR, detail=str(exc))


@router.get("/health")
def health_check():
    return {"status": "ok", "service": "barberia-citas-api", "version": "1.0.0"}


@router.post("/auth/login", response_model=LoginResponse)
def login(payload: LoginRequest, request: Request):
    auth_service: AuthService = request.app.state.auth_service
    try:
        usuario = auth_service.autenticar(payload.email, payload.password)
        return LoginResponse(
            usuario_id=usuario.id,
            nombre=usuario.nombre,
            email=usuario.email,
            rol=usuario.rol,
            token=f"demo-token-{usuario.rol.lower()}-{usuario.id}",
        )
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


@router.get("/servicios", response_model=List[ServicioOut])
def listar_servicios(request: Request):
    servicios = request.app.state.servicio_repo.listar_todos()
    return [ServicioOut(**asdict(s)) for s in servicios]


@router.get("/barberos", response_model=List[BarberoOut])
def listar_barberos(request: Request):
    barberos = request.app.state.barbero_repo.listar_activos()
    return [BarberoOut(**asdict(b)) for b in barberos]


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


@router.post("/citas", response_model=CitaOut, status_code=status.HTTP_201_CREATED)
def crear_cita(payload: CrearCitaRequest, request: Request):
    agendamiento_service: AgendamientoService = request.app.state.agendamiento_service
    try:
        cita = agendamiento_service.generar_cita(
            cliente_nombre=payload.cliente_nombre,
            cliente_telefono=payload.cliente_telefono,
            barbero_id=payload.barbero_id,
            servicio_id=payload.servicio_id,
            fecha=payload.fecha,
            hora=payload.hora,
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
):
    agendamiento_service: AgendamientoService = request.app.state.agendamiento_service
    try:
        citas = agendamiento_service.listar_citas(
            fecha=fecha, barbero_id=barbero_id, estado=estado
        )
        return [CitaOut(**asdict(c)) for c in citas]
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc


@router.patch("/citas/{cita_id}/estado", response_model=CitaOut)
def cambiar_estado_cita(cita_id: int, payload: CambiarEstadoRequest, request: Request):
    agendamiento_service: AgendamientoService = request.app.state.agendamiento_service
    try:
        cita = agendamiento_service.cambiar_estado(cita_id, payload.estado.upper())
        return CitaOut(**asdict(cita))
    except Exception as exc:
        raise _traducir_error_dominio(exc) from exc
