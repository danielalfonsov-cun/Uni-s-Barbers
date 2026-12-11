package com.unisbarbers.web.citas

import com.unisbarbers.web.api.Cita
import com.unisbarbers.web.api.Resultado
import com.unisbarbers.web.api.ServicioCitas
import com.unisbarbers.web.api.Sesion
import com.unisbarbers.web.comun.fechaColombia
import com.unisbarbers.web.comun.mensajeDeFallo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

private fun List<Cita>.reemplazar(nueva: Cita) = map { if (it.id == nueva.id) nueva else it }

// ------------------------------- Cliente -------------------------------

data class EstadoMisCitas(
    val cargando: Boolean = false,
    val proximas: List<Cita> = emptyList(),
    val anteriores: List<Cita> = emptyList(),
    val procesando: Int? = null,
    val aviso: String? = null,
    val mensajeError: String? = null,
)

/** "Mis citas": el backend ya devuelve solo las del usuario del token. */
class ControladorMisCitas(
    private val citas: ServicioCitas,
    private val sesion: Sesion,
    private val hoy: () -> String = { fechaColombia() },
    private val alExpirar: () -> Unit,
) {
    private val _estado = MutableStateFlow(EstadoMisCitas())
    val estado: StateFlow<EstadoMisCitas> = _estado
    private var todas: List<Cita> = emptyList()

    suspend fun cargar() {
        _estado.update { it.copy(cargando = true, mensajeError = null) }
        when (val r = citas.listar(sesion.token)) {
            is Resultado.Exito -> { todas = r.valor; publicar { it.copy(cargando = false) } }
            Resultado.SesionExpirada -> { _estado.update { it.copy(cargando = false) }; alExpirar() }
            else -> _estado.update { it.copy(cargando = false, mensajeError = r.mensajeDeFallo()) }
        }
    }

    suspend fun cancelar(citaId: Int) {
        _estado.update { it.copy(procesando = citaId, aviso = null, mensajeError = null) }
        when (val r = citas.cambiarEstado(sesion.token, citaId, "CANCELADA")) {
            is Resultado.Exito -> {
                todas = todas.reemplazar(r.valor)
                publicar { it.copy(procesando = null, aviso = "Tu cita fue cancelada.") }
            }
            Resultado.SesionExpirada -> { _estado.update { it.copy(procesando = null) }; alExpirar() }
            else -> _estado.update { it.copy(procesando = null, mensajeError = r.mensajeDeFallo()) }
        }
    }

    /** Próximas: activas de hoy en adelante (la más cercana primero). Anteriores: el resto. */
    private fun publicar(extra: (EstadoMisCitas) -> EstadoMisCitas) {
        val hoy = hoy()
        val (proximas, anteriores) = todas.partition { ReglasCita.esActiva(it.estado) && it.fecha >= hoy }
        _estado.update {
            extra(it.copy(
                proximas = proximas.sortedBy { c -> c.fecha + c.hora },
                anteriores = anteriores.sortedByDescending { c -> c.fecha + c.hora },
            ))
        }
    }
}

// -------------------------------- Admin --------------------------------

data class EstadoAgenda(
    val fecha: String,
    val cargando: Boolean = false,
    val citas: List<Cita> = emptyList(),
    val procesando: Int? = null,
    val mensajeError: String? = null,
) {
    val conteo: Map<String, Int> get() = ReglasCita.ESTADOS.associateWith { e -> citas.count { it.estado == e } }
    val ingresosAtendidos: Int get() = citas.filter { it.estado == "ATENDIDA" }.sumOf { it.servicioPrecio }
}

/** Agenda del día para el administrador: todas las citas de una fecha y sus cambios de estado. */
class ControladorAgenda(
    private val citas: ServicioCitas,
    private val sesion: Sesion,
    hoy: () -> String = { fechaColombia() },
    private val alExpirar: () -> Unit,
) {
    private val _estado = MutableStateFlow(EstadoAgenda(fecha = hoy()))
    val estado: StateFlow<EstadoAgenda> = _estado

    suspend fun cambiarFecha(fecha: String) {
        _estado.update { it.copy(fecha = fecha) }
        cargar()
    }

    suspend fun cargar() {
        val fecha = _estado.value.fecha
        _estado.update { it.copy(cargando = true, mensajeError = null) }
        when (val r = citas.listar(sesion.token, fecha)) {
            is Resultado.Exito -> _estado.update {
                // si mientras tanto eligieron otra fecha, esta respuesta ya no aplica
                if (it.fecha != fecha) it else it.copy(cargando = false, citas = r.valor.sortedBy { c -> c.hora })
            }
            Resultado.SesionExpirada -> { _estado.update { it.copy(cargando = false) }; alExpirar() }
            else -> _estado.update { it.copy(cargando = false, citas = emptyList(), mensajeError = r.mensajeDeFallo()) }
        }
    }

    suspend fun cambiarEstado(citaId: Int, nuevo: String) {
        _estado.update { it.copy(procesando = citaId, mensajeError = null) }
        when (val r = citas.cambiarEstado(sesion.token, citaId, nuevo)) {
            is Resultado.Exito -> _estado.update { it.copy(procesando = null, citas = it.citas.reemplazar(r.valor)) }
            Resultado.SesionExpirada -> { _estado.update { it.copy(procesando = null) }; alExpirar() }
            else -> _estado.update { it.copy(procesando = null, mensajeError = r.mensajeDeFallo()) }
        }
    }
}
