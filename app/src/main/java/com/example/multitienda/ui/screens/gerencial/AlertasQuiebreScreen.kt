package com.example.multitienda.ui.screens.gerencial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.modelo.Producto
import com.example.multitienda.ui.components.BexBadgeType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexEmptyState
import com.example.multitienda.ui.components.BexStatusBadge
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.ProductoImagenCuadrada
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.viewmodel.ProductoViewModel

@Composable
fun AlertasQuiebreScreen(
    sucursalActivaId: String? = null,
    sucursalActivaNombre: String = "",
    onDeclararReposicion: (Int, String) -> Unit,
    onVolver: () -> Unit,
    viewModel: ProductoViewModel = viewModel()
) {
    val itemsCriticos by remember(sucursalActivaId) {
        viewModel.inventarioBajoMinimo(sucursalActivaId)
    }.collectAsState(initial = emptyList())

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Alertas de Reposición",
                subtitulo = if (itemsCriticos.isNotEmpty()) {
                    "${itemsCriticos.size} producto(s) bajo stock mínimo" +
                        if (sucursalActivaNombre.isNotBlank()) " · $sucursalActivaNombre" else ""
                } else {
                    "Sin alertas activas"
                },
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        if (itemsCriticos.isEmpty()) {
            BexEmptyState(
                icono = Icons.Default.CheckCircle,
                titulo = "Sin quiebres de stock",
                descripcion = "Todos los productos registrados cumplen con el stock mínimo de seguridad en esta sucursal.",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = BexSpacing.lg),
                contentPadding = PaddingValues(vertical = BexSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
            ) {
                items(
                    items = itemsCriticos,
                    key = { "${it.productoId}_${it.sucursalId}" }
                ) { item ->
                    ItemAlertaQuiebre(
                        producto = item.aProductoDeSucursal(),
                        onDeclararReposicion = {
                            onDeclararReposicion(item.productoId, item.sucursalId)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemAlertaQuiebre(
    producto: Producto,
    onDeclararReposicion: () -> Unit
) {
    val faltantes = (producto.stockMinimo - producto.stock).coerceAtLeast(0)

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
                    texto = if (faltantes > 0) "Faltan $faltantes" else "En mínimo",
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
                Column(horizontalAlignment = Alignment.End) {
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
            }

            Button(
                onClick = onDeclararReposicion,
                shape = BexShapes.medium,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Solicitar Reposición")
            }
        }
    }
}
