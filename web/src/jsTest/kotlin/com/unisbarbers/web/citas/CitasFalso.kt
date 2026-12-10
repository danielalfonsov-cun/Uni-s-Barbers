package com.unisbarbers.web.citas

import com.unisbarbers.web.api.Cita
import com.unisbarbers.web.api.NuevaCita
import com.unisbarbers.web.api.Resultado
import com.unisbarbers.web.api.ServicioCitas

/** Backend de citas falso: respuestas preparadas y registro de lo que se pidió. */
class CitasFalso : ServicioCitas {
    var horasPorFecha: MutableMap<String, List<String>> = mutableMapOf()
    var resultadoHoras: Resultado<List<String>>? = null
    var resultadoCrear: Resultado<Cita>? = null
    var resultadoListar: Resultado<List<Cita>> = Resultado.Exito(emptyList())
    var resultadoCambio: ((Int, String) -> Resultado<Cita>)? = null

    val consultasHoras = mutableListOf<Pair<Int, String>>()
    val creadas = mutableListOf<NuevaCita>()
    val listados = mutableListOf<String?>()
    val cambios = mutableListOf<Pair<Int, String>>()

    override suspend fun disponibilidad(barberoId: Int, fecha: String): Resultado<List<String>> {
        consultasHoras += barberoId to fecha
        return resultadoHoras ?: Resultado.Exito(horasPorFecha[fecha] ?: emptyList())
    }

    override suspend fun crear(token: String, nueva: NuevaCita): Resultado<Cita> {
        creadas += nueva
        return resultadoCrear ?: Resultado.Exito(citaDe(nueva))
    }

    override suspend fun listar(token: String, fecha: String?): Resultado<List<Cita>> {
        listados += fecha
        return resultadoListar
    }

    override suspend fun cambiarEstado(token: String, citaId: Int, estado: String): Resultado<Cita> {
        cambios += citaId to estado
        return resultadoCambio?.invoke(citaId, estado) ?: Resultado.Error("sin preparar", 500)
    }

    companion object {
        fun citaDe(n: NuevaCita, id: Int = 1, estado: String = "PENDIENTE") = Cita(
            id = id, clienteNombre = n.clienteNombre, clienteTelefono = n.clienteTelefono,
            barberoId = n.barberoId, barberoNombre = "Carlos Mendoza", servicioId = n.servicioId,
            servicioNombre = "Corte Clásico", servicioPrecio = 25000, fecha = n.fecha, hora = n.hora,
            estado = estado,
        )
    }
}
