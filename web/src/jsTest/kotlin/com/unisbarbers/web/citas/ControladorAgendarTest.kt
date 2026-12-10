package com.unisbarbers.web.citas

import com.unisbarbers.web.api.Barbero
import com.unisbarbers.web.api.NuevaCita
import com.unisbarbers.web.api.Resultado
import com.unisbarbers.web.api.Servicio
import com.unisbarbers.web.api.Sesion
import com.unisbarbers.web.catalogo.CatalogoFalso
import com.unisbarbers.web.comun.fechaColombia
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FechaColombiaTest {

    @Test
    fun alasNueveDeLaNocheEnColombiaSigueSiendoElMismoDia() {
        // 2026-12-11 02:00 UTC = 2026-12-10 21:00 en Colombia (UTC-5)
        assertEquals("2026-12-10", fechaColombia(1_796_954_400_000.0))
    }
}

class ControladorAgendarTest {

    private val hoy = "2026-12-10"
    private val sesion = Sesion(2, "Juan Pérez", "cliente@barberia.com", "CLIENTE", "t.o.k")
    private val catalogo = CatalogoFalso(
        Resultado.Exito(listOf(Barbero(1, "Carlos Mendoza", "Fade"), Barbero(2, "Andrés Ramírez", "Barba"))),
        Resultado.Exito(listOf(Servicio(1, "Corte Clásico", 60, 25000), Servicio(2, "Barba", 60, 18000))),
    )

    private fun crear(citas: CitasFalso = CitasFalso(), servicioInicial: Int? = null, alExpirar: () -> Unit = {}) =
        ControladorAgendar(catalogo, citas, sesion, hoy = { hoy }, alExpirar = alExpirar, servicioInicial = servicioInicial)

    /** Deja el formulario listo para confirmar. */
    private suspend fun completar(c: ControladorAgendar) {
        c.iniciar()
        c.elegirServicio(1)
        c.elegirBarbero(1)
        c.elegirHora("10:00")
        c.cambiarTelefono("3001234567")
    }

    @Test
    fun alIniciarCargaElCatalogoYUsaElNombreDeLaSesion() = runTest {
        val c = crear(servicioInicial = 2)

        c.iniciar()

        assertEquals(2, c.estado.value.servicios.size)
        assertEquals(2, c.estado.value.servicioId) // viene del botón "Agendar" del catálogo
        assertEquals("Juan Pérez", c.estado.value.nombre)
        assertEquals(hoy, c.estado.value.fecha)
    }

    @Test
    fun noConsultaHorasHastaElegirBarbero() = runTest {
        val citas = CitasFalso()
        val c = crear(citas)

        c.iniciar()
        c.elegirServicio(1)

        assertTrue(citas.consultasHoras.isEmpty())
    }

    @Test
    fun alElegirBarberoMuestraSoloLasHorasLibresDeEseDia() = runTest {
        val citas = CitasFalso().apply { horasPorFecha[hoy] = listOf("11:00", "15:00") }
        val c = crear(citas)

        c.iniciar()
        c.elegirBarbero(1)

        assertEquals(listOf(1 to hoy), citas.consultasHoras)
        assertEquals(listOf("11:00", "15:00"), c.estado.value.horas)
    }

    @Test
    fun cambiarLaFechaVuelveAConsultar() = runTest {
        val citas = CitasFalso().apply { horasPorFecha["2026-12-12"] = listOf("09:00") }
        val c = crear(citas)
        c.iniciar()
        c.elegirBarbero(1)

        c.elegirFecha("2026-12-12")

        assertEquals(1 to "2026-12-12", citas.consultasHoras.last())
        assertEquals(listOf("09:00"), c.estado.value.horas)
    }

    @Test
    fun unaFechaPasadaNoSeConsultaYSeExplica() = runTest {
        val citas = CitasFalso()
        val c = crear(citas)
        c.iniciar()
        c.elegirBarbero(1)
        val consultasAntes = citas.consultasHoras.size

        c.elegirFecha("2026-12-09")

        assertEquals(consultasAntes, citas.consultasHoras.size)
        assertEquals("Elige una fecha de hoy en adelante.", c.estado.value.errores.fecha)
        assertTrue(c.estado.value.horas.isEmpty())
    }

