package com.unisbarbers.web.citas

import com.unisbarbers.web.api.Cita
import com.unisbarbers.web.api.Resultado
import com.unisbarbers.web.api.Sesion
import com.unisbarbers.web.comun.Mensajes
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun cita(id: Int, fecha: String, hora: String, estado: String = "PENDIENTE", precio: Int = 25000) = Cita(
    id = id, clienteNombre = "Juan", clienteTelefono = "3001234567", barberoId = 1, barberoNombre = "Carlos",
    servicioId = 1, servicioNombre = "Corte", servicioPrecio = precio, fecha = fecha, hora = hora, estado = estado,
)

class ReglasCitaTest {

    @Test
    fun elAdminSoloVeLasTransicionesQuePermiteElBackend() {
        assertEquals(listOf("CONFIRMADA", "CANCELADA"), ReglasCita.accionesAdmin("PENDIENTE"))
        assertEquals(listOf("ATENDIDA", "CANCELADA"), ReglasCita.accionesAdmin("CONFIRMADA"))
        assertTrue(ReglasCita.accionesAdmin("ATENDIDA").isEmpty())
        assertTrue(ReglasCita.accionesAdmin("CANCELADA").isEmpty())
    }

    @Test
    fun elClienteSoloCancelaCitasActivas() {
        assertTrue(ReglasCita.clientePuedeCancelar("PENDIENTE"))
        assertTrue(ReglasCita.clientePuedeCancelar("CONFIRMADA"))
        assertFalse(ReglasCita.clientePuedeCancelar("ATENDIDA"))
        assertFalse(ReglasCita.clientePuedeCancelar("CANCELADA"))
    }
}

class ControladorMisCitasTest {

    private val hoy = "2026-12-10"
    private val sesion = Sesion(2, "Juan", "cliente@barberia.com", "CLIENTE", "tok")

    private fun crear(citas: CitasFalso, alExpirar: () -> Unit = {}) =
        ControladorMisCitas(citas, sesion, hoy = { hoy }, alExpirar = alExpirar)

    @Test
    fun separaProximasDeAnterioresYOrdena() = runTest {
        val citas = CitasFalso().apply {
            resultadoListar = Resultado.Exito(listOf(
                cita(1, "2026-12-01", "10:00", "ATENDIDA"),
                cita(2, "2026-12-15", "09:00"),
                cita(3, "2026-12-11", "16:00", "CONFIRMADA"),
                cita(4, "2026-12-12", "10:00", "CANCELADA"),
            ))
        }
        val c = crear(citas)

        c.cargar()

        assertEquals(listOf<String?>(null), citas.listados) // todas las del usuario, sin filtro de fecha
        assertEquals(listOf(3, 2), c.estado.value.proximas.map { it.id }) // activas y futuras, la más cercana primero
        assertEquals(listOf(4, 1), c.estado.value.anteriores.map { it.id }) // el resto, la más reciente primero
    }

    @Test
    fun cancelarActualizaLaCitaYAvisa() = runTest {
        val citas = CitasFalso().apply {
            resultadoListar = Resultado.Exito(listOf(cita(2, "2026-12-15", "09:00")))
            resultadoCambio = { id, estado -> Resultado.Exito(cita(id, "2026-12-15", "09:00", estado)) }
        }
        val c = crear(citas)
        c.cargar()

        c.cancelar(2)

        assertEquals(listOf(2 to "CANCELADA"), citas.cambios)
        assertTrue(c.estado.value.proximas.isEmpty())
        assertEquals("CANCELADA", c.estado.value.anteriores.single().estado)
        assertEquals("Tu cita fue cancelada.", c.estado.value.aviso)
    }

    @Test
    fun siNoSePuedeCancelarMuestraElMotivo() = runTest {
        val citas = CitasFalso().apply {
            resultadoListar = Resultado.Exito(listOf(cita(2, "2026-12-15", "09:00")))
            resultadoCambio = { _, _ -> Resultado.Error("Cita no encontrada.", 404) }
        }
        val c = crear(citas)
        c.cargar()

        c.cancelar(2)

        assertEquals("Cita no encontrada.", c.estado.value.mensajeError)
        assertNull(c.estado.value.aviso)
        assertEquals("PENDIENTE", c.estado.value.proximas.single().estado)
    }

    @Test
    fun sesionExpiradaAlListarVuelveAlLogin() = runTest {
        var expirada = false
        val citas = CitasFalso().apply { resultadoListar = Resultado.SesionExpirada }

        crear(citas) { expirada = true }.cargar()

        assertTrue(expirada)
    }
}

class ControladorAgendaTest {

    private val hoy = "2026-12-10"
    private val admin = Sesion(1, "Recepción", "admin@barberia.com", "ADMIN", "tok")

    private fun crear(citas: CitasFalso) = ControladorAgenda(citas, admin, hoy = { hoy }, alExpirar = {})

    @Test
    fun cargaLaAgendaDeHoyOrdenadaPorHoraConConteosEIngresos() = runTest {
        val citas = CitasFalso().apply {
            resultadoListar = Resultado.Exito(listOf(
                cita(1, hoy, "15:00", "ATENDIDA", precio = 32000),
                cita(2, hoy, "09:00"),
                cita(3, hoy, "11:00", "CANCELADA"),
                cita(4, hoy, "10:00", "ATENDIDA", precio = 18000),
            ))
        }
        val c = crear(citas)

        c.cargar()

        assertEquals(listOf<String?>(hoy), citas.listados)
        assertEquals(listOf(2, 4, 3, 1), c.estado.value.citas.map { it.id })
        assertEquals(1, c.estado.value.conteo["PENDIENTE"])
        assertEquals(2, c.estado.value.conteo["ATENDIDA"])
        assertEquals(0, c.estado.value.conteo["CONFIRMADA"])
        assertEquals(50000, c.estado.value.ingresosAtendidos)
    }

    @Test
    fun cambiarLaFechaConsultaEseDia() = runTest {
        val citas = CitasFalso()
        val c = crear(citas)

        c.cambiarFecha("2026-12-24")

        assertEquals("2026-12-24", citas.listados.last())
        assertEquals("2026-12-24", c.estado.value.fecha)
    }

    @Test
    fun cambiarEstadoReemplazaLaCitaYRecalculaConteos() = runTest {
        val citas = CitasFalso().apply {
            resultadoListar = Resultado.Exito(listOf(cita(2, hoy, "09:00")))
            resultadoCambio = { id, estado -> Resultado.Exito(cita(id, hoy, "09:00", estado)) }
        }
        val c = crear(citas)
        c.cargar()

        c.cambiarEstado(2, "CONFIRMADA")

        assertEquals("CONFIRMADA", c.estado.value.citas.single().estado)
        assertEquals(0, c.estado.value.conteo["PENDIENTE"])
        assertEquals(1, c.estado.value.conteo["CONFIRMADA"])
    }

    @Test
    fun sinConexionLoExplica() = runTest {
        val citas = CitasFalso().apply { resultadoListar = Resultado.SinConexion }
        val c = crear(citas)

        c.cargar()

        assertEquals(Mensajes.SIN_CONEXION, c.estado.value.mensajeError)
    }
}
