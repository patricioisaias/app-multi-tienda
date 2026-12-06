package com.example.multitienda.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

// =========================================================================
// DTOs de comunicación JSON con MS-3 (ms-movimientos — Puerto 8083)
// =========================================================================

data class MovimientoRequestDto(
    val codigoBarras: String,
    val productoNombre: String = "",
    val tipo: String,
    val cantidad: Int,
    val stockAnterior: Int? = null,
    val stockNuevo: Int? = null,
    val diferencia: Int? = null,
    val motivo: String = "",
    val tienda: String = "",
    val fechaMillis: Long = System.currentTimeMillis(),
    val estado: String = "ACREDITADO",
    val solicitante: String = "",
    val aprobadoPor: String = ""
)

data class ActualizarEstadoMovimientoRequestDto(
    val estado: String,
    val cantidad: Int? = null,
    val motivo: String? = null,
    val aprobadoPor: String? = null
)

data class MovimientoRemotoDto(
    val id: Long = 0,
    val codigoBarras: String = "",
    val productoNombre: String = "",
    val tipo: String = "",
    val cantidad: Int = 0,
    val stockAnterior: Int? = null,
    val stockNuevo: Int? = null,
    val diferencia: Int? = null,
    val motivo: String = "",
    val tienda: String = "",
    val fechaMillis: Long = 0L,
    val estado: String = "ACREDITADO",
    val solicitante: String = "",
    val aprobadoPor: String = ""
)

data class AlertaQuiebreRemotaDto(
    val id: Long = 0,
    val codigoBarras: String = "",
    val nombre: String = "",
    val categoria: String = "",
    val stock: Int = 0,
    val stockMinimo: Int = 0,
    val faltantes: Int = 0,
    val nivelCriticidad: String = ""
)

/**
 * Interfaz Retrofit para consumir Microservicio 3: `ms-movimientos` (Puerto 8083).
 * Cubre operaciones de `/api/movimientos` y `/api/alertas/quiebres` (IE 3.1.2).
 */
interface MovimientoApiService {

    @GET("api/movimientos")
    suspend fun listarMovimientos(): Response<List<MovimientoRemotoDto>>

    @GET("api/movimientos/codigo/{ean}")
    suspend fun listarPorCodigo(@Path("ean") ean: String): Response<List<MovimientoRemotoDto>>

    @POST("api/movimientos")
    suspend fun registrarMovimiento(@Body request: MovimientoRequestDto): Response<MovimientoRemotoDto>

    @PATCH("api/movimientos/{id}/estado")
    suspend fun actualizarEstado(
        @Path("id") id: Long,
        @Body request: ActualizarEstadoMovimientoRequestDto
    ): Response<MovimientoRemotoDto>

    @DELETE("api/movimientos/{id}")
    suspend fun eliminarMovimiento(@Path("id") id: Long): Response<Unit>

    @GET("api/alertas/quiebres")
    suspend fun listarAlertasQuiebre(): Response<List<AlertaQuiebreRemotaDto>>
}
