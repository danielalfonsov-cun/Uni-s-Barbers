package com.unisbarbers.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.unisbarbers.web.comun.Calendario
import com.unisbarbers.web.comun.Formato
import com.unisbarbers.web.comun.Mes
import kotlinx.browser.document
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.HTMLElement
import org.w3c.dom.asList

/**
 * Calendario mensual con el estilo de la barbería.
 * Teclado: Tab entra al día elegido; flechas ←→ cambian de día y ↑↓ de semana.
 */
@Composable
fun SelectorFecha(
    id: String,
    etiqueta: String,
    fecha: String,
    hoy: String,
    permitirPasado: Boolean = false,
    error: String? = null,
    onElegir: (String) -> Unit,
) {
    var mes by remember { mutableStateOf(Mes.de(fecha.ifBlank { hoy })) }
    val semanas = Calendario.semanas(mes, hoy, permitirPasado)
    val dias = semanas.flatten().filterNotNull()
    // Día que recibe el foco con Tab (tabindex itinerante): el elegido, o hoy, o el primero habilitado
    val enfocable = dias.firstOrNull { it.fecha == fecha && it.habilitado }?.fecha
        ?: dias.firstOrNull { it.esHoy }?.fecha
        ?: dias.firstOrNull { it.habilitado }?.fecha

    Div({ classes("calendario"); attr("role", "group"); attr("aria-labelledby", "$id-etiqueta") }) {
        P({ id("$id-etiqueta"); classes("etiqueta") }) { Text(etiqueta) }
        Div({ classes("calendario-cabecera") }) {
            Button({
                type(ButtonType.Button); classes("calendario-nav"); attr("aria-label", "Mes anterior")
                if (!Calendario.puedeRetroceder(mes, hoy, permitirPasado)) disabled()
                onClick { mes = mes.anterior() }
            }) { Text("‹") }
            Span({ classes("calendario-mes"); attr("aria-live", "polite") }) { Text(mes.titulo) }
            Button({
                type(ButtonType.Button); classes("calendario-nav"); attr("aria-label", "Mes siguiente")
                onClick { mes = mes.siguiente() }
            }) { Text("›") }
        }
        Div({ classes("calendario-semana"); attr("aria-hidden", "true") }) {
            Calendario.DIAS_CORTOS.forEach { Span { Text(it) } }
        }
        Div({
            id(id)
            classes("calendario-dias")
            onKeyDown { e ->
                val paso = when (e.key) { "ArrowLeft" -> -1; "ArrowRight" -> 1; "ArrowUp" -> -7; "ArrowDown" -> 7; else -> 0 }
                if (paso != 0) {
                    e.preventDefault()
                    val botones = document.getElementById(id)?.querySelectorAll("button:not([disabled])")?.asList()
                        ?.filterIsInstance<HTMLElement>() ?: emptyList()
                    val i = botones.indexOf(document.activeElement)
                    if (i >= 0) botones[(i + paso).coerceIn(0, botones.size - 1)].focus()
                }
            }
        }) {
            semanas.flatten().forEach { dia ->
                if (dia == null) {
                    Span({ classes("calendario-vacio") })
                } else {
                    Button({
                        type(ButtonType.Button)
                        classes("calendario-dia")
                        if (dia.esHoy) { classes("es-hoy"); attr("aria-current", "date") }
                        attr("aria-pressed", (dia.fecha == fecha).toString())
                        attr("aria-label", Formato.fecha(dia.fecha) + if (dia.esHoy) " (hoy)" else "")
                        attr("tabindex", if (dia.fecha == enfocable) "0" else "-1")
                        if (!dia.habilitado) disabled()
                        onClick { onElegir(dia.fecha) }
                    }) { Text(dia.dia.toString()) }
                }
            }
        }
        if (error != null) P({ id("$id-error"); classes("error-campo"); attr("role", "alert") }) { Text(error) }
    }
}

/** Horas libres como chips agrupados por jornada; un clic elige la hora. */
@Composable
fun ChipsHoras(horas: List<String>, elegida: String?, onElegir: (String) -> Unit) {
    Div({ classes("grupos-horas") }) {
        Calendario.agruparHoras(horas).forEach { grupo ->
            Div({ classes("grupo-horas") }) {
                P({ classes("grupo-titulo") }) { Text(grupo.titulo) }
                Div({ classes("horas") }) {
                    grupo.horas.forEach { h ->
                        Button({
                            type(ButtonType.Button)
                            classes("hora")
                            attr("aria-pressed", (h == elegida).toString())
                            onClick { onElegir(h) }
                        }) { Text(Formato.hora(h)) }
                    }
                }
            }
        }
    }
}
