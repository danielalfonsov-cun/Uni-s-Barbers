package com.cun.barberiamobile

data class Barbero(
    val id: Int,
    val nombre: String,
    val especialidad: String,
    val activo: Boolean
)

data class Servicio(
    val id: Int,
    val nombre: String,
    val duracion_min: Int,
    val precio: Double
)

data class DisponibilidadResponse(
    val barbero_id: Int,
    val fecha: String,
    val horas_disponibles: List<String>
)

data class CitaRequest(
    val cliente_nombre: String,
    val cliente_telefono: String,
    val barbero_id: Int,
    val servicio_id: Int,
    val fecha: String,
    val hora: String
)

data class Cita(
    val id: Int,
    val cliente_nombre: String,
    val cliente_telefono: String,
    val barbero_id: Int,
    val barbero_nombre: String,
    val servicio_id: Int,
    val servicio_nombre: String,
    val servicio_precio: Double,
    val fecha: String,
    val hora: String,
    val estado: String
)

data class EstadoCitaRequest(
    val estado: String
)
