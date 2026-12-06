package com.example.multitienda.data.repository

import com.example.multitienda.data.local.MovimientoDAO
import com.example.multitienda.data.remote.MovimientoApiService
import com.example.multitienda.data.remote.MovimientoRequestDto
import com.example.multitienda.data.remote.RetrofitClient
import com.example.multitienda.modelo.Movimiento
import kotlin.math.abs
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio de movimientos con estrategia Offline-First (IE 2.3.1 + IE 3.1.2).
 *
 * Persiste primero en la tabla Room "movimientos" y sincroniza cada operación
 * contra el Microservicio 3 (`ms-movimientos`, puerto 8083) mediante Retrofit.
 */
class MovimientoRepository(
    private val dao: MovimientoDAO,
    private val api: MovimientoApiService? = RetrofitClient.movimientoApi
) {

    val movimientos: Flow<List<Movimiento>> = dao.listarMovimientos()
    val solicitudesPendientes: Flow<List<Movimiento>> = dao.listarPendientes()
    val conteoPendientes: Flow<Int> = dao.contarPendientes()

    fun porProducto(codigo: String): Flow<List<Movimiento>> =
        dao.listarPorProducto(codigo.trim())

    suspend fun registrar(movimiento: Movimiento): Long {
        val idLocal = dao.agregarMovimiento(movimiento)
        try {
            api?.registrarMovimiento(
                MovimientoRequestDto(
                    codigoBarras = movimiento.codigoBarras,
                    productoNombre = movimiento.productoNombre,
                    tipo = movimiento.tipo,
                    cantidad = abs(
                        if (movimiento.cantidadSolicitada > 0) movimiento.cantidadSolicitada else movimiento.cantidad
                    ).coerceAtLeast(1),
                    stockAnterior = movimiento.stockAnterior,
                    stockNuevo = movimiento.stockNuevo,
                    diferencia = movimiento.cantidad,
                    motivo = movimiento.motivo,
                    tienda = movimiento.tienda.ifBlank { "Bodega Pudahuel (Central)" },
                    fechaMillis = movimiento.fechaMillis,
                    estado = movimiento.estado,
                    solicitante = movimiento.solicitante,
                    aprobadoPor = movimiento.aprobadoPor
                )
            )
        } catch (_: Exception) {
            // Respaldo Offline-First: el movimiento ya quedó guardado en Room
        }
        return idLocal
    }

    /**
     * Resuelve una solicitud pendiente (ACREDITADO o RECHAZADO) en Room y sincroniza
     * la acreditación con MS-3 (`ms-movimientos`).
     */
    suspend fun resolverSolicitud(
        movimiento: Movimiento,
        nuevoEstado: String,
        cantidadFinalDelta: Int,
        cantidadSolicitadaFinal: Int,
        motivoFinal: String,
        aprobadoPor: String
    ): Boolean {
        val actualizado = dao.actualizarResolucion(
            id = movimiento.id,
            estado = nuevoEstado,
            cantidad = cantidadFinalDelta,
            cantidadSolicitada = cantidadSolicitadaFinal,
            motivo = motivoFinal,
            aprobadoPor = aprobadoPor
        ) > 0

        if (nuevoEstado == Movimiento.ESTADO_ACREDITADO) {
            try {
                api?.registrarMovimiento(
                    MovimientoRequestDto(
                        codigoBarras = movimiento.codigoBarras,
                        tipo = movimiento.tipo,
                        cantidad = abs(
                            if (cantidadSolicitadaFinal > 0) cantidadSolicitadaFinal else cantidadFinalDelta
                        ).coerceAtLeast(1),
                        motivo = motivoFinal,
                        tienda = movimiento.tienda.ifBlank { "Bodega Pudahuel (Central)" },
                        fechaMillis = System.currentTimeMillis(),
                        estado = Movimiento.ESTADO_ACREDITADO,
                        solicitante = movimiento.solicitante,
                        aprobadoPor = aprobadoPor
                    )
                )
            } catch (_: Exception) {
                // Modo Offline-First: la acreditación ya quedó registrada en Room
            }
        }
        return actualizado
    }
}
