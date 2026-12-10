package com.unisbarbers.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.unisbarbers.web.api.Cita
import com.unisbarbers.web.citas.ControladorAgendar
import com.unisbarbers.web.citas.EstadoAgendar
import com.unisbarbers.web.comun.Formato
import com.unisbarbers.web.comun.fechaColombia
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Ol
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.TelInput
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.TextInput

private val PASOS = listOf("Servicio", "Barbero", "Fecha y hora", "Tus datos")

@Composable
fun PantallaAgendar(controlador: ControladorAgendar, onVerMisCitas: () -> Unit) {
    val estado by controlador.estado.collectAsState()
    LaunchedEffect(Unit) { controlador.iniciar() }

    val creada = estado.citaCreada
    if (creada != null) {
        CitaConfirmada(creada, onVerMisCitas, onOtra = { controlador.nuevaCita() })
    } else {
        FormularioAgendar(estado, controlador)
    }
}

@Composable
private fun Pasos(actual: Int) {
    Ol({ classes("pasos"); attr("aria-label", "Progreso") }) {
        PASOS.forEachIndexed { i, nombre ->
            val n = i + 1
            Li({
                classes("paso", when { n < actual -> "paso-hecho"; n == actual -> "paso-actual"; else -> "paso-pendiente" })
                if (n == actual) attr("aria-current", "step")
            }) {
                Span({ classes("paso-numero"); attr("aria-hidden", "true") }) { Text(if (n < actual) "✓" else n.toString()) }
                Span({ classes("paso-nombre") }) { Text(nombre) }
            }
        }
    }
}

@Composable
private fun FormularioAgendar(estado: EstadoAgendar, controlador: ControladorAgendar) {
    val scope = rememberCoroutineScope()
    val e = estado.errores
    Cargando(estado.cargando)
    Pasos(estado.pasoActual)

    Form(attrs = {
        classes("agendar")
        attr("novalidate", "")
        onSubmit { evento -> evento.preventDefault(); scope.launch { controlador.confirmar() } }
    }) {
        Div({ classes("agendar-pasos") }) {
            Section({ classes("panel") }) {
                H2({ id("ag-servicio-titulo") }) { Text("1. ¿Qué te vas a hacer?") }
                Div({ id("ag-servicio"); classes("opciones"); attr("role", "group"); attr("aria-labelledby", "ag-servicio-titulo") }) {
                    estado.servicios.forEach { s ->
                        Opcion(seleccionada = s.id == estado.servicioId, onClick = { controlador.elegirServicio(s.id) }) {
                            Span({ classes("opcion-titulo") }) { Text(s.nombre) }
                            Span({ classes("opcion-detalle") }) { Text("⏱ ${Formato.duracion(s.duracionMin)}") }
                            Span({ classes("opcion-precio") }) { Text(Formato.precio(s.precio)) }
                        }
                    }
                }
                ErrorDe("ag-servicio", e.servicio)
            }

            Section({ classes("panel") }) {
                H2({ id("ag-barbero-titulo") }) { Text("2. ¿Con quién?") }
                Div({ id("ag-barbero"); classes("opciones"); attr("role", "group"); attr("aria-labelledby", "ag-barbero-titulo") }) {
                    estado.barberos.forEach { b ->
                        Opcion(seleccionada = b.id == estado.barberoId, onClick = { scope.launch { controlador.elegirBarbero(b.id) } }) {
                            Div({ classes("persona") }) {
                                Avatar(b.nombre)
                                Div {
                                    Span({ classes("opcion-titulo") }) { Text(b.nombre) }
                                    Span({ classes("opcion-detalle") }) { Text(b.especialidad) }
                                }
                            }
                        }
                    }
                }
                ErrorDe("ag-barbero", e.barbero)
            }

            Section({ classes("panel") }) {
                H2 { Text("3. ¿Cuándo?") }
                Div({ classes("fecha-y-horas") }) {
                    SelectorFecha(
                        id = "ag-fecha", etiqueta = "Fecha", fecha = estado.fecha, hoy = fechaColombia(),
                        error = e.fecha, onElegir = { f -> scope.launch { controlador.elegirFecha(f) } },
                    )
                    Horas(estado, onElegir = { controlador.elegirHora(it) })
                }
            }

            Section({ classes("panel") }) {
                H2 { Text("4. Tus datos") }
                Div({ classes("fila") }) {
                    Campo("ag-nombre", "Nombre", e.nombre) {
                        TextInput(estado.nombre) {
                            id("ag-nombre"); attr("autocomplete", "name"); atributosDeError("ag-nombre", e.nombre)
                            onInput { controlador.cambiarNombre(it.value) }
                        }
                    }
                    Campo("ag-telefono", "Teléfono", e.telefono) {
                        TelInput(estado.telefono) {
                            id("ag-telefono"); attr("autocomplete", "tel"); attr("inputmode", "numeric")
                            attr("placeholder", "Ej.: 3001234567")
                            atributosDeError("ag-telefono", e.telefono)
                            onInput { controlador.cambiarTelefono(it.value) }
                        }
                    }
                }
            }
        }

        Resumen(estado)
    }
}

