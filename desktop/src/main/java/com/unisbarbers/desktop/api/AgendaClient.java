package com.unisbarbers.desktop.api;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Cliente HTTP de la agenda diaria de recepción. */
public final class AgendaClient {
    private static final Type LISTA_CITAS_TYPE = new TypeToken<List<CitaResponse>>() { }.getType();
    private static final Type LISTA_BARBEROS_TYPE =
            new TypeToken<List<BarberoResponse>>() { }.getType();
    private static final Type LISTA_SERVICIOS_TYPE =
            new TypeToken<List<ServicioResponse>>() { }.getType();

    private final URI apiBase;
    private final HttpClient httpClient;
    private final Gson gson;

    public AgendaClient(URI apiBase) {
        this.apiBase = ApiClientSupport.normalizeAndValidateBase(apiBase);
        this.httpClient = ApiClientSupport.newHttpClient();
        this.gson = ApiClientSupport.newGson();
    }

    public List<Barbero> listarBarberos() throws AgendaException, InterruptedException {
        HttpRequest request = publicRequest(apiBase.resolve("barberos"))
                .GET()
                .build();
        HttpResponse<String> response = send(request);
        requireStatus(response, 200, "consultar los barberos");

        final List<BarberoResponse> payload;
        try {
            payload = gson.fromJson(response.body(), LISTA_BARBEROS_TYPE);
        } catch (JsonParseException exception) {
            throw invalidResponse(exception);
        }
        if (payload == null) {
            throw invalidResponse(null);
        }

        List<Barbero> barberos = new ArrayList<>(payload.size());
        for (BarberoResponse item : payload) {
            Barbero barbero = toBarberoActivo(item);
            if (barbero != null) {
                barberos.add(barbero);
            }
        }
        return List.copyOf(barberos);
    }

    public List<Servicio> listarServicios() throws AgendaException, InterruptedException {
        HttpRequest request = publicRequest(apiBase.resolve("servicios"))
                .GET()
                .build();
        HttpResponse<String> response = send(request);
        requireStatus(response, 200, "consultar los servicios");

        final List<ServicioResponse> payload;
        try {
            payload = gson.fromJson(response.body(), LISTA_SERVICIOS_TYPE);
        } catch (JsonParseException exception) {
            throw invalidResponse(exception);
        }
        if (payload == null) {
            throw invalidResponse(null);
        }

        List<Servicio> servicios = new ArrayList<>(payload.size());
        for (ServicioResponse item : payload) {
            servicios.add(toServicio(item));
        }
        return List.copyOf(servicios);
    }

    public List<String> consultarDisponibilidad(long barberoId, LocalDate fecha)
            throws AgendaException, InterruptedException {
        if (barberoId <= 0) {
            throw new AgendaException(0, "Selecciona un barbero válido.");
        }
        validateDate(fecha);

        URI uri = URI.create(
                apiBase.resolve("disponibilidad").toASCIIString()
                        + "?barbero_id=" + barberoId
                        + "&fecha=" + fecha
        );
        HttpRequest request = publicRequest(uri).GET().build();
        HttpResponse<String> response = send(request);
        requireStatus(response, 200, "consultar la disponibilidad");

        final DisponibilidadResponse payload;
        try {
            payload = gson.fromJson(response.body(), DisponibilidadResponse.class);
        } catch (JsonParseException exception) {
            throw invalidResponse(exception);
        }
        if (payload == null
                || payload.barberoId == null
                || payload.barberoId != barberoId
                || isBlank(payload.fecha)
                || payload.horasDisponibles == null) {
            throw invalidResponse(null);
        }

        final LocalDate responseDate;
        try {
            responseDate = LocalDate.parse(payload.fecha);
        } catch (DateTimeParseException exception) {
            throw invalidResponse(exception);
        }
        if (!fecha.equals(responseDate)) {
            throw invalidResponse(null);
        }

        List<String> horas = new ArrayList<>(payload.horasDisponibles.size());
        for (String hora : payload.horasDisponibles) {
            if (!isValidTimeSlot(hora)) {
                throw invalidResponse(null);
            }
            horas.add(hora.trim());
        }
        return List.copyOf(horas);
    }

