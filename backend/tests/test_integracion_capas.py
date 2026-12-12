"""Pruebas de integración de las 3 capas (Presentación + Dominio + Repositorio SQLite) + RBAC."""

from datetime import date, timedelta
from types import SimpleNamespace
import pytest
from fastapi import HTTPException
from fastapi.security import HTTPAuthorizationCredentials

from main import crear_app
from presentacion.routes import (
    actualizar_servicio,
    cambiar_estado_barbero,
    cambiar_estado_cita,
    consultar_disponibilidad,
    crear_barbero,
    crear_cita,
    crear_servicio,
    health_check,
    listar_barberos,
    listar_citas,
    listar_servicios,
    login,
    obtener_resumen_diario,
    registrar_cliente,
    requerir_admin,
)
from presentacion.schemas import (
    CambiarEstadoBarberoRequest,
    CambiarEstadoRequest,
    CrearBarberoRequest,
    CrearCitaRequest,
    CrearServicioRequest,
    LoginRequest,
    RegisterRequest,
)
from repositorio.db import inicializar_base_datos


def _request_simulado(app):
    return SimpleNamespace(app=app)


def _bearer(token: str) -> HTTPAuthorizationCredentials:
    return HTTPAuthorizationCredentials(scheme="Bearer", credentials=token)


def test_integracion_completa_3_capas_con_sqlite_y_rbac(tmp_path):
    db_temp = tmp_path / "test_barberia.db"
    inicializar_base_datos(db_temp)
    app = crear_app(db_path=db_temp, secret_key="test-secret")
    req = _request_simulado(app)
    fecha_futura = (date.today() + timedelta(days=5)).isoformat()

    # 1. Health check
    assert health_check()["status"] == "ok"

    # 2. Login Admin semilla y validación de credenciales inválidas
    res_admin = login(LoginRequest(email="admin@barberia.com", password="admin123"), req)
    assert res_admin.rol == "ADMIN"
    admin_payload = requerir_admin(req, _bearer(res_admin.token))
    assert admin_payload["rol"] == "ADMIN"

    with pytest.raises(HTTPException) as exc_auth:
        login(LoginRequest(email="admin@barberia.com", password="incorrecta"), req)
    assert exc_auth.value.status_code == 401

    # 3. Registro de cliente nuevo + bloqueo RBAC (401 sin token, 403 con CLIENTE)
    res_cliente = registrar_cliente(
        RegisterRequest(nombre="Mario Ruiz", email="mario@correo.com", password="clave123"),
        req,
    )
    assert res_cliente.rol == "CLIENTE"

    with pytest.raises(HTTPException) as exc_no_token:
        requerir_admin(req, None)
    assert exc_no_token.value.status_code == 401

    with pytest.raises(HTTPException) as exc_forbidden:
        requerir_admin(req, _bearer(res_cliente.token))
    assert exc_forbidden.value.status_code == 403

    # 4. Gestión Admin de Barberos y Servicios
    nuevo_barbero = crear_barbero(
        CrearBarberoRequest(nombre="Sebastián Gil", especialidad="Fade y Navaja"),
        req,
        admin_payload,
    )
    assert len(listar_barberos(req, incluir_inactivos=False)) == 4

    cambiar_estado_barbero(
        nuevo_barbero.id, CambiarEstadoBarberoRequest(activo=False), req, admin_payload
    )
    assert len(listar_barberos(req, incluir_inactivos=False)) == 3
    assert len(listar_barberos(req, incluir_inactivos=True)) == 4

    nuevo_srv = crear_servicio(
        CrearServicioRequest(nombre="Corte + Mascarilla", duracion_min=60, precio=38000),
        req,
        admin_payload,
    )
    srv_editado = actualizar_servicio(
        nuevo_srv.id,
        CrearServicioRequest(nombre="Corte VIP + Mascarilla", duracion_min=60, precio=40000),
        req,
        admin_payload,
    )
    assert srv_editado.precio == 40000
    assert len(listar_servicios(req)) == 5

    # 5. Generar cita (ej. desde Web) y bloqueo anti-solapamiento (ej. desde Móvil -> 409)
    payload = CrearCitaRequest(
        cliente_nombre="Luis Rojas",
        cliente_telefono="3109876543",
        barbero_id=1,
        servicio_id=srv_editado.id,
        fecha=fecha_futura,
        hora="10:00",
    )
    cita = crear_cita(payload, req, admin_payload)
    assert cita.estado == "PENDIENTE"
    assert cita.servicio_precio == 40000

    with pytest.raises(HTTPException) as exc_dup:
        crear_cita(payload, req, admin_payload)
    assert exc_dup.value.status_code == 409

    # 6. Disponibilidad descontada + listado + resumen diario Admin
    disp = consultar_disponibilidad(req, barbero_id=1, fecha=fecha_futura)
    assert "10:00" not in disp.horas_disponibles

    assert len(listar_citas(req, fecha=fecha_futura, barbero_id=1, estado="PENDIENTE", usuario=admin_payload)) == 1

    resumen1 = obtener_resumen_diario(req, fecha=fecha_futura, _admin=admin_payload)
    assert resumen1.total_citas == 1
    assert resumen1.pendientes == 1
    assert resumen1.ingresos_proyectados == 40000
    assert resumen1.ingresos_atendidos == 0

    # 7. Confirmar y atender cita -> actualiza ingresos atendidos
    cambiar_estado_cita(cita.id, CambiarEstadoRequest(estado="CONFIRMADA"), req, admin_payload)
    cambiar_estado_cita(cita.id, CambiarEstadoRequest(estado="ATENDIDA"), req, admin_payload)

    resumen2 = obtener_resumen_diario(req, fecha=fecha_futura, _admin=admin_payload)
    assert resumen2.atendidas == 1
    assert resumen2.ingresos_atendidos == 40000
