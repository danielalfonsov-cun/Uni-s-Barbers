package com.unisbarbers.desktop.api;

/** Barbero activo disponible para selección en la agenda. */
public record Barbero(long id, String nombre, String especialidad) {
    public Barbero {
        if (id <= 0) {
            throw new IllegalArgumentException("El identificador del barbero debe ser positivo.");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del barbero es obligatorio.");
        }
        if (especialidad == null || especialidad.isBlank()) {
            throw new IllegalArgumentException("La especialidad del barbero es obligatoria.");
        }
        nombre = nombre.trim();
        especialidad = especialidad.trim();
    }

    @Override
    public String toString() {
        return nombre + " — " + especialidad;
    }
}
