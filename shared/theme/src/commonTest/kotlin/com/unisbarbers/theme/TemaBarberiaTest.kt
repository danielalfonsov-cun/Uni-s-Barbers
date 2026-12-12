package com.unisbarbers.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TemaBarberiaTest {

    /** Estados de cita definidos en docs/api-contract.md. */
    private val estadosDelContrato = listOf("PENDIENTE", "CONFIRMADA", "ATENDIDA", "CANCELADA")

    @Test
    fun todoTextoSobreSuFondoCumpleContrasteAA() {
        for ((nombre, par) in TemaBarberia.roles) {
            assertTrue(
                par.contraste >= Contraste.MINIMO_TEXTO_AA,
                "El rol '$nombre' tiene contraste ${par.contraste}, mínimo ${Contraste.MINIMO_TEXTO_AA}",
            )
        }
    }

    @Test
    fun elBordeSeDistingueDelFondoComoComponenteDeInterfaz() {
        val contraste = Contraste.relacion(TemaBarberia.borde, TemaBarberia.fondo.fondo)
        assertTrue(contraste >= Contraste.MINIMO_COMPONENTE_UI, "Contraste del borde: $contraste")
    }

    @Test
    fun cadaEstadoDelContratoTieneSuColor() {
        for (estado in estadosDelContrato) {
            val par = TemaBarberia.colorDeEstado(estado)
            assertTrue(par.contraste >= Contraste.MINIMO_TEXTO_AA, "Estado $estado: ${par.contraste}")
        }
    }

    @Test
    fun losEstadosSeDiferencianEntreSi() {
        val fondos = estadosDelContrato.map { TemaBarberia.colorDeEstado(it).fondo }
        assertEquals(estadosDelContrato.size, fondos.toSet().size)
    }

    @Test
    fun elEstadoSeBuscaSinImportarMayusculas() {
        assertEquals(TemaBarberia.colorDeEstado("CONFIRMADA"), TemaBarberia.colorDeEstado("confirmada"))
    }

    @Test
    fun unEstadoDesconocidoEsUnError() {
        assertFailsWith<IllegalArgumentException> { TemaBarberia.colorDeEstado("EN_PROCESO") }
    }

    @Test
    fun conservaLaIdentidadDeMarca() {
        // Rojo del poste de barbería, latón y crema: si cambian, cambian las 3 apps a la vez.
        assertEquals("#8E1B1B", TemaBarberia.primario.fondo.aCss())
        assertEquals("#C9A227", TemaBarberia.secundario.fondo.aCss())
        assertEquals("#F8F4EC", TemaBarberia.fondo.fondo.aCss())
    }
}
