package com.unisbarbers.web.login

/** Errores por campo del formulario; null significa que el campo está bien. */
data class ErroresLogin(val email: String? = null, val password: String? = null) {
    val esValido: Boolean get() = email == null && password == null
}

/** Validación de formato en la Capa de Presentación (G5); las credenciales las valida el backend. */
object ValidadorLogin {

    private val FORMATO_CORREO = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    fun validar(email: String, password: String): ErroresLogin {
        val correo = email.trim()
        return ErroresLogin(
            email = when {
                correo.isEmpty() -> "Ingresa tu correo."
                !FORMATO_CORREO.matches(correo) -> "El correo no tiene un formato válido."
                else -> null
            },
            password = if (password.isEmpty()) "Ingresa tu contraseña." else null,
        )
    }
}
