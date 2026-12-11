package com.unisbarbers.desktop.api;

/** Servicio disponible para selección en la agenda. */
public record Servicio(long id, String nombre, int duracionMin, int precio) {
    public Servicio {
        if (id <= 0) {
            throw new IllegalArgumentException("El identificador del servicio debe ser positivo.");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del servicio es obligatorio.");
        }
        if (duracionMin <= 0 || precio <= 0) {
            throw new IllegalArgumentException("La duración y el precio deben ser positivos.");
        }
        nombre = nombre.trim();
    }

    @Override
    public String toString() {
        return nombre + " (" + duracionMin + " min) — $" + precio;
    }
}
