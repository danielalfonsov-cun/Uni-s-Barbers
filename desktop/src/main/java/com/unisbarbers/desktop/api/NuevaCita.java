package com.unisbarbers.desktop.api;

import java.time.LocalDate;

/** Datos solicitados por el backend para registrar una cita presencial. */
public record NuevaCita(
        String clienteNombre,
        String clienteTelefono,
        long barberoId,
        long servicioId,
        LocalDate fecha,
        String hora
) {
    public NuevaCita {
        if (clienteNombre != null) {
            clienteNombre = clienteNombre.trim();
        }
        if (clienteTelefono != null) {
            clienteTelefono = clienteTelefono.trim();
        }
        if (hora != null) {
            hora = hora.trim();
        }
    }

    @Override
    public String toString() {
        return "NuevaCita{" +
                "barberoId=" + barberoId +
                ", servicioId=" + servicioId +
                ", fecha=" + fecha +
                ", hora='" + hora + '\'' +
                '}';
    }
}
