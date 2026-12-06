package com.example.multitienda.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.example.multitienda.modelo.BranchInventory
import com.example.multitienda.modelo.InventarioSucursalDetalle
import kotlinx.coroutines.flow.Flow

@Dao
interface BranchInventoryDAO {

    @Query(
        """
        SELECT
            bi.id AS inventarioId,
            p.id AS productoId,
            p.codigoBarras AS codigoBarras,
            p.nombre AS nombre,
            p.marca AS marca,
            p.categoria AS categoria,
            p.precio AS precio,
            p.imagenUrl AS imagenUrl,
            bi.sucursalId AS sucursalId,
            b.nombre AS sucursalNombre,
            bi.stockActual AS stockActual,
            bi.stockMinimo AS stockMinimo,
            bi.fechaActualizacion AS fechaActualizacion
        FROM branch_inventory bi
        INNER JOIN productos p ON p.id = bi.productoId
        INNER JOIN branches b ON b.id = bi.sucursalId
        ORDER BY p.nombre ASC, b.id ASC
        """
    )
    fun listarTodoDetallado(): Flow<List<InventarioSucursalDetalle>>

    @Query(
        """
        SELECT
            bi.id AS inventarioId,
            p.id AS productoId,
            p.codigoBarras AS codigoBarras,
            p.nombre AS nombre,
            p.marca AS marca,
            p.categoria AS categoria,
            p.precio AS precio,
            p.imagenUrl AS imagenUrl,
            bi.sucursalId AS sucursalId,
            b.nombre AS sucursalNombre,
            bi.stockActual AS stockActual,
            bi.stockMinimo AS stockMinimo,
            bi.fechaActualizacion AS fechaActualizacion
        FROM branch_inventory bi
        INNER JOIN productos p ON p.id = bi.productoId
        INNER JOIN branches b ON b.id = bi.sucursalId
        WHERE bi.sucursalId = :sucursalId
        ORDER BY p.nombre ASC
        """
    )
    fun listarPorSucursal(sucursalId: String): Flow<List<InventarioSucursalDetalle>>

    @Query(
        """
        SELECT
            bi.id AS inventarioId,
            p.id AS productoId,
            p.codigoBarras AS codigoBarras,
            p.nombre AS nombre,
            p.marca AS marca,
            p.categoria AS categoria,
            p.precio AS precio,
            p.imagenUrl AS imagenUrl,
            bi.sucursalId AS sucursalId,
            b.nombre AS sucursalNombre,
            bi.stockActual AS stockActual,
            bi.stockMinimo AS stockMinimo,
            bi.fechaActualizacion AS fechaActualizacion
        FROM branch_inventory bi
        INNER JOIN productos p ON p.id = bi.productoId
        INNER JOIN branches b ON b.id = bi.sucursalId
        WHERE bi.stockActual < bi.stockMinimo
        ORDER BY bi.stockActual ASC, p.nombre ASC
        """
    )
    fun listarBajoMinimoGlobal(): Flow<List<InventarioSucursalDetalle>>

    @Query(
        """
        SELECT
            bi.id AS inventarioId,
            p.id AS productoId,
            p.codigoBarras AS codigoBarras,
            p.nombre AS nombre,
            p.marca AS marca,
            p.categoria AS categoria,
            p.precio AS precio,
            p.imagenUrl AS imagenUrl,
            bi.sucursalId AS sucursalId,
            b.nombre AS sucursalNombre,
            bi.stockActual AS stockActual,
            bi.stockMinimo AS stockMinimo,
            bi.fechaActualizacion AS fechaActualizacion
        FROM branch_inventory bi
        INNER JOIN productos p ON p.id = bi.productoId
        INNER JOIN branches b ON b.id = bi.sucursalId
        WHERE bi.sucursalId = :sucursalId AND bi.stockActual < bi.stockMinimo
        ORDER BY bi.stockActual ASC, p.nombre ASC
        """
    )
    fun listarBajoMinimoPorSucursal(sucursalId: String): Flow<List<InventarioSucursalDetalle>>

