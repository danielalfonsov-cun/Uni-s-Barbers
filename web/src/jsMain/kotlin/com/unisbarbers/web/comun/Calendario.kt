package com.unisbarbers.web.comun

private fun dos(n: Int) = n.toString().padStart(2, '0')

/** Un mes del calendario (mes 1..12). */
data class Mes(val anio: Int, val mes: Int) {
    fun siguiente() = if (mes == 12) Mes(anio + 1, 1) else Mes(anio, mes + 1)
    fun anterior() = if (mes == 1) Mes(anio - 1, 12) else Mes(anio, mes - 1)
    val titulo: String get() = Formato.nombreMes(mes).replaceFirstChar { it.uppercase() } + " $anio"

    /** Texto ISO "AAAA-MM" (ordena cronológicamente). */
    private val clave get() = "$anio-${dos(mes)}"
    operator fun compareTo(otro: Mes) = clave.compareTo(otro.clave)

    companion object {
        fun de(fechaIso: String): Mes = fechaIso.split("-").let { Mes(it[0].toInt(), it[1].toInt()) }
    }
}

data class DiaCalendario(val fecha: String, val dia: Int, val habilitado: Boolean, val esHoy: Boolean)

data class GrupoHoras(val titulo: String, val horas: List<String>)

/** Lógica del selector de fecha y de las horas en chips (sin HTML, para poder probarla). */
object Calendario {

    val DIAS_CORTOS = listOf("Lu", "Ma", "Mi", "Ju", "Vi", "Sá", "Do")

    fun esBisiesto(anio: Int) = (anio % 4 == 0 && anio % 100 != 0) || anio % 400 == 0

    fun diasDelMes(anio: Int, mes: Int) = when (mes) {
        2 -> if (esBisiesto(anio)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    /** Día de la semana con el algoritmo de Sakamoto: 0 = domingo … 6 = sábado. */
    fun diaSemana(anio: Int, mes: Int, dia: Int): Int {
        val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
        val y = if (mes < 3) anio - 1 else anio
        return (y + y / 4 - y / 100 + y / 400 + t[mes - 1] + dia) % 7
    }

    fun fecha(anio: Int, mes: Int, dia: Int) = "$anio-${dos(mes)}-${dos(dia)}"

    /** Semanas del mes, de lunes a domingo; null = casilla vacía antes del 1 o después del último día. */
    fun semanas(mes: Mes, hoy: String, permitirPasado: Boolean = false): List<List<DiaCalendario?>> {
        val huecoInicial = (diaSemana(mes.anio, mes.mes, 1) + 6) % 7 // lunes = 0
        val casillas = MutableList<DiaCalendario?>(huecoInicial) { null }
        for (d in 1..diasDelMes(mes.anio, mes.mes)) {
            val f = fecha(mes.anio, mes.mes, d)
            casillas += DiaCalendario(f, d, habilitado = permitirPasado || f >= hoy, esHoy = f == hoy)
        }
        while (casillas.size % 7 != 0) casillas += null
        return casillas.chunked(7)
    }

    fun puedeRetroceder(mes: Mes, hoy: String, permitirPasado: Boolean) = permitirPasado || mes > Mes.de(hoy)

    fun sumarDias(fechaIso: String, dias: Int): String {
        var (a, m, d) = fechaIso.split("-").map { it.toInt() }
        repeat(kotlin.math.abs(dias)) {
            if (dias > 0) {
                if (d < diasDelMes(a, m)) d++ else { d = 1; if (m < 12) m++ else { m = 1; a++ } }
            } else {
                if (d > 1) d-- else { if (m > 1) m-- else { m = 12; a-- }; d = diasDelMes(a, m) }
            }
        }
        return fecha(a, m, d)
    }

    /** Agrupa las horas "HH:MM" en Mañana (< 12), Tarde (12–17) y Noche (≥ 18), sin grupos vacíos. */
    fun agruparHoras(horas: List<String>): List<GrupoHoras> {
        fun h(x: String) = x.substringBefore(":").toInt()
        return listOf(
            GrupoHoras("Mañana", horas.filter { h(it) < 12 }),
            GrupoHoras("Tarde", horas.filter { h(it) in 12..17 }),
            GrupoHoras("Noche", horas.filter { h(it) >= 18 }),
        ).filter { it.horas.isNotEmpty() }
    }
}
