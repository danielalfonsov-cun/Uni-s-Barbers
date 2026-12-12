package com.unisbarbers.desktop.api;

/** Error consultando o actualizando la agenda. */
public final class AgendaException extends Exception {
    private final int statusCode;

    public AgendaException(int statusCode, String message) {
        super(message);
        this.statusCode = validateStatusCode(statusCode);
    }

    public AgendaException(int statusCode, String message, Throwable cause) {
        super(message, cause);
        this.statusCode = validateStatusCode(statusCode);
    }

    public int statusCode() {
        return statusCode;
    }

    private static int validateStatusCode(int statusCode) {
        if (statusCode < 0) {
            throw new IllegalArgumentException("El código de estado no puede ser negativo.");
        }
        return statusCode;
    }
}
