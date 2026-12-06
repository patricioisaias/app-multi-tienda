package cl.duoc.bexai.ui.screens.gerencial

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.bexai.data.remote.CurrencyExchangeProvider
import cl.duoc.bexai.data.remote.IndicadorDolarUiState
import cl.duoc.bexai.modelo.Producto
import cl.duoc.bexai.ui.components.BexBadgeType
import cl.duoc.bexai.ui.components.BexCard
import cl.duoc.bexai.ui.components.BexEmptyState
import cl.duoc.bexai.ui.components.BexSectionHeader
import cl.duoc.bexai.ui.components.BexStatusBadge
import cl.duoc.bexai.ui.components.BexTopBar
import cl.duoc.bexai.ui.components.BotonAccion
import cl.duoc.bexai.ui.theme.BexShapes
import cl.duoc.bexai.ui.theme.BexSpacing
import cl.duoc.bexai.viewmodel.DashboardBiState
import cl.duoc.bexai.viewmodel.DashboardViewModel
import cl.duoc.bexai.viewmodel.FiltroDashboardBi
import cl.duoc.bexai.viewmodel.PeriodoDashboard
import cl.duoc.bexai.viewmodel.ProductoMovimientosBi
import cl.duoc.bexai.viewmodel.PuntoTendenciaBi
import cl.duoc.bexai.viewmodel.ResumenCategoriaBi
import cl.duoc.bexai.viewmodel.ResumenSucursalBi
import java.util.Locale

private enum class TabAnalisisProductos(val etiqueta: String) {
    REPOSICION("Urgentes"),
    MAYOR_VALOR("Mayor valor"),
    DISPONIBILIDAD("Disponibilidad"),
    MAS_MOVIDOS("Más movidos")
}

