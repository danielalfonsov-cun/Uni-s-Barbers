package com.unisbarbers.web.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.attributes.AttrsScope
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

/** Etiqueta + control + mensaje de error accesible (aria-describedby). */
@Composable
fun Campo(id: String, etiqueta: String, error: String?, entrada: @Composable () -> Unit) {
    Div({ classes("campo") }) {
        Label(forId = id) { Text(etiqueta) }
        entrada()
        if (error != null) {
            P({ id("$id-error"); classes("error-campo") }) { Text(error) }
        }
    }
}

/** Marca el control como inválido y lo enlaza con su mensaje de error. */
fun AttrsScope<*>.atributosDeError(id: String, error: String?) {
    if (error != null) {
        attr("aria-invalid", "true")
        attr("aria-describedby", "$id-error")
    }
}

/** Mensaje de error general, anunciado por lectores de pantalla. */
@Composable
fun Alerta(mensaje: String?) {
    if (mensaje != null) {
        Div({ classes("alerta"); attr("role", "alert") }) { Text(mensaje) }
    }
}

/** Mensaje de éxito. */
@Composable
fun Aviso(mensaje: String?) {
    if (mensaje != null) {
        Div({ classes("aviso"); attr("role", "status") }) { Text(mensaje) }
    }
}

@Composable
fun Cargando(visible: Boolean, texto: String = "Cargando…") {
    if (visible) P({ classes("cargando"); attr("role", "status") }) { Text(texto) }
}

/** Chip con los colores del estado de cita definidos en shared/theme. */
@Composable
fun ChipEstado(estado: String) {
    org.jetbrains.compose.web.dom.Span({ classes("chip-estado", "estado-${estado.lowercase()}") }) {
        Text(com.unisbarbers.web.comun.Formato.estado(estado))
    }
}

/** Círculo con las iniciales de una persona (decorativo: el nombre ya está escrito al lado). */
@Composable
fun Avatar(nombre: String) {
    val iniciales = nombre.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    org.jetbrains.compose.web.dom.Span({ classes("avatar"); attr("aria-hidden", "true") }) { Text(iniciales) }
}

// Lista de definición (<dl>/<dt>/<dd>), que Compose HTML no trae: etiqueta → valor, accesible.
@Composable
fun Dl(attrs: (org.jetbrains.compose.web.attributes.AttrsScope<org.w3c.dom.HTMLElement>.() -> Unit)? = null, contenido: @Composable () -> Unit) =
    org.jetbrains.compose.web.dom.TagElement<org.w3c.dom.HTMLElement>("dl", attrs) { contenido() }

@Composable
fun Dt(contenido: @Composable () -> Unit) =
    org.jetbrains.compose.web.dom.TagElement<org.w3c.dom.HTMLElement>("dt", null) { contenido() }

@Composable
fun Dd(attrs: (org.jetbrains.compose.web.attributes.AttrsScope<org.w3c.dom.HTMLElement>.() -> Unit)? = null, contenido: @Composable () -> Unit) =
    org.jetbrains.compose.web.dom.TagElement<org.w3c.dom.HTMLElement>("dd", attrs) { contenido() }
