package com.example.multitienda.modelo

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Entidad normalizada de sucursales / bodegas (Branch).
 */
@Entity(
    tableName = "branches",
    indices = [Index(value = ["nombre"], unique = true)]
)
data class Branch(
    @PrimaryKey val id: String,
    val nombre: String,
    val direccion: String = "",
    val tipo: String = "Tienda Retail",
    val habilitada: Boolean = true
) {
    companion object {
        const val ID_PUDAHUEL = "T-01"
        const val ID_SANTIAGO_CENTRO = "T-02"
        const val ID_PROVIDENCIA = "T-03"
        const val ID_LOGISTICA_SUR = "T-04"

        const val NOMBRE_PUDAHUEL = "Bodega Pudahuel (Central)"
        const val NOMBRE_SANTIAGO_CENTRO = "Sucursal Santiago Centro"
        const val NOMBRE_PROVIDENCIA = "Tienda Providencia"
        const val NOMBRE_LOGISTICA_SUR = "Bodega Logística Sur"

        val predeterminadas: List<Branch> = listOf(
            Branch(ID_PUDAHUEL, NOMBRE_PUDAHUEL, "Parque Enea #1240", "Bodega Principal", true),
            Branch(ID_SANTIAGO_CENTRO, NOMBRE_SANTIAGO_CENTRO, "Av. Libertador B. O'Higgins #450", "Tienda Retail", true),
            Branch(ID_PROVIDENCIA, NOMBRE_PROVIDENCIA, "Av. Providencia #1890", "Tienda Retail", true),
            Branch(ID_LOGISTICA_SUR, NOMBRE_LOGISTICA_SUR, "Camino Nos #500, San Bernardo", "Bodega Satélite", true)
        )

        fun resolverIdDesdeNombre(nombreOSucursalId: String?): String {
            val limpio = nombreOSucursalId?.trim().orEmpty()
            if (limpio.isEmpty()) return ID_PUDAHUEL
            predeterminadas.firstOrNull {
                it.id.equals(limpio, ignoreCase = true) ||
                    it.nombre.equals(limpio, ignoreCase = true)
            }?.let { return it.id }

            return when {
                limpio.contains("Santiago", ignoreCase = true) -> ID_SANTIAGO_CENTRO
                limpio.contains("Providencia", ignoreCase = true) -> ID_PROVIDENCIA
                limpio.contains("Sur", ignoreCase = true) ||
                    limpio.contains("Bernardo", ignoreCase = true) -> ID_LOGISTICA_SUR
                else -> ID_PUDAHUEL
            }
        }

        fun resolverNombreDesdeId(sucursalId: String?): String {
            val limpio = sucursalId?.trim().orEmpty()
            return predeterminadas.firstOrNull {
                it.id.equals(limpio, ignoreCase = true) ||
                    it.nombre.equals(limpio, ignoreCase = true)
            }?.nombre ?: NOMBRE_PUDAHUEL
        }
    }
}
