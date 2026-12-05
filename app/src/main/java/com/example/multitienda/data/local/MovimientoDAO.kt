package com.example.multitienda.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import com.example.multitienda.modelo.Movimiento
import kotlinx.coroutines.flow.Flow

@Dao
interface MovimientoDAO {

    @Insert
    suspend fun agregarMovimiento(movimiento: Movimiento): Long

    @Query("SELECT * FROM movimientos ORDER BY fechaMillis DESC")
    fun listarMovimientos(): Flow<List<Movimiento>>

    @Query("SELECT * FROM movimientos WHERE estado = 'PENDIENTE' ORDER BY fechaMillis DESC")
    fun listarPendientes(): Flow<List<Movimiento>>

    @Query("SELECT COUNT(*) FROM movimientos WHERE estado = 'PENDIENTE'")
    fun contarPendientes(): Flow<Int>

    @Query("SELECT * FROM movimientos WHERE codigoBarras = :codigo ORDER BY fechaMillis DESC")
    fun listarPorProducto(codigo: String): Flow<List<Movimiento>>

    @Query(
        """
        UPDATE movimientos
        SET estado = :estado,
            cantidad = :cantidad,
            cantidadSolicitada = :cantidadSolicitada,
            motivo = :motivo,
            aprobadoPor = :aprobadoPor
        WHERE id = :id
        """
    )
    suspend fun actualizarResolucion(
        id: Int,
        estado: String,
        cantidad: Int,
        cantidadSolicitada: Int,
        motivo: String,
        aprobadoPor: String
    ): Int
}
