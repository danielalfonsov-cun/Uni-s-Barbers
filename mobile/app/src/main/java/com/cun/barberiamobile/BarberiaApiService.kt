package com.cun.barberiamobile

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val nombre: String,
    val email: String,
    val password: String
)

data class AuthResponse(
    val usuario_id: Int,
    val nombre: String,
    val email: String,
    val rol: String,
    val token: String
)

data class CitaOut(
    val id: Int,
    val cliente_nombre: String,
    val cliente_telefono: String,
    val barbero_id: Int,
    val barbero_nombre: String,
    val servicio_id: Int,
    val servicio_nombre: String,
    val servicio_precio: Double,
    val fecha: String,
    val hora: String,
    val estado: String,
    val usuario_id: Int?
)

interface BarberiaApi {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @GET("barberos")
    suspend fun getBarberos(): Response<List<Barbero>>

    @GET("servicios")
    suspend fun getServicios(): Response<List<Servicio>>

    @GET("disponibilidad")
    suspend fun getDisponibilidad(
        @Query("barbero_id") barberoId: Int,
        @Query("fecha") fecha: String
    ): Response<DisponibilidadResponse>

    @POST("citas")
    suspend fun crearCita(
        @Header("Authorization") token: String,
        @Body cita: CitaRequest
    ): Response<CitaOut>

    @GET("citas")
    suspend fun getCitas(
        @Header("Authorization") token: String,
        @Query("fecha") fecha: String? = null
    ): Response<List<CitaOut>>

    @PATCH("citas/{id}/estado")
    suspend fun actualizarEstadoCita(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body body: EstadoCitaRequest
    ): Response<CitaOut>
}

object RetrofitClient {
    val baseUrl: String = BuildConfig.API_BASE_URL

    var bearerToken: String? = null
    var usuarioEmail: String = ""
    var usuarioPassword: String = ""
    var usuarioNombre: String = ""
    var usuarioRol: String = ""

    val api: BarberiaApi by lazy {
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BarberiaApi::class.java)
    }

    suspend fun iniciarSesion(email: String, password: String): Result<AuthResponse> {
        return try {
            val res = api.login(LoginRequest(email.trim(), password))
            if (res.isSuccessful && res.body() != null) {
                val auth = res.body()!!
                usuarioEmail = auth.email
                usuarioPassword = password
                usuarioNombre = auth.nombre
                usuarioRol = auth.rol
                bearerToken = "Bearer ${auth.token}"
                Result.success(auth)
            } else {
                Result.failure(Exception("Credenciales inválidas (HTTP ${res.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun cerrarSesion() {
        bearerToken = null
        usuarioEmail = ""
        usuarioPassword = ""
        usuarioNombre = ""
        usuarioRol = ""
    }

    suspend fun obtenerTokenValido(): String? {
        if (!bearerToken.isNullOrEmpty()) return bearerToken
        if (usuarioEmail.isNotEmpty() && usuarioPassword.isNotEmpty()) {
            val res = iniciarSesion(usuarioEmail, usuarioPassword)
            if (res.isSuccess) return bearerToken
        }
        return null
    }
}
