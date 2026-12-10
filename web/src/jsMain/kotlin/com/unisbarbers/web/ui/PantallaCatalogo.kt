package com.unisbarbers.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.unisbarbers.web.catalogo.ControladorCatalogo
import com.unisbarbers.web.comun.Formato
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.H3
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun PantallaCatalogo(controlador: ControladorCatalogo, nombre: String, onAgendar: (servicioId: Int?) -> Unit) {
    val estado by controlador.estado.collectAsState()
    LaunchedEffect(Unit) { controlador.cargar() }

    Section({ classes("bienvenida") }) {
        Div {
            H2 { Text("Hola, ${nombre.substringBefore(" ")}") }
            P { Text("Elige tu servicio y reserva en menos de un minuto.") }
        }
        Button({ type(ButtonType.Button); classes("boton", "boton-dorado"); onClick { onAgendar(null) } }) { Text("Agendar cita") }
    }

    Alerta(estado.mensajeError)
    Cargando(estado.cargando)

    Section({ classes("panel") }) {
        H2 { Text("Servicios") }
        Div({ classes("rejilla") }) {
            estado.servicios.forEach { servicio ->
                Div({ classes("item", "item-servicio") }) {
                    H3 { Text(servicio.nombre) }
                    P({ classes("detalle") }) { Text("⏱ ${Formato.duracion(servicio.duracionMin)}") }
                    P({ classes("precio") }) { Text(Formato.precio(servicio.precio)) }
                    Button({
                        type(ButtonType.Button)
                        classes("boton", "boton-primario")
                        attr("aria-label", "Agendar ${servicio.nombre}")
                        onClick { onAgendar(servicio.id) }
                    }) { Text("Agendar") }
                }
            }
        }
    }

    Section({ classes("panel") }) {
        H2 { Text("Nuestros barberos") }
        Div({ classes("rejilla") }) {
            estado.barberos.forEach { barbero ->
                Div({ classes("item", "persona") }) {
                    Avatar(barbero.nombre)
                    Div {
                        H3 { Text(barbero.nombre) }
                        Span({ classes("detalle") }) { Text(barbero.especialidad) }
                    }
                }
            }
        }
    }
}
