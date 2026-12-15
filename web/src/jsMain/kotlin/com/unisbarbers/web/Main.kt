package com.unisbarbers.web

import com.unisbarbers.theme.CssTema
import com.unisbarbers.web.api.AuthApi
import com.unisbarbers.web.api.CatalogoApi
import com.unisbarbers.web.api.CitasApi
import com.unisbarbers.web.api.ClienteHttpFetch
import com.unisbarbers.web.login.ControladorLogin
import com.unisbarbers.web.registro.ControladorRegistro
import com.unisbarbers.web.sesion.AlmacenLocalStorage
import com.unisbarbers.web.sesion.RepositorioSesion
import com.unisbarbers.web.ui.App
import com.unisbarbers.web.ui.Dependencias
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.web.renderComposable

/** URL base del backend en desarrollo local (docs/api-contract.md). */
const val API_BASE = "http://127.0.0.1:8000/api/v1"

/** URL base del backend desplegado en Render (nube pública). */
const val API_BASE_NUBE = "https://uni-s-barbers.onrender.com/api/v1"

/**
 * Resuelve la URL del backend sin romper el modo local:
 * 1) Si llega `?api=https://...` en la URL del navegador, usa esa instancia.
 * 2) En localhost / 127.0.0.1 usa [API_BASE].
 * 3) En cualquier dominio público usa [API_BASE_NUBE].
 */
internal fun resolverApiBase(search: String, hostname: String): String {
    val desdeQuery = search
        .removePrefix("?")
        .split("&")
        .firstOrNull { it.startsWith("api=") }
        ?.substringAfter("api=")
        ?.let(::decodificarParametro)
        ?.trim()
        ?.trimEnd('/')
    if (desdeQuery != null && (desdeQuery.startsWith("http://") || desdeQuery.startsWith("https://"))) {
        return desdeQuery
    }
    val host = hostname.trim().lowercase()
    return if (host.isEmpty() || host == "localhost" || host == "127.0.0.1") API_BASE else API_BASE_NUBE
}

private fun decodificarParametro(valor: String): String =
    js("decodeURIComponent(valor)") as String

fun main() {
    aplicarTema()

    val apiBase = resolverApiBase(window.location.search, window.location.hostname)

    // Composición de dependencias: aquí se conectan las implementaciones reales.
    val http = ClienteHttpFetch()
    val auth = AuthApi(apiBase, http)
    val login = ControladorLogin(servicio = auth, sesiones = RepositorioSesion(AlmacenLocalStorage()))
    val registro = ControladorRegistro(servicio = auth, alIniciarSesion = login::iniciarSesion)
    val dependencias = Dependencias(catalogo = CatalogoApi(apiBase, http), citas = CitasApi(apiBase, http))

    renderComposable(rootElementId = "root") {
        App(login, registro, dependencias)
    }
}

/** Inyecta las variables CSS generadas desde shared/theme: única fuente de colores. */
private fun aplicarTema() {
    val estilo = document.createElement("style")
    estilo.textContent = CssTema.variables()
    document.head?.appendChild(estilo)
}
