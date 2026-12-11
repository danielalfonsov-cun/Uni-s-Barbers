package com.unisbarbers.desktop.api;

import java.util.Objects;

/**
 * Sesión autenticada e inmutable. El token se conserva solo en memoria para
 * autorizar solicitudes posteriores y nunca se incluye en su representación.
 */
public final class Session {
    private final String nombre;
    private final String email;
    private final long usuarioId;
    private final String rol;
    private final String token;

    Session(String nombre, String email, long usuarioId, String rol, String token) {
        this.nombre = Objects.requireNonNull(nombre, "nombre");
        this.email = Objects.requireNonNull(email, "email");
        this.usuarioId = usuarioId;
        this.rol = Objects.requireNonNull(rol, "rol");
        this.token = Objects.requireNonNull(token, "token");
    }

    public String nombre() {
        return nombre;
    }

    public String email() {
        return email;
    }

    public long usuarioId() {
        return usuarioId;
    }

    public String rol() {
        return rol;
    }

    public String token() {
        return token;
    }

    @Override
    public String toString() {
        return "Session{" +
                "usuarioId=" + usuarioId +
                ", nombre='" + nombre + '\'' +
                ", rol='" + rol + '\'' +
                '}';
    }
}
