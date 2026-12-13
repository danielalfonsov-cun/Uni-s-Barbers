# Capítulo 2 (Secciones 2.1, 2.2 y 2.4 Backend) — Arquitectura de Software y Servidor Central

> Documento base en formato académico IEEE para el informe **Proyecto** del sistema multiplataforma **Uni's Barbers**. Complementa la Sección 2.3 ([`capitulo-2-3-estructura-modular.md`](capitulo-2-3-estructura-modular.md)) y los registros de decisión ([`adrs/`](adrs/)).

---

## 2.1. Modelo Arquitectónico Utilizado

Para estructurar, representar y comunicar la arquitectura del sistema multiplataforma *Uni's Barbers* se seleccionó el **Modelo Arquitectónico 4+1 Vistas de Philippe Kruchten** [1], en concordancia con la definición de arquitectura de software del estándar internacional **ISO/IEC/IEEE 42010:2011** [2], el cual establece la necesidad de describir un sistema mediante múltiples vistas coherentes orientadas a las preocupaciones (*concerns*) de sus distintos interesados (*stakeholders*).

La elección del Modelo 4+1 responde de forma directa a la naturaleza heterogénea del proyecto, que integra tres entornos clientes operativos (**Sitio Web** en Kotlin/JS con Compose HTML y módulo compartido `shared/theme`, **Software de Escritorio** en Java 17 Swing `.jar` y **Aplicación Móvil** en Kotlin Android `.apk`) conectados a un servidor central en **Python (FastAPI)** y una base de datos relacional **SQLite 3**. Una única vista resultaría insuficiente para reflejar simultáneamente el dominio del negocio, la organización modular del código, la concurrencia en el agendamiento y la distribución física de dispositivos. Por ello, cada vista aborda un conjunto específico de requerimientos funcionales y no funcionales (documentado formalmente en [`ADR-002`](adrs/ADR-002-modelo-4-mas-1-vistas-kruchten.md) y representado en [`docs/diagramas/`](diagramas/README.md)):

1. **Vista Lógica o Conceptual:** Describe las abstracciones fundamentales del dominio de la barbería mediante un diagrama de clases UML (`Usuario`, `Barbero`, `Servicio`, `Cita` y los enumerados `RolUsuario` y `EstadoCita`), así como sus relaciones (`usuario_id` como solicitante), restricciones temporales en hora de Colombia (`America/Bogota`, UTC-5) y reglas de negocio (impedir solapamientos de horario, bloquear franjas pasadas del día y controlar las transiciones válidas de estado: `PENDIENTE` → `CONFIRMADA` → `ATENDIDA` / `CANCELADA`). Responde directamente a los requerimientos funcionales del cliente final y de recepción.
2. **Vista de Desarrollo (Implementación):** Modela la organización estática del código fuente y la gestión de módulos mediante un diagrama de componentes y paquetes UML. Evidencia la división del monorepo en unidades desacopladas (`/backend`, `/web`, `/shared/theme`, `/desktop`, `/mobile`), la reutilización de la paleta visual compartida ([`ADR-004`](adrs/ADR-004-web-en-kotlin-y-tema-visual-compartido.md)) y la separación interna del servidor en tres capas (`presentacion/`, `dominio/`, `repositorio/`). Esta vista respalda los atributos no funcionales de **mantenibilidad, modularidad, reutilización y trabajo colaborativo paralelo** entre los cuatro integrantes del equipo.
3. **Vista de Procesos:** Representa el comportamiento dinámico, el flujo de mensajes HTTP/JSON con autenticación Bearer y el control de concurrencia mediante un diagrama de secuencia UML del proceso crítico *"Registrar cita con validación de disponibilidad"*. Garantiza el cumplimiento de los requerimientos no funcionales de **consistencia fuerte, autorización por rol e integridad transaccional**, evitando condiciones de carrera (*double booking*) cuando dos usuarios intentan reservar la misma franja desde entornos distintos.
4. **Vista Física (Despliegue):** Detalla la topología de ejecución y conectividad entre nodos físicos y lógicos mediante un diagrama de despliegue UML (navegador web ejecutando el cliente Kotlin/JS, computador de recepción ejecutando `barberia-desktop.jar`, dispositivo móvil Android ejecutando `barberia-mobile.apk`, servidor de aplicaciones FastAPI/Uvicorn y archivo de persistencia SQLite 3, con configuración prevista de despliegue en nube mediante `render.yaml`). Esta vista sustenta los atributos de **interoperabilidad multiplataforma, seguridad en tránsito y portabilidad**.
5. **Vista de Escenarios (+1):** Actúa como hilo conductor que valida la coherencia entre las cuatro vistas anteriores a través de casos de uso concretos en UML (*Iniciar sesión / Registrarse*, *Consultar catálogo y disponibilidad*, *Agendar y cancelar citas propias*, *Registrar cita presencial*, *Confirmar / atender / cancelar en agenda diaria*, *Administrar barberos y servicios* y *Consultar resumen diario*), protagonizados por los actores `Cliente` y `Administrador / Recepción`.

