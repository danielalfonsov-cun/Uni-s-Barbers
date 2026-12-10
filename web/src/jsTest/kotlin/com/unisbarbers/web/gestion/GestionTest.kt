package com.unisbarbers.web.gestion

import com.unisbarbers.web.api.Barbero
import com.unisbarbers.web.api.DatosBarbero
import com.unisbarbers.web.api.DatosServicio
import com.unisbarbers.web.api.Resultado
import com.unisbarbers.web.api.Servicio
import com.unisbarbers.web.api.ServicioCatalogo
import com.unisbarbers.web.api.Sesion
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValidadorGestionTest {

    @Test
    fun barberoConLasMismasReglasDelBackend() {
        val e = ValidadorGestion.barbero(" C ", "ab")
        assertEquals("Escribe el nombre (mínimo 2 letras).", e.nombre)
        assertEquals("Escribe la especialidad (mínimo 3 letras).", e.especialidad)
        assertTrue(ValidadorGestion.barbero("Carlos", "Fade").esValido)
    }

    @Test
    fun servicioConLasMismasReglasDelBackend() {
        val e = ValidadorGestion.servicio("Co", "0", "abc")
        assertEquals("Escribe el nombre (mínimo 3 letras).", e.nombre)
        assertEquals("La duración debe estar entre 1 y 240 minutos.", e.duracion)
        assertEquals("Escribe un precio mayor a cero (solo números).", e.precio)
        assertEquals("La duración debe estar entre 1 y 240 minutos.", ValidadorGestion.servicio("Corte", "241", "1").duracion)
        assertTrue(ValidadorGestion.servicio("Corte", "45", "25000").esValido)
    }

    @Test
    fun elPrecioAceptaPuntosDeMilesYSignoPeso() {
        assertEquals(25000, ValidadorGestion.aEntero("$25.000"))
        assertNull(ValidadorGestion.aEntero("25,5x"))
    }
}

class GestionFalsa : ServicioCatalogo {
    val barberosBd = mutableListOf(Barbero(1, "Carlos", "Fade"), Barbero(2, "Mateo", "Barba", activo = false))
    val serviciosBd = mutableListOf(Servicio(1, "Corte", 60, 25000))
    var falla: Resultado<Nothing>? = null
    val incluidos = mutableListOf<Boolean>()
    val creados = mutableListOf<Any>()

    override suspend fun barberos(incluirInactivos: Boolean): Resultado<List<Barbero>> {
        incluidos += incluirInactivos; return Resultado.Exito(barberosBd.toList())
    }
    override suspend fun servicios(): Resultado<List<Servicio>> = Resultado.Exito(serviciosBd.toList())

    override suspend fun crearBarbero(token: String, datos: DatosBarbero): Resultado<Barbero> =
        falla ?: Barbero(barberosBd.size + 1, datos.nombre, datos.especialidad).also { barberosBd += it; creados += datos }.let { Resultado.Exito(it) }

    override suspend fun editarBarbero(token: String, id: Int, datos: DatosBarbero): Resultado<Barbero> =
        falla ?: Resultado.Exito(Barbero(id, datos.nombre, datos.especialidad))

    override suspend fun cambiarEstadoBarbero(token: String, id: Int, activo: Boolean): Resultado<Barbero> =
        falla ?: Resultado.Exito(barberosBd.first { it.id == id }.copy(activo = activo))

    override suspend fun crearServicio(token: String, datos: DatosServicio): Resultado<Servicio> =
        falla ?: Resultado.Exito(Servicio(9, datos.nombre, datos.duracionMin, datos.precio)).also { creados += datos }

    override suspend fun editarServicio(token: String, id: Int, datos: DatosServicio): Resultado<Servicio> =
        falla ?: Resultado.Exito(Servicio(id, datos.nombre, datos.duracionMin, datos.precio))
}

class ControladorGestionTest {

    private val admin = Sesion(1, "Recepción", "admin@barberia.com", "ADMIN", "tok")

    private suspend fun crear(falsa: GestionFalsa = GestionFalsa(), alExpirar: () -> Unit = {}) =
        ControladorGestion(falsa, admin, alExpirar).also { it.cargar() }

    @Test
    fun cargaTambienLosBarberosInactivos() = runTest {
        val falsa = GestionFalsa()
        val c = crear(falsa)

        assertEquals(listOf(true), falsa.incluidos)
        assertEquals(2, c.estado.value.barberos.size)
    }

