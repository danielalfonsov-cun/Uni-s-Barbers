package com.unisbarbers.web.api

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CitasYCatalogoApiTest {

    private val base = "http://api/v1"
    private val token = "t.o.k"

    private val citaJson = """
        {"id": 5, "cliente_nombre": "Ana", "cliente_telefono": "3001234567", "barbero_id": 1,
         "barbero_nombre": "Carlos Mendoza", "servicio_id": 2, "servicio_nombre": "Corte Fade + Perfilado",
         "servicio_precio": 32000, "fecha": "2026-12-18", "hora": "10:00", "estado": "PENDIENTE", "usuario_id": 2}
    """.trimIndent()

    private fun cuerpo(http: ClienteHttpFalso) = Json.parseToJsonElement(http.ultima.cuerpo!!).jsonObject

    // --------------------------------- Citas ---------------------------------

    @Test
    fun listarCitasEnviaElTokenYLeeLaLista() = runTest {
        val http = ClienteHttpFalso(RespuestaHttp(200, "[$citaJson]"))

        val resultado = CitasApi(base, http).listar(token)

        assertEquals(PeticionRegistrada(Metodo.GET, "$base/citas", null, token), http.ultima)
        assertIs<Resultado.Exito<List<Cita>>>(resultado)
        assertEquals("Carlos Mendoza", resultado.valor.single().barberoNombre)
        assertEquals(32000, resultado.valor.single().servicioPrecio)
    }

    @Test
    fun listarCitasDeUnaFechaLaEnviaComoFiltro() = runTest {
        val http = ClienteHttpFalso(RespuestaHttp(200, "[]"))

        CitasApi(base, http).listar(token, fecha = "2026-12-18")

        assertEquals("$base/citas?fecha=2026-12-18", http.ultima.url)
    }

    @Test
    fun crearCitaEnviaElCuerpoDelContrato() = runTest {
        val http = ClienteHttpFalso(RespuestaHttp(201, citaJson))
        val nueva = NuevaCita("Ana", "3001234567", barberoId = 1, servicioId = 2, fecha = "2026-12-18", hora = "10:00")

        val resultado = CitasApi(base, http).crear(token, nueva)

        assertEquals(Metodo.POST, http.ultima.metodo)
        assertEquals("1", cuerpo(http)["barbero_id"]!!.jsonPrimitive.content)
        assertEquals("10:00", cuerpo(http)["hora"]!!.jsonPrimitive.content)
        assertIs<Resultado.Exito<Cita>>(resultado)
    }

    @Test
    fun unaHoraOcupadaDevuelveElConflicto409() = runTest {
        val http = ClienteHttpFalso(RespuestaHttp(409, """{"detail": "El barbero ya tiene una cita activa."}"""))

        val resultado = CitasApi(base, http).crear(token, NuevaCita("Ana", "3001234567", 1, 2, "2026-12-18", "10:00"))

        assertIs<Resultado.Error>(resultado)
        assertEquals(409, resultado.codigo)
    }

    @Test
    fun unTokenVencidoSeReportaComoSesionExpirada() = runTest {
        val http = ClienteHttpFalso(RespuestaHttp(401, """{"detail": "El token de sesión ha expirado."}"""))

        assertIs<Resultado.SesionExpirada>(CitasApi(base, http).listar(token))
    }

    @Test
    fun cambiarEstadoEnviaPatchConElNuevoEstado() = runTest {
        val http = ClienteHttpFalso(RespuestaHttp(200, citaJson))

        CitasApi(base, http).cambiarEstado(token, 5, "CANCELADA")

        assertEquals(Metodo.PATCH, http.ultima.metodo)
        assertEquals("$base/citas/5/estado", http.ultima.url)
        assertEquals("CANCELADA", cuerpo(http)["estado"]!!.jsonPrimitive.content)
    }

    @Test
    fun disponibilidadDevuelveSoloLasHorasLibres() = runTest {
        val http = ClienteHttpFalso(
            RespuestaHttp(200, """{"barbero_id": 1, "fecha": "2026-12-18", "horas_disponibles": ["09:00", "11:00"]}"""),
        )

        val resultado = CitasApi(base, http).disponibilidad(1, "2026-12-18")

        assertEquals("$base/disponibilidad?barbero_id=1&fecha=2026-12-18", http.ultima.url)
        assertIs<Resultado.Exito<List<String>>>(resultado)
        assertEquals(listOf("09:00", "11:00"), resultado.valor)
    }

    @Test
    fun losErroresDeValidacionDeFastApiSeMuestranComoTexto() = runTest {
        val http = ClienteHttpFalso(
            RespuestaHttp(422, """{"detail": [{"loc": ["body", "hora"], "msg": "Field required"}]}"""),
        )

        val resultado = CitasApi(base, http).crear(token, NuevaCita("Ana", "3001234567", 1, 2, "2026-12-18", ""))

        assertIs<Resultado.Error>(resultado)
        assertEquals("Revisa los datos enviados.", resultado.mensaje)
    }

    @Test
    fun sinConexionSeReportaComoTal() = runTest {
        val http = ClienteHttpFalso(RespuestaHttp(200, "[]")).apply { sinConexion = true }

        assertIs<Resultado.SinConexion>(CitasApi(base, http).listar(token))
    }

    // -------------------------------- Catálogo --------------------------------

    @Test
    fun listarBarberosIncluyendoInactivosUsaElFiltroDelContrato() = runTest {
        val http = ClienteHttpFalso(
            RespuestaHttp(200, """[{"id": 1, "nombre": "Carlos", "especialidad": "Fade", "activo": false}]"""),
        )

        val resultado = CatalogoApi(base, http).barberos(incluirInactivos = true)

        assertEquals("$base/barberos?incluir_inactivos=true", http.ultima.url)
        assertIs<Resultado.Exito<List<Barbero>>>(resultado)
        assertEquals(false, resultado.valor.single().activo)
    }

    @Test
    fun listarServiciosLeePrecioYDuracion() = runTest {
        val http = ClienteHttpFalso(
            RespuestaHttp(200, """[{"id": 1, "nombre": "Corte Clásico", "duracion_min": 60, "precio": 25000}]"""),
        )

        val resultado = CatalogoApi(base, http).servicios()

        assertIs<Resultado.Exito<List<Servicio>>>(resultado)
        assertEquals(Servicio(1, "Corte Clásico", 60, 25000), resultado.valor.single())
    }

    @Test
    fun editarServicioEnviaPutConElTokenDeAdmin() = runTest {
        val http = ClienteHttpFalso(RespuestaHttp(200, """{"id": 3, "nombre": "Barba", "duracion_min": 45, "precio": 20000}"""))

        CatalogoApi(base, http).editarServicio(token, 3, DatosServicio("Barba", 45, 20000))

        assertEquals(PeticionRegistrada(Metodo.PUT, "$base/servicios/3", http.ultima.cuerpo, token), http.ultima)
        assertEquals("45", cuerpo(http)["duracion_min"]!!.jsonPrimitive.content)
    }

    @Test
    fun desactivarBarberoEnviaPatchAlEstado() = runTest {
        val http = ClienteHttpFalso(RespuestaHttp(200, """{"id": 2, "nombre": "Andrés", "especialidad": "Barba", "activo": false}"""))

        CatalogoApi(base, http).cambiarEstadoBarbero(token, 2, activo = false)

        assertEquals("$base/barberos/2/estado", http.ultima.url)
        assertEquals("false", cuerpo(http)["activo"]!!.jsonPrimitive.content)
    }
}
