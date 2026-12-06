package com.example.multitienda.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

data class CategoriaRemotaDto(
    val id: Long = 0,
    val nombre: String = "",
    val descripcion: String = ""
)

interface CategoriaApiService {
    @GET("api/categorias")
    suspend fun listarCategorias(): Response<List<CategoriaRemotaDto>>

    @POST("api/categorias")
    suspend fun crearCategoria(@Body categoria: CategoriaRemotaDto): Response<CategoriaRemotaDto>

    @PUT("api/categorias/{id}")
    suspend fun actualizarCategoria(
        @Path("id") id: Long,
        @Body categoria: CategoriaRemotaDto
    ): Response<CategoriaRemotaDto>

    @DELETE("api/categorias/{id}")
    suspend fun eliminarCategoria(
        @Path("id") id: Long,
        @Query("reasignarA") reasignarA: String? = null
    ): Response<Unit>
}
