package com.unisbarbers.web.api

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/** Resultado de una llamada al backend, ya traducido para la interfaz. */
sealed interface Resultado<out T> {
    data class Exito<T>(val valor: T) : Resultado<T>

    /** El backend rechazó la petición (400, 403, 404, 409...) con un mensaje legible. */
    data class Error(val mensaje: String, val codigo: Int) : Resultado<Nothing>

    /** El token venció o no es válido (401 con token): hay que volver a iniciar sesión. */
    data object SesionExpirada : Resultado<Nothing>

    data object SinConexion : Resultado<Nothing>
}

/** Lógica común a todos los clientes REST: URL, token, JSON y traducción de errores. */
class ApiBase(private val urlBase: String, private val http: ClienteHttp) {

    val json = Json { ignoreUnknownKeys = true }

    suspend fun <T> llamar(
        metodo: Metodo,
        ruta: String,
        respuesta: KSerializer<T>,
        cuerpo: String? = null,
        token: String? = null,
    ): Resultado<T> {
        val r = try {
            http.enviar(metodo, urlBase + ruta, cuerpo, token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return Resultado.SinConexion
        }

        return when {
            r.codigo in 200..299 -> try {
                Resultado.Exito(json.decodeFromString(respuesta, r.cuerpo))
            } catch (e: Exception) {
                Resultado.Error("Respuesta inesperada del servidor.", r.codigo)
            }
            r.codigo == 401 && token != null -> Resultado.SesionExpirada
            else -> Resultado.Error(leerDetalle(r), r.codigo)
        }
    }

    fun <T> aJson(serializer: KSerializer<T>, valor: T): String = json.encodeToString(serializer, valor)

    /** FastAPI responde {"detail": "texto"} o, si falla la validación, {"detail": [ ... ]}. */
    private fun leerDetalle(r: RespuestaHttp): String {
        val generico = "Error del servidor (${r.codigo})."
        val detalle = try {
            json.parseToJsonElement(r.cuerpo).jsonObject["detail"]
        } catch (e: Exception) {
            return generico
        }
        return when (detalle) {
            is JsonPrimitive -> detalle.content.ifBlank { generico }
            is JsonArray -> "Revisa los datos enviados."
            else -> generico
        }
    }
}
