package com.unisbarbers.desktop.api;

/**
 * Error de autenticación con un mensaje seguro y apto para mostrar en la UI.
 */
public final class LoginException extends Exception {

    public LoginException(String message) {
        super(message);
    }

    public LoginException(String message, Throwable cause) {
        super(message, cause);
    }
}
