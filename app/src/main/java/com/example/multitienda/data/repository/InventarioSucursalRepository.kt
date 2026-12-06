package com.example.multitienda.data.repository

import com.example.multitienda.BuildConfig
import com.example.multitienda.data.local.BranchDAO
import com.example.multitienda.data.local.BranchInventoryDAO
import com.example.multitienda.data.local.ProductoDAO
import com.example.multitienda.data.remote.ActualizarStockSucursalRequestDto
import com.example.multitienda.data.remote.InventarioSucursalApiService
import com.example.multitienda.data.remote.ProductoApiService
import com.example.multitienda.data.remote.RetrofitClient
import com.example.multitienda.data.remote.TransferenciaStockRequestDto
import com.example.multitienda.modelo.Branch
import com.example.multitienda.modelo.BranchInventory
import com.example.multitienda.modelo.InventarioSucursalDetalle
import com.example.multitienda.modelo.Producto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

data class ResultadoTransferencia(
    val exito: Boolean,
    val stockOrigenAnterior: Int = 0,
    val stockOrigenNuevo: Int = 0,
    val stockDestinoAnterior: Int = 0,
    val stockDestinoNuevo: Int = 0,
    val error: String? = null
)

/**
 * Repositorio de inventario independiente por sucursal ([BranchInventory]).
 *
 * Reglas de arquitectura:
 * - El catálogo general ([Producto]) es compartido; las existencias pertenecen exclusivamente
 *   a la relación única (productoId, sucursalId).
 * - Modificar el stock en una sucursal NUNCA altera el inventario de otras sucursales.
 * - Un producto puede existir en el catálogo general sin tener registro en todas las sucursales.
 */
