package com.unisbarbers.web.api

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Usuario autenticado y su token Bearer (respuesta de POST /auth/login). */
@Serializable
data class Sesion(
    @SerialName("usuario_id") val usuarioId: Int,
    val nombre: String,
    val email: String,
    val rol: String,
    val token: String,
)

sealed interface ResultadoLogin {
    data class Exito(val sesion: Sesion) : ResultadoLogin
    data object CredencialesInvalidas : ResultadoLogin
    data object SinConexion : ResultadoLogin
    data class ErrorServidor(val mensaje: String) : ResultadoLogin
}

/** Lo que el controlador de login necesita del backend. */
interface ServicioLogin {
    suspend fun login(email: String, password: String): ResultadoLogin
}

@Serializable
private data class LoginRequest(val email: String, val password: String)

@Serializable
private data class ErrorApi(val detail: String = "")

/** Cliente de POST /api/v1/auth/login según docs/api-contract.md. */
class AuthApi(
    private val urlBase: String,
    private val http: ClienteHttp,
) : ServicioLogin {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun login(email: String, password: String): ResultadoLogin {
        val cuerpo = json.encodeToString(LoginRequest.serializer(), LoginRequest(email, password))
        val respuesta = try {
            http.postJson("$urlBase/auth/login", cuerpo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return ResultadoLogin.SinConexion
        }

        return when (respuesta.codigo) {
            200 -> leerSesion(respuesta.cuerpo)
            401 -> ResultadoLogin.CredencialesInvalidas
            else -> ResultadoLogin.ErrorServidor(leerDetalle(respuesta))
        }
    }

    private fun leerSesion(cuerpo: String): ResultadoLogin = try {
        ResultadoLogin.Exito(json.decodeFromString(Sesion.serializer(), cuerpo))
    } catch (e: SerializationException) {
        ResultadoLogin.ErrorServidor("Respuesta inesperada del servidor.")
    } catch (e: IllegalArgumentException) {
        ResultadoLogin.ErrorServidor("Respuesta inesperada del servidor.")
    }

    private fun leerDetalle(respuesta: RespuestaHttp): String = try {
        json.decodeFromString(ErrorApi.serializer(), respuesta.cuerpo).detail
            .ifBlank { "Error del servidor (${respuesta.codigo})." }
    } catch (e: Exception) {
        "Error del servidor (${respuesta.codigo})."
    }
}
