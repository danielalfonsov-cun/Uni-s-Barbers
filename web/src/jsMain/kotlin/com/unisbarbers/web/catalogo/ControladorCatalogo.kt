package com.unisbarbers.web.catalogo

import com.unisbarbers.web.api.Barbero
import com.unisbarbers.web.api.CatalogoSoloLectura
import com.unisbarbers.web.api.Resultado
import com.unisbarbers.web.api.Servicio
import com.unisbarbers.web.comun.mensajeDeFallo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class EstadoCatalogo(
    val cargando: Boolean = false,
    val cargado: Boolean = false,
    val barberos: List<Barbero> = emptyList(),
    val servicios: List<Servicio> = emptyList(),
    val mensajeError: String? = null,
)

/** Catálogo público para el cliente: barberos activos y servicios con precio y duración. */
class ControladorCatalogo(private val catalogo: CatalogoSoloLectura) {

    private val _estado = MutableStateFlow(EstadoCatalogo())
    val estado: StateFlow<EstadoCatalogo> = _estado

    suspend fun cargar() {
        if (_estado.value.cargando || _estado.value.cargado) return
        _estado.update { it.copy(cargando = true, mensajeError = null) }

        val barberos = catalogo.barberos()
        val servicios = catalogo.servicios()
        if (barberos is Resultado.Exito && servicios is Resultado.Exito) {
            _estado.value = EstadoCatalogo(cargado = true, barberos = barberos.valor, servicios = servicios.valor)
        } else {
            val fallo = barberos.mensajeDeFallo() ?: servicios.mensajeDeFallo()
            _estado.update { it.copy(cargando = false, mensajeError = fallo) }
        }
    }
}
