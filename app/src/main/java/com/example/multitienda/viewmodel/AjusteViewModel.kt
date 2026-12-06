package com.example.multitienda.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.multitienda.data.local.AppDatabase
import com.example.multitienda.data.repository.MovimientoRepository
import com.example.multitienda.data.repository.ProductoRepository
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
    )
) : AndroidViewModel(application) {

    private val _estado = MutableStateFlow(AjusteEstado())
    val estado: StateFlow<AjusteEstado> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            productoRepository.sembrarSiVacio()
        }
    }

    fun buscarProductoPorCodigo(codigo: String) {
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
            val producto = productoRepository.obtenerPorCodigo(limpio)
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

                val (nuevoStock, diferencia) = when (tipo) {
                    "Entrada" -> (producto.stock + cantidad) to cantidad

                    "Salida" -> {
                        if (cantidad > producto.stock) {
                            _estado.update {
                                it.copy(
                                    cargando = false,
                                    productoSeleccionado = producto,
                                    error = "Stock insuficiente: disponible ${producto.stock}"
                                )
                            }
                            return@launch
                        }
                        (producto.stock - cantidad) to -cantidad
                    }

                    "Ajuste / Conteo" -> cantidad to (cantidad - producto.stock)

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
                    productoRepository.actualizarStock(producto.id, nuevoStock)
                }

                movimientoRepository.registrar(
                    Movimiento(
                        codigoBarras = producto.codigoBarras,
                        tipo = tipo,
                        cantidad = diferencia,
                        motivo = motivo.trim().ifBlank { "Sin observación" },
                        tienda = tienda,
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
