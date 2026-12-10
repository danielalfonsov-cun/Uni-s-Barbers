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

/** Presentación de datos para personas (pesos colombianos, hora de 12 h, fechas en español). */
object Formato {

    private val DIAS = listOf("domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado")
    private val MESES = listOf(
        "enero", "febrero", "marzo", "abril", "mayo", "junio",
        "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
    )

    /** 25000 → "$25.000" */
    fun precio(valor: Int): String = "$" + valor.toString().reversed().chunked(3).joinToString(".").reversed()

    fun duracion(minutos: Int): String = "$minutos min"

    /** "17:00" → "5:00 p. m." */
    fun hora(hhmm: String): String {
        val (h, m) = hhmm.split(":").map { it.toInt() }
        val h12 = if (h % 12 == 0) 12 else h % 12
        return "$h12:${m.toString().padStart(2, '0')} ${if (h < 12) "a. m." else "p. m."}"
    }

    /** "2026-12-18" → "viernes 18 de diciembre de 2026" */
    fun fecha(iso: String): String {
        val (a, m, d) = iso.split("-").map { it.toInt() }
        return "${DIAS[diaSemana(a, m, d)]} $d de ${MESES[m - 1]} de $a"
    }

    fun estado(estado: String): String = estado.lowercase().replaceFirstChar { it.uppercase() }

    /** Algoritmo de Sakamoto: 0 = domingo. */
    private fun diaSemana(anio: Int, mes: Int, dia: Int): Int {
        val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
        val y = if (mes < 3) anio - 1 else anio
        return (y + y / 4 - y / 100 + y / 400 + t[mes - 1] + dia) % 7
    }
}

/** Desfase de Colombia respecto a UTC (no tiene horario de verano). Igual que ZONA_HORARIA del backend. */
private const val DESFASE_COLOMBIA_MS = -5 * 60 * 60 * 1000.0

/** Fecha "AAAA-MM-DD" en Colombia, sin depender de la zona horaria del navegador. */
fun fechaColombia(epochMs: Double = kotlin.js.Date.now()): String =
    kotlin.js.Date(epochMs + DESFASE_COLOMBIA_MS).toISOString().substring(0, 10)

/** Reglas de comportamiento de las ventanas modales (accesibilidad, WAI-ARIA dialog). */
object ReglasModal {

    /** Índice del siguiente control al pulsar Tab: el foco circula sin salir del modal. */
    fun siguienteFoco(actual: Int, total: Int, haciaAtras: Boolean): Int = when {
        actual < 0 -> if (haciaAtras) total - 1 else 0
        haciaAtras -> (actual - 1 + total) % total
        else -> (actual + 1) % total
    }

    /** Clic afuera cierra solo si se presionó y se soltó sobre el fondo oscurecido. */
    fun cierraPorClic(presionoEnFondo: Boolean, soltoEnFondo: Boolean) = presionoEnFondo && soltoEnFondo
}
