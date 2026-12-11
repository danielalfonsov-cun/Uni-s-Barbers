package com.unisbarbers.web.login

import com.unisbarbers.web.api.ResultadoLogin
import com.unisbarbers.web.api.Sesion
import com.unisbarbers.web.api.ServicioLogin
import com.unisbarbers.web.comun.Mensajes
import com.unisbarbers.web.sesion.RepositorioSesion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** Todo lo que la pantalla de login necesita para dibujarse. */
data class EstadoLogin(
    val email: String = "",
    val password: String = "",
    val errores: ErroresLogin = ErroresLogin(),
    val cargando: Boolean = false,
    val mensajeError: String? = null,
    val sesion: Sesion? = null,
)

/**
 * Lógica de la pantalla de login, sin HTML: la vista solo lee [estado] y llama
 * a estos métodos. Por eso se puede probar sin navegador.
 */
class ControladorLogin(
    private val servicio: ServicioLogin,
    private val sesiones: RepositorioSesion,
) {
    private val _estado = MutableStateFlow(EstadoLogin(sesion = sesiones.cargar()))
    val estado: StateFlow<EstadoLogin> = _estado

    fun cambiarEmail(valor: String) =
        _estado.update { it.copy(email = valor, errores = it.errores.copy(email = null), mensajeError = null) }

    fun cambiarPassword(valor: String) =
        _estado.update { it.copy(password = valor, errores = it.errores.copy(password = null), mensajeError = null) }

    suspend fun enviar() {
        val actual = _estado.value
        if (actual.cargando) return

        val errores = ValidadorLogin.validar(actual.email, actual.password)
        if (!errores.esValido) {
            _estado.update { it.copy(errores = errores) }
            return
        }

        _estado.update { it.copy(cargando = true, mensajeError = null) }
        val resultado = servicio.login(actual.email.trim(), actual.password)
        if (resultado is ResultadoLogin.Exito) sesiones.guardar(resultado.sesion)
        _estado.update { estado ->
            when (resultado) {
                is ResultadoLogin.Exito ->
                    estado.copy(cargando = false, sesion = resultado.sesion, password = "")
                ResultadoLogin.CredencialesInvalidas ->
                    estado.copy(cargando = false, mensajeError = "Correo o contraseña incorrectos.")
                ResultadoLogin.SinConexion ->
                    estado.copy(cargando = false, mensajeError = Mensajes.SIN_CONEXION)
                is ResultadoLogin.ErrorServidor ->
                    estado.copy(cargando = false, mensajeError = resultado.mensaje)
            }
        }
    }

    /** Usado por el registro: la cuenta nueva entra directamente. */
    fun iniciarSesion(sesion: Sesion) {
        sesiones.guardar(sesion)
        _estado.value = EstadoLogin(sesion = sesion)
    }

    /** [motivo] se muestra en el formulario (por ejemplo, cuando la sesión expiró). */
    fun cerrarSesion(motivo: String? = null) {
        sesiones.cerrar()
        _estado.value = EstadoLogin(mensajeError = motivo)
    }
}
