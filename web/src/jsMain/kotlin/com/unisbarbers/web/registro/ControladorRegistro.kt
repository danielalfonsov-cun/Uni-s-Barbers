package com.unisbarbers.web.registro

import com.unisbarbers.web.api.Resultado
import com.unisbarbers.web.api.ServicioRegistro
import com.unisbarbers.web.api.Sesion
import com.unisbarbers.web.comun.Validaciones
import com.unisbarbers.web.comun.mensajeDeFallo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class ErroresRegistro(
    val nombre: String? = null,
    val email: String? = null,
    val password: String? = null,
    val confirmacion: String? = null,
) {
    val esValido: Boolean get() = listOf(nombre, email, password, confirmacion).all { it == null }
}

/** Mismas reglas que el backend (AuthService.registrar_cliente) para avisar antes de enviar. */
object ValidadorRegistro {
    fun validar(nombre: String, email: String, password: String, confirmacion: String) = ErroresRegistro(
        nombre = if (nombre.trim().length < 2) "Escribe tu nombre (mínimo 2 letras)." else null,
        email = Validaciones.correo(email),
        password = if (password.length < 6) "La contraseña debe tener al menos 6 caracteres." else null,
        confirmacion = if (confirmacion != password) "Las contraseñas no coinciden." else null,
    )
}

data class EstadoRegistro(
    val nombre: String = "",
    val email: String = "",
    val password: String = "",
    val confirmacion: String = "",
    val errores: ErroresRegistro = ErroresRegistro(),
    val cargando: Boolean = false,
    val mensajeError: String? = null,
)

/** Registro de clientes: al crear la cuenta se inicia sesión con ella ([alIniciarSesion]). */
class ControladorRegistro(
    private val servicio: ServicioRegistro,
    private val alIniciarSesion: (Sesion) -> Unit,
) {
    private val _estado = MutableStateFlow(EstadoRegistro())
    val estado: StateFlow<EstadoRegistro> = _estado

    fun cambiarNombre(v: String) = _estado.update { it.copy(nombre = v, errores = it.errores.copy(nombre = null), mensajeError = null) }
    fun cambiarEmail(v: String) = _estado.update { it.copy(email = v, errores = it.errores.copy(email = null), mensajeError = null) }
    fun cambiarPassword(v: String) = _estado.update { it.copy(password = v, errores = it.errores.copy(password = null), mensajeError = null) }
    fun cambiarConfirmacion(v: String) = _estado.update { it.copy(confirmacion = v, errores = it.errores.copy(confirmacion = null), mensajeError = null) }

    suspend fun enviar() {
        val e = _estado.value
        if (e.cargando) return
        val errores = ValidadorRegistro.validar(e.nombre, e.email, e.password, e.confirmacion)
        if (!errores.esValido) {
            _estado.update { it.copy(errores = errores) }
            return
        }

        _estado.update { it.copy(cargando = true, mensajeError = null) }
        val resultado = servicio.registrar(e.nombre.trim(), e.email.trim(), e.password)
        if (resultado is Resultado.Exito) {
            _estado.value = EstadoRegistro()
            alIniciarSesion(resultado.valor)
        } else {
            _estado.update { it.copy(cargando = false, mensajeError = resultado.mensajeDeFallo()) }
        }
    }
}
