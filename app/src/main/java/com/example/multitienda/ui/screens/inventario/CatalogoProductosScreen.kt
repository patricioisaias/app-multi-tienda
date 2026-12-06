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
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.PerfilAdmin
import com.example.multitienda.modelo.PerfilOperador
import com.example.multitienda.modelo.Producto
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
    viewModel: ProductoViewModel = viewModel(),
    onProductoClick: (Producto) -> Unit = {},
    onVerDetalleProducto: ((Producto) -> Unit)? = null,
    onCrearProducto: () -> Unit = {},
    onVerHistorial: () -> Unit = {},
    onVolver: () -> Unit = {}
) {
    val productos by viewModel.productos.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    var filtroSeleccionado by remember { mutableStateOf("Todos") }

    LaunchedEffect(Unit) {
        viewModel.sincronizarCatalogo()
    }

    val perfil = PerfilAcceso.desdeRol(rol)
    val esModificacionDirecta = perfil.puedeModificarStockDirecto()

    val categorias = remember(productos) {
        productos.map { it.categoria }.distinct().sorted()
    }
    val filtros = remember(categorias) {
        listOf("Todos", "Bajo stock") + categorias
    }
    val productosFiltrados = remember(productos, filtroSeleccionado) {
        when (filtroSeleccionado) {
            "Todos" -> productos
            "Bajo stock" -> productos.filter { it.stock < it.stockMinimo }
            else -> productos.filter { it.categoria == filtroSeleccionado }
        }
    }

    val tituloPantalla = "Stock Disponible"

    val subtituloPantalla = when {
        esModificacionDirecta -> "${productosFiltrados.size} producto(s) · Toca un producto para modificar stock"
        perfil is PerfilOperador -> "${productosFiltrados.size} producto(s) · Toca un producto para solicitar movimiento"
        else -> "${productosFiltrados.size} producto(s) registrados"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = tituloPantalla,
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
                label = "Buscar por nombre",
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = BexSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
            ) {
                filtros.forEach { filtro ->
                    FilterChip(
                        selected = filtroSeleccionado == filtro,
                        onClick = { filtroSeleccionado = filtro },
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

            if (productosFiltrados.isEmpty()) {
                BexEmptyState(
                    icono = Icons.Default.Inventory2,
                    titulo = "Sin resultados",
                    descripcion = "No hay productos que coincidan con los filtros actuales.",
                    accionTexto = if (busqueda.isNotBlank() || filtroSeleccionado != "Todos") {
                        "Limpiar filtros"
                    } else null,
                    onAccion = {
                        viewModel.onBusquedaChange("")
                        filtroSeleccionado = "Todos"
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    items(productosFiltrados, key = { it.id }) { producto ->
                        ProductoCard(
                            producto = producto,
                            accionHint = when {
                                esModificacionDirecta -> "Toca para modificar stock"
                                perfil is PerfilOperador -> "Toca para solicitar movimiento"
                                else -> null
                            },
                            onClick = { onProductoClick(producto) },
                            onVerDetalle = onVerDetalleProducto?.let { cb -> { cb(producto) } }
                        )
                    }
                }
            }
        }
    }
}