/** Tarjeta seleccionable (botón con aria-pressed). */
@Composable
private fun Opcion(seleccionada: Boolean, onClick: () -> Unit, contenido: @Composable () -> Unit) {
    Button({
        type(ButtonType.Button)
        classes("opcion")
        attr("aria-pressed", seleccionada.toString())
        onClick { onClick() }
    }) { contenido() }
}

@Composable
private fun ErrorDe(id: String, error: String?) {
    if (error != null) P({ id("$id-error"); classes("error-campo"); attr("role", "alert") }) { Text(error) }
}

/** Resumen lateral: lo elegido hasta ahora y el botón de confirmar. */
@Composable
private fun Resumen(estado: EstadoAgendar) {
    Aside({ classes("resumen-lateral"); attr("aria-label", "Resumen de tu cita") }) {
        H2 { Text("Tu cita") }
        Dl {
            FilaResumen("Servicio", estado.servicioElegido?.nombre)
            FilaResumen("Barbero", estado.barberoElegido?.nombre)
            FilaResumen("Fecha", if (estado.errores.fecha == null) Formato.fecha(estado.fecha) else null)
            FilaResumen("Hora", estado.hora?.let { Formato.hora(it) })
        }
        Div({ classes("resumen-total") }) {
            Span { Text("Total") }
            Span({ classes("opcion-precio") }) { Text(estado.servicioElegido?.let { Formato.precio(it.precio) } ?: "—") }
        }
        Alerta(estado.mensajeError)
        BotonEnviar(estado.enviando, "Confirmar cita", "Agendando…")
        P({ classes("resumen-nota") }) { Text("Podrás cancelarla desde «Mis citas».") }
    }
}

@Composable
private fun FilaResumen(etiqueta: String, valor: String?) {
    Div({ classes("resumen-fila") }) {
        Dt { Text(etiqueta) }
        Dd({ if (valor == null) classes("pendiente") }) { Text(valor ?: "Por elegir") }
    }
}

@Composable
private fun Horas(estado: EstadoAgendar, onElegir: (String) -> Unit) {
    Div({ classes("campo", "panel-horas"); attr("role", "group"); attr("aria-labelledby", "ag-horas-titulo") }) {
        P({ id("ag-horas-titulo"); classes("etiqueta") }) { Text("Horas libres") }
        if (estado.barberoId != null && estado.errores.fecha == null) {
            P({ classes("detalle", "fecha-elegida") }) { Text(Formato.fecha(estado.fecha).replaceFirstChar { it.uppercase() }) }
        }
        when {
            estado.barberoId == null -> P({ classes("sin-horas") }) { Text("Elige un barbero para ver sus horas libres.") }
            estado.cargandoHoras -> Cargando(true, "Buscando horas libres…")
            estado.errores.fecha != null -> Unit
            estado.horas.isEmpty() -> P({ classes("sin-horas") }) { Text("No quedan horas libres ese día. Prueba con otra fecha u otro barbero.") }
            else -> ChipsHoras(estado.horas, estado.hora, onElegir)
        }
        estado.errores.hora?.let { P({ id("ag-hora-error"); classes("error-campo"); attr("role", "alert") }) { Text(it) } }
    }
}

@Composable
private fun CitaConfirmada(cita: Cita, onVerMisCitas: () -> Unit, onOtra: () -> Unit) {
    Section({ classes("panel", "confirmada") }) {
        Div({ classes("confirmada-icono"); attr("aria-hidden", "true") }) { Text("✓") }
        H2 { Text("¡Listo! Tu cita quedó agendada") }
        Aviso("Te esperamos ${Formato.fecha(cita.fecha)} a las ${Formato.hora(cita.hora)}")
        Dl({ classes("confirmada-datos") }) {
            FilaResumen("Servicio", "${cita.servicioNombre} (${Formato.precio(cita.servicioPrecio)})")
            FilaResumen("Barbero", cita.barberoNombre)
            Div({ classes("resumen-fila") }) { Dt { Text("Estado") }; Dd { ChipEstado(cita.estado) } }
        }
        Div({ classes("acciones", "acciones-centradas") }) {
            Button({ type(ButtonType.Button); classes("boton", "boton-primario"); onClick { onVerMisCitas() } }) { Text("Ver mis citas") }
            Button({ type(ButtonType.Button); classes("boton", "boton-secundario"); onClick { onOtra() } }) { Text("Agendar otra") }
        }
    }
}
