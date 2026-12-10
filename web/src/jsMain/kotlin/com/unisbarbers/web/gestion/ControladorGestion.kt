package com.unisbarbers.web.gestion

import com.unisbarbers.web.api.Barbero
import com.unisbarbers.web.api.DatosBarbero
import com.unisbarbers.web.api.DatosServicio
import com.unisbarbers.web.api.Resultado
import com.unisbarbers.web.api.Servicio
import com.unisbarbers.web.api.ServicioCatalogo
import com.unisbarbers.web.api.Sesion
import com.unisbarbers.web.comun.mensajeDeFallo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class ErroresBarbero(val nombre: String? = null, val especialidad: String? = null) {
    val esValido get() = nombre == null && especialidad == null
}

data class ErroresServicio(val nombre: String? = null, val duracion: String? = null, val precio: String? = null) {
    val esValido get() = nombre == null && duracion == null && precio == null
}

/** Mismas reglas que CatalogoService del backend, para avisar antes de enviar. */
object ValidadorGestion {

    fun barbero(nombre: String, especialidad: String) = ErroresBarbero(
        nombre = if (nombre.trim().length < 2) "Escribe el nombre (mínimo 2 letras)." else null,
        especialidad = if (especialidad.trim().length < 3) "Escribe la especialidad (mínimo 3 letras)." else null,
    )

    fun servicio(nombre: String, duracion: String, precio: String) = ErroresServicio(
        nombre = if (nombre.trim().length < 3) "Escribe el nombre (mínimo 3 letras)." else null,
        duracion = if (aEntero(duracion)?.let { it in 1..240 } != true) "La duración debe estar entre 1 y 240 minutos." else null,
        precio = if ((aEntero(precio) ?: 0) <= 0) "Escribe un precio mayor a cero (solo números)." else null,
    )

    /** "$25.000" → 25000; null si queda algo que no sea un número entero. */
    fun aEntero(texto: String): Int? =
        texto.filterNot { it == '$' || it == '.' || it == ' ' }.takeIf { t -> t.isNotEmpty() && t.all { it.isDigit() } }?.toIntOrNull()
}

/** Formulario del modal. id == null: crear; id != null: editar ese registro. */
data class FormBarbero(
    val id: Int? = null,
    val nombre: String = "",
    val especialidad: String = "",
    val errores: ErroresBarbero = ErroresBarbero(),
    val abierto: Boolean = false,
    val mensajeError: String? = null,
)

data class FormServicio(
    val id: Int? = null,
    val nombre: String = "",
    val duracion: String = "",
    val precio: String = "",
    val errores: ErroresServicio = ErroresServicio(),
    val abierto: Boolean = false,
    val mensajeError: String? = null,
)

data class EstadoGestion(
    val cargando: Boolean = false,
    val barberos: List<Barbero> = emptyList(),
    val servicios: List<Servicio> = emptyList(),
    val formBarbero: FormBarbero = FormBarbero(),
    val formServicio: FormServicio = FormServicio(),
    val guardando: Boolean = false,
    val aviso: String? = null,
    val mensajeError: String? = null,
)