---

## 2.2. Tipo de Arquitectura Utilizada

Para materializar la solución se implementó un **Modelo Híbrido** que combina una **Arquitectura Cliente-Servidor Multicliente orientada a servicios API REST (HTTP/JSON)** en el nivel macro, con una **Arquitectura en Tres Capas (Presentación, Dominio y Repositorio)** reforzada por **Inversión de Dependencias (principios SOLID: D e I)** en la organización interna del servidor central (registrado en [`ADR-001`](adrs/ADR-001-estilo-hibrido-cliente-servidor-capas.md), [`ADR-003`](adrs/ADR-003-persistencia-sqlite-y-tdd-en-dominio.md) y complementado a nivel de clientes por [`ADR-004`](adrs/ADR-004-web-en-kotlin-y-tema-visual-compartido.md)).

### 2.2.1. Fundamento técnico de la combinación elegida
* **Nivel Macro — Cliente-Servidor Multicliente vía API REST (`/api/v1/`):** Los tres entornos obligatorios (Sitio Web en Kotlin/JS, Escritorio en Java Swing y Móvil en Kotlin Android) operan como clientes desacoplados que consumen un contrato JSON único y versionado ([`docs/api-contract.md`](api-contract.md)). De esta manera, una cita creada desde Web o Móvil se refleja en la agenda de recepción en Java, y viceversa, manteniendo una **única fuente de verdad** sin duplicar reglas de negocio ni exponer acceso directo a la base de datos.
* **Nivel Interno del Servidor — Tres Capas con Inversión de Dependencias:**
  - *Capa de Presentación / API (`backend/presentacion/`):* Expone los controladores REST en FastAPI, valida los esquemas de entrada/salida (DTOs con Pydantic), habilita CORS y aplica control de acceso basado en roles (**RBAC**) mediante tokens firmados con **HMAC-SHA256**, separando operaciones autenticadas por usuario (`requerir_usuario` en rutas `[AUTH]` de citas) y operaciones administrativas (`requerir_admin` en rutas `[ADMIN]` de catálogo y resumen diario).
  - *Capa de Dominio (`backend/dominio/`):* Constituye el núcleo puro del negocio, completamente independiente de FastAPI y de SQLite. Concentra las entidades (`Usuario`, `Barbero`, `Servicio`, `Cita`, `Solicitante`, `ResumenDiario`), las reglas temporales (`America/Bogota`), los servicios de dominio (`AuthService`, `CatalogoService`, `GeneradorDisponibilidadService`, `AgendamientoService`) y las interfaces abstractas de repositorio (`IUsuarioRepository`, `IBarberoRepository`, `IServicioRepository`, `ICitaRepository`).
  - *Capa de Repositorio / Infraestructura (`backend/repositorio/`):* Implementa las interfaces del dominio encapsulando las operaciones CRUD, la migración automática e idempotente de esquema (`_migrar_esquema`), las consultas SQL parametrizadas y las transacciones ACID sobre SQLite 3.

### 2.2.2. Ventajas obtenidas en la solución
* **Interoperabilidad real entre los lenguajes del proyecto:** Un único backend en **Python (FastAPI)** atiende de forma transparente a clientes construidos en **Kotlin** (Web Kotlin/JS y Móvil Android) y **Java 17** (Escritorio Swing) mediante estándares abiertos HTTP/JSON.
* **Separación de responsabilidades (SoC) y reutilización:** Ningún cliente ejecuta sentencias SQL ni replica validaciones de agenda; el motor de disponibilidad, la autorización por rol y las reglas anti-solapamiento se implementan una sola vez en el servidor. Adicionalmente, el módulo Kotlin Multiplatform `shared/theme` (`ADR-004`) centraliza la identidad visual y valida automáticamente el contraste accesible WCAG AA.
* **Alta testabilidad y calidad verificable (TDD):** Gracias a la inversión de dependencias, la Capa de Dominio se prueba de manera aislada mediante repositorios simulados (*fakes/mocks*) aplicando Desarrollo Guiado por Pruebas (*Red–Green–Refactor*) con `PyTest` (**35 pruebas en backend**), patrón que también se extendió al frontend y al tema compartido con `kotlin.test` (**155 pruebas adicionales**, sumando **190 pruebas automatizadas en verde**).
* **Simplicidad controlada (KISS / YAGNI) y trabajo paralelo:** Permite que cuatro desarrolladores trabajen de manera concurrente en ramas independientes con integración controlada mediante Pull Requests, sin introducir complejidad distribuida innecesaria para el horizonte del proyecto.
* **Escalabilidad evolutiva:** Al encapsular la persistencia detrás de interfaces abstractas, el motor SQLite puede sustituirse por PostgreSQL o MySQL modificando únicamente la capa `repositorio/`, sin alterar el dominio ni los clientes.