@Composable
fun DashboardGerencialScreen(
    usuario: String = "Usuario",
    rolActual: String = "Gerencial",
    onNavigateToExportar: () -> Unit = {},
    onVolver: () -> Unit = {},
    onCerrarSesion: () -> Unit = {},
    viewModel: DashboardViewModel = viewModel()
) {
    val bi by viewModel.biState.collectAsState()
    val dolarState by viewModel.indicadorDolar.collectAsState()
    var tabProductos by remember { mutableStateOf(TabAnalisisProductos.REPOSICION) }

    val esGerencial = rolActual.contains("Gerencial", ignoreCase = true) ||
        rolActual.contains("Gerente", ignoreCase = true)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Dashboard Gerencial",
                subtitulo = "Supervisión ejecutiva · Datos en tiempo real",
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        if (!esGerencial) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(BexSpacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                BexCard(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier.padding(BexSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(BexSpacing.md))
                        Text(
                            text = "Acceso Restringido",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(BexSpacing.xs))
                        Text(
                            text = "Esta vista es exclusiva para el Perfil Gerencial.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.height(BexSpacing.xl))
                Button(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
                    Text("Volver al Menú")
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = BexSpacing.lg, vertical = BexSpacing.xs)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(BexSpacing.lg)
        ) {
            // 1. FILTROS INTERACTIVOS (Sucursal · Período · Categoría)
            BarraFiltrosBi(
                bi = bi,
                onSucursalSelected = viewModel::onSucursalFilterChange,
                onPeriodoSelected = viewModel::onPeriodoFilterChange,
                onCategoriaSelected = viewModel::onCategoriaFilterChange,
                onLimpiar = viewModel::limpiarFiltros
            )

            // 2. INDICADORES PRINCIPALES (KPI 2x3)
            SeccionKpisBi(
                bi = bi,
                dolarState = dolarState,
                onActualizarDolar = viewModel::actualizarDolarObservado
            )

            // 3. ANÁLISIS COMPARATIVO POR SUCURSAL (Gráfico de barras + eficiencia)
            SeccionAnalisisSucursales(bi = bi)

            // 4. DISTRIBUCIÓN DEL INVENTARIO POR CATEGORÍA
            SeccionDistribucionCategorias(categorias = bi.distribucionCategorias)

            // 5. TENDENCIA DE MOVIMIENTOS DEL PERÍODO
            SeccionTendenciaMovimientos(
                puntos = bi.tendenciaMovimientos,
                periodo = bi.filtro.periodo
            )

            // 6. ANÁLISIS DE PRODUCTOS (Urgentes · Mayor valor · Disponibilidad · Más movidos)
            SeccionAnalisisProductos(
                bi = bi,
                tabSeleccionado = tabProductos,
                onTabSelected = { tabProductos = it }
            )

            BotonAccion(
                texto = "Exportar Reportes CSV",
                leadingIcon = { Icon(Icons.Default.FileDownload, contentDescription = null) },
                onClick = onNavigateToExportar
            )

            Spacer(modifier = Modifier.height(BexSpacing.md))
        }
    }
}

@Composable
private fun BarraFiltrosBi(
    bi: DashboardBiState,
    onSucursalSelected: (String) -> Unit,
    onPeriodoSelected: (PeriodoDashboard) -> Unit,
    onCategoriaSelected: (String) -> Unit,
    onLimpiar: () -> Unit
) {
    val hayFiltros = bi.filtro.sucursal != FiltroDashboardBi.TODAS ||
        bi.filtro.categoria != FiltroDashboardBi.TODAS ||
        bi.filtro.periodo != PeriodoDashboard.TODO

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Filtros de análisis",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (hayFiltros) {
                TextButton(onClick = onLimpiar) {
                    Text("Limpiar")
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
        ) {
            FiltroDropdownChip(
                prefijo = "Sucursal",
                valorActual = bi.filtro.sucursal,
                activo = bi.filtro.sucursal != FiltroDashboardBi.TODAS,
                opciones = bi.sucursalesDisponibles,
                onSeleccionar = onSucursalSelected
            )

            FiltroDropdownChip(
                prefijo = "Período",
                valorActual = bi.filtro.periodo.etiqueta,
                activo = bi.filtro.periodo != PeriodoDashboard.TODO,
                opciones = PeriodoDashboard.entries.map { it.etiqueta },
                onSeleccionar = { etiqueta ->
                    PeriodoDashboard.entries.firstOrNull { it.etiqueta == etiqueta }?.let(onPeriodoSelected)
                }
            )

            FiltroDropdownChip(
                prefijo = "Categoría",
                valorActual = bi.filtro.categoria,
                activo = bi.filtro.categoria != FiltroDashboardBi.TODAS,
                opciones = bi.categoriasDisponibles,
                onSeleccionar = onCategoriaSelected
            )
        }
    }
}