/** Gestión del administrador: crear, editar y activar/desactivar barberos; crear y editar servicios. */
class ControladorGestion(
    private val catalogo: ServicioCatalogo,
    private val sesion: Sesion,
    private val alExpirar: () -> Unit,
) {
    private val _estado = MutableStateFlow(EstadoGestion())
    val estado: StateFlow<EstadoGestion> = _estado

    suspend fun cargar() {
        _estado.update { it.copy(cargando = true, mensajeError = null) }
        val barberos = catalogo.barberos(incluirInactivos = true)
        val servicios = catalogo.servicios()
        if (barberos is Resultado.Exito && servicios is Resultado.Exito) {
            _estado.update { it.copy(cargando = false, barberos = barberos.valor, servicios = servicios.valor) }
        } else {
            _estado.update { it.copy(cargando = false, mensajeError = barberos.mensajeDeFallo() ?: servicios.mensajeDeFallo()) }
        }
    }

    // ------------------------------ Barberos ------------------------------

    fun nuevoBarbero() = _estado.update { it.copy(formBarbero = FormBarbero(abierto = true), aviso = null) }

    fun editarBarbero(b: Barbero) =
        _estado.update { it.copy(formBarbero = FormBarbero(b.id, b.nombre, b.especialidad, abierto = true), aviso = null) }

    fun cancelarBarbero() = _estado.update { it.copy(formBarbero = FormBarbero()) }

    fun cambiarBarbero(nombre: String? = null, especialidad: String? = null) = _estado.update {
        val f = it.formBarbero
        it.copy(formBarbero = f.copy(
            nombre = nombre ?: f.nombre,
            especialidad = especialidad ?: f.especialidad,
            errores = f.errores.copy(
                nombre = if (nombre != null) null else f.errores.nombre,
                especialidad = if (especialidad != null) null else f.errores.especialidad,
            ),
        ))
    }

    suspend fun guardarBarbero() {
        val f = _estado.value.formBarbero
        val errores = ValidadorGestion.barbero(f.nombre, f.especialidad)
        _estado.update { it.copy(formBarbero = f.copy(errores = errores, mensajeError = null), aviso = null, mensajeError = null) }
        if (!errores.esValido) return

        val datos = DatosBarbero(f.nombre.trim(), f.especialidad.trim())
        val llamada = if (f.id == null) catalogo.crearBarbero(sesion.token, datos) else catalogo.editarBarbero(sesion.token, f.id, datos)
        ejecutar(llamada, alFallar = { m -> _estado.update { it.copy(formBarbero = it.formBarbero.copy(mensajeError = m)) } }) { b ->
            _estado.update {
                it.copy(
                    barberos = if (f.id == null) it.barberos + b else it.barberos.map { x -> if (x.id == b.id) b else x },
                    formBarbero = FormBarbero(),
                    aviso = if (f.id == null) "Barbero creado." else "Barbero actualizado.",
                )
            }
        }
    }

    suspend fun alternarActivo(b: Barbero) {
        _estado.update { it.copy(aviso = null, mensajeError = null) }
        ejecutar(catalogo.cambiarEstadoBarbero(sesion.token, b.id, !b.activo), alFallar = { m -> _estado.update { it.copy(mensajeError = m) } }) { nuevo ->
            _estado.update {
                it.copy(
                    barberos = it.barberos.map { x -> if (x.id == nuevo.id) nuevo else x },
                    aviso = "${nuevo.nombre} ahora está ${if (nuevo.activo) "activo" else "inactivo"}.",
                )
            }
        }
    }

    // ------------------------------ Servicios -----------------------------

    fun nuevoServicio() = _estado.update { it.copy(formServicio = FormServicio(abierto = true), aviso = null) }

    fun editarServicio(s: Servicio) = _estado.update {
        it.copy(formServicio = FormServicio(s.id, s.nombre, s.duracionMin.toString(), s.precio.toString(), abierto = true), aviso = null)
    }

    fun cancelarServicio() = _estado.update { it.copy(formServicio = FormServicio()) }

    fun cambiarServicio(nombre: String? = null, duracion: String? = null, precio: String? = null) = _estado.update {
        val f = it.formServicio
        it.copy(formServicio = f.copy(
            nombre = nombre ?: f.nombre,
            duracion = duracion ?: f.duracion,
            precio = precio ?: f.precio,
            errores = ErroresServicio(
                nombre = if (nombre != null) null else f.errores.nombre,
                duracion = if (duracion != null) null else f.errores.duracion,
                precio = if (precio != null) null else f.errores.precio,
            ),
        ))
    }

    suspend fun guardarServicio() {
        val f = _estado.value.formServicio
        val errores = ValidadorGestion.servicio(f.nombre, f.duracion, f.precio)
        _estado.update { it.copy(formServicio = f.copy(errores = errores, mensajeError = null), aviso = null, mensajeError = null) }
        if (!errores.esValido) return

        val datos = DatosServicio(f.nombre.trim(), ValidadorGestion.aEntero(f.duracion)!!, ValidadorGestion.aEntero(f.precio)!!)
        val llamada = if (f.id == null) catalogo.crearServicio(sesion.token, datos) else catalogo.editarServicio(sesion.token, f.id, datos)
        ejecutar(llamada, alFallar = { m -> _estado.update { it.copy(formServicio = it.formServicio.copy(mensajeError = m)) } }) { s ->
            _estado.update {
                it.copy(
                    servicios = if (f.id == null) it.servicios + s else it.servicios.map { x -> if (x.id == s.id) s else x },
                    formServicio = FormServicio(),
                    aviso = if (f.id == null) "Servicio creado." else "Servicio actualizado.",
                )
            }
        }
    }

    /** Manejo común de la respuesta: éxito, sesión expirada u otro error (el modal sigue abierto con lo escrito). */
    private fun <T> ejecutar(llamada: Resultado<T>, alFallar: (String?) -> Unit, alExito: (T) -> Unit) {
        _estado.update { it.copy(guardando = true) }
        when (llamada) {
            is Resultado.Exito -> alExito(llamada.valor)
            Resultado.SesionExpirada -> alExpirar()
            else -> alFallar(llamada.mensajeDeFallo())
        }
        _estado.update { it.copy(guardando = false) }
    }
}
