"""Pruebas de integración de las 3 capas (Presentación + Dominio + Repositorio SQLite)."""

from datetime import date, timedelta
from types import SimpleNamespace
import pytest
from fastapi import HTTPException

from main import crear_app
from presentacion.routes import (
    cambiar_estado_cita,
    consultar_disponibilidad,
    crear_cita,
    health_check,
    listar_barberos,
    listar_citas,
    listar_servicios,
    login,
)
from presentacion.schemas import CambiarEstadoRequest, CrearCitaRequest, LoginRequest
from repositorio.db import inicializar_base_datos


def _request_simulado(app):
    return SimpleNamespace(app=app)


def test_integracion_completa_3_capas_con_sqlite(tmp_path):
    db_temp = tmp_path / "test_barberia.db"
    inicializar_base_datos(db_temp)
    app = crear_app(db_path=db_temp)
    req = _request_simulado(app)
    fecha_futura = (date.today() + timedelta(days=5)).isoformat()

    # 1. Health check
    assert health_check()["status"] == "ok"

    # 2. Login Admin semilla y validación de credenciales inválidas
    res_login = login(LoginRequest(email="admin@barberia.com", password="admin123"), req)
    assert res_login.rol == "ADMIN"

    with pytest.raises(HTTPException) as exc_auth:
        login(LoginRequest(email="admin@barberia.com", password="incorrecta"), req)
    assert exc_auth.value.status_code == 401

    # 3. Catálogos semilla
    assert len(listar_servicios(req)) == 4
    assert len(listar_barberos(req)) == 3

    # 4. Generar cita (ej. desde Sitio Web)
    payload = CrearCitaRequest(
        cliente_nombre="Luis Rojas",
        cliente_telefono="3109876543",
        barbero_id=1,
        servicio_id=2,
        fecha=fecha_futura,
        hora="10:00",
    )
    cita = crear_cita(payload, req)
    assert cita.estado == "PENDIENTE"
    assert cita.barbero_nombre == "Carlos Mendoza"
    assert cita.servicio_nombre == "Corte Fade + Perfilado"

    # 5. Bloqueo de solapamiento (ej. intento simultáneo desde App Móvil -> HTTP 409)
    with pytest.raises(HTTPException) as exc_dup:
        crear_cita(payload, req)
    assert exc_dup.value.status_code == 409

    # 6. Disponibilidad descontada en tiempo real
    disp = consultar_disponibilidad(req, barbero_id=1, fecha=fecha_futura)
    assert "10:00" not in disp.horas_disponibles

    # 7. Consulta de citas filtrada por fecha (ej. desde Escritorio Java)
    citas_dia = listar_citas(req, fecha=fecha_futura, barbero_id=1, estado="PENDIENTE")
    assert len(citas_dia) == 1
    assert citas_dia[0].id == cita.id

    # 8. Confirmar y luego cancelar cita
    conf = cambiar_estado_cita(cita.id, CambiarEstadoRequest(estado="CONFIRMADA"), req)
    assert conf.estado == "CONFIRMADA"

    canc = cambiar_estado_cita(cita.id, CambiarEstadoRequest(estado="CANCELADA"), req)
    assert canc.estado == "CANCELADA"

    # 9. Tras cancelar, la hora 10:00 vuelve a quedar disponible
    disp2 = consultar_disponibilidad(req, barbero_id=1, fecha=fecha_futura)
    assert "10:00" in disp2.horas_disponibles
