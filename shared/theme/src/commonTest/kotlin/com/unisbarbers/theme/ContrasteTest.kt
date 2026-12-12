package com.unisbarbers.theme

import kotlin.test.Test
import kotlin.test.assertEquals

/** Valores de referencia de la fórmula de contraste WCAG 2.x. */
class ContrasteTest {

    private val negro = ColorHex.de("#000000")
    private val blanco = ColorHex.de("#FFFFFF")

    @Test
    fun negroSobreBlancoTieneElContrasteMaximoDe21() {
        assertEquals(21.0, Contraste.relacion(negro, blanco), 0.01)
    }

    @Test
    fun unColorContraSiMismoTieneContraste1() {
        val laton = ColorHex.de("#C9A227")
        assertEquals(1.0, Contraste.relacion(laton, laton), 0.0001)
    }

    @Test
    fun elOrdenDeLosColoresNoCambiaElResultado() {
        val rojo = ColorHex.de("#8E1B1B")
        assertEquals(Contraste.relacion(rojo, blanco), Contraste.relacion(blanco, rojo), 0.0001)
    }

    @Test
    fun gris777SobreBlancoQuedaJustoDebajoDelMinimoAA() {
        // Caso clásico de referencia: #777777 sobre blanco = 4.48 (< 4.5, no pasa AA)
        val gris = ColorHex.de("#777777")
        assertEquals(4.48, Contraste.relacion(gris, blanco), 0.01)
    }

    @Test
    fun luminanciaRelativaDeLosExtremos() {
        assertEquals(0.0, Contraste.luminanciaRelativa(negro), 0.0001)
        assertEquals(1.0, Contraste.luminanciaRelativa(blanco), 0.0001)
    }
}
