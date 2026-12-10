package com.unisbarbers.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.unisbarbers.web.comun.ReglasModal
import kotlinx.browser.document
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.HTMLElement
import org.w3c.dom.asList
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent

private var siguienteIdModal = 0
private const val ENFOCABLES = "button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex='-1'])"

/**
 * Ventana modal accesible: fondo oscurecido, role="dialog" + aria-modal, foco dentro
 * del modal (Tab circula), Esc y clic afuera cierran, y al cerrar el foco vuelve al
 * botón que la abrió.
 */
@Composable
fun Modal(titulo: String, onCerrar: () -> Unit, ancho: String = "modal-mediano", contenido: @Composable () -> Unit) {
    val cerrar by rememberUpdatedState(onCerrar)
    val idTitulo = remember { "modal-titulo-${siguienteIdModal++}" }
    val presion = remember { BooleanArray(1) } // ¿el mousedown fue sobre el fondo?

    Div({
        classes("modal-fondo")
        onMouseDown { presion[0] = it.target == it.currentTarget }
        onClick { if (ReglasModal.cierraPorClic(presion[0], it.target == it.currentTarget)) cerrar() }
    }) {
        Div({
            classes("modal", ancho)
            attr("role", "dialog")
            attr("aria-modal", "true")
            attr("aria-labelledby", idTitulo)
            ref { dialogo ->
                val previo = document.activeElement as? HTMLElement
                document.body?.classList?.add("con-modal")
                fun enfocables() = dialogo.querySelectorAll(ENFOCABLES).asList().filterIsInstance<HTMLElement>()
                // primer campo del formulario; si no hay, el primer botón del pie
                ((dialogo.querySelector("input, select, textarea") ?: dialogo.querySelector(".modal-pie button")) as? HTMLElement)?.focus()

                val teclado: (Event) -> Unit = { e ->
                    val k = e as KeyboardEvent
                    when (k.key) {
                        "Escape" -> { k.preventDefault(); cerrar() }
                        "Tab" -> {
                            val lista = enfocables()
                            if (lista.isNotEmpty()) {
                                k.preventDefault()
                                val i = ReglasModal.siguienteFoco(lista.indexOf(document.activeElement), lista.size, k.shiftKey)
                                lista[i].focus()
                            }
                        }
                    }
                }
                document.addEventListener("keydown", teclado)
                onDispose {
                    document.removeEventListener("keydown", teclado)
                    document.body?.classList?.remove("con-modal")
                    previo?.focus()
                }
            }
        }) {
            Div({ classes("modal-cabecera") }) {
                H2({ id(idTitulo) }) { Text(titulo) }
                Button({
                    type(ButtonType.Button); classes("modal-cerrar"); attr("aria-label", "Cerrar")
                    onClick { cerrar() }
                }) { Text("×") }
            }
            contenido()
        }
    }
}

/** Fila de botones al pie del modal. */
@Composable
fun PieModal(contenido: @Composable () -> Unit) = Div({ classes("modal-pie") }) { contenido() }

/** Confirmación de una acción (reemplaza window.confirm con el estilo de la barbería). */
@Composable
fun ModalConfirmacion(
    titulo: String,
    mensaje: String,
    textoConfirmar: String,
    peligro: Boolean = false,
    procesando: Boolean = false,
    textoVolver: String = "Volver",
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    Modal(titulo, onCancelar, ancho = "modal-pequeno") {
        P({ classes("modal-mensaje") }) { Text(mensaje) }
        PieModal {
            Button({ type(ButtonType.Button); classes("boton", "boton-secundario"); onClick { onCancelar() } }) { Text(textoVolver) }
            Button({
                type(ButtonType.Button)
                classes("boton", if (peligro) "boton-peligro" else "boton-primario")
                if (procesando) { disabled(); attr("aria-busy", "true") }
                onClick { onConfirmar() }
            }) { Text(if (procesando) "Un momento…" else textoConfirmar) }
        }
    }
}
