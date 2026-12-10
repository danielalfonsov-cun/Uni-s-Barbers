package com.unisbarbers.web.login

import com.unisbarbers.web.comun.Validaciones

/** Errores por campo del formulario; null significa que el campo está bien. */
data class ErroresLogin(val email: String? = null, val password: String? = null) {
    val esValido: Boolean get() = email == null && password == null
}

/** Validación de formato en la Capa de Presentación (G5); las credenciales las valida el backend. */
object ValidadorLogin {

    fun validar(email: String, password: String): ErroresLogin = ErroresLogin(
        email = Validaciones.correo(email),
        password = if (password.isEmpty()) "Ingresa tu contraseña." else null,
    )
}
