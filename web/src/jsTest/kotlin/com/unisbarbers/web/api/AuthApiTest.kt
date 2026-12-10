package com.unisbarbers.web.api

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Cliente HTTP falso: registra la petición y devuelve una respuesta preparada. */
private class ClienteHttpFalso(
    private val respuesta: () -> RespuestaHttp,
) : ClienteHttp {
    var urlRecibida: String? = null
    var cuerpoRecibido: String? = null

    override suspend fun postJson(url: String, cuerpoJson: String): RespuestaHttp {
        urlRecibida = url
        cuerpoRecibido = cuerpoJson
        return respuesta()
    }
}

class AuthApiTest {

    private val base = "http://127.0.0.1:8000/api/v1"

    private val respuestaExitosa = """
        {"usuario_id": 2, "nombre": "Juan Pérez (Cliente)", "email": "cliente@barberia.com",
         "rol": "CLIENTE", "token": "abc.def.ghi"}
    """.trimIndent()

    @Test
    fun enviaLasCredencialesAlEndpointDelContrato() = runTest {
        val http = ClienteHttpFalso { RespuestaHttp(200, respuestaExitosa) }

        AuthApi(base, http).login("cliente@barberia.com", "cliente123")

        assertEquals("$base/auth/login", http.urlRecibida)
        val cuerpo = Json.parseToJsonElement(http.cuerpoRecibido!!).jsonObject
        assertEquals("cliente@barberia.com", cuerpo["email"]!!.jsonPrimitive.content)
        assertEquals("cliente123", cuerpo["password"]!!.jsonPrimitive.content)
    }

    @Test
    fun conRespuesta200DevuelveLaSesion() = runTest {
        val http = ClienteHttpFalso { RespuestaHttp(200, respuestaExitosa) }

        val resultado = AuthApi(base, http).login("cliente@barberia.com", "cliente123")

        assertIs<ResultadoLogin.Exito>(resultado)
        assertEquals(Sesion(2, "Juan Pérez (Cliente)", "cliente@barberia.com", "CLIENTE", "abc.def.ghi"), resultado.sesion)
    }

    @Test
    fun con401IndicaCredencialesInvalidas() = runTest {
        val http = ClienteHttpFalso { RespuestaHttp(401, """{"detail": "Credenciales inválidas"}""") }

        assertIs<ResultadoLogin.CredencialesInvalidas>(AuthApi(base, http).login("x@y.com", "mala"))
    }

    @Test
    fun conErrorDelServidorDevuelveElDetalle() = runTest {
        val http = ClienteHttpFalso { RespuestaHttp(500, """{"detail": "Fallo interno"}""") }

        val resultado = AuthApi(base, http).login("x@y.com", "clave")

        assertIs<ResultadoLogin.ErrorServidor>(resultado)
        assertEquals("Fallo interno", resultado.mensaje)
    }

    @Test
    fun siLaRespuestaNoEsJsonValidoEsUnErrorDelServidor() = runTest {
        val http = ClienteHttpFalso { RespuestaHttp(200, "<html>proxy</html>") }

        assertIs<ResultadoLogin.ErrorServidor>(AuthApi(base, http).login("x@y.com", "clave"))
    }

    @Test
    fun siNoHayConexionLoIndica() = runTest {
        val http = ClienteHttpFalso { throw RuntimeException("Failed to fetch") }

        assertIs<ResultadoLogin.SinConexion>(AuthApi(base, http).login("x@y.com", "clave"))
    }
}
