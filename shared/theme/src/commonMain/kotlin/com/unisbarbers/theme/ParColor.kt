package com.unisbarbers.theme

/** Un color de fondo y el color del texto que va encima de él. */
data class ParColor(val fondo: ColorHex, val texto: ColorHex) {
    val contraste: Double get() = Contraste.relacion(fondo, texto)
}
