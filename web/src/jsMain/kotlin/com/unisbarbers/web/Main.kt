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
import org.jetbrains.compose.web.renderComposable

/** URL base del backend (docs/api-contract.md). */
const val API_BASE = "http://127.0.0.1:8000/api/v1"

fun main() {
    aplicarTema()

    // Composición de dependencias: aquí se conectan las implementaciones reales.
    val http = ClienteHttpFetch()
    val auth = AuthApi(API_BASE, http)
    val login = ControladorLogin(servicio = auth, sesiones = RepositorioSesion(AlmacenLocalStorage()))
    val registro = ControladorRegistro(servicio = auth, alIniciarSesion = login::iniciarSesion)
    val dependencias = Dependencias(catalogo = CatalogoApi(API_BASE, http), citas = CitasApi(API_BASE, http))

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
