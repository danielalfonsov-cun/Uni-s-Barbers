package com.unisbarbers.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.unisbarbers.web.api.ServicioCatalogo
import com.unisbarbers.web.api.ServicioCitas
import com.unisbarbers.web.api.Sesion
import com.unisbarbers.web.catalogo.ControladorCatalogo
import com.unisbarbers.web.citas.ControladorAgenda
import com.unisbarbers.web.citas.ControladorAgendar
import com.unisbarbers.web.citas.ControladorMisCitas
import com.unisbarbers.web.comun.Mensajes
import com.unisbarbers.web.login.ControladorLogin
import com.unisbarbers.web.navegacion.Navegacion
import com.unisbarbers.web.navegacion.Seccion
import com.unisbarbers.web.registro.ControladorRegistro
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Header
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Main
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

/** Clientes REST que usan las pantallas (se crean una vez en Main.kt). */
class Dependencias(val catalogo: ServicioCatalogo, val citas: ServicioCitas)

@Composable
fun App(login: ControladorLogin, registro: ControladorRegistro, dependencias: Dependencias) {
    val estado by login.estado.collectAsState()
    var modoRegistro by remember { mutableStateOf(false) }
    val sesion = estado.sesion

    if (sesion == null) {
        PantallaAcceso(login, registro, modoRegistro) { modoRegistro = it }
    } else {
        // key: al cambiar de usuario se reinicia la sección elegida
        androidx.compose.runtime.key(sesion.usuarioId) {
            Marco(
                sesion, dependencias,
                onCerrarSesion = { modoRegistro = false; login.cerrarSesion() },
                onExpirar = { modoRegistro = false; login.cerrarSesion(Mensajes.SESION_EXPIRADA) },
            )
        }
    }
}

/** Estructura común de la sesión: barra superior con menú del rol + contenido. */
@Composable
private fun Marco(sesion: Sesion, dependencias: Dependencias, onCerrarSesion: () -> Unit, onExpirar: () -> Unit) {
    var seccion by remember { mutableStateOf(Navegacion.inicial(sesion.rol)) }
    val catalogo = remember { ControladorCatalogo(dependencias.catalogo) }
    val agendar = remember { ControladorAgendar(dependencias.catalogo, dependencias.citas, sesion, alExpirar = onExpirar) }
    val misCitas = remember { ControladorMisCitas(dependencias.citas, sesion, alExpirar = onExpirar) }
    val agenda = remember { ControladorAgenda(dependencias.citas, sesion, alExpirar = onExpirar) }
    val actual = Navegacion.permitida(sesion.rol, seccion)

    Header({ classes("barra") }) {
        Div({ classes("barra-contenido") }) {
            Span({ classes("barra-marca") }) { Text("Uni's Barbers") }
            Nav({ attr("aria-label", "Menú principal") }) {
                Ul({ classes("menu") }) {
                    Navegacion.menuPara(sesion.rol).forEach { opcion ->
                        Li {
                            Button({
                                type(ButtonType.Button)
                                classes("menu-opcion")
                                if (opcion == actual) attr("aria-current", "page")
                                onClick { seccion = opcion }
                            }) { Text(opcion.titulo) }
                        }
                    }
                }
            }
            Div({ classes("barra-usuario") }) {
                Span({ classes("barra-nombre") }) { Text(sesion.nombre) }
                Span({ classes("chip-rol") }) { Text(if (sesion.esAdmin) "Administrador" else "Cliente") }
                Button({
                    type(ButtonType.Button)
                    classes("boton", "boton-barra")
                    onClick { onCerrarSesion() }
                }) { Text("Cerrar sesión") }
            }
        }
        Div({ classes("poste"); attr("aria-hidden", "true") })
    }

    Main({ classes("contenido") }) {
        H1({ classes("titulo-seccion") }) { Text(actual.titulo) }
        when (actual) {
            Seccion.CATALOGO -> PantallaCatalogo(catalogo) { servicioId ->
                agendar.nuevaCita()
                agendar.elegirServicio(servicioId)
                seccion = Seccion.AGENDAR
            }
            Seccion.AGENDAR -> PantallaAgendar(agendar) { agendar.nuevaCita(); seccion = Seccion.MIS_CITAS }
            Seccion.MIS_CITAS -> PantallaMisCitas(misCitas) { seccion = Seccion.AGENDAR }
            Seccion.AGENDA -> PantallaAgenda(agenda)
            else -> EnConstruccion(actual)
        }
    }
}

@Composable
private fun EnConstruccion(seccion: Seccion) {
    Div({ classes("panel") }) {
        H2 { Text("En construcción") }
        P { Text("La sección «${seccion.titulo}» estará disponible pronto.") }
    }
}
