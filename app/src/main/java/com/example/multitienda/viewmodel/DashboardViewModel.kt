package com.example.multitienda.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.multitienda.data.local.AppDatabase
import com.example.multitienda.data.remote.CurrencyExchangeProvider
import com.example.multitienda.data.remote.IndicadorDolarUiState
import com.example.multitienda.data.repository.InventarioSucursalRepository
import com.example.multitienda.data.repository.MovimientoRepository
import com.example.multitienda.data.repository.ProductoRepository
import com.example.multitienda.modelo.Movimiento
import com.example.multitienda.modelo.Producto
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MetricasDashboard(
    val totalSkus: Int = 0,
    val totalUnidades: Int = 0,
    val totalQuiebres: Int = 0,
    val porcentajeQuiebre: Float = 0f,
    val valorizacionTotalClp: Double = 0.0
)

enum class PeriodoDashboard(val etiqueta: String, val dias: Int?) {
    TODO("Todo el historial", null),
    HOY("Hoy", 1),
    ULTIMOS_7_DIAS("Últimos 7 días", 7),
    ULTIMOS_30_DIAS("Últimos 30 días", 30)
}

data class FiltroDashboardBi(
    val sucursal: String = TODAS,
    val categoria: String = TODAS,
    val periodo: PeriodoDashboard = PeriodoDashboard.TODO
) {
    companion object {
        const val TODAS = "Todas"
    }
}

data class ResumenSucursalBi(
    val sucursal: String,
    val totalSkus: Int,
    val unidadesTotales: Int,
    val valorInventarioClp: Double,
    val bajoMinimo: Int,
    val sinStock: Int,
    val disponibilidadPorcentaje: Float,
    val movimientosPeriodo: Int
)

data class ResumenCategoriaBi(
    val categoria: String,
    val totalSkus: Int,
    val unidadesTotales: Int,
    val valorClp: Double,
    val porcentajeValor: Float
)

data class PuntoTendenciaBi(
    val fechaEtiqueta: String,
    val totalMovimientos: Int,
    val entradas: Int,
    val salidas: Int
)

data class ProductoMovimientosBi(
    val codigoBarras: String,
    val nombre: String,
    val categoria: String,
    val cantidadMovimientos: Int
)

data class DashboardBiState(
    val filtro: FiltroDashboardBi = FiltroDashboardBi(),
    val sucursalesDisponibles: List<String> = listOf(FiltroDashboardBi.TODAS),
    val categoriasDisponibles: List<String> = listOf(FiltroDashboardBi.TODAS),
    val totalProductos: Int = 0,
    val totalUnidades: Int = 0,
    val valorTotalInventarioClp: Double = 0.0,
    val productosBajoMinimo: Int = 0,
    val productosSinStock: Int = 0,
    val porcentajeDisponibilidadGlobal: Float = 0f,
    val movimientosPeriodo: Int = 0,
    val solicitudesPendientes: Int = 0,
    val resumenPorSucursal: List<ResumenSucursalBi> = emptyList(),
    val sucursalMayorValor: ResumenSucursalBi? = null,
    val sucursalMejorDisponibilidad: ResumenSucursalBi? = null,
    val distribucionCategorias: List<ResumenCategoriaBi> = emptyList(),
    val tendenciaMovimientos: List<PuntoTendenciaBi> = emptyList(),
    val mayorDisponibilidad: List<Producto> = emptyList(),
    val menorDisponibilidad: List<Producto> = emptyList(),
    val mayorValor: List<Producto> = emptyList(),
    val reposicionUrgente: List<Producto> = emptyList(),
    val masMovidos: List<ProductoMovimientosBi> = emptyList()
)

