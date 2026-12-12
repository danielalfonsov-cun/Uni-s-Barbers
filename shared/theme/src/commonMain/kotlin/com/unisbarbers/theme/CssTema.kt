package com.unisbarbers.theme

import kotlin.jvm.JvmStatic

/** Convierte [TemaBarberia] en variables CSS (`--ub-*`) para el sitio web. */
object CssTema {

    @JvmStatic
    fun variables(): String = buildString {
        appendLine(":root {")
        for ((nombre, par) in TemaBarberia.roles) {
            agregarPar("--ub-${aKebab(nombre)}", par)
        }
        appendLine("  --ub-borde: ${TemaBarberia.borde.aCss()};")
        for ((estado, par) in TemaBarberia.estadosCita) {
            agregarPar("--ub-estado-${estado.lowercase()}", par)
        }
        appendLine("}")
    }

    /** "superficieVariante" → "superficie-variante". */
    @JvmStatic
    fun aKebab(nombre: String): String =
        nombre.replace(Regex("([a-z0-9])([A-Z])"), "$1-$2").lowercase()

    private fun StringBuilder.agregarPar(variable: String, par: ParColor) {
        appendLine("  $variable: ${par.fondo.aCss()};")
        appendLine("  $variable-texto: ${par.texto.aCss()};")
    }
}
