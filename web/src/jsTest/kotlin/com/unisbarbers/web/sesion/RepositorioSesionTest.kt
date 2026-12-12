package com.unisbarbers.web.sesion

import com.unisbarbers.web.api.Sesion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Almacén en memoria que reemplaza al localStorage del navegador en las pruebas. */
class AlmacenEnMemoria : AlmacenClaveValor {
    val datos = mutableMapOf<String, String>()
    override fun leer(clave: String): String? = datos[clave]
    override fun escribir(clave: String, valor: String) { datos[clave] = valor }
    override fun borrar(clave: String) { datos.remove(clave) }
}

class RepositorioSesionTest {

    private val sesion = Sesion(1, "Administrador Recepción", "admin@barberia.com", "ADMIN", "t.o.k")

    @Test
    fun sinSesionGuardadaDevuelveNull() {
        assertNull(RepositorioSesion(AlmacenEnMemoria()).cargar())
    }

    @Test
    fun guardaYRecuperaLaSesion() {
        val repositorio = RepositorioSesion(AlmacenEnMemoria())

        repositorio.guardar(sesion)

        assertEquals(sesion, repositorio.cargar())
    }

    @Test
    fun cerrarSesionLaElimina() {
        val repositorio = RepositorioSesion(AlmacenEnMemoria())
        repositorio.guardar(sesion)

        repositorio.cerrar()

        assertNull(repositorio.cargar())
    }

    @Test
    fun unaSesionCorruptaSeDescartaYSeBorra() {
        val almacen = AlmacenEnMemoria()
        almacen.escribir(RepositorioSesion.CLAVE, "{esto no es json")

        assertNull(RepositorioSesion(almacen).cargar())
        assertNull(almacen.leer(RepositorioSesion.CLAVE))
    }
}
