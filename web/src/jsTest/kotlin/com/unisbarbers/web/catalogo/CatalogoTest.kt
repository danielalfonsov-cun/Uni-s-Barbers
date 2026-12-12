package com.unisbarbers.web.catalogo

import com.unisbarbers.web.api.Barbero
import com.unisbarbers.web.api.CatalogoSoloLectura
import com.unisbarbers.web.api.Resultado
import com.unisbarbers.web.api.Servicio
import com.unisbarbers.web.comun.Formato
import com.unisbarbers.web.comun.Mensajes
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class FormatoTest {

    @Test
    fun precioEnPesosConPuntoDeMiles() {
        assertEquals("$25.000", Formato.precio(25000))
        assertEquals("$1.500.000", Formato.precio(1_500_000))
        assertEquals("$900", Formato.precio(900))
    }

    @Test
    fun duracionEnMinutos() {
        assertEquals("60 min", Formato.duracion(60))
    }

    @Test
    fun horaEnFormatoDe12Horas() {
        assertEquals("9:00 a. m.", Formato.hora("09:00"))
        assertEquals("12:00 p. m.", Formato.hora("12:00"))
        assertEquals("5:00 p. m.", Formato.hora("17:00"))
    }

    @Test
    fun fechaLegibleEnEspanolConDiaDeLaSemana() {
        assertEquals("lunes 1 de enero de 2024", Formato.fecha("2024-01-01"))
        assertEquals("sábado 1 de enero de 2000", Formato.fecha("2000-01-01"))
        assertEquals("viernes 18 de diciembre de 2026", Formato.fecha("2026-12-18"))
    }

    @Test
    fun estadoDeCitaLegible() {
        assertEquals("Pendiente", Formato.estado("PENDIENTE"))
        assertEquals("Cancelada", Formato.estado("CANCELADA"))
    }
}

class CatalogoFalso(
    var barberos: Resultado<List<Barbero>> = Resultado.Exito(emptyList()),
    var servicios: Resultado<List<Servicio>> = Resultado.Exito(emptyList()),
) : CatalogoSoloLectura {
    var consultasBarberos = 0
    override suspend fun barberos(incluirInactivos: Boolean): Resultado<List<Barbero>> { consultasBarberos++; return barberos }
    override suspend fun servicios(): Resultado<List<Servicio>> = servicios
}

class ControladorCatalogoTest {

    private val carlos = Barbero(1, "Carlos Mendoza", "Fade y Diseño Moderno")
    private val corte = Servicio(1, "Corte Clásico", 60, 25000)

    @Test
    fun cargaBarberosYServicios() = runTest {
        val c = ControladorCatalogo(CatalogoFalso(Resultado.Exito(listOf(carlos)), Resultado.Exito(listOf(corte))))

        c.cargar()

        assertEquals(listOf(carlos), c.estado.value.barberos)
        assertEquals(listOf(corte), c.estado.value.servicios)
        assertFalse(c.estado.value.cargando)
        assertNull(c.estado.value.mensajeError)
    }

    @Test
    fun siFallaLaConexionLoExplica() = runTest {
        val c = ControladorCatalogo(CatalogoFalso(barberos = Resultado.SinConexion))

        c.cargar()

        assertEquals(Mensajes.SIN_CONEXION, c.estado.value.mensajeError)
        assertFalse(c.estado.value.cargando)
    }

    @Test
    fun noRepiteLaConsultaSiYaEstaCargado() = runTest {
        val falso = CatalogoFalso(Resultado.Exito(listOf(carlos)), Resultado.Exito(listOf(corte)))
        val c = ControladorCatalogo(falso)

        c.cargar()
        c.cargar()

        assertEquals(1, falso.consultasBarberos)
    }
}
