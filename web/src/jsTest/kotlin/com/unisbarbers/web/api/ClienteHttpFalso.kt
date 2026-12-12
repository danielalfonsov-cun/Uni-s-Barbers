package com.unisbarbers.web.api

/** Petición que la lógica intentó enviar al backend. */
data class PeticionRegistrada(val metodo: Metodo, val url: String, val cuerpo: String?, val token: String?)

/**
 * Cliente HTTP falso para las pruebas: registra cada petición y responde con lo
 * preparado en [respuestas] (en orden; la última se repite).
 */
class ClienteHttpFalso(vararg respuestas: RespuestaHttp) : ClienteHttp {
    private val pendientes = respuestas.toMutableList()
    val peticiones = mutableListOf<PeticionRegistrada>()
    var sinConexion = false

    val ultima: PeticionRegistrada get() = peticiones.last()

    override suspend fun enviar(metodo: Metodo, url: String, cuerpoJson: String?, token: String?): RespuestaHttp {
        peticiones += PeticionRegistrada(metodo, url, cuerpoJson, token)
        if (sinConexion) throw RuntimeException("Failed to fetch")
        return if (pendientes.size > 1) pendientes.removeAt(0) else pendientes.single()
    }
}
