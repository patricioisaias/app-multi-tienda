package com.example.multitienda.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.multitienda.data.local.AppDatabase
import com.example.multitienda.data.repository.CategoriaRepository
import com.example.multitienda.data.repository.MovimientoRepository
import com.example.multitienda.data.repository.ProductoExternoRepository
import com.example.multitienda.data.repository.ProductoRepository
import com.example.multitienda.data.repository.ResultadoProductoExterno
import com.example.multitienda.modelo.Categoria
import com.example.multitienda.modelo.Movimiento
import com.example.multitienda.modelo.Producto
import com.example.multitienda.modelo.ProductoFormModel
import com.example.multitienda.util.BexFeedbackBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProductoViewModel @JvmOverloads constructor(
    application: Application,
    private val productoRepository: ProductoRepository = ProductoRepository(
        AppDatabase.getDatabase(application).productoDAO()
    ),
    private val movimientoRepository: MovimientoRepository = MovimientoRepository(
        AppDatabase.getDatabase(application).movimientoDAO()
    ),
    private val productoExternoRepository: ProductoExternoRepository = ProductoExternoRepository(),
    private val categoriaRepository: CategoriaRepository? = null
) : AndroidViewModel(application) {

    private val categoriasRepoReal: CategoriaRepository? by lazy {
        categoriaRepository ?: runCatching {
            val dbPath = application.getDatabasePath("multitienda_db")?.absolutePath
            if (dbPath.isNullOrBlank()) return@runCatching null
            val db = AppDatabase.getDatabase(application)
            CategoriaRepository(db.categoriaDAO(), db.productoDAO())
        }.getOrNull()
    }

    val categoriasDisponibles: StateFlow<List<Categoria>> =
        (categoriasRepoReal?.categorias ?: kotlinx.coroutines.flow.flowOf(CategoriaRepository.categoriasIniciales))
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                CategoriaRepository.categoriasIniciales
            )

    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    val productos: StateFlow<List<Producto>> =
        combine(productoRepository.productos, _busqueda) { lista, texto ->
            if (texto.isBlank()) lista
            else lista.filter { it.nombre.contains(texto, ignoreCase = true) }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val productosBajoStock: StateFlow<List<Producto>> =
        productoRepository.productosBajoStock().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    private val _form = MutableStateFlow(ProductoFormModel())
    val form: StateFlow<ProductoFormModel> = _form.asStateFlow()

    private val _detalle = MutableStateFlow<Producto?>(null)
    val detalle: StateFlow<Producto?> = _detalle.asStateFlow()

    private val _conteoError = MutableStateFlow<String?>(null)
    val conteoError: StateFlow<String?> = _conteoError.asStateFlow()

    private val _conteoGuardado = MutableStateFlow(false)
    val conteoGuardado: StateFlow<Boolean> = _conteoGuardado.asStateFlow()

    private val _estadoExterno = MutableStateFlow<ResultadoProductoExterno>(ResultadoProductoExterno.Inactivo)
    val estadoExterno: StateFlow<ResultadoProductoExterno> = _estadoExterno.asStateFlow()

    init {
        viewModelScope.launch {
            productoRepository.sembrarSiVacio()
            productoRepository.sincronizarDesdeServidor()
            runCatching {
                categoriasRepoReal?.sembrarSiVacio()
                categoriasRepoReal?.sincronizarDesdeServidor()
            }
        }
    }

    fun sincronizarCatalogo() {
        viewModelScope.launch {
            productoRepository.sincronizarDesdeServidor()
        }
    }

    fun onBusquedaChange(texto: String) {
        _busqueda.value = texto
    }

    fun onCodigoBarrasChange(valor: String) {
        _form.update { it.copy(codigoBarras = valor, errorCodigoBarras = null) }
    }

    fun onNombreChange(valor: String) {
        _form.update { it.copy(nombre = valor, errorNombre = null) }
    }

    fun onCategoriaChange(valor: String) {
        _form.update { it.copy(categoria = valor, errorCategoria = null) }
    }

    fun onPrecioChange(valor: String) {
        _form.update { it.copy(precio = valor, errorPrecio = null) }
    }

    fun onStockChange(valor: String) {
        _form.update { it.copy(stock = valor, errorStock = null) }
    }

    fun onStockMinimoChange(valor: String) {
        _form.update { it.copy(stockMinimo = valor, errorStockMinimo = null) }
    }

    fun cargarParaEditar(id: Int) {
        viewModelScope.launch {
            val producto = productoRepository.obtenerPorId(id) ?: return@launch
            _form.value = ProductoFormModel(
                id = producto.id,
                codigoBarras = producto.codigoBarras,
                nombre = producto.nombre,
                categoria = producto.categoria,
                precio = producto.precio.toString(),
                stock = producto.stock.toString(),
                stockMinimo = producto.stockMinimo.toString()
            )
        }
    }

    fun cargarDetalle(id: Int) {
        viewModelScope.launch {
            _detalle.value = productoRepository.obtenerPorId(id)
        }
    }

    fun guardar(tienda: String = "") {
        val f = _form.value
        val codigo = f.codigoBarras.trim()
        val nombre = f.nombre.trim()
        val categoria = f.categoria.trim().ifBlank { "General" }
        val precio = f.precio.trim().replace(",", ".").toDoubleOrNull()
        val stock = f.stock.trim().toIntOrNull()
        val stockMinimo = f.stockMinimo.trim().toIntOrNull()

        val errorCodigo = if (codigo.isBlank()) "El código es obligatorio" else null
        val errorNombre = if (nombre.length < 3) "Mínimo 3 caracteres" else null
        val errorPrecio = if (precio == null || precio < 0) "Precio inválido" else null
        val errorStock = if (stock == null || stock < 0) "Stock inválido" else null
        val errorStockMinimo =
            if (stockMinimo == null || stockMinimo < 0) "Stock mínimo inválido" else null

        if (listOf(
                errorCodigo,
                errorNombre,
                errorPrecio,
                errorStock,
                errorStockMinimo
            ).any { it != null }
        ) {
            _form.update {
                it.copy(
                    errorCodigoBarras = errorCodigo,
                    errorNombre = errorNombre,
                    errorPrecio = errorPrecio,
                    errorStock = errorStock,
                    errorStockMinimo = errorStockMinimo
                )
            }
            return
        }

        _form.update { it.copy(guardando = true) }

        viewModelScope.launch {
            val existente = productoRepository.obtenerPorCodigo(codigo)
            if (existente != null && existente.id != f.id) {
                _form.update {
                    it.copy(
                        guardando = false,
                        errorCodigoBarras = "Ya existe un producto con este código"
                    )
                }
                return@launch
            }

            val anterior = if (f.esEdicion) productoRepository.obtenerPorId(f.id) else null
            val sucursalFinal = anterior?.sucursal?.takeIf { it.isNotBlank() }
                ?: tienda.takeIf { it.isNotBlank() && !it.contains("Red Comercial", ignoreCase = true) }
                ?: ProductoRepository.SUCURSAL_PUDAHUEL
            val producto = Producto(
                id = f.id,
                codigoBarras = codigo,
                nombre = nombre,
                categoria = categoria,
                precio = precio!!,
                stock = stock!!,
                stockMinimo = stockMinimo!!,
                sucursal = sucursalFinal
            )

            if (f.esEdicion) {
                productoRepository.actualizar(producto)
                val diferencia = producto.stock - (anterior?.stock ?: producto.stock)
                if (diferencia != 0) {
                    registrarMovimiento(
                        codigo = producto.codigoBarras,
                        tipo = if (diferencia > 0) "Entrada" else "Salida",
                        cantidad = diferencia,
                        motivo = "Edición de producto",
                        tienda = tienda
                    )
                }
                BexFeedbackBus.mostrarExito("Producto '${producto.nombre}' actualizado correctamente.")
            } else {
                productoRepository.insertar(producto)
                if (producto.stock > 0) {
                    registrarMovimiento(
                        codigo = producto.codigoBarras,
                        tipo = "Entrada",
                        cantidad = producto.stock,
                        motivo = "Creación de producto",
                        tienda = tienda
                    )
                }
                BexFeedbackBus.mostrarExito("Producto '${producto.nombre}' creado correctamente.")
            }

            _form.update { it.copy(guardando = false, guardado = true) }
        }
    }

    fun eliminar(producto: Producto) {
        viewModelScope.launch {
            productoRepository.eliminar(producto)
            BexFeedbackBus.mostrarExito("Producto '${producto.nombre}' eliminado del catálogo.")
        }
    }

    fun registrarConteo(
        id: Int,
        nuevoStockTexto: String,
        tienda: String,
        motivo: String,
        solicitante: String = "",
        requiereAprobacion: Boolean = false
    ) {
        val nuevoStock = nuevoStockTexto.trim().toIntOrNull()
        if (nuevoStock == null || nuevoStock < 0) {
            _conteoError.value = "Ingrese un conteo válido (0 o más)"
            return
        }
        _conteoError.value = null

        viewModelScope.launch {
            val producto = productoRepository.obtenerPorId(id) ?: return@launch
            val diferencia = nuevoStock - producto.stock
            if (!requiereAprobacion) {
                productoRepository.actualizarStock(producto.id, nuevoStock)
                _detalle.value = producto.copy(stock = nuevoStock)
            }
            movimientoRepository.registrar(
                Movimiento(
                    codigoBarras = producto.codigoBarras,
                    tipo = "Conteo",
                    cantidad = diferencia,
                    motivo = motivo.ifBlank { "Conteo físico" },
                    tienda = tienda,
                    estado = if (requiereAprobacion) {
                        Movimiento.ESTADO_PENDIENTE
                    } else {
                        Movimiento.ESTADO_ACREDITADO
                    },
                    solicitante = solicitante.trim(),
                    cantidadSolicitada = nuevoStock
                )
            )
            _conteoGuardado.value = true
        }
    }

    fun consumirConteoGuardado() {
        _conteoGuardado.value = false
    }

    fun limpiarErrorConteo() {
        _conteoError.value = null
    }

    /**
     * Modificación directa de stock para el perfil Encargado de Bodega.
     * Aplica el cambio en Room + ms-productos y deja trazabilidad acreditada en movimientos.
     */
    fun modificarStockDirecto(
        id: Int,
        nuevoStock: Int,
        tipoMovimiento: String,
        motivo: String,
        tienda: String,
        usuario: String
    ) {
        if (nuevoStock < 0) {
            _conteoError.value = "El stock resultante no puede ser negativo"
            return
        }
        _conteoError.value = null

        viewModelScope.launch {
            val producto = productoRepository.obtenerPorId(id) ?: return@launch
            val diferencia = nuevoStock - producto.stock
            productoRepository.actualizarStock(producto.id, nuevoStock)
            movimientoRepository.registrar(
                Movimiento(
                    codigoBarras = producto.codigoBarras,
                    tipo = tipoMovimiento,
                    cantidad = diferencia,
                    motivo = motivo.trim().ifBlank { "Modificación directa de stock en bodega" },
                    tienda = tienda,
                    estado = Movimiento.ESTADO_ACREDITADO,
                    solicitante = usuario.trim(),
                    aprobadoPor = usuario.trim(),
                    cantidadSolicitada = nuevoStock
                )
            )
            _detalle.value = producto.copy(stock = nuevoStock)
            BexFeedbackBus.mostrarExito("Stock de '${producto.nombre}' actualizado a $nuevoStock uds.")
            _conteoGuardado.value = true
        }
    }

    fun consultarProductoExterno(codigo: String = _form.value.codigoBarras) {
        val limpio = codigo.trim()
        if (limpio.isEmpty()) {
            _estadoExterno.value = ResultadoProductoExterno.Error("Ingrese o escanee un código de barras primero.")
            return
        }
        _estadoExterno.value = ResultadoProductoExterno.Cargando
        viewModelScope.launch {
            val resultado = productoExternoRepository.consultarPorCodigo(limpio)
            _estadoExterno.value = resultado
            if (resultado is ResultadoProductoExterno.Encontrado) {
                val info = resultado.info
                _form.update { actual ->
                    actual.copy(
                        nombre = if (actual.nombre.isBlank()) info.nombre else actual.nombre,
                        categoria = if (actual.categoria.isBlank()) info.categoria else actual.categoria,
                        errorNombre = null,
                        errorCategoria = null
                    )
                }
            }
        }
    }

    fun aplicarDatosExternosAlFormulario() {
        val resultado = _estadoExterno.value as? ResultadoProductoExterno.Encontrado ?: return
        val info = resultado.info
        _form.update {
            it.copy(
                nombre = info.nombre,
                categoria = info.categoria,
                errorNombre = null,
                errorCategoria = null
            )
        }
    }

    fun limpiarConsultaExterna() {
        _estadoExterno.value = ResultadoProductoExterno.Inactivo
    }

    private suspend fun registrarMovimiento(
        codigo: String,
        tipo: String,
        cantidad: Int,
        motivo: String,
        tienda: String
    ) {
        movimientoRepository.registrar(
            Movimiento(
                codigoBarras = codigo,
                tipo = tipo,
                cantidad = cantidad,
                motivo = motivo,
                tienda = tienda
            )
        )
    }

    fun consumirGuardado() {
        _form.update { it.copy(guardado = false) }
    }

    fun limpiarFormulario() {
        _form.value = ProductoFormModel()
    }
}
