package com.unisbarbers.desktop.ui;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

final class FechasAgenda {
    private static final ZoneId COLOMBIA = ZoneId.of("America/Bogota");

    private FechasAgenda() {
    }

    static LocalDate hoy() {
        return LocalDate.now(COLOMBIA);
    }

    static LocalDate leer(String texto) {
        String fecha = texto.strip();
        LocalDate resultado = LocalDate.parse(fecha);
        if (fecha.length() != 10 || resultado.getYear() <= 0) {
            throw new DateTimeParseException("Usa el formato AAAA-MM-DD.", fecha, 0);
        }
        return resultado;
    }
}
