package com.cun.barberiamobile

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

// --- Modelos DTO alineados con docs/api-contract.md ---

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


// --- Interfaz Retrofit (Endpoints REST v1) ---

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

// --- Cliente Singleton con Autenticación Bearer Automática ---

object RetrofitClient {
    private const val BASE_URL = "http://10.0.2.2:8000/api/v1/"

    var bearerToken: String? = null

    val api: BarberiaApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BarberiaApi::class.java)
    }

    suspend fun obtenerTokenValido(): String? {
        if (!bearerToken.isNullOrEmpty()) return bearerToken

        // 1. Inicia sesión con el usuario CLIENTE precargado en database/schema.sql
        val credenciales = LoginRequest("cliente@barberia.com", "cliente123")
        val resLogin = api.login(credenciales)
        if (resLogin.isSuccessful) {
            bearerToken = "Bearer ${resLogin.body()?.token}"
            return bearerToken
        }

        // 2. Respaldo si la BD fue reiniciada sin datos semilla
        val resReg = api.register(
            RegisterRequest("Cliente Móvil", credenciales.email, credenciales.password)
        )
        if (resReg.isSuccessful) {
            bearerToken = "Bearer ${resReg.body()?.token}"
            return bearerToken
        }

        return null
    }
}