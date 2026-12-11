package com.unisbarbers.web.citas

/**
 * Reglas de estado de una cita, iguales a TRANSICIONES_ESTADO del backend
 * (backend/dominio/entidades.py). El backend las vuelve a validar.
 */
object ReglasCita {
    val ESTADOS = listOf("PENDIENTE", "CONFIRMADA", "ATENDIDA", "CANCELADA")

    private val TRANSICIONES = mapOf(
        "PENDIENTE" to listOf("CONFIRMADA", "CANCELADA"),
        "CONFIRMADA" to listOf("ATENDIDA", "CANCELADA"),
    )

    fun esActiva(estado: String) = estado in TRANSICIONES

    fun accionesAdmin(estado: String): List<String> = TRANSICIONES[estado] ?: emptyList()

    /** El cliente solo puede cancelar sus citas activas (el backend lo exige así). */
    fun clientePuedeCancelar(estado: String) = esActiva(estado)

    /** Texto del botón para pasar a cada estado. */
    fun verbo(estado: String) = when (estado) {
        "CONFIRMADA" -> "Confirmar"
        "ATENDIDA" -> "Marcar atendida"
        "CANCELADA" -> "Cancelar"
        else -> estado
    }
}
