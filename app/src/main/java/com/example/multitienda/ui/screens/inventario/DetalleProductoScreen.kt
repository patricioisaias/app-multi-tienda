package com.example.multitienda.ui.screens.inventario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.data.remote.CurrencyExchangeProvider
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.viewmodel.ProductoViewModel
import java.util.Locale

@Composable
fun DetalleProductoScreen(
    productoId: Int,
    rol: String = "Bodega",
    viewModel: ProductoViewModel = viewModel(),
    onEditar: (Int) -> Unit = {},
    onEliminar: (Int) -> Unit = {},
    onConteo: (Int) -> Unit = {},
    onVolver: () -> Unit = {}
) {
    val producto by viewModel.detalle.collectAsState()
    val dolarState by CurrencyExchangeProvider.estado.collectAsState()
    val perfil = PerfilAcceso.desdeRol(rol)

    LaunchedEffect(productoId) {
        viewModel.cargarDetalle(productoId)
    }

    LaunchedEffect(Unit) {
        CurrencyExchangeProvider.cargarDolar()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            IconButton(onClick = onVolver) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Text(
                text = "Detalle del Producto",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        producto?.let { productoActual ->
            val bajoStock = productoActual.stock <= productoActual.stockMinimo

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = productoActual.nombre,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = productoActual.categoria,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilaDato("Código de barras", productoActual.codigoBarras)
                    FilaDato("Precio (CLP)", CurrencyExchangeProvider.formatearClp(productoActual.precio))
                    val precioUsd = CurrencyExchangeProvider.convertirClpAUsd(
                        montoClp = productoActual.precio,
                        valorDolar = dolarState.valorDolar
                    )
                    val valorStockUsd = CurrencyExchangeProvider.convertirClpAUsd(
                        montoClp = productoActual.precio * productoActual.stock,
                        valorDolar = dolarState.valorDolar
                    )
                    FilaDato("Precio en USD", CurrencyExchangeProvider.formatearUsd(precioUsd))
                    FilaDato("Valorización stock (USD)", CurrencyExchangeProvider.formatearUsd(valorStockUsd))
                    Text(
                        text = "Tipo de cambio: $${String.format(Locale.US, "%,.2f", dolarState.valorDolar)} CLP (${dolarState.mensajeEstado})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Stock actual",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = productoActual.stock.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (bajoStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Stock mínimo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = productoActual.stockMinimo.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (bajoStock) {
                        Text(
                            text = "Alerta: producto bajo el stock mínimo",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (perfil.puedeCrearEditarEliminarProductos()) {
                BotonAccion(
                    texto = "Editar Producto",
                    onClick = { onEditar(productoActual.id) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (perfil.puedeRegistrarConteoFisico()) {
                if (perfil.puedeCrearEditarEliminarProductos()) {
                    OutlinedButton(
                        onClick = { onConteo(productoActual.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Registrar Conteo Físico")
                    }
                } else {
                    BotonAccion(
                        texto = "Registrar Conteo Físico",
                        onClick = { onConteo(productoActual.id) }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (perfil.puedeCrearEditarEliminarProductos()) {
                Button(
                    onClick = { onEliminar(productoActual.id) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Eliminar Producto")
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            OutlinedButton(
                onClick = onVolver,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Volver al Catálogo")
            }
        } ?: run {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Text(
                    text = "Cargando producto...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FilaDato(titulo: String, valor: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
