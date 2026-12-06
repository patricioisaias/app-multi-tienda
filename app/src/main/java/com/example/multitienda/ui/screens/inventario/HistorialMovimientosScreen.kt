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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.modelo.Movimiento
import com.example.multitienda.ui.components.BexBadgeType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexEmptyState
import com.example.multitienda.ui.components.BexStatusBadge
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.ui.theme.MultiTiendaTheme
import com.example.multitienda.viewmodel.HistorialViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistorialMovimientosScreen(
    viewModel: HistorialViewModel = viewModel(),
    onVolver: () -> Unit = {}
) {
    val movimientos by viewModel.movimientos.collectAsState()
    val filtro by viewModel.filtro.collectAsState()

    HistorialContenido(
        movimientos = movimientos,
        filtro = filtro,
        onFiltroChange = viewModel::onFiltroChange,
        onVolver = onVolver
    )
}

@Composable
private fun HistorialContenido(
    movimientos: List<Movimiento>,
    filtro: String,
    onFiltroChange: (String) -> Unit,
    onVolver: () -> Unit
) {
    var tipoChip by remember { mutableStateOf("Todos") }
    val tiposChip = listOf("Todos", "Entrada", "Salida", "Conteo")

    val listaFiltrada = remember(movimientos, tipoChip) {
        if (tipoChip == "Todos") movimientos
        else movimientos.filter { it.tipo.contains(tipoChip, ignoreCase = true) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Historial de Movimientos",
                subtitulo = "${listaFiltrada.size} registro(s)",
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
                value = filtro,
                onValueChange = onFiltroChange,
                label = "Filtrar por código o tipo",
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Filtrar") }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = BexSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
            ) {
                tiposChip.forEach { opcion ->
                    FilterChip(
                        selected = tipoChip == opcion,
                        onClick = { tipoChip = opcion },
                        label = { Text(opcion, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(BexSpacing.xs))

            if (listaFiltrada.isEmpty()) {
                BexEmptyState(
                    icono = Icons.Default.History,
                    titulo = "Sin movimientos",
                    descripcion = "Aún no existen movimientos para los filtros seleccionados.",
                    accionTexto = if (filtro.isNotBlank() || tipoChip != "Todos") "Limpiar filtros" else null,
                    onAccion = {
                        onFiltroChange("")
                        tipoChip = "Todos"
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    items(listaFiltrada, key = { it.id }) { movimiento ->
                        MovimientoCard(movimiento)
                    }
                }
            }
        }
    }
}

@Composable
private fun MovimientoCard(movimiento: Movimiento) {
    val signo = if (movimiento.cantidad >= 0) "+" else ""
    val badgeTipo = when {
        movimiento.cantidad > 0 -> BexBadgeType.SUCCESS
        movimiento.cantidad < 0 -> BexBadgeType.ERROR
        else -> BexBadgeType.NEUTRAL
    }

    val responsable = movimiento.aprobadoPor.ifBlank { movimiento.solicitante }
    val tieneDetalleStock = movimiento.stockAnterior > 0 || movimiento.stockNuevo > 0

    BexCard {
        Column(
            modifier = Modifier.padding(BexSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = movimiento.productoNombre.ifBlank { movimiento.tipo },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                BexStatusBadge(
                    texto = "$signo${movimiento.cantidad} uds",
                    tipo = badgeTipo
                )
            }
            Text(
                text = "${movimiento.tipo} · SKU: ${movimiento.codigoBarras}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (tieneDetalleStock) {
                Text(
                    text = "Stock: ${movimiento.stockAnterior} → ${movimiento.stockNuevo} uds (dif: $signo${movimiento.cantidad})",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (movimiento.motivo.isNotBlank()) {
                Text(
                    text = "Motivo: ${movimiento.motivo}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (responsable.isNotBlank()) {
                Text(
                    text = "Responsable: $responsable",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = buildString {
                    append(formatearFecha(movimiento.fechaMillis))
                    if (movimiento.tienda.isNotBlank()) {
                        append(" · ")
                        append(movimiento.tienda)
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatearFecha(millis: Long): String {
    val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return formato.format(Date(millis))
}

@Preview(showBackground = true)
@Composable
private fun HistorialPreview() {
    MultiTiendaTheme {
        HistorialContenido(
            movimientos = listOf(
                Movimiento(
                    id = 1,
                    codigoBarras = "7801234567890",
                    tipo = "Entrada",
                    cantidad = 15,
                    motivo = "Reposición de bodega",
                    tienda = "Bodega Pudahuel"
                ),
                Movimiento(
                    id = 2,
                    codigoBarras = "7801234567891",
                    tipo = "Conteo",
                    cantidad = -3,
                    motivo = "Merma detectada",
                    tienda = "Tienda Providencia"
                )
            ),
            filtro = "",
            onFiltroChange = {},
            onVolver = {}
        )
    }
}
