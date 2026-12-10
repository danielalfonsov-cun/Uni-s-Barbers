package com.unisbarbers.web.citas

import com.unisbarbers.web.api.Barbero
import com.unisbarbers.web.api.CatalogoSoloLectura
import com.unisbarbers.web.api.Cita
import com.unisbarbers.web.api.NuevaCita
import com.unisbarbers.web.api.Resultado
import com.unisbarbers.web.api.Servicio
import com.unisbarbers.web.api.ServicioCitas
import com.unisbarbers.web.api.Sesion
import com.unisbarbers.web.comun.fechaColombia
import com.unisbarbers.web.comun.mensajeDeFallo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class ErroresAgendar(
    val servicio: String? = null,
    val barbero: String? = null,
    val fecha: String? = null,
    val hora: String? = null,
    val nombre: String? = null,
    val telefono: String? = null,
) {
    val esValido: Boolean get() = listOf(servicio, barbero, fecha, hora, nombre, telefono).all { it == null }
}

data class EstadoAgendar(
    val cargando: Boolean = false,
    val servicios: List<Servicio> = emptyList(),
    val barberos: List<Barbero> = emptyList(),
    val servicioId: Int? = null,
    val barberoId: Int? = null,
    val fecha: String = "",
    val horas: List<String> = emptyList(),
    val cargandoHoras: Boolean = false,
    val hora: String? = null,
    val nombre: String = "",
    val telefono: String = "",
    val errores: ErroresAgendar = ErroresAgendar(),
    val enviando: Boolean = false,
    val mensajeError: String? = null,
    val citaCreada: Cita? = null,
) {
    val servicioElegido: Servicio? get() = servicios.firstOrNull { it.id == servicioId }
    val barberoElegido: Barbero? get() = barberos.firstOrNull { it.id == barberoId }

    /** Paso en que va el cliente: 1 servicio, 2 barbero, 3 fecha y hora, 4 datos y confirmar. */
    val pasoActual: Int get() = when {
        servicioElegido == null -> 1
        barberoElegido == null -> 2
        hora == null -> 3
        else -> 4
    }
}

/**
 * Agendar cita: servicio → barbero → fecha → hora libre → confirmar.
 * Las horas vienen siempre del backend (GET /citas/disponibilidad), que ya excluye
 * las ocupadas y las que pasaron hoy; el backend vuelve a validar al crear (409/400).
 */
