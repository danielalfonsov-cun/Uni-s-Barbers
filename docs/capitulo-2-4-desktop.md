## 2.4 Implementación del módulo de escritorio

El personal de recepción utiliza una aplicación Java 17 con interfaz Swing, distribuida como `barberia-desktop.jar` mediante Maven. Tras autenticar al administrador (Fig. 6), la aplicación consulta la agenda por fecha y permite registrar, confirmar, atender o cancelar citas. La Web y el escritorio comparten la misma API REST. Cada cliente obtiene los cambios al consultar de nuevo la agenda.

![Acceso de recepción con el correo de la cuenta de demostración y la contraseña en blanco](capturas/desktop/01-acceso.png)

*Fig. 6. Inicio de sesión de recepción en la aplicación de escritorio.*

Para registrar una cita presencial, el formulario consulta los horarios disponibles del barbero en la fecha elegida (Fig. 7). Si otra persona reserva la misma franja antes de completar el registro, la API responde con HTTP 409 y el formulario actualiza los horarios conservando los datos del cliente.

![Registro de un corte clásico con Carlos Mendoza para el 15 de enero de 2027 a las 09:00](capturas/desktop/02-registro.png)

*Fig. 7. Selección de servicio, barbero y hora disponible para una cita presencial.*

Al confirmar una cita, `AgendaPanel` ejecuta la solicitud en segundo plano mediante `SwingWorker`. El siguiente fragmento de `AgendaClient.cambiarEstado` identifica la reserva y convierte el estado elegido a JSON. El cliente envía la solicitud mediante `PATCH` con el token de sesión y actualiza la fila con la respuesta del servidor.

```java
String token = requireToken(session);
URI uri = apiBase.resolve("citas/" + citaId + "/estado");
String requestJson = gson.toJson(new CambiarEstadoRequest(destino.name()));
```

En la prueba con una base SQLite temporal, recepción registró una cita para el 15 de enero de 2027 a las 09:00. La API respondió con HTTP 201 y la reserva apareció como `PENDIENTE`. Al pulsar **Confirmar**, la API respondió con HTTP 200 y la agenda mostró `CONFIRMADA` (Fig. 8).

![Agenda diaria con la reserva de Camila Demo en estado CONFIRMADA](capturas/desktop/03-agenda.png)

*Fig. 8. Estado de la cita presencial después de la confirmación. Datos de prueba.*

En una prueba de integración adicional, un cliente reservó desde la Web y recepción confirmó la cita desde Swing. Al volver a abrir **Mis citas**, la Web recuperó la reserva con el mismo identificador y mostró **Confirmada**. [Código del módulo](https://github.com/danielalfonsov-cun/Uni-s-Barbers/tree/f3b3f658c00155e25ca58b51a009f7cbf6db8bd5/desktop) · [Procedimiento y resultado de la prueba](../desktop/README.md#comprobar-la-agenda-compartida)
