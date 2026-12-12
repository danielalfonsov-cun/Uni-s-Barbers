package com.unisbarbers.theme

import java.awt.Color
import kotlin.test.Test
import kotlin.test.assertEquals

/** El escritorio (Java Swing) construye sus colores con el ARGB del tema. */
class InteropSwingTest {

    @Test
    fun elArgbDelTemaProduceElMismoColorEnSwing() {
        val par = TemaBarberia.primario
        val swing = Color(par.fondo.argb, true)

        assertEquals(par.fondo.rojo, swing.red)
        assertEquals(par.fondo.verde, swing.green)
        assertEquals(par.fondo.azul, swing.blue)
        assertEquals(255, swing.alpha)
    }
}