### 2.2.3. Alternativas arquitectónicas evaluadas y descartadas
* **Arquitectura de Microservicios:** Descartada por sobreingeniería para el dominio de una barbería y un equipo de cuatro integrantes. Exigiría múltiples bases de datos, API Gateway, trazabilidad distribuida y gestión de consistencia eventual, incrementando la complejidad operativa sin aportar beneficios proporcionales al volumen transaccional real.
* **Monolito MVC tradicional acoplado (sin API):** Descartada como estilo único, dado que renderizar vistas HTML directamente desde el servidor impide integrar de forma limpia un ejecutable Java (`.jar`) y una aplicación Android (`.apk`) sin duplicar lógica de negocio.
* **Arquitectura Basada en Eventos (EDA) con brokers de mensajería:** Descartada como núcleo principal porque la reserva de citas exige confirmación síncrona con consistencia fuerte, mientras que un modelo asíncrono con consistencia eventual complejiza el bloqueo inmediato de franjas horarias.

### 2.2.4. Compromisos técnicos (*Trade-offs*) y estrategias de mitigación
Como toda decisión arquitectónica, la solución adoptada implica compromisos técnicos conscientes:

| Compromiso técnico (*Trade-off*) | Impacto en el sistema | Estrategia de mitigación aplicada |
| :--- | :--- | :--- |
| **Punto único de fallo (*Single Point of Failure*)** | Si el servidor Backend se detiene, ninguno de los tres clientes puede consultar disponibilidad ni gestionar citas. | Configuración lista para despliegue gestionado (`render.yaml`), manejo controlado de errores de conexión en los clientes y persistencia recuperable mediante `database/schema.sql`. |
| **Dependencia de red y latencia HTTP** | Los tres entornos requieren conectividad hacia la API y asumen latencia de red frente a un aplicativo local aislado. | Payloads JSON ligeros, respuestas rápidas desde SQLite y revalidación de sesión ante expiración de token (`401`). |
| **Riesgo de concurrencia (*Double Booking*)** | Dos reservas simultáneas desde entornos distintos podrían superar una validación hecha únicamente en memoria. | Doble barrera: validación lógica en `AgendamientoService` + índice único parcial (`idx_citas_barbero_slot_activo`) y transacciones ACID en SQLite que retornan HTTP `409 Conflict`. |
| **Acoplamiento al contrato de la API** | Un cambio no coordinado en un campo JSON o en los encabezados de seguridad podría romper simultáneamente los clientes Web, Java y Kotlin. | Versionado explícito (`/api/v1/`), contrato documentado (`docs/api-contract.md`), migración idempotente de esquema (`db.py`) y control de cambios mediante Pull Requests revisados en `main`. |
| **Escalamiento acoplado del servidor** | El backend escala como una sola unidad de despliegue y no por servicio independiente. | Adecuado al volumen operativo de una barbería; la modularidad interna por servicios de dominio facilita una futura extracción a microservicios si el negocio escalara a múltiples sedes. |

---

## 2.4. Explicación Breve del Código — Backend, Base de Datos y TDD

### Arquitectura implementada en el Backend (`/backend` y `/database`)
El servidor central fue implementado en **Python 3.13** con **FastAPI** siguiendo estrictamente la separación en tres capas definida en el diseño arquitectónico:

```text
backend/
├── main.py                                  # Arranque FastAPI, CORS e inyección de dependencias (SOLID D)
├── presentacion/                            # Capa 1: Controladores REST (/api/v1), DTOs Pydantic y RBAC
│   ├── schemas.py
│   └── routes.py
├── dominio/                                 # Capa 2: Entidades, interfaces ABC, seguridad HMAC y servicios puros
│   ├── entidades.py
│   ├── interfaces.py
│   ├── seguridad.py
│   └── servicios.py
├── repositorio/                             # Capa 3: Conexión SQLite 3, migración de esquema y repositorios
│   ├── db.py
│   └── sqlite_repos.py
└── tests/                                   # Suite TDD e integración con PyTest (35 pruebas aprobadas)
    ├── test_agendamiento.py
    ├── test_citas_usuario_y_horario.py
    ├── test_editar_barbero.py
    ├── test_integracion_capas.py
    ├── test_rbac_citas.py
    └── test_seguridad_y_catalogo.py
```

