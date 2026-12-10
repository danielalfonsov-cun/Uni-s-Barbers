"""Punto de entrada e inyección de dependencias del Backend FastAPI."""

from contextlib import asynccontextmanager
from pathlib import Path
from typing import Optional

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from dominio.servicios import (
    AgendamientoService,
    AuthService,
    GeneradorDisponibilidadService,
)
from presentacion.routes import router as api_v1_router
from repositorio.db import DEFAULT_DB_PATH, inicializar_base_datos
from repositorio.sqlite_repos import (
    SqliteBarberoRepository,
    SqliteCitaRepository,
    SqliteServicioRepository,
    SqliteUsuarioRepository,
)


def crear_app(db_path: Optional[Path] = None) -> FastAPI:
    ruta_bd = db_path or DEFAULT_DB_PATH

    @asynccontextmanager
    async def lifespan(_app: FastAPI):
        inicializar_base_datos(ruta_bd)
        yield

    app = FastAPI(
        title="Generador de Citas para Barbería — API REST",
        description=(
            "Backend central en 3 capas (Presentación, Dominio, Repositorio) "
            "para los clientes Web, Escritorio (Java) y Móvil (Kotlin)."
        ),
        version="1.0.0",
        lifespan=lifespan,
    )

    # CORS habilitado para consumo desde el Sitio Web (HTML/JS)
    app.add_middleware(
        CORSMiddleware,
        allow_origins=["*"],
        allow_credentials=True,
        allow_methods=["*"],
        allow_headers=["*"],
    )

    # Inyección de dependencias (SOLID D): el dominio recibe interfaces implementadas por SQLite
    usuario_repo = SqliteUsuarioRepository(ruta_bd)
    barbero_repo = SqliteBarberoRepository(ruta_bd)
    servicio_repo = SqliteServicioRepository(ruta_bd)
    cita_repo = SqliteCitaRepository(ruta_bd)

    app.state.usuario_repo = usuario_repo
    app.state.barbero_repo = barbero_repo
    app.state.servicio_repo = servicio_repo
    app.state.cita_repo = cita_repo
    app.state.auth_service = AuthService(usuario_repo)
    app.state.disponibilidad_service = GeneradorDisponibilidadService(barbero_repo, cita_repo)
    app.state.agendamiento_service = AgendamientoService(
        cita_repo, barbero_repo, servicio_repo
    )

    app.include_router(api_v1_router)
    return app


app = crear_app()
