# 2.3 Estructura y relación entre los módulos

Uni’s Barbers organiza la programación de citas alrededor de un backend común. Web, Desktop y Android tienen interfaces y ciclos de compilación propios, y acceden a la misma agenda mediante la API REST `/api/v1`. El backend concentra la autorización, la disponibilidad y los cambios de estado. Las vistas del modelo 4+1 describen esa organización desde el dominio, el código, la ejecución, el despliegue y los escenarios de uso [1], [2].

El diseño combina la comunicación cliente-servidor con una organización en tres capas dentro del backend [3], [4]. La descripción incluye el cliente Android integrado en [la revisión 6923441](https://github.com/danielalfonsov-cun/Uni-s-Barbers/pull/5).

## 2.3.1 Vista lógica del dominio

La Fig. 1 muestra las entidades que organizan la agenda. Cada `Cita` tiene un `Barbero` y un `Servicio`. Cada barbero y cada servicio pueden estar asociados a cero o más citas. La cita también registra fecha, hora y estado, y conserva el nombre y el teléfono de la persona que recibe el servicio. [Entidades del dominio](../backend/dominio/entidades.py) · [Esquema SQLite](../database/schema.sql)

![Diagrama de clases con Usuario, Cita, Barbero, Servicio, roles, estados y multiplicidades](diagramas/01_vista_logica_clases.svg)

*Fig. 1. Clases del dominio y cardinalidades de la agenda.*

La relación entre `Cita` y `Usuario` es `0..1` en el extremo del usuario y `0..*` en el de la cita. En un registro nuevo, `usuario_id` proviene de la cuenta autenticada. En una cita presencial designa a la cuenta `ADMIN` que registra la reserva, por lo que puede corresponder a una persona distinta de quien recibe el servicio. La asociación admite un valor nulo para conservar citas anteriores a la migración. Los roles de cuenta son `ADMIN` y `CLIENTE`. `Barbero` representa el recurso al que se asignan las citas [4]. [Migración de la base](../backend/repositorio/db.py)

Una cita inicia como `PENDIENTE`. Puede pasar a `CONFIRMADA` o `CANCELADA`. Una vez confirmada, puede pasar a `ATENDIDA` o `CANCELADA`, estados terminales. El dominio valida esas transiciones, y la persistencia impone como máximo una cita no cancelada por combinación de barbero, fecha y hora. La regla de disponibilidad se aplica a la franja de inicio que utiliza la agenda. [Reglas de agendamiento](../backend/dominio/servicios.py) · [Índice de franjas en SQLite](../database/schema.sql)

## 2.3.2 Vista de desarrollo y dependencias

La Fig. 2 separa los clientes, el contrato REST, el tema visual y los paquetes del servidor. REST sobre HTTP y JSON permite que los clientes consuman la misma interfaz con tecnologías distintas y con compilaciones independientes [3], [4].

![Diagrama de componentes con Web, Desktop, Android, interfaz REST y tres capas del backend](diagramas/02_vista_desarrollo_componentes.svg)

*Fig. 2. Componentes cliente, interfaz REST y organización del backend.*

El módulo **Web**, en `web/`, compila Kotlin/JS para el navegador. Sus pantallas Compose HTML y controladores consumen la API mediante clientes REST. El módulo `shared/theme` se incorpora a la compilación Web para generar variables CSS. **Desktop**, en `desktop/`, usa Java 17 y Swing. `LoginFrame`, `AgendaPanel` y `CitaPresencialDialog` delegan la comunicación a `AuthClient` y `AgendaClient`, que usan `HttpClient` y Gson. La sesión administrativa permanece en memoria durante el uso de Desktop. Maven empaqueta el cliente en `barberia-desktop.jar` con sus dependencias, y Swing conserva los colores definidos localmente. [Estructura Web](../web/README.md#estructura-capas-g5) · [Dependencia del tema en Gradle](../web/build.gradle.kts) · [Módulo Desktop](../desktop/README.md) · [Configuración Maven](../desktop/pom.xml)

El módulo **Móvil** implementa en Kotlin las vistas Catálogo, Agendar y Mis citas. `MainActivity` aplica los colores de `TemaBarberia` desde las fuentes comunes de `shared/theme`. `BarberiaApiService` define las operaciones REST con Retrofit y Gson. El cliente obtiene automáticamente un token de la cuenta de demostración y lo envía como credencial Bearer para crear, consultar y cancelar citas. [Interfaz Android](https://github.com/danielalfonsov-cun/Uni-s-Barbers/blob/6923441e01e258d077fc0096dc9a6caa5465b796/mobile/app/src/main/java/com/cun/barberiamobile/MainActivity.kt) · [Cliente REST](https://github.com/danielalfonsov-cun/Uni-s-Barbers/blob/6923441e01e258d077fc0096dc9a6caa5465b796/mobile/app/src/main/java/com/cun/barberiamobile/BarberiaApiService.kt)

El backend distribuye sus responsabilidades entre tres paquetes.

- `presentacion/` expone las rutas FastAPI, valida los esquemas de entrada mediante Pydantic y traduce respuestas y errores al contrato HTTP. Las rutas protegidas verifican el token y, según la operación, aplican los permisos correspondientes.
- `dominio/` define las entidades, los servicios de autenticación, catálogo, disponibilidad y agendamiento, y las interfaces de repositorio. La lógica de citas opera con esas interfaces.
- `repositorio/` implementa las interfaces del dominio con adaptadores SQLite. Encapsula las consultas, la conversión de filas y la persistencia de las entidades.

`backend/main.py` conecta las capas en el arranque. Crea los adaptadores, los inyecta en los servicios y registra el router. En el código, los adaptadores dependen de las interfaces declaradas por el dominio. Durante una petición, la presentación invoca un servicio y este llama al adaptador inyectado a través de la interfaz. Así, la dirección de la llamada en ejecución y la dirección de la dependencia de código describen relaciones distintas del mismo sistema. [Composición del backend](../backend/main.py) · [Rutas HTTP](../backend/presentacion/routes.py) · [Interfaces de repositorio](../backend/dominio/interfaces.py) · [Adaptadores SQLite](../backend/repositorio/sqlite_repos.py)

## 2.3.3 Vista de procesos y registro presencial

La Fig. 3 sigue una cita presencial desde la agenda Swing. El escenario muestra cómo una vista de recepción coordina peticiones con el servidor y reacciona cuando la disponibilidad cambia entre la consulta y el registro [4].

![Secuencia del registro presencial desde Swing con las alternativas HTTP 201 y 409](diagramas/03_vista_procesos_secuencia.svg)

*Fig. 3. Secuencia del registro presencial y recuperación ante una franja ocupada.*

1. Al abrir **Nueva cita presencial**, Desktop carga `GET /barberos` y `GET /servicios`. Con el barbero y la fecha seleccionados, llama a `GET /disponibilidad` con `barbero_id` y `fecha`. El servidor devuelve las horas que siguen libres. Para el día actual, también excluye las franjas ya transcurridas en horario de Colombia.
2. Al registrar, `AgendaClient` envía `POST /citas` con los datos del cliente, los identificadores de barbero y servicio, la fecha y la hora, y el encabezado `Authorization: Bearer`. Una vez validada la sesión, el identificador de la cuenta se extrae del campo `sub` del token firmado. El dominio comprueba los recursos y vuelve a validar la franja antes de insertar la cita.
3. Ante `201 Created`, Desktop consulta `GET /citas?fecha=…`, refresca la tabla y selecciona la nueva cita `PENDIENTE`. Ante `409 Conflict`, el formulario vuelve a pedir disponibilidad y conserva los datos del cliente para que recepción seleccione otra hora. El índice único parcial protege la misma regla cuando dos solicitudes intentan reservar una franja a la vez.

El formulario y la agenda realizan las llamadas HTTP en segundo plano mediante `SwingWorker`. Los clientes muestran la disponibilidad consultada y el servidor decide el resultado al guardar. Una cita registrada desde Web o Android queda visible en Desktop en cuanto se vuelve a consultar la misma fecha en la misma instancia de la API. [Formulario Swing](../desktop/src/main/java/com/unisbarbers/desktop/ui/CitaPresencialDialog.java) · [Recarga de la agenda](../desktop/src/main/java/com/unisbarbers/desktop/ui/AgendaPanel.java) · [Contrato de disponibilidad y citas](api-contract.md#5-disponibilidad-y-citas)

## 2.3.4 Vista física y comunicación

La Fig. 4 representa la topología local. El navegador ejecuta el JavaScript generado por Kotlin/JS y, en desarrollo, carga el sitio por el puerto `8080`. Desktop ejecuta `barberia-desktop.jar` en una JVM 17 o superior. El emulador Android ejecuta `barberia-mobile.apk`. Las peticiones REST de los tres clientes llegan a FastAPI, ejecutado con Uvicorn en el host del backend y accesible por el puerto `8000` en la configuración local. [Ejecución de Web](../web/README.md#levantar-la-web-desde-la-raíz-del-repositorio) · [Ejecución de Desktop](../desktop/README.md#ejecutar-desktop) · [Encabezado del contrato API](api-contract.md)

![Despliegue local de Web, Desktop y el emulador Android hacia FastAPI con SQLite](diagramas/04_vista_fisica_despliegue.svg)

*Fig. 4. Entornos de ejecución, artefactos y conexiones de la topología local.*

`barberia.db` es un archivo SQLite en el host de la API. El proceso Python lo abre mediante `sqlite3` y usa `backend/barberia.db` como ubicación predeterminada, configurable con `DB_PATH`. Web y Desktop usan `127.0.0.1` cuando la API se ejecuta en el mismo PC. El emulador Android accede a ese equipo mediante `http://10.0.2.2:8000/api/v1/`, valor que Gradle incorpora a `BuildConfig.API_BASE_URL`. [Configuración de persistencia](../backend/repositorio/db.py) · [Configuración del cliente Desktop](../desktop/src/main/java/com/unisbarbers/desktop/DesktopApp.java) · [Configuración de Android](https://github.com/danielalfonsov-cun/Uni-s-Barbers/blob/6923441e01e258d077fc0096dc9a6caa5465b796/mobile/app/build.gradle.kts)

## 2.3.5 Escenarios de uso y correspondencia entre vistas

La Fig. 5 muestra los objetivos de `CLIENTE` y `ADMIN`. El cliente puede registrarse desde Web. Tanto en Web como en Android puede consultar el catálogo, reservar, ver sus citas y cancelar las que lo permitan. Recepción accede a la agenda de la fecha y puede confirmar, atender o cancelar citas. El registro presencial está implementado en Desktop, y la gestión de catálogos se realiza desde Web con rol `ADMIN` [4]. [Funciones Web por rol](../web/README.md#qué-hace-cada-rol) · [Funciones de recepción en Desktop](../desktop/README.md#ejecutar-desktop)

![Casos de uso del cliente Web y de recepción con verificación compartida de disponibilidad](diagramas/05_escenarios_casos_uso.svg)

*Fig. 5. Actores, casos de uso y verificación de disponibilidad.*

El caso **Registrar cita presencial** vincula las cinco perspectivas. Recepción inicia el caso de uso de la Fig. 5, Desktop se comunica con el backend según las dependencias de la Fig. 2, y la Fig. 3 describe el orden de las peticiones y sus resultados. La operación crea una `Cita` con las relaciones de la Fig. 1, que se persiste en el host de la API descrito en la Fig. 4. La misma agenda puede consultarse desde Web porque ambos clientes usan el contrato y la instancia de datos comunes.

## Referencias

**[1]** P. B. Kruchten, “The 4+1 View Model of Architecture,” *IEEE Software*, vol. 12, no. 6, pp. 42–50, nov. 1995, doi: 10.1109/52.469759. [IEEE Xplore](https://ieeexplore.ieee.org/document/469759/)

**[2]** Equipo Uni’s Barbers, “ADR-002. Modelo Arquitectónico 4+1 Vistas de Philippe Kruchten,” 9 dic. 2026. [Registro de decisión](adrs/ADR-002-modelo-4-mas-1-vistas-kruchten.md)

**[3]** Equipo Uni’s Barbers, “ADR-001. Modelo Híbrido Cliente-Servidor y Arquitectura en Capas,” 9 dic. 2026. [Registro de decisión](adrs/ADR-001-estilo-hibrido-cliente-servidor-capas.md)

**[4]** Equipo Uni’s Barbers, “Contrato de API REST v1,” revisión de `Santiago` `8a84214`. [Contrato de integración](api-contract.md)
