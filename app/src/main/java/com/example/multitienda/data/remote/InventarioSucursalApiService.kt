package com.example.multitienda.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

data class BranchRemotoDto(
    val id: String = "",
    val nombre: String = "",
    val direccion: String = "",
    val tipo: String = "",
    val habilitada: Boolean = true
)

data class BranchInventoryRemotoDto(
    val id: Long = 0,
    val productoId: Long = 0,
    val codigoBarras: String = "",
    val nombreProducto: String = "",
    val marca: String = "",
    val categoria: String = "General",
    val precio: Double = 0.0,
    val imagenUrl: String? = null,
    val sucursalId: String = "",
    val sucursalNombre: String = "",
    val stockActual: Int = 0,
    val stockMinimo: Int = 5,
    val fechaActualizacion: Long = 0L
)

data class ActualizarStockSucursalRequestDto(
    val stockActual: Int,
    val stockMinimo: Int? = null
)

data class TransferenciaStockRequestDto(
    val productoId: Long,
    val sucursalOrigenId: String,
    val sucursalDestinoId: String,
    val cantidad: Int,
    val motivo: String = ""
)

/**
 * Interfaz Retrofit para inventario independiente por sucursal en MS-2 (`ms-productos`).
 */
interface InventarioSucursalApiService {

    @GET("api/sucursales")
    suspend fun listarSucursales(): Response<List<BranchRemotoDto>>

    @GET("api/inventario")
    suspend fun listarTodoInventario(): Response<List<BranchInventoryRemotoDto>>

    @GET("api/inventario/sucursal/{branchId}")
    suspend fun listarPorSucursal(@Path("branchId") branchId: String): Response<List<BranchInventoryRemotoDto>>

    @GET("api/inventario/producto/{productoId}")
    suspend fun listarPorProducto(@Path("productoId") productoId: Long): Response<List<BranchInventoryRemotoDto>>

    @PUT("api/inventario/sucursal/{branchId}/producto/{productoId}")
    suspend fun actualizarStockSucursal(
        @Path("branchId") branchId: String,
        @Path("productoId") productoId: Long,
        @Body request: ActualizarStockSucursalRequestDto
    ): Response<BranchInventoryRemotoDto>

    @POST("api/inventario/transferencias")
    suspend fun transferirStock(
        @Body request: TransferenciaStockRequestDto
    ): Response<List<BranchInventoryRemotoDto>>
}
