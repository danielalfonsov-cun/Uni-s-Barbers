package com.unisbarbers.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.unisbarbers.web.login.ControladorLogin
import com.unisbarbers.web.login.EstadoLogin
import com.unisbarbers.web.registro.ControladorRegistro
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
import org.jetbrains.compose.web.dom.Main
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.PasswordInput
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.TextInput

/** Pantalla de acceso: login o registro de cliente nuevo. */
@Composable
fun PantallaAcceso(
    login: ControladorLogin,
    registro: ControladorRegistro,
    modoRegistro: Boolean,
    onCambiarModo: (Boolean) -> Unit,
) {
    Main({ classes("pagina-acceso") }) {
        Div({ classes("tarjeta") }) {
            Div({ classes("poste"); attr("aria-hidden", "true") })
            H1({ classes("marca") }) { Text("Uni's Barbers") }

            if (modoRegistro) {
                FormularioRegistro(registro)
                EnlaceModo("¿Ya tienes cuenta?", "Ingresa") { onCambiarModo(false) }
            } else {
                val estado by login.estado.collectAsState()
                FormularioLogin(estado, login)
                EnlaceModo("¿No tienes cuenta?", "Regístrate") { onCambiarModo(true) }
            }
        }
    }
}

@Composable
private fun EnlaceModo(pregunta: String, accion: String, onClick: () -> Unit) {
    P({ classes("cambio-modo") }) {
        Text("$pregunta ")
        Button({ type(ButtonType.Button); classes("enlace"); onClick { onClick() } }) { Text(accion) }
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

        Alerta(estado.mensajeError)
        BotonEnviar(estado.cargando, "Ingresar", "Ingresando…")
    }
}

@Composable
private fun FormularioRegistro(controlador: ControladorRegistro) {
    val estado by controlador.estado.collectAsState()
    val scope = rememberCoroutineScope()
    val e = estado.errores

    P({ classes("subtitulo") }) { Text("Crea tu cuenta de cliente") }

    Form(attrs = {
        attr("novalidate", "")
        onSubmit { evento ->
            evento.preventDefault()
            scope.launch { controlador.enviar() }
        }
    }) {
        Campo("reg-nombre", "Nombre completo", e.nombre) {
            TextInput(estado.nombre) {
                id("reg-nombre"); attr("autocomplete", "name")
                atributosDeError("reg-nombre", e.nombre)
                onInput { controlador.cambiarNombre(it.value) }
            }
        }
        Campo("reg-email", "Correo", e.email) {
            EmailInput(estado.email) {
                id("reg-email"); attr("autocomplete", "email")
                atributosDeError("reg-email", e.email)
                onInput { controlador.cambiarEmail(it.value) }
            }
        }
        Campo("reg-password", "Contraseña (mínimo 6 caracteres)", e.password) {
            PasswordInput(estado.password) {
                id("reg-password"); attr("autocomplete", "new-password")
                atributosDeError("reg-password", e.password)
                onInput { controlador.cambiarPassword(it.value) }
            }
        }
        Campo("reg-confirmacion", "Repite la contraseña", e.confirmacion) {
            PasswordInput(estado.confirmacion) {
                id("reg-confirmacion"); attr("autocomplete", "new-password")
                atributosDeError("reg-confirmacion", e.confirmacion)
                onInput { controlador.cambiarConfirmacion(it.value) }
            }
        }

        Alerta(estado.mensajeError)
        BotonEnviar(estado.cargando, "Crear cuenta", "Creando cuenta…")
    }
}

@Composable
fun BotonEnviar(cargando: Boolean, texto: String, textoCargando: String) {
    Button({
        type(ButtonType.Submit)
        classes("boton", "boton-primario", "boton-ancho")
        if (cargando) {
            disabled()
            attr("aria-busy", "true")
        }
    }) {
        Text(if (cargando) textoCargando else texto)
    }
}
