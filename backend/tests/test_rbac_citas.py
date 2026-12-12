"""TDD: permisos sobre citas. El CLIENTE ve y cancela solo las suyas; el ADMIN gestiona todas."""

from datetime import date, timedelta

import pytest
from fastapi.testclient import TestClient

from dominio.entidades import AccesoDenegadoError, RecursoNoEncontradoError, Solicitante
from main import crear_app
from tests.test_citas_usuario_y_horario import _servicios

CLIENTE_A = Solicitante(usuario_id=7, rol="CLIENTE")
CLIENTE_B = Solicitante(usuario_id=8, rol="CLIENTE")
ADMIN = Solicitante(usuario_id=1, rol="ADMIN")


def _con_dos_citas():
    agendamiento, _ = _servicios()
    cita_a = agendamiento.generar_cita("Ana", "3001111111", 1, 1, "2026-12-15", "09:00", usuario_id=7)
    cita_b = agendamiento.generar_cita("Beto", "3002222222", 1, 1, "2026-12-15", "10:00", usuario_id=8)
    return agendamiento, cita_a, cita_b


# ------------------------------- Dominio -------------------------------


def test_el_cliente_solo_ve_sus_citas_y_el_admin_ve_todas():
    agendamiento, _, _ = _con_dos_citas()

    assert [c.cliente_nombre for c in agendamiento.listar_citas_para(CLIENTE_A)] == ["Ana"]
    assert len(agendamiento.listar_citas_para(ADMIN)) == 2


def test_el_cliente_puede_cancelar_su_propia_cita():
    agendamiento, cita_a, _ = _con_dos_citas()

    assert agendamiento.cambiar_estado_por(CLIENTE_A, cita_a.id, "CANCELADA").estado == "CANCELADA"


def test_el_cliente_no_puede_confirmar_ni_atender_citas():
    agendamiento, cita_a, _ = _con_dos_citas()

    with pytest.raises(AccesoDenegadoError):
        agendamiento.cambiar_estado_por(CLIENTE_A, cita_a.id, "CONFIRMADA")


def test_el_cliente_no_puede_tocar_citas_ajenas_ni_saber_que_existen():
    agendamiento, _, cita_b = _con_dos_citas()

    with pytest.raises(RecursoNoEncontradoError):
        agendamiento.cambiar_estado_por(CLIENTE_A, cita_b.id, "CANCELADA")


def test_el_admin_puede_cambiar_el_estado_de_cualquier_cita():
    agendamiento, _, cita_b = _con_dos_citas()

    assert agendamiento.cambiar_estado_por(ADMIN, cita_b.id, "CONFIRMADA").estado == "CONFIRMADA"


# --------------------------- HTTP de punta a punta ---------------------------


@pytest.fixture()
def api(tmp_path):
    app = crear_app(db_path=tmp_path / "rbac.db", secret_key="test-secret")
    with TestClient(app) as cliente:  # el "with" ejecuta el arranque (crea la BD)
        yield cliente


def _token(api, email, password):
    return api.post("/api/v1/auth/login", json={"email": email, "password": password}).json()["token"]


def _registrar(api, nombre, email):
    r = api.post("/api/v1/auth/register", json={"nombre": nombre, "email": email, "password": "clave123"})
    return r.json()["token"]


def _auth(token):
    return {"Authorization": f"Bearer {token}"}


def _cita(fecha, hora="10:00"):
    return {
        "cliente_nombre": "Ana Gómez", "cliente_telefono": "3001234567",
        "barbero_id": 1, "servicio_id": 1, "fecha": fecha, "hora": hora,
    }


def test_las_rutas_de_citas_exigen_token(api):
    fecha = (date.today() + timedelta(days=3)).isoformat()

    assert api.get("/api/v1/citas").status_code == 401
    assert api.post("/api/v1/citas", json=_cita(fecha)).status_code == 401
    assert api.patch("/api/v1/citas/1/estado", json={"estado": "CANCELADA"}).status_code == 401


def test_flujo_completo_de_permisos_por_rol(api):
    fecha = (date.today() + timedelta(days=3)).isoformat()
    token_ana = _registrar(api, "Ana Gómez", "ana@correo.com")
    token_beto = _registrar(api, "Beto Ruiz", "beto@correo.com")
    token_admin = _token(api, "admin@barberia.com", "admin123")

    creada = api.post("/api/v1/citas", json=_cita(fecha), headers=_auth(token_ana))
    assert creada.status_code == 201
    cita = creada.json()
    assert cita["usuario_id"] is not None

    # Beto no ve ni puede cancelar la cita de Ana
    assert api.get("/api/v1/citas", headers=_auth(token_beto)).json() == []
    ajena = api.patch(f"/api/v1/citas/{cita['id']}/estado", json={"estado": "CANCELADA"}, headers=_auth(token_beto))
    assert ajena.status_code == 404

    # Ana ve su cita, no puede confirmarla, pero sí cancelarla
    assert [c["id"] for c in api.get("/api/v1/citas", headers=_auth(token_ana)).json()] == [cita["id"]]
    confirmar = api.patch(f"/api/v1/citas/{cita['id']}/estado", json={"estado": "CONFIRMADA"}, headers=_auth(token_ana))
    assert confirmar.status_code == 403

    # El admin ve todas y gestiona estados
    otra = api.post("/api/v1/citas", json=_cita(fecha, "11:00"), headers=_auth(token_beto)).json()
    assert len(api.get("/api/v1/citas", headers=_auth(token_admin)).json()) == 2
    confirmada = api.patch(f"/api/v1/citas/{otra['id']}/estado", json={"estado": "CONFIRMADA"}, headers=_auth(token_admin))
    assert confirmada.json()["estado"] == "CONFIRMADA"

    cancelada = api.patch(f"/api/v1/citas/{cita['id']}/estado", json={"estado": "CANCELADA"}, headers=_auth(token_ana))
    assert cancelada.json()["estado"] == "CANCELADA"