class DashboardViewModel @JvmOverloads constructor(
    application: Application,
    private val productoRepository: ProductoRepository = ProductoRepository(
        AppDatabase.getDatabase(application).productoDAO()
    ),
    private val cargarDolar: suspend (Boolean) -> Unit = { forzar ->
        CurrencyExchangeProvider.cargarDolar(forzar = forzar)
    },
    private val movimientoRepository: MovimientoRepository? = null,
    private val inventarioSucursalRepository: InventarioSucursalRepository? = null
) : AndroidViewModel(application) {

    private fun tieneBaseLocalReal(): Boolean =
        runCatching { !getApplication<Application>().getDatabasePath("base_productos")?.absolutePath.isNullOrBlank() }
            .getOrDefault(false)

    private val movRepoReal: MovimientoRepository? by lazy {
        movimientoRepository ?: runCatching {
            if (!tieneBaseLocalReal()) return@runCatching null
            MovimientoRepository(AppDatabase.getDatabase(application).movimientoDAO())
        }.getOrNull()
    }

    private val inventarioRepoReal: InventarioSucursalRepository? by lazy {
        inventarioSucursalRepository ?: runCatching {
            if (!tieneBaseLocalReal()) return@runCatching null
            val db = AppDatabase.getDatabase(application)
            InventarioSucursalRepository(db.branchDAO(), db.branchInventoryDAO(), db.productoDAO())
        }.getOrNull()
    }

    private val _filtro = MutableStateFlow(FiltroDashboardBi())
    val filtro: StateFlow<FiltroDashboardBi> = _filtro.asStateFlow()

    init {
        viewModelScope.launch {
            productoRepository.sembrarSiVacio()
            runCatching { inventarioRepoReal?.inicializarYReconciliar() }
            productoRepository.sincronizarDesdeServidor()
            runCatching { inventarioRepoReal?.sincronizarDesdeServidor() }
        }
    }

    /**
     * Fuente consolidada multisucursal: usa los registros independientes de `branch_inventory`
     * (unidos con `productos` y `branches`) para que cada sucursal mantenga su desglose exacto.
     */
    private val inventarioConsolidadoFlow = combine(
        inventarioRepoReal?.inventarioGlobal ?: flowOf(emptyList()),
        productoRepository.productos
    ) { invSucursales, productosLegacy ->
        if (invSucursales.isNotEmpty()) {
            invSucursales.map { it.aProductoDeSucursal() }
        } else {
            productosLegacy
        }
    }

    val metricas: StateFlow<MetricasDashboard> = inventarioConsolidadoFlow.map { lista ->
        calcularMetricas(lista)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        MetricasDashboard()
    )

    val productosCriticos: StateFlow<List<Producto>> = inventarioConsolidadoFlow.map { lista ->
        lista.filter { it.stock < it.stockMinimo }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val biState: StateFlow<DashboardBiState> = combine(
        inventarioConsolidadoFlow,
        movRepoReal?.movimientos ?: flowOf(emptyList()),
        _filtro
    ) { productos, movimientos, filtroActual ->
        calcularEstadoBi(
            todosProductos = productos,
            todosMovimientos = movimientos,
            filtro = filtroActual
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DashboardBiState()
    )

    val indicadorDolar: StateFlow<IndicadorDolarUiState> = CurrencyExchangeProvider.estado

    init {
        viewModelScope.launch {
            cargarDolar(false)
        }
    }

    fun actualizarDolarObservado() {
        viewModelScope.launch {
            cargarDolar(true)
        }
    }

    fun onSucursalFilterChange(sucursal: String) {
        _filtro.update { it.copy(sucursal = sucursal) }
    }

    fun onCategoriaFilterChange(categoria: String) {
        _filtro.update { it.copy(categoria = categoria) }
    }

    fun onPeriodoFilterChange(periodo: PeriodoDashboard) {
        _filtro.update { it.copy(periodo = periodo) }
    }

    fun limpiarFiltros() {
        _filtro.value = FiltroDashboardBi()
    }

    companion object {
        private const val MILLIS_POR_DIA = 86_400_000L

        fun calcularMetricas(lista: List<Producto>): MetricasDashboard {
            val skus = lista.size
            val unidades = lista.sumOf { it.stock }
            val quiebres = lista.count { it.stock < it.stockMinimo }
            val pct = if (skus > 0) (quiebres.toFloat() / skus.toFloat()) * 100f else 0f
            val valorizacionClp = lista.sumOf { it.precio * it.stock }
            return MetricasDashboard(
                totalSkus = skus,
                totalUnidades = unidades,
                totalQuiebres = quiebres,
                porcentajeQuiebre = pct,
                valorizacionTotalClp = valorizacionClp
            )
        }

        /**
         * Calcula todos los indicadores de Business Intelligence a partir de datos reales
         * de productos y movimientos, aplicando filtros por sucursal, categoría y período.
         */
        fun calcularEstadoBi(
            todosProductos: List<Producto>,
            todosMovimientos: List<Movimiento>,
            filtro: FiltroDashboardBi,
            ahoraMillis: Long = System.currentTimeMillis()
        ): DashboardBiState {
            val sucursalesUnicas = (todosProductos.map { it.sucursal } + todosMovimientos.map { it.tienda })
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.contains("Red Comercial", ignoreCase = true) }
                .distinct()
                .sorted()
            val categoriasUnicas = todosProductos
                .map { it.categoria.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()

            val productosFiltrados = todosProductos.filter { prod ->
                val coincideSucursal = filtro.sucursal == FiltroDashboardBi.TODAS ||
                    prod.sucursal.equals(filtro.sucursal, ignoreCase = true)
                val coincideCategoria = filtro.categoria == FiltroDashboardBi.TODAS ||
                    prod.categoria.equals(filtro.categoria, ignoreCase = true)
                coincideSucursal && coincideCategoria
            }

            val codigosFiltrados = productosFiltrados.map { it.codigoBarras }.toSet()
            val limiteMillis = filtro.periodo.dias?.let { dias -> ahoraMillis - (dias * MILLIS_POR_DIA) }

            val movimientosFiltrados = todosMovimientos.filter { mov ->
                val enPeriodo = limiteMillis == null || mov.fechaMillis >= limiteMillis
                val coincideSucursal = filtro.sucursal == FiltroDashboardBi.TODAS ||
                    mov.tienda.equals(filtro.sucursal, ignoreCase = true)
                val coincideCategoria = filtro.categoria == FiltroDashboardBi.TODAS ||
                    mov.codigoBarras in codigosFiltrados
                enPeriodo && coincideSucursal && coincideCategoria
            }

            val totalRegistros = productosFiltrados.size
            val totalSkus = productosFiltrados
                .map { it.codigoBarras.ifBlank { it.id.toString() } }
                .distinct()
                .size
            val totalUnidades = productosFiltrados.sumOf { it.stock }
            val valorTotal = productosFiltrados.sumOf { it.precio * it.stock }
            val bajoMinimo = productosFiltrados.count { it.stock < it.stockMinimo }
            val sinStock = productosFiltrados.count { it.stock == 0 }
            val disponibilidadGlobal = if (totalRegistros > 0) {
                ((totalRegistros - bajoMinimo).toFloat() / totalRegistros.toFloat()) * 100f
            } else 0f

            val pendientes = movimientosFiltrados.count { it.estado == Movimiento.ESTADO_PENDIENTE }

            // Comparativa real por sucursal (valorización + disponibilidad operativa + movimientos)
            val resumenSucursales = productosFiltrados
                .groupBy { it.sucursal.ifBlank { ProductoRepository.SUCURSAL_PUDAHUEL } }
                .map { (sucursal, lista) ->
                    val skusSuc = lista.size
                    val bajoSuc = lista.count { it.stock < it.stockMinimo }
                    val sinSuc = lista.count { it.stock == 0 }
                    val dispPct = if (skusSuc > 0) {
                        ((skusSuc - bajoSuc).toFloat() / skusSuc.toFloat()) * 100f
                    } else 0f
                    val movsSuc = movimientosFiltrados.count { it.tienda.equals(sucursal, ignoreCase = true) }
                    ResumenSucursalBi(
                        sucursal = sucursal,
                        totalSkus = skusSuc,
                        unidadesTotales = lista.sumOf { it.stock },
                        valorInventarioClp = lista.sumOf { it.precio * it.stock },
                        bajoMinimo = bajoSuc,
                        sinStock = sinSuc,
                        disponibilidadPorcentaje = dispPct,
                        movimientosPeriodo = movsSuc
                    )
                }
                .sortedByDescending { it.valorInventarioClp }

            val sucursalMayorValor = resumenSucursales.maxByOrNull { it.valorInventarioClp }
            val sucursalMejorDisp = resumenSucursales
                .sortedWith(
                    compareByDescending<ResumenSucursalBi> { it.disponibilidadPorcentaje }
                        .thenBy { it.sinStock }
                        .thenByDescending { it.totalSkus }
                )
                .firstOrNull()

            // Distribución por categoría
            val distribucionCategorias = productosFiltrados
                .groupBy { it.categoria.ifBlank { "General" } }
                .map { (cat, lista) ->
                    val valorCat = lista.sumOf { it.precio * it.stock }
                    val pctValor = if (valorTotal > 0.0) ((valorCat / valorTotal) * 100.0).toFloat() else 0f
                    ResumenCategoriaBi(
                        categoria = cat,
                        totalSkus = lista.size,
                        unidadesTotales = lista.sumOf { it.stock },
                        valorClp = valorCat,
                        porcentajeValor = pctValor
                    )
                }
                .sortedByDescending { it.valorClp }

            // Tendencia de movimientos reales agrupados por día (dd/MM)
            val formatoDia = SimpleDateFormat("dd/MM", Locale.getDefault())
            val formatoClave = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
            val tendencia = movimientosFiltrados
                .groupBy { formatoClave.format(Date(it.fechaMillis)) }
                .toSortedMap()
                .values
                .toList()
                .takeLast(7)
                .map { grupo ->
                    val etiqueta = formatoDia.format(Date(grupo.first().fechaMillis))
                    val entradas = grupo.count { it.cantidad > 0 || it.tipo.contains("Entrada", ignoreCase = true) }
                    val salidas = grupo.count { it.cantidad < 0 || it.tipo.contains("Salida", ignoreCase = true) }
                    PuntoTendenciaBi(
                        fechaEtiqueta = etiqueta,
                        totalMovimientos = grupo.size,
                        entradas = entradas,
                        salidas = salidas
                    )
                }

            // Rankings de productos basados en datos reales
            val mayorDisponibilidad = productosFiltrados
                .sortedByDescending { it.stock.toFloat() / it.stockMinimo.coerceAtLeast(1).toFloat() }
                .take(5)

            val menorDisponibilidad = productosFiltrados
                .sortedWith(
                    compareBy<Producto> { it.stock.toFloat() / it.stockMinimo.coerceAtLeast(1).toFloat() }
                        .thenBy { it.stock }
                )
                .take(5)

            val mayorValor = productosFiltrados
                .sortedByDescending { it.precio * it.stock }
                .take(5)

            val reposicionUrgente = productosFiltrados
                .filter { it.stock < it.stockMinimo }
                .sortedWith(
                    compareBy<Producto> { it.stock > 0 }
                        .thenByDescending { it.stockMinimo - it.stock }
                )
                .take(8)

            val mapaProd = todosProductos.associateBy { it.codigoBarras }
            val masMovidos = movimientosFiltrados
                .groupBy { it.codigoBarras }
                .map { (codigo, lista) ->
                    val prod = mapaProd[codigo]
                    ProductoMovimientosBi(
                        codigoBarras = codigo,
                        nombre = prod?.nombre ?: "SKU $codigo",
                        categoria = prod?.categoria ?: "General",
                        cantidadMovimientos = lista.size
                    )
                }
                .sortedByDescending { it.cantidadMovimientos }
                .take(5)

            return DashboardBiState(
                filtro = filtro,
                sucursalesDisponibles = listOf(FiltroDashboardBi.TODAS) + sucursalesUnicas,
                categoriasDisponibles = listOf(FiltroDashboardBi.TODAS) + categoriasUnicas,
                totalProductos = totalSkus,
                totalUnidades = totalUnidades,
                valorTotalInventarioClp = valorTotal,
                productosBajoMinimo = bajoMinimo,
                productosSinStock = sinStock,
                porcentajeDisponibilidadGlobal = disponibilidadGlobal,
                movimientosPeriodo = movimientosFiltrados.size,
                solicitudesPendientes = pendientes,
                resumenPorSucursal = resumenSucursales,
                sucursalMayorValor = sucursalMayorValor,
                sucursalMejorDisponibilidad = sucursalMejorDisp,
                distribucionCategorias = distribucionCategorias,
                tendenciaMovimientos = tendencia,
                mayorDisponibilidad = mayorDisponibilidad,
                menorDisponibilidad = menorDisponibilidad,
                mayorValor = mayorValor,
                reposicionUrgente = reposicionUrgente,
                masMovidos = masMovidos
            )
        }
    }
}
