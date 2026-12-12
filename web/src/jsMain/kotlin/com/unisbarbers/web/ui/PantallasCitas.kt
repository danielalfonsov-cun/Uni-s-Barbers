package com.unisbarbers.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import com.unisbarbers.web.api.Cita
import com.unisbarbers.web.citas.ControladorAgenda
import com.unisbarbers.web.citas.ControladorMisCitas
import com.unisbarbers.web.citas.ReglasCita
import com.unisbarbers.web.comun.Calendario
import com.unisbarbers.web.comun.Formato
import com.unisbarbers.web.comun.fechaColombia
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.H3
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Table
import org.jetbrains.compose.web.dom.Tbody
import org.jetbrains.compose.web.dom.Td
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Th
import org.jetbrains.compose.web.dom.Thead
import org.jetbrains.compose.web.dom.Tr

// ------------------------------ Mis citas ------------------------------

@Composable
fun PantallaMisCitas(controlador: ControladorMisCitas, onAgendar: () -> Unit) {
    val estado by controlador.estado.collectAsState()
    val scope = rememberCoroutineScope()
    var aCancelar by remember { mutableStateOf<Cita?>(null) }
    LaunchedEffect(Unit) { controlador.cargar() } // se recarga cada vez que se abre la sección

    aCancelar?.let { cita ->
        ModalConfirmacion(
            titulo = "¿Cancelar esta cita?",
            mensaje = "Tu cita de ${cita.servicioNombre} con ${cita.barberoNombre} (${Formato.fecha(cita.fecha)}, ${Formato.hora(cita.hora)}) se cancelará y la hora quedará libre para otra persona.",
            textoConfirmar = "Sí, cancelar cita",
            textoVolver = "No, conservarla",
            peligro = true,
            procesando = estado.procesando == cita.id,
            onConfirmar = { scope.launch { controlador.cancelar(cita.id); aCancelar = null } },
            onCancelar = { aCancelar = null },
        )
    }

    estado.aviso?.let { Aviso(it) }
    Alerta(estado.mensajeError)
    Cargando(estado.cargando)

    Section({ classes("panel") }) {
        H2 { Text("Próximas") }
        if (estado.proximas.isEmpty() && !estado.cargando) {
            Div({ classes("vacio") }) {
                Span({ classes("vacio-icono"); attr("aria-hidden", "true") }) { Text("✂") }
                P { Text("No tienes citas próximas.") }
                Button({ type(ButtonType.Button); classes("boton", "boton-primario"); onClick { onAgendar() } }) { Text("Agendar una cita") }
            }
        }
        Div({ classes("lista-citas") }) {
            estado.proximas.forEach { cita ->
                TarjetaCita(cita) {
                    if (ReglasCita.clientePuedeCancelar(cita.estado)) {
                        Button({
                            type(ButtonType.Button)
                            classes("boton", "boton-peligro")
                            attr("aria-label", "Cancelar cita del ${Formato.fecha(cita.fecha)} a las ${Formato.hora(cita.hora)}")
                            if (estado.procesando == cita.id) disabled()
                            onClick { aCancelar = cita }
                        }) { Text(if (estado.procesando == cita.id) "Cancelando…" else "Cancelar cita") }
                    }
                }
            }
        }
    }

    if (estado.anteriores.isNotEmpty()) {
        Section({ classes("panel") }) {
            H2 { Text("Historial") }
            Div({ classes("lista-citas") }) { estado.anteriores.forEach { TarjetaCita(it) {} } }
        }
    }
}

@Composable
private fun TarjetaCita(cita: Cita, acciones: @Composable () -> Unit) {
    val (_, mes, dia) = cita.fecha.split("-")
    Div({ classes("tarjeta-cita", "borde-${cita.estado.lowercase()}") }) {
        Div({ classes("bloque-fecha"); attr("aria-hidden", "true") }) {
            Span({ classes("bloque-dia") }) { Text(dia.toInt().toString()) }
            Span({ classes("bloque-mes") }) { Text(Formato.nombreMes(mes.toInt()).take(3)) }
        }
        Div({ classes("tarjeta-cita-cuerpo") }) {
            Div({ classes("tarjeta-cita-cabecera") }) {
                H3 { Text(cita.servicioNombre) }
                ChipEstado(cita.estado)
            }
            P { Text("${Formato.fecha(cita.fecha).replaceFirstChar { it.uppercase() }} · ${Formato.hora(cita.hora)}") }
            P({ classes("detalle") }) { Text("Con ${cita.barberoNombre} · ${Formato.precio(cita.servicioPrecio)}") }
            acciones()
        }
    }
}

// --------------------------- Agenda del día ----------------------------

