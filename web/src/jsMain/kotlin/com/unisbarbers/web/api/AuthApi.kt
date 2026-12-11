package com.unisbarbers.web.api

sealed interface ResultadoLogin {
    data class Exito(val sesion: Sesion) : ResultadoLogin
    data object CredencialesInvalidas : ResultadoLogin
    data object SinConexion : ResultadoLogin
    data class ErrorServidor(val mensaje: String) : ResultadoLogin
}

/** Lo que el controlador de login necesita del backend. */
interface ServicioLogin {
    suspend fun login(email: String, password: String): ResultadoLogin
}

/** Lo que el controlador de registro necesita del backend. */
interface ServicioRegistro {
    suspend fun registrar(nombre: String, email: String, password: String): Resultado<Sesion>
}

/** Cliente de /api/v1/auth (login y registro) según docs/api-contract.md. */
class AuthApi(urlBase: String, http: ClienteHttp) : ServicioLogin, ServicioRegistro {

    private val api = ApiBase(urlBase, http)

    override suspend fun login(email: String, password: String): ResultadoLogin {
        val cuerpo = api.aJson(LoginRequest.serializer(), LoginRequest(email, password))
        return when (val r = api.llamar(Metodo.POST, "/auth/login", Sesion.serializer(), cuerpo)) {
            is Resultado.Exito -> ResultadoLogin.Exito(r.valor)
            is Resultado.Error ->
                if (r.codigo == 401) ResultadoLogin.CredencialesInvalidas else ResultadoLogin.ErrorServidor(r.mensaje)
            Resultado.SinConexion -> ResultadoLogin.SinConexion
            Resultado.SesionExpirada -> ResultadoLogin.CredencialesInvalidas // no aplica: login no envía token
        }
    }

    override suspend fun registrar(nombre: String, email: String, password: String): Resultado<Sesion> {
        val cuerpo = api.aJson(RegistroRequest.serializer(), RegistroRequest(nombre, email, password))
        return api.llamar(Metodo.POST, "/auth/register", Sesion.serializer(), cuerpo)
    }
}
