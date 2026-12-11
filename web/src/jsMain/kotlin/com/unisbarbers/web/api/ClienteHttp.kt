package com.unisbarbers.web.api

import kotlinx.browser.window
import kotlinx.coroutines.await
import org.w3c.fetch.RequestInit
import kotlin.js.json

enum class Metodo { GET, POST, PUT, PATCH }

/** Respuesta HTTP mínima: código de estado y cuerpo como texto. */
data class RespuestaHttp(val codigo: Int, val cuerpo: String)

/**
 * Puerto de salida hacia el backend. La lógica depende de esta interfaz y no de
 * `fetch`, así las pruebas usan un cliente falso (inversión de dependencias, SOLID D).
 */
interface ClienteHttp {
    /** Lanza una excepción si no hay conexión con el servidor. */
    suspend fun enviar(metodo: Metodo, url: String, cuerpoJson: String? = null, token: String? = null): RespuestaHttp
}

/** Implementación real con la Fetch API del navegador. */
class ClienteHttpFetch : ClienteHttp {
    override suspend fun enviar(metodo: Metodo, url: String, cuerpoJson: String?, token: String?): RespuestaHttp {
        val cabeceras = json("Content-Type" to "application/json")
        if (token != null) cabeceras["Authorization"] = "Bearer $token"

        val respuesta = window.fetch(
            url,
            RequestInit(method = metodo.name, headers = cabeceras, body = cuerpoJson),
        ).await()
        return RespuestaHttp(respuesta.status.toInt(), respuesta.text().await())
    }
}
