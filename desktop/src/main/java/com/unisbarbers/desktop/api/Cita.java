package com.unisbarbers.desktop.api;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Cita inmutable para la agenda. Los nombres de barbero y servicio pueden ser
 * {@code null} cuando el backend no los incluya en la respuesta.
 */
public record Cita(
        long id,
        LocalDate fecha,
        String hora,
        String clienteNombre,
        String barberoNombre,
        String servicioNombre,
        EstadoCita estado
) {
    public Cita {
        if (id <= 0) {
            throw new IllegalArgumentException("El identificador de la cita debe ser positivo.");
        }
        Objects.requireNonNull(fecha, "fecha");
        Objects.requireNonNull(hora, "hora");
        Objects.requireNonNull(clienteNombre, "clienteNombre");
        Objects.requireNonNull(estado, "estado");
    }
}