@Composable
private fun FiltroDropdownChip(
    prefijo: String,
    valorActual: String,
    activo: Boolean,
    opciones: List<String>,
    onSeleccionar: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = activo,
            onClick = { expanded = true },
            label = {
                Text(
                    text = "$prefijo: $valorActual",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(opcion) },
                    onClick = {
                        onSeleccionar(opcion)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun SeccionKpisBi(
    bi: DashboardBiState,
    dolarState: IndicadorDolarUiState,
    onActualizarDolar: () -> Unit
) {
    val valorTotalUsd = CurrencyExchangeProvider.convertirClpAUsd(
        montoClp = bi.valorTotalInventarioClp,
        valorDolar = dolarState.valorDolar
    )
    Column(verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)) {
        BexSectionHeader(
            titulo = "Indicadores Clave (KPI)",
            subtitulo = "Disponibilidad operativa: ${String.format(Locale.US, "%.1f", bi.porcentajeDisponibilidadGlobal)}%"
        )

        // Valorización destacada CLP + equivalente USD (mindicador.cl)
        BexCard(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(BexSpacing.lg)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Valor total del inventario",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CurrencyExchangeProvider.formatearClp(bi.valorTotalInventarioClp),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${bi.totalProductos} SKUs · ${bi.totalUnidades} unidades totales",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.AttachMoney,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(BexSpacing.sm))
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
                )
                Spacer(modifier = Modifier.height(BexSpacing.sm))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Equivalente: ${CurrencyExchangeProvider.formatearUsd(valorTotalUsd)} · Dólar ${CurrencyExchangeProvider.formatearClp(dolarState.valorDolar)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = dolarState.mensajeEstado,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onActualizarDolar,
                        enabled = !dolarState.cargando
                    ) {
                        if (dolarState.cargando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Actualizar dólar observado",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
        ) {
            KpiMiniCard(
                titulo = "Bajo stock mín.",
                valor = "${bi.productosBajoMinimo}",
                subtitulo = "Requieren atención",
                icono = Icons.Default.Warning,
                accentColor = if (bi.productosBajoMinimo > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            KpiMiniCard(
                titulo = "Sin stock",
                valor = "${bi.productosSinStock}",
                subtitulo = "Quiebre total (0 uds)",
                icono = Icons.Default.ErrorOutline,
                accentColor = if (bi.productosSinStock > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
        ) {
            KpiMiniCard(
                titulo = "Movimientos",
                valor = "${bi.movimientosPeriodo}",
                subtitulo = bi.filtro.periodo.etiqueta,
                icono = Icons.Default.SwapHoriz,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            KpiMiniCard(
                titulo = "Solicitudes pend.",
                valor = "${bi.solicitudesPendientes}",
                subtitulo = "Por aprobar en Bodega",
                icono = Icons.Default.PendingActions,
                accentColor = if (bi.solicitudesPendientes > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KpiMiniCard(
    titulo: String,
    valor: String,
    subtitulo: String,
    icono: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    BexCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = valor,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SeccionAnalisisSucursales(bi: DashboardBiState) {
    Column(verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)) {
        BexSectionHeader(
            titulo = "Análisis por Sucursal",
            subtitulo = "Valor de inventario y disponibilidad operativa (% sobre stock mínimo)"
        )

        if (bi.resumenPorSucursal.isEmpty()) {
            BexCard {
                BexEmptyState(
                    icono = Icons.Default.Store,
                    titulo = "Sin datos por sucursal",
                    descripcion = "No hay productos para los filtros seleccionados."
                )
            }
            return
        }

        // Destacados de eficiencia vs valorización
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
        ) {
            bi.sucursalMayorValor?.let { top ->
                BexCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Mayor valor inventario",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = top.sucursal,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = CurrencyExchangeProvider.formatearClp(top.valorInventarioClp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            bi.sucursalMejorDisponibilidad?.let { mejor ->
                BexCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Mejor disponibilidad",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = mejor.sucursal,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.0f", mejor.disponibilidadPorcentaje)}% SKUs saludables",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Gráfico de barras comparativo por sucursal
        val maxValor = bi.resumenPorSucursal.maxOf { it.valorInventarioClp }.coerceAtLeast(1.0)
        BexCard {
            Column(
                modifier = Modifier.padding(BexSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                bi.resumenPorSucursal.forEachIndexed { index, suc ->
                    FilaBarraSucursal(sucursal = suc, maxValor = maxValor)
                    if (index < bi.resumenPorSucursal.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaBarraSucursal(sucursal: ResumenSucursalBi, maxValor: Double) {
    val proporcionValor = (sucursal.valorInventarioClp / maxValor).toFloat().coerceIn(0.05f, 1f)
    val proporcionDisp = (sucursal.disponibilidadPorcentaje / 100f).coerceIn(0f, 1f)
    val colorBarra = MaterialTheme.colorScheme.primary
    val colorDisp = if (sucursal.disponibilidadPorcentaje >= 75f) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.tertiary
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sucursal.sucursal,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = CurrencyExchangeProvider.formatearClp(sucursal.valorInventarioClp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Barra horizontal de valorización
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(BexShapes.pill)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(proporcionValor)
                    .height(8.dp)
                    .clip(BexShapes.pill)
                    .background(colorBarra)
            )
        }

        // Barra horizontal de disponibilidad operativa (%)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Disp. ${String.format(Locale.US, "%.0f", sucursal.disponibilidadPorcentaje)}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(BexShapes.pill)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(proporcionDisp.coerceAtLeast(0.03f))
                        .height(6.dp)
                        .clip(BexShapes.pill)
                        .background(colorDisp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BexStatusBadge(
                texto = "${sucursal.totalSkus} SKUs",
                tipo = BexBadgeType.NEUTRAL
            )
            BexStatusBadge(
                texto = "${sucursal.bajoMinimo} bajo mín.",
                tipo = if (sucursal.bajoMinimo > 0) BexBadgeType.ERROR else BexBadgeType.SUCCESS
            )
            BexStatusBadge(
                texto = "${sucursal.movimientosPeriodo} movs",
                tipo = BexBadgeType.INFO
            )
        }
    }
}

@Composable
private fun SeccionDistribucionCategorias(categorias: List<ResumenCategoriaBi>) {
    Column(verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)) {
        BexSectionHeader(
            titulo = "Distribución por Categoría",
            subtitulo = "Participación en el valor total del inventario"
        )

        if (categorias.isEmpty()) {
            BexCard {
                BexEmptyState(
                    icono = Icons.Default.Category,
                    titulo = "Sin categorías para mostrar",
                    descripcion = "Ajusta los filtros para visualizar la distribución."
                )
            }
            return
        }

        BexCard {
            Column(
                modifier = Modifier.padding(BexSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                categorias.forEach { cat ->
                    val frac = (cat.porcentajeValor / 100f).coerceIn(0.03f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${cat.categoria} (${cat.totalSkus} SKUs)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", cat.porcentajeValor)}% · ${CurrencyExchangeProvider.formatearClp(cat.valorClp)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(BexShapes.pill)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(7.dp)
                                    .clip(BexShapes.pill)
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeccionTendenciaMovimientos(
    puntos: List<PuntoTendenciaBi>,
    periodo: PeriodoDashboard
) {
    Column(verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)) {
        BexSectionHeader(
            titulo = "Tendencia de Movimientos",
            subtitulo = "Actividad real registrada (${periodo.etiqueta})"
        )

        if (puntos.isEmpty()) {
            BexCard {
                BexEmptyState(
                    icono = Icons.AutoMirrored.Filled.TrendingUp,
                    titulo = "Sin movimientos en este período",
                    descripcion = "Registra entradas, salidas o ajustes para visualizar la tendencia diaria."
                )
            }
            return
        }

        val maxMovs = puntos.maxOf { it.totalMovimientos }.coerceAtLeast(1)
        val colorBar = MaterialTheme.colorScheme.primary
        val colorGrid = MaterialTheme.colorScheme.outlineVariant

        BexCard {
            Column(
                modifier = Modifier.padding(BexSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                ) {
                    val count = puntos.size
                    val slotWidth = size.width / count.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.45f).coerceAtMost(42.dp.toPx())
                    val maxBarHeight = size.height - 8.dp.toPx()

                    // Línea base horizontal
                    drawLine(
                        color = colorGrid,
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx()
                    )

                    puntos.forEachIndexed { idx, punto ->
                        val ratio = punto.totalMovimientos.toFloat() / maxMovs.toFloat()
                        val barHeight = (maxBarHeight * ratio).coerceAtLeast(6.dp.toPx())
                        val left = (idx * slotWidth) + (slotWidth - barWidth) / 2f
                        val top = size.height - barHeight
                        drawRoundRect(
                            color = colorBar,
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    puntos.forEach { punto ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${punto.totalMovimientos}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = punto.fechaEtiqueta,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeccionAnalisisProductos(
    bi: DashboardBiState,
    tabSeleccionado: TabAnalisisProductos,
    onTabSelected: (TabAnalisisProductos) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)) {
        BexSectionHeader(
            titulo = "Análisis de Productos",
            subtitulo = "Priorización operativa y financiera"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
        ) {
            TabAnalisisProductos.entries.forEach { tab ->
                FilterChip(
                    selected = tabSeleccionado == tab,
                    onClick = { onTabSelected(tab) },
                    label = { Text(tab.etiqueta, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        BexCard {
            Column(
                modifier = Modifier.padding(BexSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tabSeleccionado) {
                    TabAnalisisProductos.REPOSICION -> {
                        if (bi.reposicionUrgente.isEmpty()) {
                            BexEmptyState(
                                icono = Icons.Default.CheckCircle,
                                titulo = "Sin reposiciones urgentes",
                                descripcion = "Todos los productos filtrados cumplen su stock mínimo."
                            )
                        } else {
                            bi.reposicionUrgente.forEachIndexed { idx, p ->
                                val faltan = (p.stockMinimo - p.stock).coerceAtLeast(0)
                                FilaProductoBi(
                                    producto = p,
                                    badge = if (p.stock == 0) "Sin stock" else "Faltan $faltan",
                                    badgeTipo = BexBadgeType.ERROR,
                                    detalle = "${p.sucursal} · Stock ${p.stock}/${p.stockMinimo}"
                                )
                                if (idx < bi.reposicionUrgente.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }

                    TabAnalisisProductos.MAYOR_VALOR -> {
                        if (bi.mayorValor.isEmpty()) {
                            BexEmptyState(
                                icono = Icons.Default.BarChart,
                                titulo = "Sin productos",
                                descripcion = "Ajusta los filtros para ver los productos de mayor valor."
                            )
                        } else {
                            bi.mayorValor.forEachIndexed { idx, p ->
                                val valClp = p.precio * p.stock
                                FilaProductoBi(
                                    producto = p,
                                    badge = CurrencyExchangeProvider.formatearClp(valClp),
                                    badgeTipo = BexBadgeType.INFO,
                                    detalle = "${p.categoria} · ${p.stock} uds × ${CurrencyExchangeProvider.formatearClp(p.precio)}"
                                )
                                if (idx < bi.mayorValor.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }

                    TabAnalisisProductos.DISPONIBILIDAD -> {
                        Text(
                            text = "Mayor disponibilidad",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        bi.mayorDisponibilidad.take(3).forEach { p ->
                            FilaProductoBi(
                                producto = p,
                                badge = "${p.stock} / mín ${p.stockMinimo}",
                                badgeTipo = BexBadgeType.SUCCESS,
                                detalle = "${p.sucursal} · ${p.categoria}"
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Menor disponibilidad",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                        bi.menorDisponibilidad.take(3).forEach { p ->
                            FilaProductoBi(
                                producto = p,
                                badge = "${p.stock} / mín ${p.stockMinimo}",
                                badgeTipo = if (p.stock < p.stockMinimo) BexBadgeType.ERROR else BexBadgeType.WARNING,
                                detalle = "${p.sucursal} · ${p.categoria}"
                            )
                        }
                    }

                    TabAnalisisProductos.MAS_MOVIDOS -> {
                        if (bi.masMovidos.isEmpty()) {
                            BexEmptyState(
                                icono = Icons.Default.SwapHoriz,
                                titulo = "Sin movimientos registrados",
                                descripcion = "Cuando existan entradas, salidas o ajustes en este período aparecerán aquí."
                            )
                        } else {
                            bi.masMovidos.forEachIndexed { idx, item ->
                                FilaMasMovidoBi(item = item)
                                if (idx < bi.masMovidos.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaProductoBi(
    producto: Producto,
    badge: String,
    badgeTipo: BexBadgeType,
    detalle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = producto.nombre,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detalle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        BexStatusBadge(texto = badge, tipo = badgeTipo)
    }
}

@Composable
private fun FilaMasMovidoBi(item: ProductoMovimientosBi) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.nombre,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "SKU: ${item.codigoBarras} · ${item.categoria}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        BexStatusBadge(
            texto = "${item.cantidadMovimientos} mov(s)",
            tipo = BexBadgeType.INFO
        )
    }
}
