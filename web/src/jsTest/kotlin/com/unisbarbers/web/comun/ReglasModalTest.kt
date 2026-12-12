package com.unisbarbers.web.comun

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReglasModalTest {

    @Test
    fun tabAvanzaYDelUltimoVuelveAlPrimero() {
        assertEquals(1, ReglasModal.siguienteFoco(actual = 0, total = 3, haciaAtras = false))
        assertEquals(0, ReglasModal.siguienteFoco(actual = 2, total = 3, haciaAtras = false))
    }

    @Test
    fun shiftTabRetrocedeYDelPrimeroVaAlUltimo() {
        assertEquals(1, ReglasModal.siguienteFoco(actual = 2, total = 3, haciaAtras = true))
        assertEquals(2, ReglasModal.siguienteFoco(actual = 0, total = 3, haciaAtras = true))
    }

    @Test
    fun siElFocoEstabaFueraDelModalEntraPorElExtremo() {
        assertEquals(0, ReglasModal.siguienteFoco(actual = -1, total = 3, haciaAtras = false))
        assertEquals(2, ReglasModal.siguienteFoco(actual = -1, total = 3, haciaAtras = true))
    }

    @Test
    fun soloCierraSiElClicEmpiezaYTerminaEnElFondo() {
        assertTrue(ReglasModal.cierraPorClic(presionoEnFondo = true, soltoEnFondo = true))
        // arrastrar para seleccionar texto del formulario y soltar afuera no debe cerrarlo
        assertFalse(ReglasModal.cierraPorClic(presionoEnFondo = false, soltoEnFondo = true))
        assertFalse(ReglasModal.cierraPorClic(presionoEnFondo = true, soltoEnFondo = false))
    }
}
