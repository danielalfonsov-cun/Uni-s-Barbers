package com.unisbarbers.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ColorHexTest {

    @Test
    fun leeUnColorHexadecimalYSeparaSusCanales() {
        val color = ColorHex.de("#8E1B1B")

        assertEquals(0x8E, color.rojo)
        assertEquals(0x1B, color.verde)
        assertEquals(0x1B, color.azul)
    }

    @Test
    fun aceptaMinusculasYDevuelveSiempreCssEnMayusculas() {
        assertEquals("#C9A227", ColorHex.de("#c9a227").aCss())
    }

    @Test
    fun dosColoresConElMismoHexSonIguales() {
        assertEquals(ColorHex.de("#1F3A5F"), ColorHex.de("#1f3a5f"))
    }

    @Test
    fun exponeArgbOpacoParaAndroidYSwing() {
        // Android: Color(argb) — Swing: new java.awt.Color(argb, true)
        assertEquals(0xFF8E1B1B.toInt(), ColorHex.de("#8E1B1B").argb)
    }

    @Test
    fun rechazaFormatosInvalidos() {
        val invalidos = listOf("", "8E1B1B", "#8E1B1", "#8E1B1BFF", "#GG0000", "rojo")
        for (texto in invalidos) {
            assertFailsWith<IllegalArgumentException>("Debió rechazar '$texto'") {
                ColorHex.de(texto)
            }
        }
    }
}
