# Entorno Escritorio — Jonathan (Integrante 3 · Java 17+ Swing -> `.jar`)

- **Rama Git:** `Jonathan` → Pull Request a `main` (revisa y fusiona Daniel)
- **Contrato API:** Ver [`../docs/api-contract.md`](../docs/api-contract.md)
- **Stack:** Java 17+, Java Swing, `java.net.http.HttpClient`, Gson, Maven (`maven-shade-plugin` para Fat JAR).
- **Pantallas MVP (2 vistas):**
  1. Login Admin (`POST /api/v1/auth/login` con `admin@barberia.com` / `admin123`).
  2. Agenda diaria de recepción (`GET /api/v1/citas`, botones Confirmar/Atender/Cancelar con `PATCH /api/v1/citas/{id}/estado` y modal de cita presencial con `POST /api/v1/citas`).
- **Entrega:** [JAR ejecutable de recepción](../releases/barberia-desktop.jar), con sus dependencias incluidas.

## Ejecutar Desktop

Inicia el backend de Santiago incluido en esta rama siguiendo el [README del proyecto](../README.md). Desde la raíz, ejecuta la entrega con Java 17 o superior.

```powershell
java -jar releases/barberia-desktop.jar
```

Para recompilar desde `desktop/` usa JDK 17 y Maven.

```powershell
mvn clean package
java -jar target/barberia-desktop.jar
```

Para usar otra instancia de la API, indica su URL base antes de `-jar`:

```powershell
java "-Dbarberia.apiBase=http://127.0.0.1:8000/api/v1" -jar target/barberia-desktop.jar
```

Al iniciar sesión como `ADMIN`, se abre la agenda de la fecha actual en Colombia.
Para consultar otro día, ingresa la fecha en formato `AAAA-MM-DD` y pulsa
**Consultar**. Selecciona una cita para ver las acciones disponibles:

| Estado actual | Acciones |
|---|---|
| Pendiente | Confirmar, cancelar |
| Confirmada | Atender, cancelar |
| Atendida o cancelada | Consulta |

La agenda refleja el estado devuelto por la API. **Consultar** también actualiza
los cambios realizados en otros clientes.

Con la API de la rama `Santiago`, pulsa **Nueva cita presencial** desde la agenda.
El formulario toma la fecha indicada en la agenda como punto de partida. Ingresa el nombre
y teléfono del cliente, elige barbero, servicio y una de las franjas devueltas
por la API. Si cambias la fecha, pulsa **Consultar horarios** para cargar sus
franjas. Al registrar, la agenda muestra la nueva cita como `PENDIENTE`. Si otra
persona ocupa la franja mientras tienes abierto el formulario, se recargan los
horarios sin borrar los datos del cliente.

## Comprobar la agenda compartida

1. Inicia una sola instancia de la API en `http://127.0.0.1:8000/api/v1`. Abre el JAR y levanta la [Web de Santiago](../web/README.md#levantar-la-web-desde-la-raíz-del-repositorio) en el mismo equipo.
2. En Web, entra con la cuenta demo `CLIENTE`. En **Agendar cita**, elige servicio, barbero, fecha futura y hora disponible. Confirma la reserva y anota la fecha, la hora y el nombre ingresado.
3. En Swing, entra con la cuenta demo `ADMIN`. Escribe esa fecha, pulsa **Consultar** y localiza la reserva por hora, nombre y barbero. Debe figurar como `PENDIENTE`.
4. Selecciona la fila y pulsa **Confirmar**. En Web, abre de nuevo **Mis citas** con el mismo cliente. La misma reserva debe aparecer como `CONFIRMADA`.

Recepción ve todas las citas de la fecha. **Mis citas** muestra las asociadas al usuario autenticado. Para ver desde Web una cita presencial creada por recepción, usa **Agenda del día** con la cuenta administradora.

**Resultado verificado en la rama `Jonathan`.** La Web se compiló con Gradle 9.9.4 y Java 17 mediante la tarea `:web:jsBrowserDevelopmentWebpack`. Chrome y el JAR de `releases/` usaron la API de Santiago (`8a84214`) con una base SQLite temporal.

| Interfaz y rol | Resultado observado |
|---|---|
| Web · cliente | **Agendar cita** creó la reserva 1 para Corte Clásico con Carlos Mendoza el 1 de enero de 2027 a las 09:00. La API respondió `201` con estado `PENDIENTE`. |
| Swing · administración | **Consultar** mostró la reserva de esa fecha y hora. Al pulsar **Confirmar**, la fila pasó a `CONFIRMADA`. |
| Web · mismo cliente | Al abrir **Mis citas**, la API devolvió la reserva 1 con estado `CONFIRMADA`. La tarjeta mostró **Confirmada** junto al mismo servicio, barbero, fecha y hora. |