    public Cita crearCita(NuevaCita nuevaCita, Session session)
            throws AgendaException, InterruptedException {
        validateNuevaCita(nuevaCita);
        String token = requireAdminToken(session);
        String requestJson = gson.toJson(new CrearCitaRequest(nuevaCita));
        HttpRequest request = authorizedRequest(apiBase.resolve("citas"), token)
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(requestJson, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = send(request);
        requireStatus(response, 201, "registrar la cita presencial");

        final CitaResponse payload;
        try {
            payload = gson.fromJson(response.body(), CitaResponse.class);
        } catch (JsonParseException exception) {
            throw invalidResponse(exception);
        }
        Cita creada = toCita(payload);
        if (!creada.fecha().equals(nuevaCita.fecha())
                || !creada.hora().equals(nuevaCita.hora())
                || creada.estado() != EstadoCita.PENDIENTE) {
            throw invalidResponse(null);
        }
        return creada;
    }

    public List<Cita> listar(LocalDate fecha, Session session)
            throws AgendaException, InterruptedException {
        if (fecha == null) {
            throw new AgendaException(0, "Selecciona una fecha para consultar la agenda.");
        }

        String token = requireToken(session);
        URI uri = URI.create(apiBase.resolve("citas").toASCIIString() + "?fecha=" + fecha);
        HttpRequest request = authorizedRequest(uri, token)
                .GET()
                .build();

        HttpResponse<String> response = send(request);
        requireStatus(response, 200, "consultar la agenda");

        final List<CitaResponse> payload;
        try {
            payload = gson.fromJson(response.body(), LISTA_CITAS_TYPE);
        } catch (JsonParseException exception) {
            throw invalidResponse(exception);
        }
        if (payload == null) {
            throw invalidResponse(null);
        }

        List<Cita> citas = new ArrayList<>(payload.size());
        for (CitaResponse item : payload) {
            citas.add(toCita(item));
        }
        return List.copyOf(citas);
    }

    public Cita cambiarEstado(long citaId, EstadoCita destino, Session session)
            throws AgendaException, InterruptedException {
        if (citaId <= 0) {
            throw new AgendaException(0, "La cita seleccionada no es válida.");
        }
        if (destino == null) {
            throw new AgendaException(0, "Selecciona el nuevo estado de la cita.");
        }

        String token = requireToken(session);
        URI uri = apiBase.resolve("citas/" + citaId + "/estado");
        String requestJson = gson.toJson(new CambiarEstadoRequest(destino.name()));
        HttpRequest request = authorizedRequest(uri, token)
                .header("Content-Type", "application/json; charset=UTF-8")
                .method(
                        "PATCH",
                        HttpRequest.BodyPublishers.ofString(requestJson, StandardCharsets.UTF_8)
                )
                .build();

        HttpResponse<String> response = send(request);
        requireStatus(response, 200, "cambiar el estado de la cita");

        final CitaResponse payload;
        try {
            payload = gson.fromJson(response.body(), CitaResponse.class);
        } catch (JsonParseException exception) {
            throw invalidResponse(exception);
        }
        Cita actualizada = toCita(payload);
        if (actualizada.id() != citaId || actualizada.estado() != destino) {
            throw invalidResponse(null);
        }
        return actualizada;
    }

    private HttpRequest.Builder authorizedRequest(URI uri, String token) {
        return publicRequest(uri)
                .header("Authorization", "Bearer " + token);
    }

    private HttpRequest.Builder publicRequest(URI uri) {
        return HttpRequest.newBuilder(uri)
                .timeout(ApiClientSupport.REQUEST_TIMEOUT)
                .header("Accept", "application/json");
    }

    private HttpResponse<String> send(HttpRequest request)
            throws AgendaException, InterruptedException {
        try {
            return httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
        } catch (HttpTimeoutException exception) {
            throw new AgendaException(
                    0,
                    "La conexión con el servidor agotó el tiempo de espera.",
                    exception
            );
        } catch (IOException exception) {
            throw new AgendaException(
                    0,
                    "No fue posible conectarse con el servidor de Uni's Barbers.",
                    exception
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw exception;
        }
    }

    private static void requireStatus(
            HttpResponse<String> response,
            int expectedStatus,
            String operation
    ) throws AgendaException {
        int statusCode = response.statusCode();
        if (statusCode == expectedStatus) {
            return;
        }
        if (statusCode == 400) {
            throw new AgendaException(
                    statusCode,
                    "La solicitud no es válida o el cambio de estado no está permitido."
            );
        }
        if (statusCode == 401) {
            throw new AgendaException(
                    statusCode,
                    "La sesión no es válida o venció. Inicia sesión nuevamente."
            );
        }
        if (statusCode == 403) {
            throw new AgendaException(
                    statusCode,
                    "La sesión no tiene permisos para administrar la agenda."
            );
        }
        if (statusCode == 404) {
            throw new AgendaException(
                    statusCode,
                    "No se encontró el recurso necesario para " + operation + "."
            );
        }
        if (statusCode == 409) {
            throw new AgendaException(
                    statusCode,
                    "La cita cambió o existe un conflicto. Actualiza la agenda e inténtalo de nuevo."
            );
        }
        if (statusCode == 422) {
            throw new AgendaException(statusCode, "Los datos enviados a la agenda no son válidos.");
        }
        if (statusCode == 429) {
            throw new AgendaException(
                    statusCode,
                    "Hay demasiadas solicitudes. Espera un momento e inténtalo de nuevo."
            );
        }
        if (statusCode >= 500) {
            throw new AgendaException(
                    statusCode,
                    "El servicio de agenda no está disponible en este momento."
            );
        }
        throw new AgendaException(
                statusCode,
                "No fue posible " + operation + " (HTTP " + statusCode + ")."
        );
    }

    private static String requireToken(Session session) throws AgendaException {
        if (session == null || session.token() == null || session.token().isBlank()) {
            throw new AgendaException(0, "Debes iniciar sesión para consultar la agenda.");
        }
        String token = session.token();
        if (token.indexOf('\r') >= 0 || token.indexOf('\n') >= 0) {
            throw new AgendaException(0, "La sesión de autenticación no es válida.");
        }
        return token;
    }

    private static String requireAdminToken(Session session) throws AgendaException {
        String token = requireToken(session);
        if (session.rol() == null || !"ADMIN".equalsIgnoreCase(session.rol().trim())) {
            throw new AgendaException(0, "La sesión no tiene permisos de administrador.");
        }
        return token;
    }

    private static void validateNuevaCita(NuevaCita nuevaCita) throws AgendaException {
        if (nuevaCita == null) {
            throw new AgendaException(0, "Completa los datos de la cita presencial.");
        }
        if (isBlank(nuevaCita.clienteNombre()) || nuevaCita.clienteNombre().length() < 2) {
            throw new AgendaException(0, "Ingresa el nombre del cliente.");
        }
        if (isBlank(nuevaCita.clienteTelefono()) || nuevaCita.clienteTelefono().length() < 7) {
            throw new AgendaException(0, "Ingresa un teléfono válido para el cliente.");
        }
        if (nuevaCita.barberoId() <= 0 || nuevaCita.servicioId() <= 0) {
            throw new AgendaException(0, "Selecciona un barbero y un servicio válidos.");
        }
        validateDate(nuevaCita.fecha());
        if (!isValidTimeSlot(nuevaCita.hora())) {
            throw new AgendaException(0, "Selecciona una hora disponible válida.");
        }
    }

    private static void validateDate(LocalDate fecha) throws AgendaException {
        if (fecha == null) {
            throw new AgendaException(0, "Selecciona una fecha válida.");
        }
        if (fecha.isBefore(LocalDate.now())) {
            throw new AgendaException(0, "No se pueden registrar citas en una fecha pasada.");
        }
    }

    private static boolean isValidTimeSlot(String hora) {
        return hora != null && hora.trim().matches("(?:09|1[0-7]):00");
    }

    private static Barbero toBarberoActivo(BarberoResponse payload) throws AgendaException {
        if (payload == null
                || payload.id == null
                || payload.id <= 0
                || isBlank(payload.nombre)
                || isBlank(payload.especialidad)
                || payload.activo == null) {
            throw invalidResponse(null);
        }
        if (!payload.activo) {
            return null;
        }
        try {
            return new Barbero(payload.id, payload.nombre, payload.especialidad);
        } catch (IllegalArgumentException exception) {
            throw invalidResponse(exception);
        }
    }

    private static Servicio toServicio(ServicioResponse payload) throws AgendaException {
        if (payload == null
                || payload.id == null
                || payload.id <= 0
                || isBlank(payload.nombre)
                || payload.duracionMin == null
                || payload.precio == null) {
            throw invalidResponse(null);
        }
        try {
            return new Servicio(
                    payload.id,
                    payload.nombre,
                    payload.duracionMin,
                    payload.precio
            );
        } catch (IllegalArgumentException exception) {
            throw invalidResponse(exception);
        }
    }

    private static Cita toCita(CitaResponse payload) throws AgendaException {
        if (payload == null
                || payload.id == null
                || payload.id <= 0
                || isBlank(payload.fecha)
                || isBlank(payload.hora)
                || isBlank(payload.clienteNombre)
                || isBlank(payload.estado)) {
            throw invalidResponse(null);
        }

        final LocalDate fecha;
        final EstadoCita estado;
        try {
            fecha = LocalDate.parse(payload.fecha);
            estado = EstadoCita.valueOf(payload.estado.trim().toUpperCase(Locale.ROOT));
        } catch (DateTimeParseException | IllegalArgumentException exception) {
            throw invalidResponse(exception);
        }

        try {
            return new Cita(
                    payload.id,
                    fecha,
                    payload.hora.trim(),
                    payload.clienteNombre.trim(),
                    trimToNull(payload.barberoNombre),
                    trimToNull(payload.servicioNombre),
                    estado
            );
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw invalidResponse(exception);
        }
    }

    private static AgendaException invalidResponse(Throwable cause) {
        String message = "El servicio devolvió una respuesta de agenda no válida.";
        return cause == null
                ? new AgendaException(0, message)
                : new AgendaException(0, message, cause);
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static final class CambiarEstadoRequest {
        private final String estado;

        private CambiarEstadoRequest(String estado) {
            this.estado = estado;
        }
    }

    private static final class CrearCitaRequest {
        @SerializedName("cliente_nombre")
        private final String clienteNombre;
        @SerializedName("cliente_telefono")
        private final String clienteTelefono;
        @SerializedName("barbero_id")
        private final long barberoId;
        @SerializedName("servicio_id")
        private final long servicioId;
        private final String fecha;
        private final String hora;

        private CrearCitaRequest(NuevaCita nuevaCita) {
            this.clienteNombre = nuevaCita.clienteNombre();
            this.clienteTelefono = nuevaCita.clienteTelefono();
            this.barberoId = nuevaCita.barberoId();
            this.servicioId = nuevaCita.servicioId();
            this.fecha = nuevaCita.fecha().toString();
            this.hora = nuevaCita.hora();
        }
    }

    private static final class BarberoResponse {
        private Long id;
        private String nombre;
        private String especialidad;
        private Boolean activo;
    }

    private static final class ServicioResponse {
        private Long id;
        private String nombre;
        @SerializedName("duracion_min")
        private Integer duracionMin;
        private Integer precio;
    }

    private static final class DisponibilidadResponse {
        @SerializedName("barbero_id")
        private Long barberoId;
        private String fecha;
        @SerializedName("horas_disponibles")
        private List<String> horasDisponibles;
    }

    private static final class CitaResponse {
        private Long id;
        private String fecha;
        private String hora;
        @SerializedName("cliente_nombre")
        private String clienteNombre;
        @SerializedName("barbero_nombre")
        private String barberoNombre;
        @SerializedName("servicio_nombre")
        private String servicioNombre;
        private String estado;
    }
}
