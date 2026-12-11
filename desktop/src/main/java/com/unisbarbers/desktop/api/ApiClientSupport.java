package com.unisbarbers.desktop.api;

import com.google.gson.Gson;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;

/** Configuración común para los clientes HTTP del módulo Desktop. */
final class ApiClientSupport {
    static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(12);
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);

    private ApiClientSupport() {
    }

    static HttpClient newHttpClient() {
        return HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    static Gson newGson() {
        return new Gson();
    }

    static URI normalizeAndValidateBase(URI apiBase) {
        if (apiBase == null) {
            throw new IllegalArgumentException("La URL base de la API es obligatoria.");
        }

        URI normalized = apiBase.normalize();
        String scheme = normalized.getScheme();
        boolean validScheme = scheme != null
                && (scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"));
        int port = normalized.getPort();

        if (!normalized.isAbsolute()
                || normalized.isOpaque()
                || !validScheme
                || normalized.getHost() == null
                || normalized.getHost().isBlank()
                || normalized.getUserInfo() != null
                || normalized.getQuery() != null
                || normalized.getFragment() != null
                || (port != -1 && (port < 1 || port > 65_535))) {
            throw new IllegalArgumentException(
                    "La URL base de la API debe ser HTTP(S), absoluta y no incluir credenciales, consulta o fragmento."
            );
        }

        String path = normalized.getPath();
        if (path == null || !(path.endsWith("/api/v1") || path.endsWith("/api/v1/"))) {
            throw new IllegalArgumentException(
                    "La URL base de la API debe terminar en /api/v1/."
            );
        }

        if (path.endsWith("/")) {
            return normalized;
        }
        return URI.create(normalized.toASCIIString() + "/");
    }
}