    @Test
    fun nuevoAbreElModalVacioYCancelarLoCierra() = runTest {
        val c = crear()

        c.nuevoBarbero()
        assertEquals(FormBarbero(abierto = true), c.estado.value.formBarbero)
        c.cancelarBarbero()
        assertFalse(c.estado.value.formBarbero.abierto)

        c.nuevoServicio()
        assertEquals(FormServicio(abierto = true), c.estado.value.formServicio)
        c.cancelarServicio()
        assertFalse(c.estado.value.formServicio.abierto)
    }

    @Test
    fun crearBarberoLoAgregaYCierraElModal() = runTest {
        val falsa = GestionFalsa()
        val c = crear(falsa)

        c.nuevoBarbero()
        c.cambiarBarbero(nombre = "  Luis Pardo ", especialidad = "Diseños")
        c.guardarBarbero()

        assertEquals(DatosBarbero("Luis Pardo", "Diseños"), falsa.creados.single())
        assertEquals("Luis Pardo", c.estado.value.barberos.last().nombre)
        assertEquals(FormBarbero(), c.estado.value.formBarbero)
        assertEquals("Barbero creado.", c.estado.value.aviso)
    }

    @Test
    fun editarBarberoReemplazaElDeLaLista() = runTest {
        val c = crear()

        c.editarBarbero(c.estado.value.barberos.first())
        assertEquals(1, c.estado.value.formBarbero.id)
        assertTrue(c.estado.value.formBarbero.abierto)
        c.cambiarBarbero(nombre = "Carlos M.", especialidad = "Fade")
        c.guardarBarbero()

        assertEquals("Carlos M.", c.estado.value.barberos.first().nombre)
        assertEquals("Barbero actualizado.", c.estado.value.aviso)
    }

    @Test
    fun noEnviaUnBarberoInvalido() = runTest {
        val falsa = GestionFalsa()
        val c = crear(falsa)

        c.cambiarBarbero(nombre = "", especialidad = "")
        c.guardarBarbero()

        assertTrue(falsa.creados.isEmpty())
        assertEquals("Escribe el nombre (mínimo 2 letras).", c.estado.value.formBarbero.errores.nombre)
    }

    @Test
    fun activarYDesactivarBarbero() = runTest {
        val c = crear()

        c.alternarActivo(c.estado.value.barberos[1]) // Mateo estaba inactivo

        assertTrue(c.estado.value.barberos[1].activo)
        assertEquals("Mateo ahora está activo.", c.estado.value.aviso)
    }

    @Test
    fun crearServicioConvierteDuracionYPrecio() = runTest {
        val falsa = GestionFalsa()
        val c = crear(falsa)

        c.cambiarServicio(nombre = "Cejas", duracion = "30", precio = "$12.000")
        c.guardarServicio()

        assertEquals(DatosServicio("Cejas", 30, 12000), falsa.creados.single())
        assertEquals("Cejas", c.estado.value.servicios.last().nombre)
        assertEquals("Servicio creado.", c.estado.value.aviso)
    }

    @Test
    fun editarServicioCargaSusDatosEnElFormulario() = runTest {
        val c = crear()

        c.editarServicio(c.estado.value.servicios.first())

        assertEquals(FormServicio(id = 1, nombre = "Corte", duracion = "60", precio = "25000", abierto = true), c.estado.value.formServicio)
    }

    @Test
    fun errorDelBackendSeMuestraDentroDelModalYLoMantieneAbierto() = runTest {
        val falsa = GestionFalsa()
        val c = crear(falsa)
        falsa.falla = Resultado.Error("No autorizado.", 403)

        c.nuevoServicio()
        c.cambiarServicio(nombre = "Cejas", duracion = "30", precio = "12000")
        c.guardarServicio()

        assertEquals("No autorizado.", c.estado.value.formServicio.mensajeError)
        assertTrue(c.estado.value.formServicio.abierto)
        assertEquals("Cejas", c.estado.value.formServicio.nombre)
    }

    @Test
    fun sesionExpiradaVuelveAlLogin() = runTest {
        var expirada = false
        val falsa = GestionFalsa()
        val c = crear(falsa) { expirada = true }
        falsa.falla = Resultado.SesionExpirada

        c.alternarActivo(c.estado.value.barberos.first())

        assertTrue(expirada)
    }
}
