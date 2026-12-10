package com.unisbarbers.web.navegacion

import kotlin.test.Test
import kotlin.test.assertEquals

class NavegacionTest {

    @Test
    fun elClienteVeCatalogoAgendarYMisCitas() {
        assertEquals(listOf(Seccion.CATALOGO, Seccion.AGENDAR, Seccion.MIS_CITAS), Navegacion.menuPara("CLIENTE"))
    }

    @Test
    fun elAdminVeLaAgendaYLaGestion() {
        assertEquals(listOf(Seccion.AGENDA, Seccion.GESTION), Navegacion.menuPara("ADMIN"))
    }

    @Test
    fun cadaRolEntraASuPrimeraSeccion() {
        assertEquals(Seccion.CATALOGO, Navegacion.inicial("CLIENTE"))
        assertEquals(Seccion.AGENDA, Navegacion.inicial("ADMIN"))
    }

    @Test
    fun unRolDesconocidoRecibeElMenuConMenosPermisos() {
        assertEquals(Navegacion.menuPara("CLIENTE"), Navegacion.menuPara("BARBERO"))
    }

    @Test
    fun unaSeccionDeOtroRolNoSePuedeAbrir() {
        // Si un cliente intentara abrir la gestión, se le envía a su sección inicial.
        assertEquals(Seccion.CATALOGO, Navegacion.permitida("CLIENTE", Seccion.GESTION))
        assertEquals(Seccion.GESTION, Navegacion.permitida("ADMIN", Seccion.GESTION))
    }
}
