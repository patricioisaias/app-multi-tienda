package com.example.multitienda.modelo

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "movimientos")
data class Movimiento(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val codigoBarras: String = "",
    val productoNombre: String = "",
    val tipo: String = "",
    val cantidad: Int = 0,
    val stockAnterior: Int = 0,
    val stockNuevo: Int = 0,
    val motivo: String = "",
    val sucursalId: String = "",
    val tienda: String = "",
    val fechaMillis: Long = System.currentTimeMillis(),
    val estado: String = ESTADO_ACREDITADO,
    val solicitante: String = "",
    val aprobadoPor: String = "",
    val cantidadSolicitada: Int = 0
) {
    companion object {
        const val ESTADO_PENDIENTE = "PENDIENTE"
        const val ESTADO_ACREDITADO = "ACREDITADO"
        const val ESTADO_RECHAZADO = "RECHAZADO"
    }
}
