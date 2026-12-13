package com.cun.barberiamobile

import com.unisbarbers.theme.TemaBarberia
import org.junit.Assert.*
import org.junit.Test

class BarberiaUnitTest {

    @Test
    fun apiBaseUrl_estaConfiguradaEnBuildConfig() {
        assertTrue(BuildConfig.API_BASE_URL.startsWith("http"))
        assertTrue(BuildConfig.API_BASE_URL.endsWith("/api/v1/"))
        assertEquals(BuildConfig.API_BASE_URL, RetrofitClient.baseUrl)
    }

    @Test
    fun temaBarberia_resuelveTodosLosEstadosDeCita() {
        val estadosEsperados = listOf("PENDIENTE", "CONFIRMADA", "ATENDIDA", "CANCELADA")
        for (estado in estadosEsperados) {
            val par = TemaBarberia.colorDeEstado(estado)
            assertTrue("Contraste insuficiente en estado $estado", par.contraste >= 4.5)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun temaBarberia_rechazaEstadoDesconocido() {
        TemaBarberia.colorDeEstado("INEXISTENTE")
    }

    @Test
    fun modelosContratoApi_conservanCamposRequeridos() {
        val req = CitaRequest(
            cliente_nombre = "Carlos Pérez",
            cliente_telefono = "3001234567",
            barbero_id = 1,
            servicio_id = 2,
            fecha = "2026-12-15",
            hora = "10:00"
        )
        val estadoReq = EstadoCitaRequest("CANCELADA")

        assertEquals(1, req.barbero_id)
        assertEquals("10:00", req.hora)
        assertEquals("CANCELADA", estadoReq.estado)
    }
}