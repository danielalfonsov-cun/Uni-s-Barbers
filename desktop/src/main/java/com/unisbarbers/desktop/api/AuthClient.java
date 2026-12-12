package com.unisbarbers.desktop.api;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

/**
 * Cliente HTTP del inicio de sesión administrativo de Uni's Barbers.
 */
public final class AuthClient {
    private final URI loginUri;
    private final HttpClient httpClient;
    private final Gson gson;

    public AuthClient(URI apiBase) {
        URI normalizedBase = ApiClientSupport.normalizeAndValidateBase(apiBase);
        this.loginUri = normalizedBase.resolve("auth/login");
        this.httpClient = ApiClientSupport.newHttpClient();
        this.gson = ApiClientSupport.newGson();
    }

    public Session login(String email, char[] password)
            throws LoginException, IOException, InterruptedException {
        String normalizedEmail = validateCredentials(email, password);
        String requestJson = createRequestJson(normalizedEmail, password);

        HttpRequest request = HttpRequest.newBuilder(loginUri)
                .timeout(ApiClientSupport.REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(requestJson, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
        } catch (HttpTimeoutException exception) {
            throw new IOException(
                    "La conexión con el servidor agotó el tiempo de espera.",
                    exception
            );
        } catch (IOException exception) {
            throw new IOException(
                    "No fue posible conectarse con el servidor de Uni's Barbers.",
                    exception
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw exception;
        }

        return handleResponse(response);
    }

    private Session handleResponse(HttpResponse<String> response) throws LoginException {
        int statusCode = response.statusCode();

        if (statusCode == 200) {
            return parseAdminSession(response.body());
        }
        if (statusCode == 401) {
            throw new LoginException("Correo o contraseña incorrectos.");
        }
        if (statusCode == 403) {
            throw new LoginException("Esta cuenta no tiene permisos de administrador.");
        }
        if (statusCode == 400 || statusCode == 422) {
            throw new LoginException("Revisa el correo y la contraseña e inténtalo de nuevo.");
        }
        if (statusCode == 429) {
            throw new LoginException("Demasiados intentos. Espera un momento e inténtalo de nuevo.");
        }
        if (statusCode >= 500) {
            throw new LoginException("El servicio de autenticación no está disponible en este momento.");
        }

        throw new LoginException(
                "El servicio de autenticación respondió de forma inesperada (HTTP "
                        + statusCode + ")."
        );
    }

    private Session parseAdminSession(String responseBody) throws LoginException {
        final LoginResponse payload;
        try {
            payload = gson.fromJson(responseBody, LoginResponse.class);
        } catch (JsonParseException exception) {
            throw invalidResponse(exception);
        }

        if (payload == null || payload.rol == null) {
            throw invalidResponse(null);
        }

        String normalizedRole = payload.rol.trim().toUpperCase(Locale.ROOT);
        if (!"ADMIN".equals(normalizedRole)) {
            throw new LoginException("Esta cuenta no tiene permisos de administrador.");
        }

        if (payload.usuarioId == null || payload.usuarioId <= 0
                || isBlank(payload.nombre)
                || isBlank(payload.email)
                || isBlank(payload.token)) {
            throw invalidResponse(null);
        }

        return new Session(
                payload.nombre.trim(),
                payload.email.trim(),
                payload.usuarioId,
                normalizedRole,
                payload.token
        );
    }

    private String createRequestJson(String email, char[] password) {
        char[] passwordCopy = password.clone();
        try {
            return gson.toJson(new LoginRequest(email, new String(passwordCopy)));
        } finally {
            Arrays.fill(passwordCopy, '\0');
        }
    }

    private static String validateCredentials(String email, char[] password) throws LoginException {
        if (email == null || email.isBlank()) {
            throw new LoginException("Ingresa el correo electrónico.");
        }
        if (password == null || password.length == 0) {
            throw new LoginException("Ingresa la contraseña.");
        }
        return email.trim();
    }

    private static LoginException invalidResponse(Throwable cause) {
        String message = "El servicio devolvió una respuesta de autenticación no válida.";
        return cause == null ? new LoginException(message) : new LoginException(message, cause);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static final class LoginRequest {
        private final String email;
        private final String password;

        private LoginRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }

    private static final class LoginResponse {
        @SerializedName("usuario_id")
        private Long usuarioId;
        private String nombre;
        private String email;
        private String rol;
        private String token;
    }
}