    @Test
    fun siLaHoraElegidaYaNoEstaLibreSeDesmarca() = runTest {
        val citas = CitasFalso().apply {
            horasPorFecha[hoy] = listOf("10:00")
            horasPorFecha["2026-12-11"] = listOf("12:00")
        }
        val c = crear(citas)
        c.iniciar()
        c.elegirBarbero(1)
        c.elegirHora("10:00")

        c.elegirFecha("2026-12-11")

        assertNull(c.estado.value.hora)
    }

    @Test
    fun noConfirmaSinHoraNiTelefonoValido() = runTest {
        val citas = CitasFalso()
        val c = crear(citas)
        c.iniciar()
        c.elegirServicio(1)
        c.elegirBarbero(1)
        c.cambiarTelefono("300-12")

        c.confirmar()

        assertTrue(citas.creadas.isEmpty())
        assertEquals("Elige una hora disponible.", c.estado.value.errores.hora)
        assertEquals("Escribe un teléfono válido (solo números, mínimo 7).", c.estado.value.errores.telefono)
    }

    @Test
    fun confirmarCreaLaCitaConLosDatosElegidos() = runTest {
        val citas = CitasFalso().apply { horasPorFecha[hoy] = listOf("10:00") }
        val c = crear(citas)
        completar(c)

        c.confirmar()

        assertEquals(NuevaCita("Juan Pérez", "3001234567", 1, 1, hoy, "10:00"), citas.creadas.single())
        assertNotNull(c.estado.value.citaCreada)
    }

    @Test
    fun siOtraPersonaTomoLaHoraAvisaYRecargaLasHoras() = runTest {
        val citas = CitasFalso().apply {
            horasPorFecha[hoy] = listOf("10:00", "11:00")
            resultadoCrear = Resultado.Error("El barbero ya tiene una cita activa.", 409)
        }
        val c = crear(citas)
        completar(c)
        citas.horasPorFecha[hoy] = listOf("11:00") // alguien tomó las 10:00

        c.confirmar()

        assertEquals("Esa hora acaba de ser tomada. Elige otra.", c.estado.value.mensajeError)
        assertEquals(listOf("11:00"), c.estado.value.horas)
        assertNull(c.estado.value.hora)
        assertNull(c.estado.value.citaCreada)
    }

    @Test
    fun otrosErroresDelBackendSeMuestranTalCual() = runTest {
        val citas = CitasFalso().apply {
            horasPorFecha[hoy] = listOf("10:00")
            resultadoCrear = Resultado.Error("La hora 10:00 de hoy ya pasó; elige una hora posterior.", 400)
        }
        val c = crear(citas)
        completar(c)

        c.confirmar()

        assertEquals("La hora 10:00 de hoy ya pasó; elige una hora posterior.", c.estado.value.mensajeError)
    }

    @Test
    fun siLaSesionExpiroSeAvisaParaVolverAlLogin() = runTest {
        var expirada = false
        val citas = CitasFalso().apply {
            horasPorFecha[hoy] = listOf("10:00")
            resultadoCrear = Resultado.SesionExpirada
        }
        val c = crear(citas, alExpirar = { expirada = true })
        completar(c)

        c.confirmar()

        assertTrue(expirada)
    }

    @Test
    fun elPasoActualAvanzaConLoQueSeVaEligiendo() = runTest {
        val citas = CitasFalso().apply { horasPorFecha[hoy] = listOf("10:00") }
        val c = crear(citas)
        c.iniciar()
        assertEquals(1, c.estado.value.pasoActual) // falta el servicio

        c.elegirServicio(2)
        assertEquals(2, c.estado.value.pasoActual) // falta el barbero
        assertEquals("Barba", c.estado.value.servicioElegido?.nombre)

        c.elegirBarbero(1)
        assertEquals(3, c.estado.value.pasoActual) // falta la hora
        assertEquals("Carlos Mendoza", c.estado.value.barberoElegido?.nombre)

        c.elegirHora("10:00")
        assertEquals(4, c.estado.value.pasoActual) // datos y confirmar
    }

    @Test
    fun nuevaCitaLimpiaLaSeleccionPeroConservaElCatalogo() = runTest {
        val citas = CitasFalso().apply { horasPorFecha[hoy] = listOf("10:00") }
        val c = crear(citas)
        completar(c)
        c.confirmar()

        c.nuevaCita()

        assertNull(c.estado.value.citaCreada)
        assertNull(c.estado.value.barberoId)
        assertEquals(2, c.estado.value.barberos.size)
    }
}
