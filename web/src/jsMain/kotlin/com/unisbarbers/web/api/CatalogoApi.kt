package com.unisbarbers.web.api

import kotlinx.serialization.builtins.ListSerializer

/** Consultas públicas del catálogo (lo único que necesitan el catálogo y agendar). SOLID I. */
interface CatalogoSoloLectura {
    suspend fun barberos(incluirInactivos: Boolean = false): Resultado<List<Barbero>>
    suspend fun servicios(): Resultado<List<Servicio>>
}

/** Catálogo completo, con las operaciones de administración. */
interface ServicioCatalogo : CatalogoSoloLectura {
    suspend fun crearBarbero(token: String, datos: DatosBarbero): Resultado<Barbero>
    suspend fun editarBarbero(token: String, id: Int, datos: DatosBarbero): Resultado<Barbero>
    suspend fun cambiarEstadoBarbero(token: String, id: Int, activo: Boolean): Resultado<Barbero>
    suspend fun crearServicio(token: String, datos: DatosServicio): Resultado<Servicio>
    suspend fun editarServicio(token: String, id: Int, datos: DatosServicio): Resultado<Servicio>
}

class CatalogoApi(urlBase: String, http: ClienteHttp) : ServicioCatalogo {

    private val api = ApiBase(urlBase, http)

    override suspend fun barberos(incluirInactivos: Boolean): Resultado<List<Barbero>> {
        val ruta = if (incluirInactivos) "/barberos?incluir_inactivos=true" else "/barberos"
        return api.llamar(Metodo.GET, ruta, ListSerializer(Barbero.serializer()))
    }

    override suspend fun servicios(): Resultado<List<Servicio>> =
        api.llamar(Metodo.GET, "/servicios", ListSerializer(Servicio.serializer()))

    override suspend fun crearBarbero(token: String, datos: DatosBarbero): Resultado<Barbero> =
        api.llamar(Metodo.POST, "/barberos", Barbero.serializer(), api.aJson(DatosBarbero.serializer(), datos), token)

    override suspend fun editarBarbero(token: String, id: Int, datos: DatosBarbero): Resultado<Barbero> =
        api.llamar(Metodo.PUT, "/barberos/$id", Barbero.serializer(), api.aJson(DatosBarbero.serializer(), datos), token)

    override suspend fun cambiarEstadoBarbero(token: String, id: Int, activo: Boolean): Resultado<Barbero> =
        api.llamar(
            Metodo.PATCH, "/barberos/$id/estado", Barbero.serializer(),
            api.aJson(CambioEstadoBarbero.serializer(), CambioEstadoBarbero(activo)), token,
        )

    override suspend fun crearServicio(token: String, datos: DatosServicio): Resultado<Servicio> =
        api.llamar(Metodo.POST, "/servicios", Servicio.serializer(), api.aJson(DatosServicio.serializer(), datos), token)

    override suspend fun editarServicio(token: String, id: Int, datos: DatosServicio): Resultado<Servicio> =
        api.llamar(Metodo.PUT, "/servicios/$id", Servicio.serializer(), api.aJson(DatosServicio.serializer(), datos), token)
}
