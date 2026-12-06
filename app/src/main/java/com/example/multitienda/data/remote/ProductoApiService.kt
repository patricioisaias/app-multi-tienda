package com.example.multitienda.data.remote

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path

// =========================================================================
// DTOs de comunicación JSON con MS-2 (ms-productos — Puerto 8082)
// =========================================================================

/**
 * Los nombres de los campos coinciden exactamente con la entidad Room [Producto]
 * para que Retrofit/Gson los mapee sin conversiones adicionales.
 */
data class ProductoRemotoDto(
    val id: Long = 0,
    val codigoBarras: String = "",
    val nombre: String = "",
    val marca: String = "",
    val categoria: String = "General",
    val precio: Double = 0.0,
    val stock: Int = 0,
    val stockMinimo: Int = 5,
    val sucursal: String = "Bodega Pudahuel (Central)",
    val imagenUrl: String? = null
)

data class StockRequestDto(
    val stock: Int
)

data class ImagenUploadResponseDto(
    val nombreArchivo: String = "",
    val imagenUrl: String = ""
)

/**
 * Interfaz Retrofit para consumir Microservicio 2: `ms-productos` (Puerto 8082).
 * Cubre el CRUD completo de `/api/productos` (IE 3.1.2).
 */
interface ProductoApiService {

    @GET("api/productos")
    suspend fun listarProductos(): Response<List<ProductoRemotoDto>>

    @GET("api/productos/{id}")
    suspend fun obtenerProducto(@Path("id") id: Long): Response<ProductoRemotoDto>

    @GET("api/productos/codigo/{ean}")
    suspend fun obtenerProductoPorCodigo(@Path("ean") ean: String): Response<ProductoRemotoDto>

    @POST("api/productos")
    suspend fun crearProducto(@Body producto: ProductoRemotoDto): Response<ProductoRemotoDto>

    @PUT("api/productos/{id}")
    suspend fun actualizarProducto(
        @Path("id") id: Long,
        @Body producto: ProductoRemotoDto
    ): Response<ProductoRemotoDto>

    @PATCH("api/productos/{id}/stock")
    suspend fun actualizarStock(
        @Path("id") id: Long,
        @Body request: StockRequestDto
    ): Response<ProductoRemotoDto>

    @DELETE("api/productos/{id}")
    suspend fun eliminarProducto(@Path("id") id: Long): Response<Unit>

    @Multipart
    @POST("api/productos/imagenes")
    suspend fun subirImagen(@Part archivo: MultipartBody.Part): Response<ImagenUploadResponseDto>

    @DELETE("api/productos/{id}/imagen")
    suspend fun eliminarImagenProducto(@Path("id") id: Long): Response<ProductoRemotoDto>
}
