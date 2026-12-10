package com.unisbarbers.web.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Objetos del contrato REST (docs/api-contract.md). Los nombres JSON van en snake_case.

/** Usuario autenticado y su token Bearer (respuesta de /auth/login y /auth/register). */
@Serializable
data class Sesion(
    @SerialName("usuario_id") val usuarioId: Int,
    val nombre: String,
    val email: String,
    val rol: String,
    val token: String,
) {
    val esAdmin: Boolean get() = rol == "ADMIN"
}

@Serializable
data class Barbero(
    val id: Int,
    val nombre: String,
    val especialidad: String,
    val activo: Boolean = true,
)

@Serializable
data class Servicio(
    val id: Int,
    val nombre: String,
    @SerialName("duracion_min") val duracionMin: Int,
    val precio: Int,
)

@Serializable
data class Cita(
    val id: Int,
    @SerialName("cliente_nombre") val clienteNombre: String,
    @SerialName("cliente_telefono") val clienteTelefono: String,
    @SerialName("barbero_id") val barberoId: Int,
    @SerialName("barbero_nombre") val barberoNombre: String,
    @SerialName("servicio_id") val servicioId: Int,
    @SerialName("servicio_nombre") val servicioNombre: String,
    @SerialName("servicio_precio") val servicioPrecio: Int,
    val fecha: String,
    val hora: String,
    val estado: String,
    @SerialName("usuario_id") val usuarioId: Int? = null,
)

@Serializable
data class NuevaCita(
    @SerialName("cliente_nombre") val clienteNombre: String,
    @SerialName("cliente_telefono") val clienteTelefono: String,
    @SerialName("barbero_id") val barberoId: Int,
    @SerialName("servicio_id") val servicioId: Int,
    val fecha: String,
    val hora: String,
)

@Serializable
data class DatosBarbero(val nombre: String, val especialidad: String)

@Serializable
data class DatosServicio(
    val nombre: String,
    @SerialName("duracion_min") val duracionMin: Int,
    val precio: Int,
)

@Serializable
internal data class Disponibilidad(
    @SerialName("horas_disponibles") val horasDisponibles: List<String>,
)

@Serializable
internal data class LoginRequest(val email: String, val password: String)

@Serializable
internal data class RegistroRequest(val nombre: String, val email: String, val password: String)

@Serializable
internal data class CambioEstadoCita(val estado: String)

@Serializable
internal data class CambioEstadoBarbero(val activo: Boolean)
