"""TDD: el ADMIN edita nombre y especialidad de un barbero (PUT /barberos/{id})."""

import pytest
from fastapi.testclient import TestClient

from dominio.entidades import RecursoNoEncontradoError, ReglaNegocioError
from dominio.servicios import CatalogoService
from main import crear_app
from tests.test_agendamiento import FakeBarberoRepository, FakeServicioRepository


def _catalogo():
    return CatalogoService(FakeBarberoRepository(), FakeServicioRepository())


def test_actualiza_nombre_y_especialidad_sin_cambiar_su_estado():
    editado = _catalogo().actualizar_barbero(1, "  Carlos M. Mendoza ", "Fade y Navaja")

    assert (editado.nombre, editado.especialidad, editado.activo) == (
        "Carlos M. Mendoza", "Fade y Navaja", True,
    )


def test_valida_los_datos_igual_que_al_crear():
    with pytest.raises(ReglaNegocioError):
        _catalogo().actualizar_barbero(1, "C", "Fade")


def test_no_se_puede_editar_un_barbero_inexistente():
    with pytest.raises(RecursoNoEncontradoError):
        _catalogo().actualizar_barbero(99, "Nuevo Nombre", "Clásico")


def test_put_barbero_es_solo_para_admin(tmp_path):
    with TestClient(crear_app(db_path=tmp_path / "b.db", secret_key="s")) as api:
        login = lambda e, p: api.post("/api/v1/auth/login", json={"email": e, "password": p}).json()["token"]
        datos = {"nombre": "Andrés R. Ramírez", "especialidad": "Barba y Toalla Caliente"}

        como_cliente = api.put("/api/v1/barberos/2", json=datos,
                               headers={"Authorization": f"Bearer {login('cliente@barberia.com', 'cliente123')}"})
        assert como_cliente.status_code == 403

        como_admin = api.put("/api/v1/barberos/2", json=datos,
                             headers={"Authorization": f"Bearer {login('admin@barberia.com', 'admin123')}"})
        assert como_admin.status_code == 200
        assert como_admin.json()["especialidad"] == "Barba y Toalla Caliente"
