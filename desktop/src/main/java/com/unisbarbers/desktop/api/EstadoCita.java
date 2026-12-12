package com.unisbarbers.desktop.api;

/** Estados y transiciones permitidas por el contrato de citas. */
public enum EstadoCita {
    PENDIENTE,
    CONFIRMADA,
    ATENDIDA,
    CANCELADA;

    public boolean permite(EstadoCita destino) {
        if (destino == null) {
            return false;
        }
        return switch (this) {
            case PENDIENTE -> destino == CONFIRMADA || destino == CANCELADA;
            case CONFIRMADA -> destino == ATENDIDA || destino == CANCELADA;
            case ATENDIDA, CANCELADA -> false;
        };
    }
}