class ControladorAgendar(
    private val catalogo: CatalogoSoloLectura,
    private val citas: ServicioCitas,
    private val sesion: Sesion,
    private val hoy: () -> String = { fechaColombia() },
    private val alExpirar: () -> Unit,
    private val servicioInicial: Int? = null,
) {
    private val _estado = MutableStateFlow(EstadoAgendar(fecha = hoy(), nombre = sesion.nombre, servicioId = servicioInicial))
    val estado: StateFlow<EstadoAgendar> = _estado

    suspend fun iniciar() {
        if (_estado.value.cargando || _estado.value.servicios.isNotEmpty()) return
        _estado.update { it.copy(cargando = true, mensajeError = null) }
        val servicios = catalogo.servicios()
        val barberos = catalogo.barberos()
        if (servicios is Resultado.Exito && barberos is Resultado.Exito) {
            _estado.update { e ->
                e.copy(
                    cargando = false,
                    servicios = servicios.valor,
                    barberos = barberos.valor,
                    servicioId = e.servicioId?.takeIf { id -> servicios.valor.any { it.id == id } },
                )
            }
        } else {
            _estado.update { it.copy(cargando = false, mensajeError = servicios.mensajeDeFallo() ?: barberos.mensajeDeFallo()) }
        }
    }

    fun elegirServicio(id: Int) =
        _estado.update { it.copy(servicioId = id, errores = it.errores.copy(servicio = null)) }

    suspend fun elegirBarbero(id: Int) {
        _estado.update { it.copy(barberoId = id, errores = it.errores.copy(barbero = null)) }
        cargarHoras()
    }

    suspend fun elegirFecha(fecha: String) {
        _estado.update { it.copy(fecha = fecha, errores = it.errores.copy(fecha = null)) }
        cargarHoras()
    }

    fun elegirHora(hora: String) =
        _estado.update { it.copy(hora = hora, errores = it.errores.copy(hora = null)) }

    fun cambiarNombre(valor: String) =
        _estado.update { it.copy(nombre = valor, errores = it.errores.copy(nombre = null)) }

    fun cambiarTelefono(valor: String) =
        _estado.update { it.copy(telefono = valor, errores = it.errores.copy(telefono = null)) }

    private fun fechaPasada(fecha: String) = fecha.isBlank() || fecha < hoy() // ISO: el orden de texto es cronológico

    /** Consulta las horas libres del barbero ese día; nunca consulta fechas pasadas. */
    private suspend fun cargarHoras() {
        val e = _estado.value
        val barberoId = e.barberoId ?: return
        if (fechaPasada(e.fecha)) {
            _estado.update {
                it.copy(horas = emptyList(), hora = null, errores = it.errores.copy(fecha = FECHA_PASADA))
            }
            return
        }
        _estado.update { it.copy(cargandoHoras = true, mensajeError = null) }
        when (val r = citas.disponibilidad(barberoId, e.fecha)) {
            is Resultado.Exito -> _estado.update {
                it.copy(cargandoHoras = false, horas = r.valor, hora = it.hora?.takeIf { h -> h in r.valor })
            }
            else -> _estado.update {
                it.copy(cargandoHoras = false, horas = emptyList(), hora = null, mensajeError = r.mensajeDeFallo())
            }
        }
    }

    suspend fun confirmar() {
        val e = _estado.value
        if (e.enviando) return
        val telefono = e.telefono.filterNot { it == ' ' || it == '-' }
        val errores = ErroresAgendar(
            servicio = if (e.servicioId == null) "Elige un servicio." else null,
            barbero = if (e.barberoId == null) "Elige un barbero." else null,
            fecha = if (fechaPasada(e.fecha)) FECHA_PASADA else null,
            hora = if (e.hora == null) "Elige una hora disponible." else null,
            nombre = if (e.nombre.trim().length < 2) "Escribe tu nombre (mínimo 2 letras)." else null,
            telefono = if (!TELEFONO.matches(telefono)) "Escribe un teléfono válido (solo números, mínimo 7)." else null,
        )
        _estado.update { it.copy(errores = errores, mensajeError = null) }
        if (!errores.esValido) return

        _estado.update { it.copy(enviando = true) }
        val nueva = NuevaCita(e.nombre.trim(), telefono, e.barberoId!!, e.servicioId!!, e.fecha, e.hora!!)
        when (val r = citas.crear(sesion.token, nueva)) {
            is Resultado.Exito -> _estado.update { it.copy(enviando = false, citaCreada = r.valor) }
            Resultado.SesionExpirada -> { _estado.update { it.copy(enviando = false) }; alExpirar() }
            is Resultado.Error -> if (r.codigo == 409) {
                // Otra persona tomó la hora entre la consulta y la confirmación.
                _estado.update { it.copy(enviando = false, hora = null, mensajeError = HORA_TOMADA) }
                cargarHoras()
                _estado.update { it.copy(mensajeError = HORA_TOMADA) }
            } else {
                _estado.update { it.copy(enviando = false, mensajeError = r.mensaje) }
            }
            Resultado.SinConexion -> _estado.update { it.copy(enviando = false, mensajeError = r.mensajeDeFallo()) }
        }
    }

    /** Vuelve al formulario tras agendar; conserva catálogo, nombre y teléfono. */
    fun nuevaCita() = _estado.update {
        it.copy(
            servicioId = null, barberoId = null, fecha = hoy(), horas = emptyList(), hora = null,
            errores = ErroresAgendar(), mensajeError = null, citaCreada = null,
        )
    }

    companion object {
        const val FECHA_PASADA = "Elige una fecha de hoy en adelante."
        const val HORA_TOMADA = "Esa hora acaba de ser tomada. Elige otra."
        private val TELEFONO = Regex("^\\d{7,15}$")
    }
}