    @Query(
        """
        SELECT
            bi.id AS inventarioId,
            p.id AS productoId,
            p.codigoBarras AS codigoBarras,
            p.nombre AS nombre,
            p.marca AS marca,
            p.categoria AS categoria,
            p.precio AS precio,
            p.imagenUrl AS imagenUrl,
            bi.sucursalId AS sucursalId,
            b.nombre AS sucursalNombre,
            bi.stockActual AS stockActual,
            bi.stockMinimo AS stockMinimo,
            bi.fechaActualizacion AS fechaActualizacion
        FROM branch_inventory bi
        INNER JOIN productos p ON p.id = bi.productoId
        INNER JOIN branches b ON b.id = bi.sucursalId
        WHERE bi.productoId = :productoId
        ORDER BY b.id ASC
        """
    )
    fun listarSucursalesDeProducto(productoId: Int): Flow<List<InventarioSucursalDetalle>>

    @Query(
        """
        SELECT * FROM branch_inventory
        WHERE productoId = :productoId AND sucursalId = :sucursalId
        LIMIT 1
        """
    )
    suspend fun obtenerRegistro(productoId: Int, sucursalId: String): BranchInventory?

    @Query(
        """
        SELECT
            bi.id AS inventarioId,
            p.id AS productoId,
            p.codigoBarras AS codigoBarras,
            p.nombre AS nombre,
            p.marca AS marca,
            p.categoria AS categoria,
            p.precio AS precio,
            p.imagenUrl AS imagenUrl,
            bi.sucursalId AS sucursalId,
            b.nombre AS sucursalNombre,
            bi.stockActual AS stockActual,
            bi.stockMinimo AS stockMinimo,
            bi.fechaActualizacion AS fechaActualizacion
        FROM branch_inventory bi
        INNER JOIN productos p ON p.id = bi.productoId
        INNER JOIN branches b ON b.id = bi.sucursalId
        WHERE bi.productoId = :productoId AND bi.sucursalId = :sucursalId
        LIMIT 1
        """
    )
    suspend fun obtenerDetalle(productoId: Int, sucursalId: String): InventarioSucursalDetalle?

    @Query(
        """
        SELECT
            bi.id AS inventarioId,
            p.id AS productoId,
            p.codigoBarras AS codigoBarras,
            p.nombre AS nombre,
            p.marca AS marca,
            p.categoria AS categoria,
            p.precio AS precio,
            p.imagenUrl AS imagenUrl,
            bi.sucursalId AS sucursalId,
            b.nombre AS sucursalNombre,
            bi.stockActual AS stockActual,
            bi.stockMinimo AS stockMinimo,
            bi.fechaActualizacion AS fechaActualizacion
        FROM branch_inventory bi
        INNER JOIN productos p ON p.id = bi.productoId
        INNER JOIN branches b ON b.id = bi.sucursalId
        WHERE p.codigoBarras = :codigoBarras AND bi.sucursalId = :sucursalId
        LIMIT 1
        """
    )
    suspend fun obtenerDetallePorCodigo(codigoBarras: String, sucursalId: String): InventarioSucursalDetalle?

    @Query("SELECT COUNT(*) FROM branch_inventory")
    suspend fun contarRegistros(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(registro: BranchInventory): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarOActualizar(registro: BranchInventory): Long

    @Query(
        """
        UPDATE branch_inventory
        SET stockActual = :nuevoStock, fechaActualizacion = :fechaActualizacion
        WHERE productoId = :productoId AND sucursalId = :sucursalId
        """
    )
    suspend fun actualizarStock(
        productoId: Int,
        sucursalId: String,
        nuevoStock: Int,
        fechaActualizacion: Long = System.currentTimeMillis()
    ): Int

    @Query(
        """
        UPDATE branch_inventory
        SET stockActual = :nuevoStock, stockMinimo = :nuevoStockMinimo, fechaActualizacion = :fechaActualizacion
        WHERE productoId = :productoId AND sucursalId = :sucursalId
        """
    )
    suspend fun actualizarStockYMinimo(
        productoId: Int,
        sucursalId: String,
        nuevoStock: Int,
        nuevoStockMinimo: Int,
        fechaActualizacion: Long = System.currentTimeMillis()
    ): Int
}
