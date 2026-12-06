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
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SolicitudesBodegaUiState(
    val procesando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null,
    val solicitudEnEdicion: Movimiento? = null,
    val cantidadEditada: String = "",
    val motivoEditado: String = "",
    val errorCantidad: String? = null
)

/**
 * ViewModel del Encargado de Bodega para revisar el historial de solicitudes de
 * movimiento y reposición enviadas por el Operador, y confirmar, modificar o rechazar cada una.
 */
class SolicitudesBodegaViewModel @JvmOverloads constructor(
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

    val movimientos: StateFlow<List<Movimiento>> =
        movimientoRepository.movimientos.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val pendientes: StateFlow<List<Movimiento>> =
        movimientoRepository.solicitudesPendientes.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val conteoPendientes: StateFlow<Int> =
        movimientoRepository.conteoPendientes.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            0
        )

    private val _uiState = MutableStateFlow(SolicitudesBodegaUiState())
    val uiState: StateFlow<SolicitudesBodegaUiState> = _uiState.asStateFlow()

    fun iniciarModificacion(movimiento: Movimiento) {
        val base = obtenerCantidadBase(movimiento)
        _uiState.update {
            it.copy(
                solicitudEnEdicion = movimiento,
                cantidadEditada = base.toString(),
                motivoEditado = movimiento.motivo,
                errorCantidad = null,
                error = null
            )
        }
    }

    fun cerrarModificacion() {
        _uiState.update {
            it.copy(
                solicitudEnEdicion = null,
                cantidadEditada = "",
                motivoEditado = "",
                errorCantidad = null
            )
        }
    }

    fun onCantidadEditadaChange(valor: String) {
        _uiState.update { it.copy(cantidadEditada = valor, errorCantidad = null) }
    }

    fun onMotivoEditadoChange(valor: String) {
        _uiState.update { it.copy(motivoEditado = valor) }
    }

    fun confirmarSolicitud(movimiento: Movimiento, aprobadoPor: String) {
        val cantidadBase = obtenerCantidadBase(movimiento)
        acreditarInterno(
            movimiento = movimiento,
            cantidadFinal = cantidadBase,
            motivoFinal = movimiento.motivo,
            aprobadoPor = aprobadoPor
        )
    }

    fun confirmarModificacionYAcreditar(aprobadoPor: String) {
        val s = _uiState.value
        val movimiento = s.solicitudEnEdicion ?: return
        val esConteo = esTipoConteo(movimiento.tipo)
        val cant = s.cantidadEditada.trim().toIntOrNull()

        if (cant == null || (!esConteo && cant <= 0) || (esConteo && cant < 0)) {
            _uiState.update {
                it.copy(
                    errorCantidad = if (esConteo) {
                        "Ingrese un stock válido (0 o más)"
                    } else {
                        "Ingrese una cantidad válida mayor a 0"
                    }
                )
            }
            return
        }

        acreditarInterno(
            movimiento = movimiento,
            cantidadFinal = cant,
            motivoFinal = s.motivoEditado.trim().ifBlank { movimiento.motivo },
            aprobadoPor = aprobadoPor
        )
    }

    fun rechazarSolicitud(movimiento: Movimiento, aprobadoPor: String) {
        _uiState.update { it.copy(procesando = true, error = null) }
        viewModelScope.launch {
            try {
                movimientoRepository.resolverSolicitud(
                    movimiento = movimiento,
                    nuevoEstado = Movimiento.ESTADO_RECHAZADO,
                    cantidadFinalDelta = movimiento.cantidad,
                    cantidadSolicitadaFinal = obtenerCantidadBase(movimiento),
                    motivoFinal = movimiento.motivo,
                    aprobadoPor = aprobadoPor.trim().ifBlank { "Encargado de Bodega" }
                )
                _uiState.value = SolicitudesBodegaUiState(
                    mensaje = "Solicitud #${movimiento.id} rechazada. El stock no fue modificado."
                )
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        procesando = false,
                        error = "No se pudo rechazar la solicitud: ${e.message ?: "error"}"
                    )
                }
            }
        }
    }

    private fun acreditarInterno(
        movimiento: Movimiento,
        cantidadFinal: Int,
        motivoFinal: String,
        aprobadoPor: String
    ) {
        _uiState.update { it.copy(procesando = true, error = null) }
        viewModelScope.launch {
            try {
                val producto = productoRepository.obtenerPorCodigo(movimiento.codigoBarras)
                if (producto == null) {
                    _uiState.update {
                        it.copy(
                            procesando = false,
                            error = "No existe el producto con código ${movimiento.codigoBarras}"
                        )
                    }
                    return@launch
                }

                val branchId = movimiento.sucursalId.ifBlank {
                    Branch.resolverIdDesdeNombre(movimiento.tienda.ifBlank { producto.sucursal })
                }
                val branchNombre = Branch.resolverNombreDesdeId(branchId)
                val invSucursal = inventarioRepoReal?.obtenerRegistro(producto.id, branchId)
                val productoEnSucursal = if (inventarioRepoReal != null) {
                    producto.copy(
                        stock = invSucursal?.stockActual ?: 0,
                        stockMinimo = invSucursal?.stockMinimo ?: producto.stockMinimo,
                        sucursal = branchNombre
                    )
                } else {
                    producto
                }

                val resultado = calcularNuevoStock(productoEnSucursal, movimiento.tipo, cantidadFinal)
                if (resultado.error != null) {
                    _uiState.update {
                        it.copy(
                            procesando = false,
                            error = resultado.error,
                            errorCantidad = if (it.solicitudEnEdicion != null) resultado.error else null
                        )
                    }
                    return@launch
                }

                if (inventarioRepoReal != null) {
                    inventarioRepoReal!!.guardarStockEnSucursal(
                        productoId = producto.id,
                        sucursalId = branchId,
                        nuevoStock = resultado.nuevoStock
                    )
                } else {
                    productoRepository.actualizarStock(producto.id, resultado.nuevoStock)
                }
                movimientoRepository.resolverSolicitud(
                    movimiento = movimiento,
                    nuevoEstado = Movimiento.ESTADO_ACREDITADO,
                    cantidadFinalDelta = resultado.delta,
                    cantidadSolicitadaFinal = cantidadFinal,
                    motivoFinal = motivoFinal.ifBlank { "Sin observación" },
                    aprobadoPor = aprobadoPor.trim().ifBlank { "Encargado de Bodega" }
                )

                _uiState.value = SolicitudesBodegaUiState(
                    mensaje = "Solicitud acreditada para ${producto.nombre} en $branchNombre. Stock actualizado a ${resultado.nuevoStock}."
                )
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        procesando = false,
                        error = "No se pudo acreditar la solicitud: ${e.message ?: "error"}"
                    )
                }
            }
        }
    }

    fun consumirMensajes() {
        _uiState.update { it.copy(mensaje = null, error = null) }
    }

    companion object {
        data class ResultadoCalculoStock(
            val nuevoStock: Int = 0,
            val delta: Int = 0,
            val error: String? = null
        )

        fun esTipoConteo(tipo: String): Boolean =
            tipo.contains("Conteo", ignoreCase = true)

        fun obtenerCantidadBase(movimiento: Movimiento): Int =
            if (movimiento.cantidadSolicitada > 0 || esTipoConteo(movimiento.tipo)) {
                movimiento.cantidadSolicitada
            } else {
                abs(movimiento.cantidad)
            }

        fun calcularNuevoStock(
            producto: Producto,
            tipo: String,
            cantidadFinal: Int
        ): ResultadoCalculoStock {
            return when {
                tipo.equals("Salida", ignoreCase = true) -> {
                    if (cantidadFinal > producto.stock) {
                        ResultadoCalculoStock(
                            error = "Stock insuficiente para ${producto.nombre} (disponible: ${producto.stock})"
                        )
                    } else {
                        ResultadoCalculoStock(
                            nuevoStock = producto.stock - cantidadFinal,
                            delta = -cantidadFinal
                        )
                    }
                }

                esTipoConteo(tipo) -> {
                    if (cantidadFinal < 0) {
                        ResultadoCalculoStock(error = "El stock contado no puede ser negativo")
                    } else {
                        ResultadoCalculoStock(
                            nuevoStock = cantidadFinal,
                            delta = cantidadFinal - producto.stock
                        )
                    }
                }

                else -> {
                    // Entrada o Entrada / Reposición
                    if (cantidadFinal <= 0) {
                        ResultadoCalculoStock(error = "La cantidad debe ser mayor a 0")
                    } else {
                        ResultadoCalculoStock(
                            nuevoStock = producto.stock + cantidadFinal,
                            delta = cantidadFinal
                        )
                    }
                }
            }
        }
    }
}
