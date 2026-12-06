package com.example.multitienda.ui.screens.inventario

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.modelo.Branch
import com.example.multitienda.modelo.InventarioSucursalDetalle
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.ui.components.BexEmptyState
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.ui.components.ProductoCard
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.viewmodel.ProductoViewModel

@Composable
fun CatalogoProductosScreen(
    rol: String = "Bodega",
    tiendaActiva: String = Branch.NOMBRE_PUDAHUEL,
    viewModel: ProductoViewModel = viewModel(),
    onProductoClick: (InventarioSucursalDetalle) -> Unit = {},
    onVerDetalleProducto: ((InventarioSucursalDetalle) -> Unit)? = null,
    onCrearProducto: () -> Unit = {},
    onVerHistorial: () -> Unit = {},
    onVolver: () -> Unit = {}
) {
    val perfil = PerfilAcceso.desdeRol(rol)
    val esRedGlobal = perfil.operaEnRedGlobal()
    val sucursalFijaId = remember(tiendaActiva) { Branch.resolverIdDesdeNombre(tiendaActiva) }
    val sucursales by viewModel.sucursalesDisponibles.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()

    // Admin (red global) puede filtrar por sucursal específica o ver todas; Operador y Bodega ven solo su sucursal activa
    var sucursalFiltroAdmin by remember { mutableStateOf("TODAS") }
    var filtroCategoria by remember { mutableStateOf("Todos") }

    val flujoInventario = remember(esRedGlobal, sucursalFijaId) {
        if (esRedGlobal) viewModel.inventarioGlobal else viewModel.inventarioPorSucursal(sucursalFijaId)
    }
    val inventarioRaw by flujoInventario.collectAsState(initial = emptyList())

    LaunchedEffect(Unit) {
        viewModel.sincronizarCatalogo()
    }

    val inventarioPorSucursal = remember(inventarioRaw, esRedGlobal, sucursalFiltroAdmin) {
        if (!esRedGlobal || sucursalFiltroAdmin == "TODAS") {
            inventarioRaw
        } else {
            inventarioRaw.filter { it.sucursalId == sucursalFiltroAdmin }
        }
    }

    val categorias = remember(inventarioPorSucursal) {
        inventarioPorSucursal.map { it.categoria }.distinct().sorted()
    }
    val filtrosCategoria = remember(categorias) {
        listOf("Todos", "Bajo stock") + categorias
    }
    val itemsFiltrados = remember(inventarioPorSucursal, filtroCategoria) {
        when (filtroCategoria) {
            "Todos" -> inventarioPorSucursal
            "Bajo stock" -> inventarioPorSucursal.filter { it.stockActual < it.stockMinimo }
            else -> inventarioPorSucursal.filter { it.categoria == filtroCategoria }
        }
    }

    val nombreSucursalVisible = if (esRedGlobal) {
        if (sucursalFiltroAdmin == "TODAS") {
            "Todas las sucursales"
        } else {
            sucursales.firstOrNull { it.id == sucursalFiltroAdmin }?.nombre
                ?: Branch.resolverNombreDesdeId(sucursalFiltroAdmin)
        }
    } else {
        Branch.resolverNombreDesdeId(sucursalFijaId)
    }

    val subtituloPantalla = "${itemsFiltrados.size} registro(s) · $nombreSucursalVisible"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Stock Disponible",
                subtitulo = subtituloPantalla,
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = BexSpacing.lg)
        ) {
            CustomTextField(
                value = busqueda,
                onValueChange = viewModel::onBusquedaChange,
                label = "Buscar por nombre, marca o código",
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") }
            )

            // Selector de sucursal visible para Administrador (alcance multisucursal)
            if (esRedGlobal) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = BexSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    FilterChip(
                        selected = sucursalFiltroAdmin == "TODAS",
                        onClick = { sucursalFiltroAdmin = "TODAS" },
                        label = { Text("Todas", style = MaterialTheme.typography.labelMedium) }
                    )
                    sucursales.forEach { sucursal ->
                        FilterChip(
                            selected = sucursalFiltroAdmin == sucursal.id,
                            onClick = { sucursalFiltroAdmin = sucursal.id },
                            label = { Text(sucursal.nombre, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = BexSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
            ) {
                filtrosCategoria.forEach { filtro ->
                    FilterChip(
                        selected = filtroCategoria == filtro,
                        onClick = { filtroCategoria = filtro },
                        label = { Text(filtro, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            if (perfil.puedeCrearEditarEliminarProductos() || perfil.puedeVerHistorialMovimientos()) {
                Spacer(modifier = Modifier.height(BexSpacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    if (perfil.puedeCrearEditarEliminarProductos()) {
                        Button(
                            onClick = onCrearProducto,
                            shape = BexShapes.medium,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Nuevo Producto")
                        }
                    }
                    if (perfil.puedeVerHistorialMovimientos()) {
                        OutlinedButton(
                            onClick = onVerHistorial,
                            shape = BexShapes.medium,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.History, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Historial")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(BexSpacing.sm))

            if (itemsFiltrados.isEmpty()) {
                BexEmptyState(
                    icono = Icons.Default.Inventory2,
                    titulo = "Sin existencias registradas",
                    descripcion = "No hay productos con stock en $nombreSucursalVisible para los filtros actuales.",
                    accionTexto = if (busqueda.isNotBlank() || filtroCategoria != "Todos" || sucursalFiltroAdmin != "TODAS") {
                        "Limpiar filtros"
                    } else null,
                    onAccion = {
                        viewModel.onBusquedaChange("")
                        filtroCategoria = "Todos"
                        sucursalFiltroAdmin = "TODAS"
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    items(
                        items = itemsFiltrados,
                        key = { "${it.productoId}_${it.sucursalId}" }
                    ) { item ->
                        ProductoCard(
                            producto = item.aProductoDeSucursal(),
                            accionHint = null,
                            mostrarSucursal = true,
                            onClick = { onProductoClick(item) },
                            onVerDetalle = onVerDetalleProducto?.let { cb -> { cb(item) } }
                        )
                    }
                }
            }
        }
    }
}
