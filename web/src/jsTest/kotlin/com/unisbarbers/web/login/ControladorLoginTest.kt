package com.unisbarbers.web.login

import com.unisbarbers.web.api.ResultadoLogin
import com.unisbarbers.web.api.Sesion
import com.unisbarbers.web.api.ServicioLogin
import com.unisbarbers.web.sesion.AlmacenEnMemoria
import com.unisbarbers.web.sesion.RepositorioSesion
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** Servicio de login falso: cuenta las llamadas y devuelve un resultado preparado. */
private class ServicioLoginFalso(var resultado: ResultadoLogin) : ServicioLogin {
    var llamadas = 0
    var ultimoEmail: String? = null

    override suspend fun login(email: String, password: String): ResultadoLogin {
        llamadas++
        ultimoEmail = email
        return resultado
    }
}

class ControladorLoginTest {

    private val sesion = Sesion(2, "Juan Pérez (Cliente)", "cliente@barberia.com", "CLIENTE", "t.o.k")

    private fun crear(
        resultado: ResultadoLogin = ResultadoLogin.Exito(sesion),
        repositorio: RepositorioSesion = RepositorioSesion(AlmacenEnMemoria()),
    ): Triple<ControladorLogin, ServicioLoginFalso, RepositorioSesion> {
        val servicio = ServicioLoginFalso(resultado)
        return Triple(ControladorLogin(servicio, repositorio), servicio, repositorio)
    }

    @Test
    fun conFormularioInvalidoNoLlamaAlServidor() = runTest {
        val (controlador, servicio) = crear()

        controlador.enviar()

        assertEquals(0, servicio.llamadas)
        assertEquals("Ingresa tu correo.", controlador.estado.value.errores.email)
    }

    @Test
    fun conCredencialesCorrectasGuardaLaSesion() = runTest {
        val (controlador, servicio, repositorio) = crear()
        controlador.cambiarEmail("  cliente@barberia.com ")
        controlador.cambiarPassword("cliente123")

        controlador.enviar()

        assertEquals("cliente@barberia.com", servicio.ultimoEmail) // se envía sin espacios
        assertEquals(sesion, controlador.estado.value.sesion)
        assertEquals(sesion, repositorio.cargar())
        assertFalse(controlador.estado.value.cargando)
        assertEquals("", controlador.estado.value.password) // no deja la clave en memoria
    }

    @Test
    fun conCredencialesInvalidasMuestraUnMensajeClaro() = runTest {
        val (controlador) = crear(ResultadoLogin.CredencialesInvalidas)
        controlador.cambiarEmail("cliente@barberia.com")
        controlador.cambiarPassword("incorrecta")

        controlador.enviar()

        assertEquals("Correo o contraseña incorrectos.", controlador.estado.value.mensajeError)
        assertNull(controlador.estado.value.sesion)
    }

    @Test
    fun sinConexionExplicaQueElServidorNoResponde() = runTest {
        val (controlador) = crear(ResultadoLogin.SinConexion)
        controlador.cambiarEmail("cliente@barberia.com")
        controlador.cambiarPassword("cliente123")

        controlador.enviar()

        assertEquals(
            "No se pudo conectar con el servidor. Verifica que el backend esté encendido.",
            controlador.estado.value.mensajeError,
        )
    }

    @Test
    fun alEscribirDeNuevoSeLimpiaElMensajeDeError() = runTest {
        val (controlador) = crear(ResultadoLogin.CredencialesInvalidas)
        controlador.cambiarEmail("cliente@barberia.com")
        controlador.cambiarPassword("incorrecta")
        controlador.enviar()

        controlador.cambiarPassword("cliente123")

        assertNull(controlador.estado.value.mensajeError)
    }

    @Test
    fun recuperaLaSesionGuardadaAlAbrirLaPagina() {
        val repositorio = RepositorioSesion(AlmacenEnMemoria())
        repositorio.guardar(sesion)

        val (controlador) = crear(repositorio = repositorio)

        assertEquals(sesion, controlador.estado.value.sesion)
    }

    @Test
    fun iniciarSesionDirectamenteLaGuarda() {
        val (controlador, _, repositorio) = crear()

        controlador.iniciarSesion(sesion)

        assertEquals(sesion, controlador.estado.value.sesion)
        assertEquals(sesion, repositorio.cargar())
    }

    @Test
    fun cerrarSesionPorExpiracionExplicaElMotivo() {
        val (controlador) = crear()
        controlador.iniciarSesion(sesion)

        controlador.cerrarSesion("Tu sesión expiró. Ingresa de nuevo.")

        assertNull(controlador.estado.value.sesion)
        assertEquals("Tu sesión expiró. Ingresa de nuevo.", controlador.estado.value.mensajeError)
    }

    @Test
    fun cerrarSesionVuelveAlFormulario() = runTest {
        val (controlador, _, repositorio) = crear()
        controlador.cambiarEmail("cliente@barberia.com")
        controlador.cambiarPassword("cliente123")
        controlador.enviar()

        controlador.cerrarSesion()

        assertNull(controlador.estado.value.sesion)
        assertNull(repositorio.cargar())
    }
}
