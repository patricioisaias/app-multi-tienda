package cl.duoc.bexai.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.bexai.data.local.AppDatabase
import cl.duoc.bexai.data.repository.CategoriaRepository
import cl.duoc.bexai.data.repository.InventarioSucursalRepository
import cl.duoc.bexai.data.repository.MovimientoRepository
import cl.duoc.bexai.data.repository.ProductoExternoRepository
import cl.duoc.bexai.data.repository.ProductoRepository
import cl.duoc.bexai.data.repository.ResultadoProductoExterno
import cl.duoc.bexai.modelo.Branch
import cl.duoc.bexai.modelo.Categoria
import cl.duoc.bexai.modelo.InventarioSucursalDetalle
import cl.duoc.bexai.modelo.Movimiento
import cl.duoc.bexai.modelo.Producto
import cl.duoc.bexai.modelo.ProductoFormModel
import cl.duoc.bexai.util.BexFeedbackBus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
    private val categoriaRepository: CategoriaRepository? = null,
    private val inventarioSucursalRepository: InventarioSucursalRepository? = null
) : AndroidViewModel(application) {

    private fun tieneBaseLocalReal(): Boolean =
        runCatching { !getApplication<Application>().getDatabasePath("base_productos")?.absolutePath.isNullOrBlank() }
            .getOrDefault(false)

    private val categoriasRepoReal: CategoriaRepository? by lazy {
        categoriaRepository ?: runCatching {
            if (!tieneBaseLocalReal()) return@runCatching null
            val db = AppDatabase.getDatabase(getApplication())
            CategoriaRepository(db.categoriaDAO(), db.productoDAO())
        }.getOrNull()
    }

    private val inventarioRepoReal: InventarioSucursalRepository? by lazy {
        inventarioSucursalRepository ?: runCatching {
            if (!tieneBaseLocalReal()) return@runCatching null
            val db = AppDatabase.getDatabase(getApplication())
            InventarioSucursalRepository(db.branchDAO(), db.branchInventoryDAO(), db.productoDAO())
        }.getOrNull()
    }

    val categoriasDisponibles: StateFlow<List<Categoria>> =
        (categoriasRepoReal?.categorias ?: flowOf(CategoriaRepository.categoriasIniciales))
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                CategoriaRepository.categoriasIniciales
            )

    val sucursalesDisponibles: StateFlow<List<Branch>> =
        (inventarioRepoReal?.sucursalesHabilitadas ?: flowOf(Branch.predeterminadas))
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                Branch.predeterminadas
            )

    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    val productos: StateFlow<List<Producto>> =
        combine(productoRepository.productos, _busqueda) { lista, texto ->
            if (texto.isBlank()) lista
            else lista.filter {
                it.nombre.contains(texto, ignoreCase = true) ||
                    it.marca.contains(texto, ignoreCase = true) ||
                    it.codigoBarras.contains(texto, ignoreCase = true)
            }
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

    /** Inventario consolidado independiente por sucursal (todos los registros BranchInventory). */
    val inventarioGlobal: StateFlow<List<InventarioSucursalDetalle>> =
        combine(
            inventarioRepoReal?.inventarioGlobal ?: flowOf(emptyList()),
            _busqueda
        ) { lista, texto ->
            if (texto.isBlank()) lista
            else lista.filter {
                it.nombre.contains(texto, ignoreCase = true) ||
                    it.marca.contains(texto, ignoreCase = true) ||
                    it.codigoBarras.contains(texto, ignoreCase = true)
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    fun inventarioPorSucursal(sucursalId: String): Flow<List<InventarioSucursalDetalle>> {
        val repo = inventarioRepoReal ?: return flowOf(emptyList())
        return combine(repo.listarPorSucursal(sucursalId), _busqueda) { lista, texto ->
            if (texto.isBlank()) lista
            else lista.filter {
                it.nombre.contains(texto, ignoreCase = true) ||
                    it.marca.contains(texto, ignoreCase = true) ||
                    it.codigoBarras.contains(texto, ignoreCase = true)
            }
        }
    }

    fun inventarioBajoMinimo(sucursalId: String? = null): Flow<List<InventarioSucursalDetalle>> {
        val repo = inventarioRepoReal ?: return productosBajoStock.map { lista ->
            lista.map { p ->
                InventarioSucursalDetalle(
                    productoId = p.id,
                    codigoBarras = p.codigoBarras,
                    nombre = p.nombre,
                    marca = p.marca,
                    categoria = p.categoria,
                    precio = p.precio,
                    imagenUrl = p.imagenUrl,
                    sucursalId = Branch.resolverIdDesdeNombre(p.sucursal),
                    sucursalNombre = p.sucursal,
                    stockActual = p.stock,
                    stockMinimo = p.stockMinimo
                )
            }
        }
        return if (sucursalId.isNullOrBlank()) {
            repo.bajoMinimoGlobal
        } else {
            repo.listarBajoMinimoPorSucursal(sucursalId)
        }
    }

    fun sucursalesDeProducto(productoId: Int): Flow<List<InventarioSucursalDetalle>> =
        inventarioRepoReal?.listarSucursalesDeProducto(productoId) ?: flowOf(emptyList())

    private val _form = MutableStateFlow(ProductoFormModel())
    val form: StateFlow<ProductoFormModel> = _form.asStateFlow()

    private val _detalle = MutableStateFlow<Producto?>(null)
    val detalle: StateFlow<Producto?> = _detalle.asStateFlow()

    private val _detalleSucursal = MutableStateFlow<InventarioSucursalDetalle?>(null)
    val detalleSucursal: StateFlow<InventarioSucursalDetalle?> = _detalleSucursal.asStateFlow()

    private val _conteoError = MutableStateFlow<String?>(null)
    val conteoError: StateFlow<String?> = _conteoError.asStateFlow()

    private val _conteoGuardado = MutableStateFlow(false)
    val conteoGuardado: StateFlow<Boolean> = _conteoGuardado.asStateFlow()

    private val _estadoExterno = MutableStateFlow<ResultadoProductoExterno>(ResultadoProductoExterno.Inactivo)
    val estadoExterno: StateFlow<ResultadoProductoExterno> = _estadoExterno.asStateFlow()

    private val _eliminando = MutableStateFlow(false)
    val eliminando: StateFlow<Boolean> = _eliminando.asStateFlow()

    init {
        viewModelScope.launch {
            productoRepository.sembrarSiVacio()
            runCatching { inventarioRepoReal?.inicializarYReconciliar() }
            launch { productoRepository.sincronizarDesdeServidor() }
            launch { runCatching { inventarioRepoReal?.sincronizarDesdeServidor() } }
            launch {
                runCatching {
                    categoriasRepoReal?.sembrarSiVacio()
                    categoriasRepoReal?.sincronizarDesdeServidor()
                }
            }
        }
    }

    fun sincronizarCatalogo() {
        viewModelScope.launch {
            launch { productoRepository.sincronizarDesdeServidor() }
            launch { runCatching { inventarioRepoReal?.sincronizarDesdeServidor() } }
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

    fun onMarcaChange(valor: String) {
        _form.update { it.copy(marca = valor) }
    }

    fun onCategoriaChange(valor: String) {
        _form.update { it.copy(categoria = valor, errorCategoria = null) }
    }

    fun onSucursalIdChange(sucursalId: String) {
        _form.update { it.copy(sucursalId = Branch.resolverIdDesdeNombre(sucursalId)) }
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

    fun onImagenUrlChange(url: String?) {
        _form.update { it.copy(imagenUrl = url?.trim()?.takeIf { s -> s.isNotEmpty() }) }
    }

    fun cargarParaEditar(id: Int, sucursalId: String? = null) {
        viewModelScope.launch {
            val producto = productoRepository.obtenerPorId(id) ?: return@launch
            val branchId = Branch.resolverIdDesdeNombre(sucursalId ?: producto.sucursal)
            val inv = inventarioRepoReal?.obtenerRegistro(producto.id, branchId)
            _form.value = ProductoFormModel(
                id = producto.id,
                codigoBarras = producto.codigoBarras,
                nombre = producto.nombre,
                marca = producto.marca,
                categoria = producto.categoria,
                sucursalId = branchId,
                precio = producto.precio.toString(),
                stock = (inv?.stockActual ?: producto.stock).toString(),
                stockMinimo = (inv?.stockMinimo ?: producto.stockMinimo).toString(),
                imagenUrl = producto.imagenUrl
            )
        }
    }

    fun cargarDetalle(id: Int) {
        viewModelScope.launch {
            _detalle.value = productoRepository.obtenerPorId(id)
        }
    }

    /**
     * Carga el detalle de un producto con las existencias exactas de la sucursal indicada.
     * Si el producto existe en catálogo pero aún no tiene existencias en esa sucursal,
     * devuelve `stockActual = 0` para permitir inicializarlo sin alterar otras sucursales.
     */
    fun cargarDetalleEnSucursal(productoId: Int, sucursalId: String) {
        viewModelScope.launch {
            val branchId = Branch.resolverIdDesdeNombre(sucursalId)
            val detalleInv = inventarioRepoReal?.obtenerDetalle(productoId, branchId)
            if (detalleInv != null) {
                _detalleSucursal.value = detalleInv
                _detalle.value = detalleInv.aProductoDeSucursal()
                return@launch
            }
            val prod = productoRepository.obtenerPorId(productoId) ?: return@launch
            val branchNombre = Branch.resolverNombreDesdeId(branchId)
            val fallback = InventarioSucursalDetalle(
                inventarioId = 0,
                productoId = prod.id,
                codigoBarras = prod.codigoBarras,
                nombre = prod.nombre,
                marca = prod.marca,
                categoria = prod.categoria,
                precio = prod.precio,
                imagenUrl = prod.imagenUrl,
                sucursalId = branchId,
                sucursalNombre = branchNombre,
                stockActual = if (inventarioRepoReal == null) prod.stock else 0,
                stockMinimo = prod.stockMinimo
            )
            _detalleSucursal.value = fallback
            _detalle.value = fallback.aProductoDeSucursal()
        }
    }

    fun actualizarImagenProducto(productoId: Int, nuevaImagenUrl: String?) {
        viewModelScope.launch {
            val producto = productoRepository.obtenerPorId(productoId) ?: return@launch
            val limpia = nuevaImagenUrl?.trim()?.takeIf { it.isNotEmpty() }
            val actualizado = producto.copy(imagenUrl = limpia)
            productoRepository.actualizar(actualizado)
            _detalle.value = actualizado
            _detalleSucursal.update { it?.copy(imagenUrl = limpia) }
            if (limpia == null) {
                BexFeedbackBus.mostrarExito("Fotografía eliminada de '${producto.nombre}'.")
            } else {
                BexFeedbackBus.mostrarExito("Fotografía actualizada para '${producto.nombre}'.")
            }
        }
    }

    fun guardar(tienda: String = "", usuarioActual: String = "Administrador") {
        val f = _form.value
        val codigo = f.codigoBarras.trim()
        val nombre = f.nombre.trim()
        val marca = f.marca.trim()
        val categoria = f.categoria.trim()
        val precio = f.precio.trim().replace(",", ".").toDoubleOrNull()
        val stock = f.stock.trim().toIntOrNull()
        val stockMinimo = f.stockMinimo.trim().toIntOrNull()

        val errorCodigo = if (codigo.isBlank()) "El código es obligatorio" else null
        val errorNombre = if (nombre.length < 3) "Mínimo 3 caracteres" else null
        val errorCategoria = if (categoria.isBlank()) "Seleccione una categoría de BexAi" else null
        val errorPrecio = if (precio == null || precio < 0) "Precio inválido" else null
        val errorStock = if (stock == null || stock < 0) "Stock inválido" else null
        val errorStockMinimo =
            if (stockMinimo == null || stockMinimo < 0) "Stock mínimo inválido" else null

        if (listOf(
                errorCodigo,
                errorNombre,
                errorCategoria,
                errorPrecio,
                errorStock,
                errorStockMinimo
            ).any { it != null }
        ) {
            _form.update {
                it.copy(
                    errorCodigoBarras = errorCodigo,
                    errorNombre = errorNombre,
                    errorCategoria = errorCategoria,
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
                        errorCodigoBarras = "Ya existe un producto con este código ('${existente.nombre}')"
                    )
                }
                return@launch
            }

            val anterior = if (f.esEdicion) productoRepository.obtenerPorId(f.id) else null
            val branchId = Branch.resolverIdDesdeNombre(
                f.sucursalId.ifBlank {
                    tienda.takeIf { it.isNotBlank() && !it.contains("Red Comercial", ignoreCase = true) }
                        ?: anterior?.sucursal
                        ?: Branch.ID_PUDAHUEL
                }
            )
            val branchNombre = Branch.resolverNombreDesdeId(branchId)
            val producto = Producto(
                id = f.id,
                codigoBarras = codigo,
                nombre = nombre,
                marca = marca,
                categoria = categoria,
                precio = precio!!,
                stock = stock!!,
                stockMinimo = stockMinimo!!,
                sucursal = branchNombre,
                imagenUrl = f.imagenUrl?.trim()?.takeIf { it.isNotEmpty() }
            )

            val responsable = usuarioActual.trim().ifBlank { "Administrador" }

            if (f.esEdicion) {
                val invAnterior = inventarioRepoReal?.obtenerRegistro(producto.id, branchId)
                val stockAnterior = invAnterior?.stockActual ?: anterior?.stock ?: producto.stock
                productoRepository.actualizar(producto)
                inventarioRepoReal?.guardarStockEnSucursal(
                    productoId = producto.id,
                    sucursalId = branchId,
                    nuevoStock = producto.stock,
                    nuevoStockMinimo = producto.stockMinimo
                )
                val diferencia = producto.stock - stockAnterior
                if (diferencia != 0) {
                    registrarMovimiento(
                        codigo = producto.codigoBarras,
                        productoNombre = producto.nombre,
                        tipo = if (diferencia > 0) "Entrada" else "Salida",
                        cantidad = diferencia,
                        stockAnterior = stockAnterior,
                        stockNuevo = producto.stock,
                        motivo = "Corrección directa en edición de producto",
                        sucursalId = branchId,
                        tienda = branchNombre,
                        responsable = responsable
                    )
                }
                BexFeedbackBus.mostrarExito("Producto '${producto.nombre}' actualizado correctamente.")
            } else {
                val idInsertado = productoRepository.insertar(producto).toInt()
                if (idInsertado > 0) {
                    inventarioRepoReal?.guardarStockEnSucursal(
                        productoId = idInsertado,
                        sucursalId = branchId,
                        nuevoStock = producto.stock,
                        nuevoStockMinimo = producto.stockMinimo
                    )
                }
                if (producto.stock > 0) {
                    registrarMovimiento(
                        codigo = producto.codigoBarras,
                        productoNombre = producto.nombre,
                        tipo = "Entrada",
                        cantidad = producto.stock,
                        stockAnterior = 0,
                        stockNuevo = producto.stock,
                        motivo = "Registro inicial de producto",
                        sucursalId = branchId,
                        tienda = branchNombre,
                        responsable = responsable
                    )
                }
                BexFeedbackBus.mostrarExito("Producto '${producto.nombre}' registrado en $branchNombre.")
            }

            _form.update { it.copy(guardando = false, guardado = true) }
        }
    }

    fun eliminar(producto: Producto, onCompletado: () -> Unit = {}) {
        if (_eliminando.value) return
        viewModelScope.launch {
            _eliminando.value = true
            try {
                productoRepository.eliminar(producto)
                BexFeedbackBus.mostrarExito("Producto '${producto.nombre}' eliminado del catálogo.")
                onCompletado()
            } finally {
                _eliminando.value = false
            }
        }
    }

    fun registrarConteo(
        id: Int,
        nuevoStockTexto: String,
        tienda: String,
        motivo: String,
        solicitante: String = "",
        requiereAprobacion: Boolean = false,
        sucursalId: String? = null
    ) {
        val nuevoStock = nuevoStockTexto.trim().toIntOrNull()
        if (nuevoStock == null || nuevoStock < 0) {
            _conteoError.value = "Ingrese un conteo válido (0 o más)"
            return
        }
        _conteoError.value = null

        viewModelScope.launch {
            val producto = productoRepository.obtenerPorId(id) ?: return@launch
            val branchId = Branch.resolverIdDesdeNombre(sucursalId ?: tienda.ifBlank { producto.sucursal })
            val branchNombre = Branch.resolverNombreDesdeId(branchId)
            val invActual = inventarioRepoReal?.obtenerRegistro(producto.id, branchId)
            val stockAnterior = invActual?.stockActual ?: if (inventarioRepoReal == null) producto.stock else 0
            val diferencia = nuevoStock - stockAnterior

            if (!requiereAprobacion) {
                if (inventarioRepoReal != null) {
                    inventarioRepoReal?.guardarStockEnSucursal(
                        productoId = producto.id,
                        sucursalId = branchId,
                        nuevoStock = nuevoStock
                    )
                } else {
                    productoRepository.actualizarStock(producto.id, nuevoStock)
                }
                _detalle.value = producto.copy(stock = nuevoStock, sucursal = branchNombre)
                _detalleSucursal.update { it?.copy(stockActual = nuevoStock) }
            }
            movimientoRepository.registrar(
                Movimiento(
                    codigoBarras = producto.codigoBarras,
                    productoNombre = producto.nombre,
                    tipo = "Conteo",
                    cantidad = diferencia,
                    stockAnterior = stockAnterior,
                    stockNuevo = nuevoStock,
                    motivo = motivo.ifBlank { "Conteo físico" },
                    sucursalId = branchId,
                    tienda = branchNombre,
                    estado = if (requiereAprobacion) {
                        Movimiento.ESTADO_PENDIENTE
                    } else {
                        Movimiento.ESTADO_ACREDITADO
                    },
                    solicitante = solicitante.trim(),
                    aprobadoPor = if (requiereAprobacion) "" else solicitante.trim(),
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
     * Modificación directa de stock para los perfiles Encargado de Bodega y Administrador
     * sobre UNA sucursal específica ([sucursalId]), sin alterar jamás el inventario de otras sucursales.
     */
    fun modificarStockDirecto(
        id: Int,
        nuevoStock: Int,
        tipoMovimiento: String,
        motivo: String,
        tienda: String,
        usuario: String,
        sucursalId: String? = null,
        nuevoStockMinimo: Int? = null
    ) {
        if (nuevoStock < 0) {
            _conteoError.value = "El stock resultante no puede ser negativo"
            return
        }
        if (nuevoStockMinimo != null && nuevoStockMinimo < 0) {
            _conteoError.value = "El stock mínimo no puede ser negativo"
            return
        }
        _conteoError.value = null

        viewModelScope.launch {
            val producto = productoRepository.obtenerPorId(id) ?: return@launch
            val branchId = Branch.resolverIdDesdeNombre(sucursalId ?: tienda.ifBlank { producto.sucursal })
            val branchNombre = Branch.resolverNombreDesdeId(branchId)

            val invActual = inventarioRepoReal?.obtenerRegistro(producto.id, branchId)
            val stockAnterior = invActual?.stockActual ?: if (inventarioRepoReal == null) producto.stock else 0
            val diferencia = nuevoStock - stockAnterior
            val responsable = usuario.trim().ifBlank { "Usuario" }
            val motivoFinal = motivo.trim().ifBlank { "Ajuste directo de existencias" }

            if (inventarioRepoReal != null) {
                val actualizado = inventarioRepoReal!!.guardarStockEnSucursal(
                    productoId = producto.id,
                    sucursalId = branchId,
                    nuevoStock = nuevoStock,
                    nuevoStockMinimo = nuevoStockMinimo
                )
                _detalleSucursal.update {
                    it?.copy(
                        stockActual = actualizado.stockActual,
                        stockMinimo = actualizado.stockMinimo,
                        fechaActualizacion = actualizado.fechaActualizacion
                    )
                }
                _detalle.value = producto.copy(
                    stock = actualizado.stockActual,
                    stockMinimo = actualizado.stockMinimo,
                    sucursal = branchNombre
                )
            } else {
                productoRepository.actualizarStock(producto.id, nuevoStock)
                _detalle.value = producto.copy(stock = nuevoStock)
            }

            movimientoRepository.registrar(
                Movimiento(
                    codigoBarras = producto.codigoBarras,
                    productoNombre = producto.nombre,
                    tipo = tipoMovimiento,
                    cantidad = diferencia,
                    stockAnterior = stockAnterior,
                    stockNuevo = nuevoStock,
                    motivo = motivoFinal,
                    sucursalId = branchId,
                    tienda = branchNombre,
                    fechaMillis = System.currentTimeMillis(),
                    estado = Movimiento.ESTADO_ACREDITADO,
                    solicitante = responsable,
                    aprobadoPor = responsable,
                    cantidadSolicitada = nuevoStock
                )
            )
            val signo = if (diferencia >= 0) "+" else ""
            BexFeedbackBus.mostrarExito(
                "Stock de '${producto.nombre}' en $branchNombre: $stockAnterior → $nuevoStock uds ($signo$diferencia)."
            )
            _conteoGuardado.value = true
        }
    }

    /**
     * Transfiere unidades entre dos sucursales distintas sin alterar terceras sucursales,
     * dejando trazabilidad auditada de salida en origen y entrada en destino.
     */
    fun transferirStockEntreSucursales(
        productoId: Int,
        sucursalOrigenId: String,
        sucursalDestinoId: String,
        cantidad: Int,
        motivo: String,
        usuario: String
    ) {
        viewModelScope.launch {
            val repo = inventarioRepoReal
            if (repo == null) {
                _conteoError.value = "Inventario por sucursal no disponible"
                return@launch
            }
            val producto = productoRepository.obtenerPorId(productoId) ?: return@launch
            val origenId = Branch.resolverIdDesdeNombre(sucursalOrigenId)
            val destinoId = Branch.resolverIdDesdeNombre(sucursalDestinoId)
            val origenNombre = Branch.resolverNombreDesdeId(origenId)
            val destinoNombre = Branch.resolverNombreDesdeId(destinoId)
            val responsable = usuario.trim().ifBlank { "Usuario" }
            val motivoLimpio = motivo.trim().ifBlank { "Transferencia entre sucursales" }

            val resultado = repo.transferirStock(
                productoId = productoId,
                sucursalOrigenId = origenId,
                sucursalDestinoId = destinoId,
                cantidad = cantidad,
                motivo = motivoLimpio
            )

            if (!resultado.exito) {
                _conteoError.value = resultado.error ?: "No se pudo realizar la transferencia"
                BexFeedbackBus.mostrarError(_conteoError.value!!)
                return@launch
            }

            val ahora = System.currentTimeMillis()
            movimientoRepository.registrar(
                Movimiento(
                    codigoBarras = producto.codigoBarras,
                    productoNombre = producto.nombre,
                    tipo = "Transferencia Salida",
                    cantidad = -cantidad,
                    stockAnterior = resultado.stockOrigenAnterior,
                    stockNuevo = resultado.stockOrigenNuevo,
                    motivo = "$motivoLimpio → Destino: $destinoNombre",
                    sucursalId = origenId,
                    tienda = origenNombre,
                    fechaMillis = ahora,
                    estado = Movimiento.ESTADO_ACREDITADO,
                    solicitante = responsable,
                    aprobadoPor = responsable,
                    cantidadSolicitada = cantidad
                )
            )
            movimientoRepository.registrar(
                Movimiento(
                    codigoBarras = producto.codigoBarras,
                    productoNombre = producto.nombre,
                    tipo = "Transferencia Entrada",
                    cantidad = cantidad,
                    stockAnterior = resultado.stockDestinoAnterior,
                    stockNuevo = resultado.stockDestinoNuevo,
                    motivo = "$motivoLimpio ← Origen: $origenNombre",
                    sucursalId = destinoId,
                    tienda = destinoNombre,
                    fechaMillis = ahora,
                    estado = Movimiento.ESTADO_ACREDITADO,
                    solicitante = responsable,
                    aprobadoPor = responsable,
                    cantidadSolicitada = cantidad
                )
            )

            _detalleSucursal.update { it?.copy(stockActual = resultado.stockOrigenNuevo) }
            _detalle.value = producto.copy(stock = resultado.stockOrigenNuevo, sucursal = origenNombre)
            BexFeedbackBus.mostrarExito(
                "Transferidas $cantidad uds de '${producto.nombre}' ($origenNombre → $destinoNombre)."
            )
            _conteoGuardado.value = true
        }
    }

    /**
     * Flujo Open Food Facts en registro de productos:
     * 1. Verifica primero que el código de barras NO exista en el catálogo local (evita duplicados y sobrescritura).
     * 2. Consulta la API pública Open Food Facts.
     * 3. Autocompleta ÚNICAMENTE: código de barras, nombre, marca y fotografía frontal.
     *    La categoría se deja estrictamente manual (categorías internas de BexAi).
     */
    fun consultarProductoExterno(codigo: String = _form.value.codigoBarras) {
        val limpio = codigo.trim()
        if (limpio.isEmpty()) {
            _estadoExterno.value = ResultadoProductoExterno.Error("Ingrese o escanee un código de barras primero.")
            return
        }
        _estadoExterno.value = ResultadoProductoExterno.Cargando
        viewModelScope.launch {
            val actualForm = _form.value
            val existenteLocal = productoRepository.obtenerPorCodigo(limpio)
            if (existenteLocal != null && existenteLocal.id != actualForm.id) {
                _estadoExterno.value = ResultadoProductoExterno.DuplicadoLocal(
                    codigo = limpio,
                    nombreExistente = existenteLocal.nombre
                )
                _form.update {
                    it.copy(
                        codigoBarras = limpio,
                        errorCodigoBarras = "Código ya registrado en catálogo: '${existenteLocal.nombre}'"
                    )
                }
                return@launch
            }

            val resultado = productoExternoRepository.consultarPorCodigo(limpio)
            _estadoExterno.value = resultado
            if (resultado is ResultadoProductoExterno.Encontrado) {
                val info = resultado.info
                _form.update { actual ->
                    actual.copy(
                        codigoBarras = info.codigoBarras,
                        nombre = if (actual.nombre.isBlank()) info.nombre else actual.nombre,
                        marca = if (actual.marca.isBlank()) info.marca else actual.marca,
                        imagenUrl = actual.imagenUrl ?: info.imagenUrl,
                        errorCodigoBarras = null,
                        errorNombre = null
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
                codigoBarras = info.codigoBarras,
                nombre = info.nombre,
                marca = info.marca,
                imagenUrl = info.imagenUrl ?: it.imagenUrl,
                errorCodigoBarras = null,
                errorNombre = null
            )
        }
    }

    fun limpiarConsultaExterna() {
        _estadoExterno.value = ResultadoProductoExterno.Inactivo
    }

    private suspend fun registrarMovimiento(
        codigo: String,
        productoNombre: String = "",
        tipo: String,
        cantidad: Int,
        stockAnterior: Int = 0,
        stockNuevo: Int = 0,
        motivo: String,
        sucursalId: String = "",
        tienda: String,
        responsable: String = ""
    ) {
        movimientoRepository.registrar(
            Movimiento(
                codigoBarras = codigo,
                productoNombre = productoNombre,
                tipo = tipo,
                cantidad = cantidad,
                stockAnterior = stockAnterior,
                stockNuevo = stockNuevo,
                motivo = motivo,
                sucursalId = sucursalId.ifBlank { Branch.resolverIdDesdeNombre(tienda) },
                tienda = tienda,
                fechaMillis = System.currentTimeMillis(),
                estado = Movimiento.ESTADO_ACREDITADO,
                solicitante = responsable,
                aprobadoPor = responsable,
                cantidadSolicitada = stockNuevo
            )
        )
    }

    fun consumirGuardado() {
        _form.update { it.copy(guardado = false) }
    }

    fun limpiarFormulario(sucursalPorDefecto: String = Branch.ID_PUDAHUEL) {
        _form.value = ProductoFormModel(
            sucursalId = Branch.resolverIdDesdeNombre(sucursalPorDefecto)
        )
    }
}
