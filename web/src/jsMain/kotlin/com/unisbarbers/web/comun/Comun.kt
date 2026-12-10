package com.unisbarbers.web.comun

import com.unisbarbers.web.api.Resultado

/** Textos que se repiten en varias pantallas. */
object Mensajes {
    const val SIN_CONEXION = "No se pudo conectar con el servidor. Verifica que el backend esté encendido."
    const val SESION_EXPIRADA = "Tu sesión expiró. Ingresa de nuevo."
}

/** Reglas de formato compartidas por los formularios. */
object Validaciones {
    private val FORMATO_CORREO = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    /** Devuelve el mensaje de error del correo o null si es válido. */
    fun correo(email: String): String? {
        val correo = email.trim()
        return when {
            correo.isEmpty() -> "Ingresa tu correo."
            !FORMATO_CORREO.matches(correo) -> "El correo no tiene un formato válido."
            else -> null
        }
    }
}

/** Mensaje para mostrar cuando una llamada no tuvo éxito (null si fue exitosa). */
fun Resultado<*>.mensajeDeFallo(): String? = when (this) {
    is Resultado.Exito -> null
    is Resultado.Error -> mensaje
    Resultado.SinConexion -> Mensajes.SIN_CONEXION
    Resultado.SesionExpirada -> Mensajes.SESION_EXPIRADA
}
