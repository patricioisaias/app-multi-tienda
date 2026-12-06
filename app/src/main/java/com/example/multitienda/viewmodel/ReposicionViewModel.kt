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

data class ReposicionUiState(
    val producto: Producto? = null,
    val cantidad: String = "10",
    val motivo: String = "Reposición urgente por quiebre de stock",
    val errorCantidad: String? = null,
    val cargando: Boolean = false,
    val confirmada: Boolean = false,
    val mensajeError: String? = null
)

class ReposicionViewModel @JvmOverloads constructor(
    application: Application,
    private val productoRepo: ProductoRepository = ProductoRepository(
        AppDatabase.getDatabase(application).productoDAO()
    ),
    private val movimientoRepo: MovimientoRepository = MovimientoRepository(
        AppDatabase.getDatabase(application).movimientoDAO()
    ),
    private val inventarioSucursalRepo: InventarioSucursalRepository? = null
) : AndroidViewModel(application) {

    private val inventarioRepoReal: InventarioSucursalRepository? by lazy {
        inventarioSucursalRepo ?: runCatching {
            val dbPath = getApplication<Application>().getDatabasePath("base_productos")?.absolutePath
            if (dbPath.isNullOrBlank()) return@runCatching null
            val db = AppDatabase.getDatabase(getApplication())
            InventarioSucursalRepository(db.branchDAO(), db.branchInventoryDAO(), db.productoDAO())
        }.getOrNull()
    }

    private val _estado = MutableStateFlow(ReposicionUiState())
    val estado: StateFlow<ReposicionUiState> = _estado.asStateFlow()

    fun cargarProducto(id: Int, tiendaActiva: String? = null) {
        viewModelScope.launch {
            val branchId = tiendaActiva?.takeIf { it.isNotBlank() }?.let { Branch.resolverIdDesdeNombre(it) }
            val prod = if (branchId != null) {
                inventarioRepoReal?.obtenerDetalle(id, branchId)?.aProductoDeSucursal()
                    ?: productoRepo.obtenerPorId(id)?.copy(sucursal = Branch.resolverNombreDesdeId(branchId))
            } else {
                productoRepo.obtenerPorId(id)
            }
            _estado.update { it.copy(producto = prod) }
        }
    }

    fun onCantidadChange(nuevaCantidad: String) {
        _estado.update { it.copy(cantidad = nuevaCantidad, errorCantidad = null, mensajeError = null) }
    }

    fun onMotivoChange(nuevoMotivo: String) {
        _estado.update { it.copy(motivo = nuevoMotivo) }
    }

    fun confirmarReposicion(
        tienda: String,
        solicitante: String = "",
        requiereAprobacion: Boolean = true,
        onExito: () -> Unit
    ) {
        val prod = _estado.value.producto ?: return
        val errorCantidad = validarCantidad(_estado.value.cantidad)
        if (errorCantidad != null) {
            _estado.update { it.copy(errorCantidad = errorCantidad) }
            return
        }
        val cant = _estado.value.cantidad.trim().toInt()

        _estado.update { it.copy(cargando = true) }
        viewModelScope.launch {
            try {
                ejecutarReposicion(
                    producto = prod,
                    cantidad = cant,
                    motivo = _estado.value.motivo,
                    tienda = tienda,
                    productoRepo = productoRepo,
                    movimientoRepo = movimientoRepo,
                    solicitante = solicitante,
                    requiereAprobacion = requiereAprobacion
                )

                _estado.update { it.copy(cargando = false, confirmada = true) }
                onExito()
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, mensajeError = "Error al registrar reposición: ${e.message}") }
            }
        }
    }

    fun resetEstado() {
        _estado.update { it.copy(confirmada = false, cargando = false, errorCantidad = null) }
    }

    companion object {
        const val TIENDA_DEFECTO = "Bodega Pudahuel (Central)"
        const val TIPO_MOVIMIENTO_REPOSICION = "Entrada / Reposición"

        fun validarCantidad(cantidadTexto: String): String? {
            val cant = cantidadTexto.trim().toIntOrNull()
            return if (cant == null || cant <= 0) {
                "Ingrese una cantidad válida mayor a 0"
            } else {
                null
            }
        }

        suspend fun ejecutarReposicion(
            producto: Producto,
            cantidad: Int,
            motivo: String,
            tienda: String,
            productoRepo: ProductoRepository,
            movimientoRepo: MovimientoRepository,
            fechaMillis: Long = System.currentTimeMillis(),
            solicitante: String = "",
            requiereAprobacion: Boolean = true
        ): Int {
            val branchId = Branch.resolverIdDesdeNombre(tienda.ifBlank { TIENDA_DEFECTO })
            val branchNombre = Branch.resolverNombreDesdeId(branchId)
            movimientoRepo.registrar(
                Movimiento(
                    codigoBarras = producto.codigoBarras,
                    productoNombre = producto.nombre,
                    tipo = TIPO_MOVIMIENTO_REPOSICION,
                    cantidad = cantidad,
                    stockAnterior = producto.stock,
                    stockNuevo = if (requiereAprobacion) producto.stock else producto.stock + cantidad,
                    motivo = motivo.trim(),
                    sucursalId = branchId,
                    tienda = branchNombre,
                    fechaMillis = fechaMillis,
                    estado = if (requiereAprobacion) {
                        Movimiento.ESTADO_PENDIENTE
                    } else {
                        Movimiento.ESTADO_ACREDITADO
                    },
                    solicitante = solicitante.trim(),
                    cantidadSolicitada = cantidad
                )
            )
            if (requiereAprobacion) {
                return producto.stock
            }
            val nuevoStock = producto.stock + cantidad
            productoRepo.actualizarStock(producto.id, nuevoStock)
            return nuevoStock
        }
    }
}
