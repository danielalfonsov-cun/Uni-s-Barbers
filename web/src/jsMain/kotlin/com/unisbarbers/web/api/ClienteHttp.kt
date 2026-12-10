package com.unisbarbers.web.api

import kotlinx.browser.window
import kotlinx.coroutines.await
import org.w3c.fetch.RequestInit
import kotlin.js.json

/** Respuesta HTTP mínima: código de estado y cuerpo como texto. */
data class RespuestaHttp(val codigo: Int, val cuerpo: String)

/**
 * Puerto de salida hacia el backend. La lógica depende de esta interfaz y no de
 * `fetch`, así las pruebas usan un cliente falso (inversión de dependencias, SOLID D).
 */
interface ClienteHttp {
    /** Lanza una excepción si no hay conexión con el servidor. */
    suspend fun postJson(url: String, cuerpoJson: String): RespuestaHttp
}

/** Implementación real con la Fetch API del navegador. */
class ClienteHttpFetch : ClienteHttp {
    override suspend fun postJson(url: String, cuerpoJson: String): RespuestaHttp {
        val respuesta = window.fetch(
            url,
            RequestInit(
                method = "POST",
                headers = json("Content-Type" to "application/json"),
                body = cuerpoJson,
            ),
        ).await()
        return RespuestaHttp(respuesta.status.toInt(), respuesta.text().await())
    }
}
