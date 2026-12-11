package com.unisbarbers.web.comun

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalendarioTest {

    private val hoy = "2026-12-10"

    @Test
    fun lasSemanasEmpiezanEnLunesYSeRellenanConVacios() {
        // El 1 de diciembre de 2026 es martes
        val semanas = Calendario.semanas(Mes(2026, 12), hoy)

        assertEquals(5, semanas.size)
        assertTrue(semanas.all { it.size == 7 })
        assertNull(semanas[0][0])
        assertEquals("2026-12-01", semanas[0][1]?.fecha)
        assertEquals(31, semanas[4][3]?.dia)
        assertNull(semanas[4][4])
    }

    @Test
    fun losDiasPasadosQuedanDeshabilitadosYHoySeMarca() {
        val dias = Calendario.semanas(Mes(2026, 12), hoy).flatten().filterNotNull()

        assertFalse(dias.first { it.dia == 9 }.habilitado)
        val diaDeHoy = dias.first { it.dia == 10 }
        assertTrue(diaDeHoy.habilitado)
        assertTrue(diaDeHoy.esHoy)
        assertTrue(dias.first { it.dia == 11 }.habilitado)
    }

    @Test
    fun elAdminPuedeElegirDiasPasados() {
        val dias = Calendario.semanas(Mes(2026, 12), hoy, permitirPasado = true).flatten().filterNotNull()

        assertTrue(dias.all { it.habilitado })
    }

    @Test
    fun diasDelMesConAniosBisiestos() {
        assertEquals(29, Calendario.diasDelMes(2028, 2))
        assertEquals(28, Calendario.diasDelMes(2026, 2))
        assertEquals(28, Calendario.diasDelMes(2100, 2)) // divisible por 100 y no por 400
        assertEquals(29, Calendario.diasDelMes(2000, 2))
        assertEquals(30, Calendario.diasDelMes(2026, 11))
    }

    @Test
    fun navegarEntreMesesCambiaDeAnio() {
        assertEquals(Mes(2027, 1), Mes(2026, 12).siguiente())
        assertEquals(Mes(2026, 12), Mes(2027, 1).anterior())
        assertEquals("Diciembre 2026", Mes(2026, 12).titulo)
        assertEquals(Mes(2026, 12), Mes.de("2026-12-10"))
    }

    @Test
    fun elClienteNoRetrocedeAntesDelMesActual() {
        assertFalse(Calendario.puedeRetroceder(Mes(2026, 12), hoy, permitirPasado = false))
        assertTrue(Calendario.puedeRetroceder(Mes(2027, 1), hoy, permitirPasado = false))
        assertTrue(Calendario.puedeRetroceder(Mes(2026, 12), hoy, permitirPasado = true))
    }

    @Test
    fun sumarDiasCruzaMesesYAnios() {
        assertEquals("2027-01-01", Calendario.sumarDias("2026-12-31", 1))
        assertEquals("2028-02-29", Calendario.sumarDias("2028-03-01", -1))
        assertEquals("2026-12-10", Calendario.sumarDias("2026-12-10", 0))
    }

    @Test
    fun lasHorasSeAgrupanEnMananaTardeYNoche() {
        val grupos = Calendario.agruparHoras(listOf("09:00", "11:00", "12:00", "17:00", "18:00"))

        assertEquals(listOf("Mañana", "Tarde", "Noche"), grupos.map { it.titulo })
        assertEquals(listOf("09:00", "11:00"), grupos[0].horas)
        assertEquals(listOf("12:00", "17:00"), grupos[1].horas)
        assertEquals(listOf("18:00"), grupos[2].horas)
    }

    @Test
    fun noMuestraGruposVacios() {
        assertEquals(listOf("Tarde"), Calendario.agruparHoras(listOf("14:00")).map { it.titulo })
    }
}
