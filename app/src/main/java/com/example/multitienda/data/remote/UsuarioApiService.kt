package com.example.multitienda.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// =========================================================================
// DTOs de comunicación JSON con MS-1 (ms-usuarios — Puerto 8081)
// =========================================================================

data class LoginRequestDto(
    val email: String,
    val password: String
)

data class RegistroUsuarioRequestDto(
    val nombre: String,
    val email: String,
    val password: String,
    val rol: String,
    val puesto: String? = null
)

data class RecuperarPasswordRequestDto(
    val email: String,
    val nuevaPassword: String
)

data class ActualizarPerfilRequestDto(
    val nombre: String,
    val rol: String,
    val puesto: String? = null,
    val nuevaPassword: String? = null
)

data class UsuarioRemotoDto(
    val id: Long = 0,
    val email: String = "",
    val nombre: String = "",
    val puesto: String = "",
    val rol: String = ""
)

data class TiendaRemotaDto(
    val id: String = "",
    val nombre: String = "",
    val direccion: String = "",
    val tipo: String = "",
    val habilitada: Boolean = true
)

data class ActualizarTiendaRequestDto(
    val habilitada: Boolean,
    val nombre: String? = null,
    val direccion: String? = null,
    val tipo: String? = null
)

/**
 * Interfaz Retrofit para consumir Microservicio 1: `ms-usuarios` (Puerto 8081).
 * Cubre operaciones CRUD de `/api/usuarios` y `/api/tiendas`.
 */
interface UsuarioApiService {

    // --- Endpoints de Usuarios y Autenticación ---

    @GET("api/usuarios")
    suspend fun listarUsuarios(): Response<List<UsuarioRemotoDto>>

    @GET("api/usuarios/email/{email}")
    suspend fun obtenerUsuarioPorEmail(@Path("email") email: String): Response<UsuarioRemotoDto>

    @POST("api/usuarios/login")
    suspend fun login(@Body request: LoginRequestDto): Response<UsuarioRemotoDto>

    @POST("api/usuarios/registro")
    suspend fun registrarUsuario(@Body request: RegistroUsuarioRequestDto): Response<UsuarioRemotoDto>

    @PUT("api/usuarios/recuperar")
    suspend fun recuperarPassword(@Body request: RecuperarPasswordRequestDto): Response<UsuarioRemotoDto>

    @PUT("api/usuarios/mi-perfil/{id}")
    suspend fun actualizarMiPerfil(
        @Path("id") id: Long,
        @Body request: ActualizarPerfilRequestDto
    ): Response<UsuarioRemotoDto>

    @PUT("api/usuarios/{id}")
    suspend fun actualizarPerfil(
        @Path("id") id: Long,
        @Body request: ActualizarPerfilRequestDto
    ): Response<UsuarioRemotoDto>

    @DELETE("api/usuarios/{id}")
    suspend fun eliminarUsuario(@Path("id") id: Long): Response<Unit>

    // --- Endpoints de Tiendas y Sucursales ---

    @GET("api/tiendas")
    suspend fun listarTiendas(): Response<List<TiendaRemotaDto>>

    @PUT("api/tiendas/{id}")
    suspend fun actualizarTienda(
        @Path("id") id: String,
        @Body request: ActualizarTiendaRequestDto
    ): Response<TiendaRemotaDto>
}
