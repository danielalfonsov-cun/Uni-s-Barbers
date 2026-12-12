package com.unisbarbers.web.sesion

import com.unisbarbers.web.api.Sesion
import kotlinx.browser.window
import kotlinx.serialization.json.Json

/** Almacén de texto clave-valor (en el navegador: localStorage). */
interface AlmacenClaveValor {
    fun leer(clave: String): String?
    fun escribir(clave: String, valor: String)
    fun borrar(clave: String)
}

class AlmacenLocalStorage : AlmacenClaveValor {
    override fun leer(clave: String): String? = window.localStorage.getItem(clave)
    override fun escribir(clave: String, valor: String) = window.localStorage.setItem(clave, valor)
    override fun borrar(clave: String) = window.localStorage.removeItem(clave)
}

/** Mantiene la sesión al recargar la página. */
class RepositorioSesion(private val almacen: AlmacenClaveValor) {

    fun guardar(sesion: Sesion) {
        almacen.escribir(CLAVE, Json.encodeToString(Sesion.serializer(), sesion))
    }

    fun cargar(): Sesion? {
        val texto = almacen.leer(CLAVE) ?: return null
        return try {
            Json.decodeFromString(Sesion.serializer(), texto)
        } catch (e: Exception) {
            almacen.borrar(CLAVE) // dato dañado: se descarta y se pide login de nuevo
            null
        }
    }

    fun cerrar() = almacen.borrar(CLAVE)

    companion object {
        const val CLAVE = "unisbarbers.sesion"
    }
}
