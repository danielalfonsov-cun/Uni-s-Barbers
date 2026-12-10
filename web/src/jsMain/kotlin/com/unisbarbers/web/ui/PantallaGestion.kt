package com.unisbarbers.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.unisbarbers.web.api.Barbero
import androidx.compose.runtime.rememberCoroutineScope
import com.unisbarbers.web.comun.Formato
import com.unisbarbers.web.gestion.ControladorGestion
import com.unisbarbers.web.gestion.EstadoGestion
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.H3
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Table
import org.jetbrains.compose.web.dom.Tbody
import org.jetbrains.compose.web.dom.Td
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.TextInput
import org.jetbrains.compose.web.dom.Th
import org.jetbrains.compose.web.dom.Thead
import org.jetbrains.compose.web.dom.Tr

@Composable
fun PantallaGestion(controlador: ControladorGestion) {
    val estado by controlador.estado.collectAsState()
    LaunchedEffect(Unit) { controlador.cargar() }

    estado.aviso?.let { Aviso(it) }
    Alerta(estado.mensajeError)
    Cargando(estado.cargando)

    Div({ classes("gestion") }) {
        GestionBarberos(estado, controlador)
        GestionServicios(estado, controlador)
    }
}

@Composable
private fun Encabezados(vararg titulos: String) = Thead {
    Tr { titulos.forEach { Th({ attr("scope", "col") }) { Text(it) } } }
}

@Composable
private fun GestionBarberos(estado: EstadoGestion, c: ControladorGestion) {
    val scope = rememberCoroutineScope()
    val f = estado.formBarbero
    var aDesactivar by remember { mutableStateOf<Barbero?>(null) }

    aDesactivar?.let { b ->
        ModalConfirmacion(
            titulo = "¿Desactivar a ${b.nombre}?",
            mensaje = "Dejará de aparecer en el catálogo y no recibirá citas nuevas. Sus citas ya agendadas se conservan y puedes activarlo de nuevo cuando quieras.",
            textoConfirmar = "Sí, desactivar",
            peligro = true,
            procesando = estado.guardando,
            onConfirmar = { scope.launch { c.alternarActivo(b); aDesactivar = null } },
            onCancelar = { aDesactivar = null },
        )
    }

    Section({ classes("panel") }) {
        H2 { Text("Barberos") }
        Div({ classes("tabla-contenedor") }) {
            Table({ classes("tabla") }) {
                Encabezados("Nombre", "Especialidad", "Estado", "Acciones")
                Tbody {
                    estado.barberos.forEach { b ->
                        Tr {
                            Td { Text(b.nombre) }
                            Td { Text(b.especialidad) }
                            Td {
                                Span({ classes("chip-estado", if (b.activo) "estado-atendida" else "estado-cancelada") }) {
                                    Text(if (b.activo) "Activo" else "Inactivo")
                                }
                            }
                            Td {
                                Div({ classes("acciones") }) {
                                    Button({
                                        type(ButtonType.Button); classes("boton", "boton-secundario")
                                        attr("aria-label", "Editar a ${b.nombre}")
                                        onClick { c.editarBarbero(b) }
                                    }) { Text("Editar") }
                                    Button({
                                        type(ButtonType.Button); classes("boton", if (b.activo) "boton-peligro" else "boton-secundario")
                                        attr("aria-label", "${if (b.activo) "Desactivar" else "Activar"} a ${b.nombre}")
                                        if (estado.guardando) disabled()
                                        onClick { if (b.activo) aDesactivar = b else scope.launch { c.alternarActivo(b) } }
                                    }) { Text(if (b.activo) "Desactivar" else "Activar") }
                                }
                            }
                        }
                    }
                }
            }
        }

        Form(attrs = {
            classes("subformulario"); attr("novalidate", "")
            onSubmit { e -> e.preventDefault(); scope.launch { c.guardarBarbero() } }
        }) {
            H3 { Text(if (f.id == null) "Nuevo barbero" else "Editar barbero") }
            Div({ classes("fila") }) {
                Campo("gb-nombre", "Nombre", f.errores.nombre) {
                    TextInput(f.nombre) {
                        id("gb-nombre"); atributosDeError("gb-nombre", f.errores.nombre)
                        onInput { c.cambiarBarbero(nombre = it.value) }
                    }
                }
                Campo("gb-especialidad", "Especialidad", f.errores.especialidad) {
                    TextInput(f.especialidad) {
                        id("gb-especialidad"); atributosDeError("gb-especialidad", f.errores.especialidad)
                        onInput { c.cambiarBarbero(especialidad = it.value) }
                    }
                }
            }
            BotonesFormulario(editando = f.id != null, guardando = estado.guardando, onCancelar = { c.cancelarBarbero() })
        }
    }
}

@Composable
private fun GestionServicios(estado: EstadoGestion, c: ControladorGestion) {
    val scope = rememberCoroutineScope()
    val f = estado.formServicio

    Section({ classes("panel") }) {
        H2 { Text("Servicios") }
        Div({ classes("tabla-contenedor") }) {
            Table({ classes("tabla") }) {
                Encabezados("Nombre", "Duración", "Precio", "Acciones")
                Tbody {
                    estado.servicios.forEach { s ->
                        Tr {
                            Td { Text(s.nombre) }
                            Td { Text(Formato.duracion(s.duracionMin)) }
                            Td { Text(Formato.precio(s.precio)) }
                            Td {
                                Button({
                                    type(ButtonType.Button); classes("boton", "boton-secundario")
                                    attr("aria-label", "Editar ${s.nombre}")
                                    onClick { c.editarServicio(s) }
                                }) { Text("Editar") }
                            }
                        }
                    }
                }
            }
        }

        Form(attrs = {
            classes("subformulario"); attr("novalidate", "")
            onSubmit { e -> e.preventDefault(); scope.launch { c.guardarServicio() } }
        }) {
            H3 { Text(if (f.id == null) "Nuevo servicio" else "Editar servicio") }
            Campo("gs-nombre", "Nombre", f.errores.nombre) {
                TextInput(f.nombre) {
                    id("gs-nombre"); atributosDeError("gs-nombre", f.errores.nombre)
                    onInput { c.cambiarServicio(nombre = it.value) }
                }
            }
            Div({ classes("fila") }) {
                Campo("gs-duracion", "Duración (minutos)", f.errores.duracion) {
                    TextInput(f.duracion) {
                        id("gs-duracion"); attr("inputmode", "numeric"); atributosDeError("gs-duracion", f.errores.duracion)
                        onInput { c.cambiarServicio(duracion = it.value) }
                    }
                }
                Campo("gs-precio", "Precio (COP)", f.errores.precio) {
                    TextInput(f.precio) {
                        id("gs-precio"); attr("inputmode", "numeric"); atributosDeError("gs-precio", f.errores.precio)
                        onInput { c.cambiarServicio(precio = it.value) }
                    }
                }
            }
            BotonesFormulario(editando = f.id != null, guardando = estado.guardando, onCancelar = { c.cancelarServicio() })
        }
    }
}

@Composable
private fun BotonesFormulario(editando: Boolean, guardando: Boolean, onCancelar: () -> Unit) {
    Div({ classes("acciones") }) {
        Button({
            type(ButtonType.Submit); classes("boton", "boton-primario")
            if (guardando) { disabled(); attr("aria-busy", "true") }
        }) { Text(if (editando) "Guardar cambios" else "Crear") }
        if (editando) {
            Button({ type(ButtonType.Button); classes("boton", "boton-secundario"); onClick { onCancelar() } }) { Text("Cancelar edición") }
        }
    }
}
