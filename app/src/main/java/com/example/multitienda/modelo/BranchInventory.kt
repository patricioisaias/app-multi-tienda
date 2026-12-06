package com.example.multitienda.modelo

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Inventario independiente por sucursal (BranchInventory).
 *
 * Relaciona un producto del catálogo compartido ([Producto]) con una sucursal específica ([Branch]),
 * garantizando unicidad mediante el índice UNIQUE(productoId, sucursalId).
 * Un producto puede existir en el catálogo general sin tener registro en todas las sucursales.
 */
@Entity(
    tableName = "branch_inventory",
    foreignKeys = [
        ForeignKey(
            entity = Producto::class,
            parentColumns = ["id"],
            childColumns = ["productoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Branch::class,
            parentColumns = ["id"],
            childColumns = ["sucursalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["productoId", "sucursalId"], unique = true),
        Index(value = ["productoId"]),
        Index(value = ["sucursalId"])
    ]
)
data class BranchInventory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productoId: Int,
    val sucursalId: String,
    val stockActual: Int = 0,
    val stockMinimo: Int = 5,
    val fechaActualizacion: Long = System.currentTimeMillis()
)

/**
 * Proyección de lectura que une el catálogo compartido ([Producto]), la sucursal ([Branch])
 * y sus existencias independientes ([BranchInventory]).
 */
data class InventarioSucursalDetalle(
    val inventarioId: Int = 0,
    val productoId: Int,
    val codigoBarras: String,
    val nombre: String,
    val marca: String = "",
    val categoria: String = "General",
    val precio: Double = 0.0,
    val imagenUrl: String? = null,
    val sucursalId: String,
    val sucursalNombre: String,
    val stockActual: Int,
    val stockMinimo: Int,
    val fechaActualizacion: Long = System.currentTimeMillis()
) {
    /**
     * Proyecta el registro de inventario de esta sucursal a [Producto] para reutilizar
     * componentes visuales (tarjetas, fichas, reportes) conservando stock y sucursal exactos.
     */
    fun aProductoDeSucursal(): Producto = Producto(
        id = productoId,
        codigoBarras = codigoBarras,
        nombre = nombre,
        marca = marca,
        categoria = categoria,
        precio = precio,
        stock = stockActual,
        stockMinimo = stockMinimo,
        sucursal = sucursalNombre,
        imagenUrl = imagenUrl
    )
}
