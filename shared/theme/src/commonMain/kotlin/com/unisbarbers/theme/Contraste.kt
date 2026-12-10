package com.unisbarbers.theme

import kotlin.jvm.JvmStatic
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Contraste entre colores según WCAG 2.x (https://www.w3.org/TR/WCAG21/#dfn-contrast-ratio).
 * Garantiza que el texto del tema sea legible en las tres aplicaciones.
 */
object Contraste {

    /** Mínimo para texto normal (nivel AA). */
    const val MINIMO_TEXTO_AA = 4.5

    /** Mínimo para bordes y componentes de interfaz (WCAG 1.4.11). */
    const val MINIMO_COMPONENTE_UI = 3.0

    @JvmStatic
    fun luminanciaRelativa(color: ColorHex): Double =
        0.2126 * lineal(color.rojo) + 0.7152 * lineal(color.verde) + 0.0722 * lineal(color.azul)

    /** Relación de contraste entre 1.0 (iguales) y 21.0 (negro sobre blanco). */
    @JvmStatic
    fun relacion(a: ColorHex, b: ColorHex): Double {
        val la = luminanciaRelativa(a)
        val lb = luminanciaRelativa(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun lineal(canal: Int): Double {
        val c = canal / 255.0
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
}