* **Patrones y principios aplicados:**
  - **Patrón Repositorio e Inversión de Dependencias (SOLID D e I):** En [`backend/dominio/interfaces.py`](../backend/dominio/interfaces.py) se declaran las clases abstractas (`ABC`) que definen los contratos de persistencia; [`backend/main.py`](../backend/main.py) inyecta las implementaciones concretas de SQLite ([`backend/repositorio/sqlite_repos.py`](../backend/repositorio/sqlite_repos.py)) hacia los servicios de dominio.
  - **DTOs y validación en frontera:** [`backend/presentacion/schemas.py`](../backend/presentacion/schemas.py) utiliza modelos Pydantic para validar formatos, longitudes mínimas y tipos antes de invocar la lógica de negocio.
  - **Seguridad RBAC con tokens firmados (HMAC-SHA256):** [`backend/dominio/seguridad.py`](../backend/dominio/seguridad.py) cifra contraseñas con SHA-256 y emite/verifica tokens firmados. En [`backend/presentacion/routes.py`](../backend/presentacion/routes.py), la dependencia `requerir_usuario` protege las rutas de citas (`[AUTH]`, restringiendo a cada `CLIENTE` a ver y cancelar únicamente sus propias citas y devolviendo `404` ante citas ajenas para evitar filtración de información), mientras que `requerir_admin` protege el CRUD de barberos, servicios y el resumen diario (`401 Unauthorized` y `403 Forbidden`).
  - **Integridad de datos y evolución controlada de persistencia:** [`database/schema.sql`](../database/schema.sql) define las cuatro tablas (`usuarios`, `barberos`, `servicios`, `citas`), el índice `idx_citas_usuario` y el índice único parcial `idx_citas_barbero_slot_activo ON citas (barbero_id, fecha, hora) WHERE estado != 'CANCELADA'`. Adicionalmente, [`backend/repositorio/db.py`](../backend/repositorio/db.py) ejecuta `_migrar_esquema()` al arrancar para incorporar columnas nuevas sin pérdida de datos existentes, y [`backend/dominio/entidades.py`](../backend/dominio/entidades.py) normaliza las reglas horarias a `America/Bogota` (`UTC-5`).

### Fragmento representativo — Inversión de Dependencias y Regla de Dominio (`backend/dominio/servicios.py`)
```python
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
        _validar_fecha_no_pasada(fecha, self._hoy_fn)
        if hora not in HORAS_LABORALES:
            raise ReglaNegocioError("Hora fuera del horario laboral permitido.")
        if _hora_ya_paso(fecha, hora, self._hoy_fn(), self._ahora_fn()):
            raise ReglaNegocioError(f"La hora {hora} de hoy ya pasó; elige una hora posterior.")
        barbero = self._barbero_repo.obtener_por_id(barbero_id)
        if barbero is None or not barbero.activo:
            raise RecursoNoEncontradoError("El barbero seleccionado no existe o está inactivo.")
        if self._cita_repo.existe_cita_activa(barbero_id, fecha, hora):
            raise ConflictoHorarioError("El barbero ya tiene una cita activa en esa franja.")
        return self._cita_repo.crear(
            cliente_nombre.strip(), cliente_telefono.strip(),
            barbero_id, servicio_id, fecha, hora, usuario_id=usuario_id,
        )
```

### Evidencia de pruebas automatizadas TDD (`PyTest`)
Siguiendo el ciclo *Red–Green–Refactor*, la suite del backend comprende **35 pruebas automatizadas** que verifican de forma aislada (sin base de datos) las reglas críticas de agendamiento, bloqueo de horas pasadas del día en hora de Colombia, liberación de horarios al cancelar, transiciones de estado, registro de clientes, firma/expiración de tokens HMAC-SHA256, edición y administración de catálogo, control de acceso por rol sobre citas propias/ajenas y migración de esquema SQLite, además de pruebas integrales de las tres capas sobre base de datos temporal. Al ejecutar `pytest -v`, el 100% de la suite finaliza exitosamente (`35 passed`), complementando las 155 pruebas automatizadas en Kotlin (`shared/theme` y `web`) para un total de **190 pruebas en verde** en el repositorio.

---

## Referencias

**[1]** P. B. Kruchten, "The 4+1 View Model of Architecture," *IEEE Software*, vol. 12, no. 6, pp. 42–50, Nov. 1995, doi: 10.1109/52.469759.

**[2]** *Systems and software engineering — Architecture description*, ISO/IEC/IEEE Standard 42010:2011, Dec. 2011.
