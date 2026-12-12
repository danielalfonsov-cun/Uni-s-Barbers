package com.unisbarbers.theme

import kotlin.jvm.JvmStatic

/**
 * Color opaco en formato hexadecimal "#RRGGBB".
 *
 * Es la unidad mínima del tema: cada plataforma lo traduce a su propio tipo
 * (CSS en la web, `Color(argb)` en Android, `java.awt.Color(argb, true)` en Swing).
 */
class ColorHex private constructor(private val rgb: Int) {

    val rojo: Int get() = (rgb shr 16) and 0xFF
    val verde: Int get() = (rgb shr 8) and 0xFF
    val azul: Int get() = rgb and 0xFF

    /** Valor ARGB con alfa 0xFF (totalmente opaco). */
    val argb: Int get() = (0xFF shl 24) or rgb

    /** Texto CSS normalizado, siempre en mayúsculas: "#8E1B1B". */
    fun aCss(): String = "#" + rgb.toString(16).uppercase().padStart(6, '0')

    override fun equals(other: Any?): Boolean = other is ColorHex && other.rgb == rgb

    override fun hashCode(): Int = rgb

    override fun toString(): String = aCss()

    companion object {
        private val FORMATO = Regex("^#[0-9A-Fa-f]{6}$")

        @JvmStatic
        fun de(hex: String): ColorHex {
            require(FORMATO.matches(hex)) { "Color inválido '$hex': se espera el formato #RRGGBB" }
            return ColorHex(hex.substring(1).toInt(16))
        }
    }
}
