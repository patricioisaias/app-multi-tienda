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

    fun porProducto(codigo: String): Flow<List<Movimiento>> =
        dao.listarPorProducto(codigo.trim())

    suspend fun registrar(movimiento: Movimiento): Long {
        val idLocal = dao.agregarMovimiento(movimiento)
        try {
            api?.registrarMovimiento(
                MovimientoRequestDto(
                    codigoBarras = movimiento.codigoBarras,
                    tipo = movimiento.tipo,
                    cantidad = abs(movimiento.cantidad).coerceAtLeast(1),
                    motivo = movimiento.motivo,
                    tienda = movimiento.tienda.ifBlank { "Bodega Pudahuel (Central)" },
                    fechaMillis = movimiento.fechaMillis
                )
            )
        } catch (_: Exception) {
            // Respaldo Offline-First: el movimiento ya quedó guardado en Room
        }
        return idLocal
    }
}
