package com.unisbarbers.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.unisbarbers.web.api.Sesion
import com.unisbarbers.web.login.ControladorLogin
import com.unisbarbers.web.login.EstadoLogin
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.EmailInput
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.Main
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.PasswordInput
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun App(controlador: ControladorLogin) {
    val estado by controlador.estado.collectAsState()
    val sesion = estado.sesion

    Main({ classes("pagina") }) {
        Div({ classes("tarjeta") }) {
            Div({ classes("poste"); attr("aria-hidden", "true") })
            H1({ classes("marca") }) { Text("Uni's Barbers") }

            if (sesion == null) {
                FormularioLogin(estado, controlador)
            } else {
                Bienvenida(sesion, onCerrarSesion = controlador::cerrarSesion)
            }
        }
    }
}

@Composable
private fun FormularioLogin(estado: EstadoLogin, controlador: ControladorLogin) {
    val scope = rememberCoroutineScope()

    P({ classes("subtitulo") }) { Text("Ingresa para agendar tu cita") }

    Form(attrs = {
        attr("novalidate", "") // la validación la hace ValidadorLogin, con mensajes propios
        onSubmit { evento ->
            evento.preventDefault()
            scope.launch { controlador.enviar() }
        }
    }) {
        Campo(id = "email", etiqueta = "Correo", error = estado.errores.email) {
            EmailInput(estado.email) {
                id("email")
                attr("autocomplete", "username")
                atributosDeError("email", estado.errores.email)
                onInput { controlador.cambiarEmail(it.value) }
            }
        }

        Campo(id = "password", etiqueta = "Contraseña", error = estado.errores.password) {
            PasswordInput(estado.password) {
                id("password")
                attr("autocomplete", "current-password")
                atributosDeError("password", estado.errores.password)
                onInput { controlador.cambiarPassword(it.value) }
            }
        }

        estado.mensajeError?.let { mensaje ->
            Div({ classes("alerta"); attr("role", "alert") }) { Text(mensaje) }
        }

        Button({
            type(ButtonType.Submit)
            classes("boton", "boton-primario")
            if (estado.cargando) {
                disabled()
                attr("aria-busy", "true")
            }
        }) {
            Text(if (estado.cargando) "Ingresando…" else "Ingresar")
        }
    }
}

@Composable
private fun Campo(id: String, etiqueta: String, error: String?, entrada: @Composable () -> Unit) {
    Div({ classes("campo") }) {
        Label(forId = id) { Text(etiqueta) }
        entrada()
        if (error != null) {
            P({ id("$id-error"); classes("error-campo") }) { Text(error) }
        }
    }
}

private fun org.jetbrains.compose.web.attributes.AttrsScope<*>.atributosDeError(id: String, error: String?) {
    if (error != null) {
        attr("aria-invalid", "true")
        attr("aria-describedby", "$id-error")
    }
}

@Composable
private fun Bienvenida(sesion: Sesion, onCerrarSesion: () -> Unit) {
    P({ classes("saludo") }) { Text("Hola, ${sesion.nombre}") }
    P {
        Span({ classes("chip-rol") }) { Text(if (sesion.rol == "ADMIN") "Administrador" else "Cliente") }
    }
    P({ classes("subtitulo") }) { Text("Iniciaste sesión correctamente. Pronto podrás agendar tu cita aquí.") }
    Button({
        type(ButtonType.Button)
        classes("boton", "boton-secundario")
        onClick { onCerrarSesion() }
    }) { Text("Cerrar sesión") }
}
