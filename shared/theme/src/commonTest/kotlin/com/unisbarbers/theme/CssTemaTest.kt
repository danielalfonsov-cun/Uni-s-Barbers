package com.unisbarbers.theme

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertTrue

/** La web usa estas variables CSS: así no hay una segunda copia de la paleta. */
class CssTemaTest {

    private val css = CssTema.variables()

    @Test
    fun declaraLasVariablesDentroDeRoot() {
        assertTrue(css.trimStart().startsWith(":root {"))
        assertTrue(css.trimEnd().endsWith("}"))
    }

    @Test
    fun generaFondoYTextoDeCadaRol() {
        for ((nombre, par) in TemaBarberia.roles) {
            val variable = "--ub-${CssTema.aKebab(nombre)}"
            assertContains(css, "$variable: ${par.fondo.aCss()};")
            assertContains(css, "$variable-texto: ${par.texto.aCss()};")
        }
    }

    @Test
    fun generaElBordeYLosColoresDeEstado() {
        assertContains(css, "--ub-borde: ${TemaBarberia.borde.aCss()};")
        assertContains(css, "--ub-estado-pendiente: ")
        assertContains(css, "--ub-estado-cancelada-texto: ")
    }

    @Test
    fun convierteNombresCamelCaseAKebabCase() {
        assertTrue(CssTema.aKebab("superficieVariante") == "superficie-variante")
        assertTrue(CssTema.aKebab("primario") == "primario")
    }
}
