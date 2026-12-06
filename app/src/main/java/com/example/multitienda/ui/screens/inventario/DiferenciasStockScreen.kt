package com.example.multitienda.ui.screens.inventario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.modelo.Branch
import com.example.multitienda.modelo.Movimiento
import com.example.multitienda.modelo.Producto
import com.example.multitienda.ui.components.BexBadgeType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexEmptyState
import com.example.multitienda.ui.components.BexStatusBadge
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.ProductoImagenCuadrada
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.viewmodel.HistorialViewModel
import com.example.multitienda.viewmodel.ProductoViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class VistaControlStock(val etiqueta: String) {
    BAJO_MINIMO("Bajo stock mínimo"),
    DIFERENCIAS_CONTEO("Diferencias de conteo")
}

/**
 * Pantalla unificada pero claramente diferenciada entre:
 * 1. Productos estrictamente bajo stock mínimo (excluye productos con stock normal).
 * 2. Diferencias reales registradas entre stock del sistema y conteo físico.
 */
@Composable
fun DiferenciasStockScreen(
    sucursalActivaId: String? = null,
    sucursalActivaNombre: String = "",
    onRectificar: (Int, String) -> Unit,
    onIrAlertasReposicion: (() -> Unit)? = null,
    onVolver: () -> Unit,
    productoViewModel: ProductoViewModel = viewModel(),
    historialViewModel: HistorialViewModel = viewModel()
) {
    val itemsBajoMinimo by remember(sucursalActivaId) {
        productoViewModel.inventarioBajoMinimo(sucursalActivaId)
    }.collectAsState(initial = emptyList())
    val todosProductos by productoViewModel.productos.collectAsState()
    val movimientos by historialViewModel.movimientos.collectAsState()

    var vista by remember { mutableStateOf(VistaControlStock.BAJO_MINIMO) }

    // Filtrar exclusivamente diferencias reales de conteo físico (cantidad != 0) en la sucursal activa
    val diferenciasConteo = remember(movimientos, sucursalActivaId) {
        movimientos.filter { mov ->
            val coincideSucursal = sucursalActivaId.isNullOrBlank() ||
                mov.sucursalId.equals(sucursalActivaId, ignoreCase = true) ||
                Branch.resolverIdDesdeNombre(mov.tienda) == sucursalActivaId
            coincideSucursal &&
                mov.cantidad != 0 &&
                (mov.tipo.contains("Conteo", ignoreCase = true) ||
                    mov.tipo.contains("Ajuste", ignoreCase = true))
        }
    }

    val mapaProductosPorCodigo = remember(todosProductos) {
        todosProductos.associateBy { it.codigoBarras }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = if (vista == VistaControlStock.BAJO_MINIMO) {
                    "Productos Bajo Stock Mínimo"
                } else {
                    "Diferencias de Inventario"
                },
                subtitulo = if (vista == VistaControlStock.BAJO_MINIMO) {
                    "${itemsBajoMinimo.size} producto(s) bajo mínimo" +
                        if (sucursalActivaNombre.isNotBlank()) " · $sucursalActivaNombre" else ""
                } else {
                    "${diferenciasConteo.size} diferencia(s) de conteo registradas"
                },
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
            ) {
                FilterChip(
                    selected = vista == VistaControlStock.BAJO_MINIMO,
                    onClick = { vista = VistaControlStock.BAJO_MINIMO },
                    label = { Text("Bajo mínimo (${itemsBajoMinimo.size})") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = vista == VistaControlStock.DIFERENCIAS_CONTEO,
                    onClick = { vista = VistaControlStock.DIFERENCIAS_CONTEO },
                    label = { Text("Conteos (${diferenciasConteo.size})") },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(BexSpacing.sm))

            if (vista == VistaControlStock.BAJO_MINIMO) {
                if (itemsBajoMinimo.isEmpty()) {
                    BexEmptyState(
                        icono = Icons.Default.CheckCircle,
                        titulo = "Todo el stock sobre el mínimo",
                        descripcion = "No existen productos con stock inferior al umbral mínimo configurado.",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    if (onIrAlertasReposicion != null) {
                        OutlinedButton(
                            onClick = onIrAlertasReposicion,
                            shape = BexShapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ir a Alertas de Reposición")
                        }

                        Spacer(modifier = Modifier.height(BexSpacing.sm))
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = BexSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                    ) {
                        items(
                            items = itemsBajoMinimo,
                            key = { "${it.productoId}_${it.sucursalId}" }
                        ) { item ->
                            TarjetaBajoMinimo(
                                producto = item.aProductoDeSucursal(),
                                onModificarStock = { onRectificar(item.productoId, item.sucursalId) }
                            )
                        }
                    }
                }
            } else {
                if (diferenciasConteo.isEmpty()) {
                    BexEmptyState(
                        icono = Icons.AutoMirrored.Filled.Rule,
                        titulo = "Sin diferencias de conteo",
                        descripcion = "Aún no se han registrado discrepancias entre el stock del sistema y conteos físicos.",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = BexSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                    ) {
                        items(diferenciasConteo, key = { it.id }) { mov ->
                            val prod = mapaProductosPorCodigo[mov.codigoBarras]
                            val branchMov = mov.sucursalId.ifBlank {
                                Branch.resolverIdDesdeNombre(mov.tienda)
                            }
                            TarjetaDiferenciaConteo(
                                movimiento = mov,
                                nombreProducto = prod?.nombre,
                                onModificarStock = prod?.let { p -> { onRectificar(p.id, branchMov) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaBajoMinimo(
    producto: Producto,
    onModificarStock: () -> Unit
) {
    val faltante = (producto.stockMinimo - producto.stock).coerceAtLeast(0)
    val sinStock = producto.stock == 0

    BexCard(
        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(BexSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProductoImagenCuadrada(
                    imagenUrl = producto.imagenUrl,
                    nombreProducto = producto.nombre,
                    shape = BexShapes.small,
                    tamanoIconoPlaceholder = 22.dp,
                    tamanoCargaPx = 256,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = producto.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "SKU: ${producto.codigoBarras} · ${producto.categoria}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                BexStatusBadge(
                    texto = if (sinStock) "Sin stock" else "Faltan $faltante uds",
                    tipo = BexBadgeType.ERROR
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Stock actual",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${producto.stock} uds",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Stock mínimo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${producto.stockMinimo} uds",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Faltante",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$faltante uds",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Button(
                onClick = onModificarStock,
                shape = BexShapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Modificar Stock")
            }
        }
    }
}

@Composable
private fun TarjetaDiferenciaConteo(
    movimiento: Movimiento,
    nombreProducto: String?,
    onModificarStock: (() -> Unit)?
) {
    val signo = if (movimiento.cantidad >= 0) "+" else ""
    val tipoBadge = if (movimiento.cantidad < 0) BexBadgeType.ERROR else BexBadgeType.WARNING
    val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(movimiento.fechaMillis))

    BexCard {
        Column(
            modifier = Modifier.padding(BexSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = nombreProducto ?: "SKU ${movimiento.codigoBarras}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                BexStatusBadge(
                    texto = "Dif: $signo${movimiento.cantidad} uds",
                    tipo = tipoBadge
                )
            }
            Text(
                text = "SKU: ${movimiento.codigoBarras} · $fecha",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (movimiento.tienda.isNotBlank()) {
                Text(
                    text = "Sucursal: ${movimiento.tienda}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (movimiento.motivo.isNotBlank()) {
                Text(
                    text = "Motivo: ${movimiento.motivo}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BexStatusBadge(
                    texto = movimiento.estado,
                    tipo = when (movimiento.estado) {
                        Movimiento.ESTADO_PENDIENTE -> BexBadgeType.WARNING
                        Movimiento.ESTADO_RECHAZADO -> BexBadgeType.ERROR
                        else -> BexBadgeType.SUCCESS
                    }
                )
                if (onModificarStock != null) {
                    OutlinedButton(
                        onClick = onModificarStock,
                        shape = BexShapes.small
                    ) {
                        Text("Ajustar Stock")
                    }
                }
            }
        }
    }
}
