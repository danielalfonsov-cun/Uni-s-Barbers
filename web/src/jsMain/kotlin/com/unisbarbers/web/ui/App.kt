package com.unisbarbers.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.unisbarbers.web.api.Sesion
import com.unisbarbers.web.login.ControladorLogin
import com.unisbarbers.web.registro.ControladorRegistro
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Main
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Composable
fun App(login: ControladorLogin, registro: ControladorRegistro) {
    val estado by login.estado.collectAsState()
    var modoRegistro by remember { mutableStateOf(false) }
    val sesion = estado.sesion

    if (sesion == null) {
        PantallaAcceso(login, registro, modoRegistro) { modoRegistro = it }
    } else {
        Bienvenida(sesion) { modoRegistro = false; login.cerrarSesion() }
    }
}

@Composable
private fun Bienvenida(sesion: Sesion, onCerrarSesion: () -> Unit) {
    Main({ classes("pagina-acceso") }) {
        Div({ classes("tarjeta") }) {
            Div({ classes("poste"); attr("aria-hidden", "true") })
            H1({ classes("marca") }) { Text("Uni's Barbers") }
            P({ classes("saludo") }) { Text("Hola, ${sesion.nombre}") }
            Button({
                type(ButtonType.Button)
                classes("boton", "boton-secundario", "boton-ancho")
                onClick { onCerrarSesion() }
            }) { Text("Cerrar sesión") }
        }
    }
}
