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
import org.jetbrains.compose.web.attributes.selected
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.attributes.value
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.DateInput
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Option
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Select
import org.jetbrains.compose.web.dom.TelInput
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.TextInput
import org.jetbrains.compose.web.dom.Ul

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
private fun FormularioAgendar(estado: EstadoAgendar, controlador: ControladorAgendar) {
    val scope = rememberCoroutineScope()
    val e = estado.errores
    Cargando(estado.cargando)

    Form(attrs = {
        classes("panel", "formulario")
        attr("novalidate", "")
        onSubmit { evento -> evento.preventDefault(); scope.launch { controlador.confirmar() } }
    }) {
        H2 { Text("1. ¿Qué te vas a hacer?") }
        Campo("ag-servicio", "Servicio", e.servicio) {
            Select({
                id("ag-servicio"); atributosDeError("ag-servicio", e.servicio)
                onChange { ev -> ev.value?.toIntOrNull()?.let { controlador.elegirServicio(it) } }
            }) {
                Option("", { if (estado.servicioId == null) selected() }) { Text("Elige un servicio") }
                estado.servicios.forEach { s ->
                    Option(s.id.toString(), { if (s.id == estado.servicioId) selected() }) {
                        Text("${s.nombre} · ${Formato.duracion(s.duracionMin)} · ${Formato.precio(s.precio)}")
                    }
                }
            }
        }

        H2 { Text("2. ¿Con quién y cuándo?") }
        Div({ classes("fila") }) {
            Campo("ag-barbero", "Barbero", e.barbero) {
                Select({
                    id("ag-barbero"); atributosDeError("ag-barbero", e.barbero)
                    onChange { ev -> ev.value?.toIntOrNull()?.let { scope.launch { controlador.elegirBarbero(it) } } }
                }) {
                    Option("", { if (estado.barberoId == null) selected() }) { Text("Elige un barbero") }
                    estado.barberos.forEach { b ->
                        Option(b.id.toString(), { if (b.id == estado.barberoId) selected() }) {
                            Text("${b.nombre} · ${b.especialidad}")
                        }
                    }
                }
            }
            Campo("ag-fecha", "Fecha", e.fecha) {
                DateInput(estado.fecha) {
                    id("ag-fecha"); attr("min", fechaColombia()); atributosDeError("ag-fecha", e.fecha)
                    onChange { ev -> scope.launch { controlador.elegirFecha(ev.value) } }
                }
            }
        }

        Horas(estado, onElegir = { controlador.elegirHora(it) })

        H2 { Text("3. Tus datos") }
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
                    atributosDeError("ag-telefono", e.telefono)
                    onInput { controlador.cambiarTelefono(it.value) }
                }
            }
        }

        Alerta(estado.mensajeError)
        BotonEnviar(estado.enviando, "Confirmar cita", "Agendando…")
    }
}

@Composable
private fun Horas(estado: EstadoAgendar, onElegir: (String) -> Unit) {
    Div({ classes("campo"); attr("role", "group"); attr("aria-labelledby", "ag-horas-titulo") }) {
        P({ id("ag-horas-titulo"); classes("etiqueta") }) {
            Text(if (estado.barberoId != null && estado.errores.fecha == null) "Horas libres del ${Formato.fecha(estado.fecha)}" else "Horas libres")
        }
        when {
            estado.barberoId == null -> P({ classes("detalle") }) { Text("Elige un barbero para ver sus horas libres.") }
            estado.cargandoHoras -> Cargando(true, "Buscando horas libres…")
            estado.errores.fecha != null -> Unit
            estado.horas.isEmpty() -> P({ classes("detalle") }) { Text("No quedan horas libres ese día. Prueba con otra fecha u otro barbero.") }
            else -> Div({ classes("horas") }) {
                estado.horas.forEach { h ->
                    Button({
                        type(ButtonType.Button)
                        classes("hora")
                        attr("aria-pressed", (h == estado.hora).toString())
                        onClick { onElegir(h) }
                    }) { Text(Formato.hora(h)) }
                }
            }
        }
        estado.errores.hora?.let { P({ id("ag-hora-error"); classes("error-campo"); attr("role", "alert") }) { Text(it) } }
    }
}

@Composable
private fun CitaConfirmada(cita: Cita, onVerMisCitas: () -> Unit, onOtra: () -> Unit) {
    Section({ classes("panel") }) {
        Aviso("¡Listo! Tu cita quedó agendada.")
        Ul({ classes("resumen") }) {
            Li { Text("Servicio: ${cita.servicioNombre} (${Formato.precio(cita.servicioPrecio)})") }
            Li { Text("Barbero: ${cita.barberoNombre}") }
            Li { Text("Fecha: ${Formato.fecha(cita.fecha)}, ${Formato.hora(cita.hora)}") }
            Li { Text("Estado: "); ChipEstado(cita.estado) }
        }
        Div({ classes("acciones") }) {
            Button({ type(ButtonType.Button); classes("boton", "boton-primario"); onClick { onVerMisCitas() } }) { Text("Ver mis citas") }
            Button({ type(ButtonType.Button); classes("boton", "boton-secundario"); onClick { onOtra() } }) { Text("Agendar otra") }
        }
    }
}