class InventarioSucursalRepository(
    private val branchDao: BranchDAO,
    private val inventoryDao: BranchInventoryDAO,
    private val productoDao: ProductoDAO,
    private val inventarioApi: InventarioSucursalApiService? = RetrofitClient.inventarioApi,
    private val productoApi: ProductoApiService? = RetrofitClient.productoApi
) {

    val sucursales: Flow<List<Branch>> = branchDao.listarSucursales()
    val sucursalesHabilitadas: Flow<List<Branch>> = branchDao.listarHabilitadas()
    val inventarioGlobal: Flow<List<InventarioSucursalDetalle>> = inventoryDao.listarTodoDetallado()
    val bajoMinimoGlobal: Flow<List<InventarioSucursalDetalle>> = inventoryDao.listarBajoMinimoGlobal()

    fun listarPorSucursal(sucursalId: String): Flow<List<InventarioSucursalDetalle>> =
        inventoryDao.listarPorSucursal(Branch.resolverIdDesdeNombre(sucursalId))

    fun listarBajoMinimoPorSucursal(sucursalId: String): Flow<List<InventarioSucursalDetalle>> =
        inventoryDao.listarBajoMinimoPorSucursal(Branch.resolverIdDesdeNombre(sucursalId))

    fun listarSucursalesDeProducto(productoId: Int): Flow<List<InventarioSucursalDetalle>> =
        inventoryDao.listarSucursalesDeProducto(productoId)

    suspend fun obtenerRegistro(productoId: Int, sucursalId: String): BranchInventory? =
        inventoryDao.obtenerRegistro(productoId, Branch.resolverIdDesdeNombre(sucursalId))

    suspend fun obtenerDetalle(productoId: Int, sucursalId: String): InventarioSucursalDetalle? =
        inventoryDao.obtenerDetalle(productoId, Branch.resolverIdDesdeNombre(sucursalId))

    suspend fun obtenerDetallePorCodigo(codigoBarras: String, sucursalId: String): InventarioSucursalDetalle? =
        inventoryDao.obtenerDetallePorCodigo(codigoBarras.trim(), Branch.resolverIdDesdeNombre(sucursalId))

    /**
     * Garantiza que las sucursales oficiales existan en Room y reconcilia de forma idempotente
     * cualquier producto que aún no tenga su registro inicial en `branch_inventory` (solo en su
     * sucursal original, sin inventar existencias para las demás).
     */
    suspend fun inicializarYReconciliar(permitirDatosPrueba: Boolean = BuildConfig.DEBUG) {
        branchDao.insertarSiNoExiste(Branch.predeterminadas)

        val productos = productoDao.listarProductosOrdenados().first()
        val registrosExistentes = inventoryDao.contarRegistros()
        val ahora = System.currentTimeMillis()

        // Reconciliación segura: cada producto sin registro obtiene su fila única en su sucursal original
        productos.forEach { prod ->
            val branchId = Branch.resolverIdDesdeNombre(prod.sucursal)
            val yaExiste = inventoryDao.obtenerRegistro(prod.id, branchId) != null
            if (!yaExiste && registrosExistentes == 0) {
                inventoryDao.guardarOActualizar(
                    BranchInventory(
                        productoId = prod.id,
                        sucursalId = branchId,
                        stockActual = prod.stock,
                        stockMinimo = prod.stockMinimo,
                        fechaActualizacion = ahora
                    )
                )
            }
        }

        // En entorno de desarrollo, agregar existencias independientes de ejemplo para algunos
        // productos compartidos en más de una sucursal (sin duplicar ni inventar en producción).
        if (permitirDatosPrueba && registrosExistentes == 0 && productos.isNotEmpty()) {
            val codigosMultisucursal = mapOf(
                "7801610001622" to listOf(
                    Triple(Branch.ID_SANTIAGO_CENTRO, 14, 10),
                    Triple(Branch.ID_PROVIDENCIA, 6, 8)
                ),
                "7802900001122" to listOf(
                    Triple(Branch.ID_PUDAHUEL, 18, 8),
                    Triple(Branch.ID_PROVIDENCIA, 9, 6)
                ),
                "7802800001100" to listOf(
                    Triple(Branch.ID_SANTIAGO_CENTRO, 22, 10),
                    Triple(Branch.ID_LOGISTICA_SUR, 50, 20)
                ),
                "7804610002210" to listOf(
                    Triple(Branch.ID_PUDAHUEL, 16, 6),
                    Triple(Branch.ID_SANTIAGO_CENTRO, 4, 8)
                ),
                "7804610003344" to listOf(
                    Triple(Branch.ID_SANTIAGO_CENTRO, 11, 5),
                    Triple(Branch.ID_PROVIDENCIA, 2, 5)
                )
            )
            productos.forEach { prod ->
                codigosMultisucursal[prod.codigoBarras]?.forEach { (branchId, stock, min) ->
                    if (inventoryDao.obtenerRegistro(prod.id, branchId) == null) {
                        inventoryDao.guardarOActualizar(
                            BranchInventory(
                                productoId = prod.id,
                                sucursalId = branchId,
                                stockActual = stock,
                                stockMinimo = min,
                                fechaActualizacion = ahora
                            )
                        )
                    }
                }
            }
        }
    }

    /**
     * Crea o actualiza las existencias de un producto EXCLUSIVAMENTE en la sucursal indicada.
     * Nunca altera los registros de otras sucursales.
     */
    suspend fun guardarStockEnSucursal(
        productoId: Int,
        sucursalId: String,
        nuevoStock: Int,
        nuevoStockMinimo: Int? = null
    ): BranchInventory {
        require(nuevoStock >= 0) { "El stock no puede ser negativo" }
        val branchId = Branch.resolverIdDesdeNombre(sucursalId)
        branchDao.insertarSiNoExiste(Branch.predeterminadas)

        val ahora = System.currentTimeMillis()
        val existente = inventoryDao.obtenerRegistro(productoId, branchId)
        val stockMinFinal = (nuevoStockMinimo ?: existente?.stockMinimo ?: 5).coerceAtLeast(0)

        val guardado = if (existente == null) {
            val nuevo = BranchInventory(
                productoId = productoId,
                sucursalId = branchId,
                stockActual = nuevoStock,
                stockMinimo = stockMinFinal,
                fechaActualizacion = ahora
            )
            val idGenerado = inventoryDao.guardarOActualizar(nuevo).toInt()
            nuevo.copy(id = idGenerado)
        } else {
            inventoryDao.actualizarStockYMinimo(
                productoId = productoId,
                sucursalId = branchId,
                nuevoStock = nuevoStock,
                nuevoStockMinimo = stockMinFinal,
                fechaActualizacion = ahora
            )
            existente.copy(
                stockActual = nuevoStock,
                stockMinimo = stockMinFinal,
                fechaActualizacion = ahora
            )
        }

        // Sincronizar contra ms-productos por sucursal (Offline-First)
        try {
            val productoLocal = productoDao.obtenerPorId(productoId)
            val idRemoto = buscarIdRemotoProducto(productoLocal?.codigoBarras.orEmpty())
            if (idRemoto != null) {
                inventarioApi?.actualizarStockSucursal(
                    branchId = branchId,
                    productoId = idRemoto,
                    request = ActualizarStockSucursalRequestDto(
                        stockActual = nuevoStock,
                        stockMinimo = stockMinFinal
                    )
                )
            }
        } catch (_: Exception) {
            // Respaldo Offline-First: ya persistido en Room
        }

        return guardado
    }

    /**
     * Transfiere unidades de un mismo producto desde [sucursalOrigenId] hacia [sucursalDestinoId].
     * Solo modifica las existencias de las dos sucursales involucradas.
     */
    suspend fun transferirStock(
        productoId: Int,
        sucursalOrigenId: String,
        sucursalDestinoId: String,
        cantidad: Int,
        motivo: String = ""
    ): ResultadoTransferencia {
        val origenId = Branch.resolverIdDesdeNombre(sucursalOrigenId)
        val destinoId = Branch.resolverIdDesdeNombre(sucursalDestinoId)

        if (origenId == destinoId) {
            return ResultadoTransferencia(
                exito = false,
                error = "La sucursal de origen y destino deben ser distintas."
            )
        }
        if (cantidad <= 0) {
            return ResultadoTransferencia(
                exito = false,
                error = "La cantidad a transferir debe ser mayor a 0."
            )
        }

        val regOrigen = inventoryDao.obtenerRegistro(productoId, origenId)
            ?: return ResultadoTransferencia(
                exito = false,
                error = "El producto no tiene existencias registradas en la sucursal de origen."
            )

        if (cantidad > regOrigen.stockActual) {
            return ResultadoTransferencia(
                exito = false,
                error = "Stock insuficiente en origen (disponible: ${regOrigen.stockActual} uds)."
            )
        }

        val regDestino = inventoryDao.obtenerRegistro(productoId, destinoId)
        val stockOrigenAnterior = regOrigen.stockActual
        val stockOrigenNuevo = stockOrigenAnterior - cantidad
        val stockDestinoAnterior = regDestino?.stockActual ?: 0
        val stockDestinoNuevo = stockDestinoAnterior + cantidad
        val ahora = System.currentTimeMillis()

        branchDao.insertarSiNoExiste(Branch.predeterminadas)
        inventoryDao.actualizarStock(productoId, origenId, stockOrigenNuevo, ahora)
        if (regDestino == null) {
            inventoryDao.guardarOActualizar(
                BranchInventory(
                    productoId = productoId,
                    sucursalId = destinoId,
                    stockActual = stockDestinoNuevo,
                    stockMinimo = regOrigen.stockMinimo,
                    fechaActualizacion = ahora
                )
            )
        } else {
            inventoryDao.actualizarStock(productoId, destinoId, stockDestinoNuevo, ahora)
        }

        try {
            val prodLocal = productoDao.obtenerPorId(productoId)
            val idRemoto = buscarIdRemotoProducto(prodLocal?.codigoBarras.orEmpty())
            if (idRemoto != null) {
                inventarioApi?.transferirStock(
                    TransferenciaStockRequestDto(
                        productoId = idRemoto,
                        sucursalOrigenId = origenId,
                        sucursalDestinoId = destinoId,
                        cantidad = cantidad,
                        motivo = motivo.trim()
                    )
                )
            }
        } catch (_: Exception) {
            // Offline-First: transferencia ya aplicada en Room
        }

        return ResultadoTransferencia(
            exito = true,
            stockOrigenAnterior = stockOrigenAnterior,
            stockOrigenNuevo = stockOrigenNuevo,
            stockDestinoAnterior = stockDestinoAnterior,
            stockDestinoNuevo = stockDestinoNuevo
        )
    }

    /**
     * Sincroniza existencias independientes por sucursal desde MS-2 (`GET /api/inventario`).
     */
    suspend fun sincronizarDesdeServidor() {
        try {
            branchDao.insertarSiNoExiste(Branch.predeterminadas)
            val respSucursales = inventarioApi?.listarSucursales()
            if (respSucursales != null && respSucursales.isSuccessful) {
                respSucursales.body().orEmpty().forEach { dto ->
                    if (dto.id.isNotBlank() && dto.nombre.isNotBlank()) {
                        branchDao.guardarOActualizar(
                            Branch(
                                id = dto.id,
                                nombre = dto.nombre,
                                direccion = dto.direccion,
                                tipo = dto.tipo,
                                habilitada = dto.habilitada
                            )
                        )
                    }
                }
            }

            val respInv = inventarioApi?.listarTodoInventario() ?: return
            if (!respInv.isSuccessful) return

            respInv.body().orEmpty().forEach { remoto ->
                if (remoto.codigoBarras.isBlank() || remoto.sucursalId.isBlank()) return@forEach
                val prodLocal = productoDao.obtenerPorCodigo(remoto.codigoBarras) ?: return@forEach
                val branchId = Branch.resolverIdDesdeNombre(remoto.sucursalId)
                val existente = inventoryDao.obtenerRegistro(prodLocal.id, branchId)
                val fecha = if (remoto.fechaActualizacion > 0L) remoto.fechaActualizacion else System.currentTimeMillis()
                if (existente == null) {
                    inventoryDao.guardarOActualizar(
                        BranchInventory(
                            productoId = prodLocal.id,
                            sucursalId = branchId,
                            stockActual = remoto.stockActual,
                            stockMinimo = remoto.stockMinimo,
                            fechaActualizacion = fecha
                        )
                    )
                } else {
                    inventoryDao.actualizarStockYMinimo(
                        productoId = prodLocal.id,
                        sucursalId = branchId,
                        nuevoStock = remoto.stockActual,
                        nuevoStockMinimo = remoto.stockMinimo,
                        fechaActualizacion = fecha
                    )
                }
            }
        } catch (_: Exception) {
            // Modo Offline-First: conserva los datos locales de Room
        }
    }

    private suspend fun buscarIdRemotoProducto(codigo: String): Long? {
        if (codigo.isBlank()) return null
        return try {
            val resp = productoApi?.obtenerProductoPorCodigo(codigo.trim())
            if (resp != null && resp.isSuccessful) resp.body()?.id else null
        } catch (_: Exception) {
            null
        }
    }
}
