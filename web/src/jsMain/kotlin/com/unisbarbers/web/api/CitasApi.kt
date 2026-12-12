package com.unisbarbers.web.api

import kotlinx.serialization.builtins.ListSerializer

/** Lo que las pantallas de citas necesitan del backend. */
interface ServicioCitas {
    suspend fun disponibilidad(barberoId: Int, fecha: String): Resultado<List<String>>
    suspend fun crear(token: String, nueva: NuevaCita): Resultado<Cita>

    /** CLIENTE: solo sus citas. ADMIN: todas (opcionalmente de una fecha). */
    suspend fun listar(token: String, fecha: String? = null): Resultado<List<Cita>>
    suspend fun cambiarEstado(token: String, citaId: Int, estado: String): Resultado<Cita>
}

class CitasApi(urlBase: String, http: ClienteHttp) : ServicioCitas {

    private val api = ApiBase(urlBase, http)

    override suspend fun disponibilidad(barberoId: Int, fecha: String): Resultado<List<String>> =
        when (val r = api.llamar(Metodo.GET, "/disponibilidad?barbero_id=$barberoId&fecha=$fecha", Disponibilidad.serializer())) {
            is Resultado.Exito -> Resultado.Exito(r.valor.horasDisponibles)
            is Resultado.Error -> r
            Resultado.SesionExpirada -> Resultado.SesionExpirada
            Resultado.SinConexion -> Resultado.SinConexion
        }

    override suspend fun crear(token: String, nueva: NuevaCita): Resultado<Cita> =
        api.llamar(Metodo.POST, "/citas", Cita.serializer(), api.aJson(NuevaCita.serializer(), nueva), token)

    override suspend fun listar(token: String, fecha: String?): Resultado<List<Cita>> {
        val ruta = if (fecha == null) "/citas" else "/citas?fecha=$fecha"
        return api.llamar(Metodo.GET, ruta, ListSerializer(Cita.serializer()), token = token)
    }

    override suspend fun cambiarEstado(token: String, citaId: Int, estado: String): Resultado<Cita> =
        api.llamar(
            Metodo.PATCH, "/citas/$citaId/estado", Cita.serializer(),
            api.aJson(CambioEstadoCita.serializer(), CambioEstadoCita(estado)), token,
        )
}
