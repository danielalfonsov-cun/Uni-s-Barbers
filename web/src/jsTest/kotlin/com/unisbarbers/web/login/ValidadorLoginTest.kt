package com.unisbarbers.web.login

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValidadorLoginTest {

    @Test
    fun credencialesCompletasSonValidas() {
        val errores = ValidadorLogin.validar("cliente@barberia.com", "cliente123")

        assertTrue(errores.esValido)
        assertNull(errores.email)
        assertNull(errores.password)
    }

    @Test
    fun exigeElCorreo() {
        val errores = ValidadorLogin.validar("   ", "cliente123")

        assertFalse(errores.esValido)
        assertEquals("Ingresa tu correo.", errores.email)
    }

    @Test
    fun rechazaCorreosSinFormatoValido() {
        for (correo in listOf("cliente", "cliente@", "@barberia.com", "cliente@barberia", "cli ente@barberia.com")) {
            val errores = ValidadorLogin.validar(correo, "cliente123")
            assertEquals("El correo no tiene un formato válido.", errores.email, "Correo: '$correo'")
        }
    }

    @Test
    fun ignoraEspaciosAlrededorDelCorreo() {
        assertTrue(ValidadorLogin.validar("  admin@barberia.com  ", "admin123").esValido)
    }

    @Test
    fun exigeLaContrasena() {
        val errores = ValidadorLogin.validar("cliente@barberia.com", "")

        assertEquals("Ingresa tu contraseña.", errores.password)
    }

    @Test
    fun reportaAmbosErroresALaVez() {
        val errores = ValidadorLogin.validar("", "")

        assertEquals("Ingresa tu correo.", errores.email)
        assertEquals("Ingresa tu contraseña.", errores.password)
    }
}
