package com.unisbarbers.web.registro

import com.unisbarbers.web.api.Resultado
import com.unisbarbers.web.api.ServicioRegistro
import com.unisbarbers.web.api.Sesion
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class ServicioRegistroFalso(var resultado: Resultado<Sesion>) : ServicioRegistro {
    var llamadas = 0
    var recibido: Triple<String, String, String>? = null

    override suspend fun registrar(nombre: String, email: String, password: String): Resultado<Sesion> {
        llamadas++
        recibido = Triple(nombre, email, password)
        return resultado
    }
}

class ValidadorRegistroTest {

    @Test
    fun datosCompletosSonValidos() {
        assertTrue(ValidadorRegistro.validar("Ana Gómez", "ana@correo.com", "clave123", "clave123").esValido)
    }

    @Test
    fun exigeUnNombreDeAlMenosDosLetras() {
        assertEquals("Escribe tu nombre (mínimo 2 letras).", ValidadorRegistro.validar(" A ", "ana@correo.com", "clave123", "clave123").nombre)
    }

    @Test
    fun validaElFormatoDelCorreo() {
        assertEquals("El correo no tiene un formato válido.", ValidadorRegistro.validar("Ana", "ana@correo", "clave123", "clave123").email)
    }

    @Test
    fun laContrasenaTieneMinimoSeisCaracteresComoEnElBackend() {
        assertEquals(
            "La contraseña debe tener al menos 6 caracteres.",
            ValidadorRegistro.validar("Ana", "ana@correo.com", "12345", "12345").password,
        )
    }

    @Test
    fun laConfirmacionDebeCoincidir() {
        assertEquals("Las contraseñas no coinciden.", ValidadorRegistro.validar("Ana", "ana@correo.com", "clave123", "clave124").confirmacion)
    }
}

class ControladorRegistroTest {

    private val sesion = Sesion(9, "Ana Gómez", "ana@correo.com", "CLIENTE", "t.o.k")

    private fun llenar(c: ControladorRegistro, confirmacion: String = "clave123") {
        c.cambiarNombre(" Ana Gómez ")
        c.cambiarEmail(" ana@correo.com ")
        c.cambiarPassword("clave123")
        c.cambiarConfirmacion(confirmacion)
    }

    @Test
    fun conDatosInvalidosNoLlamaAlServidor() = runTest {
        val servicio = ServicioRegistroFalso(Resultado.Exito(sesion))
        val c = ControladorRegistro(servicio) {}
        llenar(c, confirmacion = "otra")

        c.enviar()

        assertEquals(0, servicio.llamadas)
        assertEquals("Las contraseñas no coinciden.", c.estado.value.errores.confirmacion)
    }

    @Test
    fun alRegistrarseIniciaSesionConLaCuentaNueva() = runTest {
        val servicio = ServicioRegistroFalso(Resultado.Exito(sesion))
        var iniciada: Sesion? = null
        val c = ControladorRegistro(servicio) { iniciada = it }
        llenar(c)

        c.enviar()

        assertEquals(Triple("Ana Gómez", "ana@correo.com", "clave123"), servicio.recibido) // sin espacios
        assertEquals(sesion, iniciada)
    }

    @Test
    fun unCorreoYaRegistradoMuestraElMensajeDelBackend() = runTest {
        val servicio = ServicioRegistroFalso(Resultado.Error("Ya existe una cuenta registrada con ese correo.", 409))
        var iniciada: Sesion? = null
        val c = ControladorRegistro(servicio) { iniciada = it }
        llenar(c)

        c.enviar()

        assertEquals("Ya existe una cuenta registrada con ese correo.", c.estado.value.mensajeError)
        assertNull(iniciada)
        assertEquals(false, c.estado.value.cargando)
    }

    @Test
    fun sinConexionLoExplica() = runTest {
        val c = ControladorRegistro(ServicioRegistroFalso(Resultado.SinConexion)) {}
        llenar(c)

        c.enviar()

        assertEquals("No se pudo conectar con el servidor. Verifica que el backend esté encendido.", c.estado.value.mensajeError)
    }
}
