"""Utilidades puras de seguridad: hash SHA-256 y tokens firmados HMAC-SHA256.

No depende de librerías externas para mantener el núcleo liviano y portable.
"""

import base64
import hashlib
import hmac
import json
import os
import time
from typing import Any, Dict

from dominio.entidades import CredencialesInvalidasError

DEFAULT_SECRET = "unis-barbers-aca-secret-dev-2026"
TOKEN_TTL_SECONDS = 60 * 60 * 24  # 24 horas


def hash_password(password: str) -> str:
    return hashlib.sha256(password.encode("utf-8")).hexdigest()


def _b64url_encode(data: bytes) -> str:
    return base64.urlsafe_b64encode(data).rstrip(b"=").decode("ascii")


def _b64url_decode(segment: str) -> bytes:
    padding = "=" * (-len(segment) % 4)
    return base64.urlsafe_b64decode((segment + padding).encode("ascii"))


class TokenService:
    """Genera y valida tokens firmados estilo JWT con HMAC-SHA256."""

    def __init__(self, secret: str | None = None, ttl_seconds: int = TOKEN_TTL_SECONDS) -> None:
        self._secret = (secret or os.getenv("API_SECRET_KEY") or DEFAULT_SECRET).encode("utf-8")
        self._ttl_seconds = ttl_seconds

    def generar_token(self, usuario_id: int, email: str, rol: str) -> str:
        header = {"alg": "HS256", "typ": "JWT"}
        payload = {
            "sub": usuario_id,
            "email": email,
            "rol": rol,
            "exp": int(time.time()) + self._ttl_seconds,
        }
        h_b64 = _b64url_encode(json.dumps(header, separators=(",", ":")).encode("utf-8"))
        p_b64 = _b64url_encode(json.dumps(payload, separators=(",", ":")).encode("utf-8"))
        signing_input = f"{h_b64}.{p_b64}".encode("ascii")
        signature = hmac.new(self._secret, signing_input, hashlib.sha256).digest()
        s_b64 = _b64url_encode(signature)
        return f"{h_b64}.{p_b64}.{s_b64}"

    def verificar_token(self, token: str) -> Dict[str, Any]:
        partes = token.split(".")
        if len(partes) != 3:
            raise CredencialesInvalidasError("Token de autenticación mal formado.")

        h_b64, p_b64, s_b64 = partes
        signing_input = f"{h_b64}.{p_b64}".encode("ascii")
        expected_sig = hmac.new(self._secret, signing_input, hashlib.sha256).digest()
        try:
            provided_sig = _b64url_decode(s_b64)
        except Exception as exc:
            raise CredencialesInvalidasError("Firma de token inválida.") from exc

        if not hmac.compare_digest(expected_sig, provided_sig):
            raise CredencialesInvalidasError("Firma de token inválida.")

        try:
            payload = json.loads(_b64url_decode(p_b64).decode("utf-8"))
        except Exception as exc:
            raise CredencialesInvalidasError("Contenido de token inválido.") from exc

        if int(payload.get("exp", 0)) < int(time.time()):
            raise CredencialesInvalidasError("El token de sesión ha expirado.")

        return payload
