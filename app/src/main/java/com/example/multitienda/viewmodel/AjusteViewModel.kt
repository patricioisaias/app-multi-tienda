package com.example.multitienda.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.multitienda.data.local.AppDatabase
import com.example.multitienda.data.repository.InventarioSucursalRepository
import com.example.multitienda.data.repository.MovimientoRepository
import com.example.multitienda.data.repository.ProductoRepository
import com.example.multitienda.modelo.Branch
import com.example.multitienda.modelo.Movimiento
import com.example.multitienda.modelo.Producto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AjusteEstado(
    val cargando: Boolean = false,
    val error: String? = null,
    val confirmado: Boolean = false,
    val productoSeleccionado: Producto? = null,
    val buscandoProducto: Boolean = false,
    val codigoConsultado: String = ""
)

class AjusteViewModel @JvmOverloads constructor(
    application: Application,
    private val productoRepository: ProductoRepository = ProductoRepository(
        AppDatabase.getDatabase(application).productoDAO()
    ),
    private val movimientoRepository: MovimientoRepository = MovimientoRepository(
        AppDatabase.getDatabase(application).movimientoDAO()
    ),
    private val inventarioSucursalRepository: InventarioSucursalRepository? = null
) : AndroidViewModel(application) {

    private val inventarioRepoReal: InventarioSucursalRepository? by lazy {
        inventarioSucursalRepository ?: runCatching {
            val dbPath = getApplication<Application>().getDatabasePath("base_productos")?.absolutePath
            if (dbPath.isNullOrBlank()) return@runCatching null
            val db = AppDatabase.getDatabase(getApplication())
            InventarioSucursalRepository(db.branchDAO(), db.branchInventoryDAO(), db.productoDAO())
        }.getOrNull()
    }

    private val _estado = MutableStateFlow(AjusteEstado())
    val estado: StateFlow<AjusteEstado> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            productoRepository.sembrarSiVacio()
        }
    }

    fun buscarProductoPorCodigo(codigo: String, sucursal: String? = null) {
        val limpio = codigo.trim()
        if (limpio.isEmpty()) {
            _estado.update {
                it.copy(
                    productoSeleccionado = null,
                    buscandoProducto = false,
                    codigoConsultado = ""
                )
            }
            return
        }
        _estado.update { it.copy(buscandoProducto = true, codigoConsultado = limpio) }
        viewModelScope.launch {
            val branchId = sucursal?.takeIf { it.isNotBlank() }?.let { Branch.resolverIdDesdeNombre(it) }
            val detalleSucursal = if (branchId != null) {
                inventarioRepoReal?.obtenerDetallePorCodigo(limpio, branchId)
            } else {
                null
            }
            val producto = detalleSucursal?.aProductoDeSucursal()
                ?: productoRepository.obtenerPorCodigo(limpio)?.let { prod ->
                    if (branchId != null && inventarioRepoReal != null) {
                        prod.copy(
                            stock = 0,
                            sucursal = Branch.resolverNombreDesdeId(branchId)
                        )
                    } else {
                        prod
                    }
                }
            _estado.update {
                if (it.codigoConsultado == limpio) {
                    it.copy(productoSeleccionado = producto, buscandoProducto = false)
                } else {
                    it
                }
            }
        }
    }

    fun registrar(
        codigo: String,
        tipo: String,
        cantidad: Int,
        motivo: String,
        tienda: String,
        solicitante: String = "",
        requiereAprobacion: Boolean = true
    ) {
        val esConteo = tipo == "Ajuste / Conteo"
        if ((!esConteo && cantidad <= 0) || (esConteo && cantidad < 0)) {
            _estado.update {
                it.copy(
                    cargando = false,
                    confirmado = false,
                    error = if (esConteo) "Ingrese una cantidad válida (0 o más)" else "Ingrese una cantidad válida mayor a 0"
                )
            }
            return
        }

        _estado.update { it.copy(cargando = true, error = null, confirmado = false) }

        viewModelScope.launch {
            try {
                val producto = productoRepository.obtenerPorCodigo(codigo)
                if (producto == null) {
                    _estado.update {
                        it.copy(
                            cargando = false,
                            productoSeleccionado = null,
                            error = "No existe un producto con el código ${codigo.trim()}"
                        )
                    }
                    return@launch
                }

                val branchId = Branch.resolverIdDesdeNombre(tienda.ifBlank { producto.sucursal })
                val branchNombre = Branch.resolverNombreDesdeId(branchId)
                val invSucursal = inventarioRepoReal?.obtenerRegistro(producto.id, branchId)
                val stockSucursalActual = invSucursal?.stockActual
                    ?: if (inventarioRepoReal == null) producto.stock else 0

                val (nuevoStock, diferencia) = when (tipo) {
                    "Entrada" -> (stockSucursalActual + cantidad) to cantidad

                    "Salida" -> {
                        if (cantidad > stockSucursalActual) {
                            _estado.update {
                                it.copy(
                                    cargando = false,
                                    productoSeleccionado = producto.copy(
                                        stock = stockSucursalActual,
                                        sucursal = branchNombre
                                    ),
                                    error = "Stock insuficiente en $branchNombre: disponible $stockSucursalActual"
                                )
                            }
                            return@launch
                        }
                        (stockSucursalActual - cantidad) to -cantidad
                    }

                    "Ajuste / Conteo" -> cantidad to (cantidad - stockSucursalActual)

                    else -> {
                        _estado.update {
                            it.copy(
                                cargando = false,
                                productoSeleccionado = producto,
                                error = "Tipo de movimiento no válido"
                            )
                        }
                        return@launch
                    }
                }

                if (!requiereAprobacion) {
                    if (inventarioRepoReal != null) {
                        inventarioRepoReal!!.guardarStockEnSucursal(producto.id, branchId, nuevoStock)
                    } else {
                        productoRepository.actualizarStock(producto.id, nuevoStock)
                    }
                }

                movimientoRepository.registrar(
                    Movimiento(
                        codigoBarras = producto.codigoBarras,
                        productoNombre = producto.nombre,
                        tipo = tipo,
                        cantidad = diferencia,
                        stockAnterior = stockSucursalActual,
                        stockNuevo = nuevoStock,
                        motivo = motivo.trim().ifBlank { "Sin observación" },
                        sucursalId = branchId,
                        tienda = branchNombre,
                        estado = if (requiereAprobacion) {
                            Movimiento.ESTADO_PENDIENTE
                        } else {
                            Movimiento.ESTADO_ACREDITADO
                        },
                        solicitante = solicitante.trim(),
                        cantidadSolicitada = cantidad
                    )
                )

                _estado.update {
                    it.copy(
                        cargando = false,
                        error = null,
                        confirmado = true,
                        productoSeleccionado = producto
                    )
                }
            } catch (e: Exception) {
                _estado.update {
                    it.copy(
                        cargando = false,
                        confirmado = false,
                        error = "No se pudo registrar el ajuste: ${e.message ?: "error desconocido"}"
                    )
                }
            }
        }
    }

    fun consumirConfirmado() {
        _estado.update { it.copy(confirmado = false) }
    }

    fun limpiarError() {
        _estado.update { it.copy(error = null) }
    }
}