@Composable
fun PantallaAgenda(controlador: ControladorAgenda) {
    val estado by controlador.estado.collectAsState()
    val scope = rememberCoroutineScope()
    var aCancelar by remember { mutableStateOf<Cita?>(null) }
    LaunchedEffect(Unit) { controlador.cargar() }

    aCancelar?.let { cita ->
        ModalConfirmacion(
            titulo = "¿Cancelar la cita de ${cita.clienteNombre}?",
            mensaje = "${cita.servicioNombre} con ${cita.barberoNombre} (${Formato.hora(cita.hora)}). Esta acción no se puede deshacer.",
            textoConfirmar = "Sí, cancelar cita",
            peligro = true,
            procesando = estado.procesando == cita.id,
            onConfirmar = { scope.launch { controlador.cambiarEstado(cita.id, "CANCELADA"); aCancelar = null } },
            onCancelar = { aCancelar = null },
        )
    }

    Section({ classes("panel") }) {
        Div({ classes("agenda-cabecera") }) {
            NavegadorDias(estado.fecha) { f -> scope.launch { controlador.cambiarFecha(f) } }
            Div({ classes("conteos"); attr("aria-label", "Resumen del día") }) {
                ReglasCita.ESTADOS.forEach { e ->
                    Span({ classes("chip-estado", "estado-${e.lowercase()}") }) { Text("${Formato.estado(e)}: ${estado.conteo[e] ?: 0}") }
                }
                Span({ classes("ingresos") }) { Text("Ingresos atendidos: ${Formato.precio(estado.ingresosAtendidos)}") }
            }
        }

        Alerta(estado.mensajeError)
        Cargando(estado.cargando)

        if (estado.citas.isEmpty() && !estado.cargando) {
            Div({ classes("vacio") }) {
                Span({ classes("vacio-icono"); attr("aria-hidden", "true") }) { Text("✂") }
                P { Text("No hay citas para este día.") }
            }
        } else {
            Div({ classes("tabla-contenedor") }) {
                Table({ classes("tabla") }) {
                    Thead {
                        Tr {
                            listOf("Hora", "Cliente", "Teléfono", "Servicio", "Barbero", "Estado", "Acciones").forEach {
                                Th({ attr("scope", "col") }) { Text(it) }
                            }
                        }
                    }
                    Tbody {
                        estado.citas.forEach { cita ->
                            Tr {
                                Td { Text(Formato.hora(cita.hora)) }
                                Td { Text(cita.clienteNombre) }
                                Td { Text(cita.clienteTelefono) }
                                Td { Text("${cita.servicioNombre} (${Formato.precio(cita.servicioPrecio)})") }
                                Td { Text(cita.barberoNombre) }
                                Td { ChipEstado(cita.estado) }
                                Td { Div({ classes("acciones") }) {
                                    ReglasCita.accionesAdmin(cita.estado).forEach { nuevo ->
                                        Button({
                                            type(ButtonType.Button)
                                            classes("boton", if (nuevo == "CANCELADA") "boton-peligro" else "boton-secundario")
                                            attr("aria-label", "${ReglasCita.verbo(nuevo)} cita de ${cita.clienteNombre} a las ${Formato.hora(cita.hora)}")
                                            if (estado.procesando == cita.id) disabled()
                                            onClick {
                                                if (nuevo == "CANCELADA") aCancelar = cita
                                                else scope.launch { controlador.cambiarEstado(cita.id, nuevo) }
                                            }
                                        }) { Text(ReglasCita.verbo(nuevo)) }
                                    }
                                } }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** "‹ Hoy ›" + fecha legible que abre el calendario en un modal (el admin puede ver días pasados). */
@Composable
private fun NavegadorDias(fecha: String, onCambiar: (String) -> Unit) {
    var calendarioAbierto by remember { mutableStateOf(false) }
    val hoy = fechaColombia()

    Div({ classes("navegador-dias") }) {
        Button({
            type(ButtonType.Button); classes("calendario-nav"); attr("aria-label", "Día anterior")
            onClick { onCambiar(Calendario.sumarDias(fecha, -1)) }
        }) { Text("‹") }
        Button({
            type(ButtonType.Button); classes("fecha-boton")
            attr("aria-label", "Elegir fecha. Fecha actual: ${Formato.fecha(fecha)}")
            onClick { calendarioAbierto = true }
        }) {
            Span({ classes("fecha-boton-texto") }) { Text(Formato.fecha(fecha).replaceFirstChar { it.uppercase() }) }
            Span({ classes("fecha-boton-icono"); attr("aria-hidden", "true") }) { Text("▾") }
        }
        Button({
            type(ButtonType.Button); classes("calendario-nav"); attr("aria-label", "Día siguiente")
            onClick { onCambiar(Calendario.sumarDias(fecha, 1)) }
        }) { Text("›") }
        Button({
            type(ButtonType.Button); classes("boton", "boton-secundario")
            if (fecha == hoy) disabled()
            onClick { onCambiar(hoy) }
        }) { Text("Hoy") }
    }

    if (calendarioAbierto) {
        Modal("Elegir fecha", onCerrar = { calendarioAbierto = false }, ancho = "modal-pequeno") {
            Div({ classes("modal-cuerpo") }) {
                SelectorFecha(
                    id = "agenda-calendario", etiqueta = "Día de la agenda", fecha = fecha, hoy = hoy, permitirPasado = true,
                    onElegir = { f -> calendarioAbierto = false; onCambiar(f) },
                )
            }
        }
    }
}
