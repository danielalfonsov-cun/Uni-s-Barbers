package com.unisbarbers.theme

import kotlin.jvm.JvmField
import kotlin.jvm.JvmStatic

/**
 * Tema visual único de Uni's Barbers para web, APK y escritorio.
 *
 * Identidad: rojo y azul del poste de barbería, latón de las sillas clásicas
 * y crema de fondo. Cada rol es un [ParColor] (fondo + texto) para que el
 * contraste se pueda verificar con pruebas.
 */
object TemaBarberia {

    private val CARBON = ColorHex.de("#1C1B1F")
    private val BLANCO = ColorHex.de("#FFFFFF")

    /** Botones principales, barra superior. */
    @JvmField val primario = ParColor(ColorHex.de("#8E1B1B"), BLANCO)

    /** Detalles destacados (latón). */
    @JvmField val secundario = ParColor(ColorHex.de("#C9A227"), CARBON)

    /** Enlaces y acciones secundarias. */
    @JvmField val acento = ParColor(ColorHex.de("#1F3A5F"), BLANCO)

    /** Fondo general de las pantallas. */
    @JvmField val fondo = ParColor(ColorHex.de("#F8F4EC"), CARBON)

    /** Tarjetas, diálogos y formularios. */
    @JvmField val superficie = ParColor(BLANCO, CARBON)

    /** Superficies secundarias (encabezados de tabla, chips). */
    @JvmField val superficieVariante = ParColor(ColorHex.de("#EFE7D8"), ColorHex.de("#4A4540"))

    @JvmField val error = ParColor(ColorHex.de("#B3261E"), BLANCO)

    @JvmField val exito = ParColor(ColorHex.de("#1E6B3A"), BLANCO)

    /** Bordes de campos y separadores. */
    @JvmField val borde: ColorHex = ColorHex.de("#7A7468")

    /** Roles en orden estable, para recorrerlos (CSS, pruebas, documentación). */
    @JvmField val roles: Map<String, ParColor> = linkedMapOf(
        "primario" to primario,
        "secundario" to secundario,
        "acento" to acento,
        "fondo" to fondo,
        "superficie" to superficie,
        "superficieVariante" to superficieVariante,
        "error" to error,
        "exito" to exito,
    )

    /** Colores de las etiquetas de estado de cita (estados de docs/api-contract.md). */
    @JvmField val estadosCita: Map<String, ParColor> = linkedMapOf(
        "PENDIENTE" to ParColor(ColorHex.de("#FFF0C2"), ColorHex.de("#5C4300")),
        "CONFIRMADA" to ParColor(ColorHex.de("#D6E4F5"), ColorHex.de("#1F3A5F")),
        "ATENDIDA" to ParColor(ColorHex.de("#D4EDDA"), ColorHex.de("#1E5631")),
        "CANCELADA" to ParColor(ColorHex.de("#F6D5D3"), ColorHex.de("#8C1D18")),
    )

    @JvmStatic
    fun colorDeEstado(estado: String): ParColor =
        requireNotNull(estadosCita[estado.uppercase()]) { "Estado de cita desconocido: '$estado'" }
}
