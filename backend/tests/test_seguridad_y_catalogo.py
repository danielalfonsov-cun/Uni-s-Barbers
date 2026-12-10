"""Pruebas unitarias TDD de autenticación, seguridad HMAC-SHA256 y catálogo."""

from typing import Dict, Optional
import pytest

from dominio.entidades import (
    ConflictoRecursoError,
    CredencialesInvalidasError,
    RecursoNoEncontradoError,
    ReglaNegocioError,
    Usuario,
)
from dominio.interfaces import IUsuarioRepository
from dominio.seguridad import TokenService
from dominio.servicios import AuthService, CatalogoService
from tests.test_agendamiento import FakeBarberoRepository, FakeServicioRepository


class FakeUsuarioRepository(IUsuarioRepository):
    def __init__(self) -> None:
        self._usuarios: Dict[str, Usuario] = {}

    def buscar_por_email(self, email: str) -> Optional[Usuario]:
        return self._usuarios.get(email.lower())

    def crear(self, nombre: str, email: str, password_hash: str, rol: str) -> Usuario:
        usuario = Usuario(
            id=len(self._usuarios) + 1,
            nombre=nombre,
            email=email.lower(),
            password_hash=password_hash,
            rol=rol,
        )
        self._usuarios[email.lower()] = usuario
        return usuario


def test_registro_cliente_exitoso_y_login_posterior():
    auth = AuthService(FakeUsuarioRepository())
    creado = auth.registrar_cliente("Camila Ortiz", "Camila@Correo.com", "segura123")
    assert creado.rol == "CLIENTE"
    assert creado.email == "camila@correo.com"

    autenticado = auth.autenticar("camila@correo.com", "segura123")
    assert autenticado.id == creado.id


def test_registro_rechaza_correo_duplicado_y_contrasena_corta():
    auth = AuthService(FakeUsuarioRepository())
    auth.registrar_cliente("Camila", "camila@correo.com", "segura123")

    with pytest.raises(ConflictoRecursoError):
        auth.registrar_cliente("Otra Camila", "camila@correo.com", "otra123")

    with pytest.raises(ReglaNegocioError, match="6 caracteres"):
        auth.registrar_cliente("Pedro", "pedro@correo.com", "123")


def test_token_hmac_valido_y_deteccion_de_manipulacion():
    tokens = TokenService(secret="clave-de-prueba", ttl_seconds=3600)
    token = tokens.generar_token(usuario_id=1, email="admin@barberia.com", rol="ADMIN")

    payload = tokens.verificar_token(token)
    assert payload["sub"] == 1
    assert payload["rol"] == "ADMIN"

    # Alterar la firma debe fallar
    token_alterado = token[:-2] + ("AA" if not token.endswith("AA") else "BB")
    with pytest.raises(CredencialesInvalidasError):
        tokens.verificar_token(token_alterado)


def test_token_expirado_es_rechazado():
    tokens = TokenService(secret="clave-de-prueba", ttl_seconds=-10)
    token = tokens.generar_token(usuario_id=1, email="admin@barberia.com", rol="ADMIN")
    with pytest.raises(CredencialesInvalidasError, match="expirado"):
        tokens.verificar_token(token)


def test_catalogo_crea_y_desactiva_barbero():
    catalogo = CatalogoService(FakeBarberoRepository(), FakeServicioRepository())
    nuevo = catalogo.crear_barbero("Sebastián Gil", "Fade y Navaja")
    assert nuevo.activo is True

    desactivado = catalogo.cambiar_estado_barbero(nuevo.id, False)
    assert desactivado.activo is False
    assert all(b.id != nuevo.id for b in catalogo.listar_barberos(incluir_inactivos=False))
    assert any(b.id == nuevo.id for b in catalogo.listar_barberos(incluir_inactivos=True))


def test_catalogo_valida_datos_de_servicio_al_crear_y_actualizar():
    catalogo = CatalogoService(FakeBarberoRepository(), FakeServicioRepository())
    with pytest.raises(ReglaNegocioError, match="mayor a cero"):
        catalogo.crear_servicio("Corte Gratis", 60, 0)

    creado = catalogo.crear_servicio("Corte + Mascarilla", 60, 38000)
    actualizado = catalogo.actualizar_servicio(creado.id, "Corte VIP", 60, 45000)
    assert actualizado.precio == 45000

    with pytest.raises(RecursoNoEncontradoError):
        catalogo.actualizar_servicio(999, "Inexistente", 60, 10000)
