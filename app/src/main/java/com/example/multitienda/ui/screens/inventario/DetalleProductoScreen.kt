package com.example.multitienda.ui.screens.inventario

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.modelo.Branch
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.PerfilOperador
import com.example.multitienda.ui.components.BexBadgeType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexSectionHeader
import com.example.multitienda.ui.components.BexStatusBadge
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.components.ProductoInfoCard
import com.example.multitienda.ui.components.SelectorFotografiaProducto
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.viewmodel.ProductoViewModel

@Composable
fun DetalleProductoScreen(
    productoId: Int,
    rol: String = "Bodega",
    viewModel: ProductoViewModel = viewModel(),
    onEditar: (Int) -> Unit = {},
    onEliminar: (Int) -> Unit = {},
    onConteo: (Int) -> Unit = {},
    onModificarStock: (Int, String) -> Unit = { _, _ -> },
    onVolver: () -> Unit = {}
) {
    val producto by viewModel.detalle.collectAsState()
    val sucursalesCatalogo by viewModel.sucursalesDisponibles.collectAsState()
    val existenciasPorSucursal by remember(productoId) {
        viewModel.sucursalesDeProducto(productoId)
    }.collectAsState(initial = emptyList())
    val perfil = PerfilAcceso.desdeRol(rol)

    LaunchedEffect(productoId) {
        viewModel.cargarDetalle(productoId)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Detalle del Producto",
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        val productoActual = producto
        if (productoActual == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = BexSpacing.lg, vertical = BexSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(BexSpacing.md)
        ) {
            ProductoInfoCard(
                producto = productoActual,
                mostrarImagenAmpliada = true
            )

            // Desglose independiente de existencias por sucursal (BranchInventory)
            BexCard {
                Column(
                    modifier = Modifier.padding(BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    BexSectionHeader(
                        titulo = "Existencias por sucursal",
                        subtitulo = "Cada sucursal mantiene stock y mínimo independientes"
                    )

                    val mapaExistencias = remember(existenciasPorSucursal) {
                        existenciasPorSucursal.associateBy { it.sucursalId }
                    }
                    val listaSucursales = sucursalesCatalogo.ifEmpty { Branch.predeterminadas }

                    listaSucursales.forEachIndexed { idx, suc ->
                        val inv = mapaExistencias[suc.id]
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = suc.nombre,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (inv != null) {
                                        "Stock: ${inv.stockActual} uds · Mín: ${inv.stockMinimo}"
                                    } else {
                                        "Sin registro de existencias en esta sucursal"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (perfil.puedeModificarStockDirecto()) {
                                TextButton(
                                    onClick = { onModificarStock(productoActual.id, suc.id) }
                                ) {
                                    Text(if (inv != null) "Ajustar" else "Asignar")
                                }
                            } else if (inv != null) {
                                BexStatusBadge(
                                    texto = "${inv.stockActual} uds",
                                    tipo = if (inv.stockActual < inv.stockMinimo) BexBadgeType.ERROR else BexBadgeType.SUCCESS
                                )
                            }
                        }
                    }
                }
            }

            if (perfil.puedeCrearEditarEliminarProductos()) {
                SelectorFotografiaProducto(
                    imagenUrl = productoActual.imagenUrl,
                    nombreProducto = productoActual.nombre,
                    tituloSeccion = "Gestionar fotografía",
                    onImagenSeleccionada = { nuevaRuta ->
                        viewModel.actualizarImagenProducto(productoActual.id, nuevaRuta)
                    }
                )
            }

            Spacer(modifier = Modifier.height(BexSpacing.xs))

            if (perfil.puedeModificarStockDirecto()) {
                val sucursalInicial = existenciasPorSucursal.firstOrNull()?.sucursalId
                    ?: Branch.resolverIdDesdeNombre(productoActual.sucursal)
                BotonAccion(
                    texto = "Modificar Stock",
                    leadingIcon = { Icon(Icons.Default.Inventory2, contentDescription = null) },
                    onClick = { onModificarStock(productoActual.id, sucursalInicial) }
                )
            }

            if (perfil.puedeCrearEditarEliminarProductos()) {
                BotonAccion(
                    texto = "Editar Producto",
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    onClick = { onEditar(productoActual.id) }
                )
            }

            if (perfil is PerfilOperador && perfil.puedeRegistrarConteoFisico()) {
                BotonAccion(
                    texto = "Solicitar Conteo Físico",
                    onClick = { onConteo(productoActual.id) }
                )
            }

            if (perfil.puedeCrearEditarEliminarProductos()) {
                BotonAccion(
                    texto = "Eliminar Producto",
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                    onClick = { onEliminar(productoActual.id) }
                )
            }

            OutlinedButton(
                onClick = onVolver,
                shape = BexShapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BexDimensions.buttonHeight)
            ) {
                Text("Volver al Catálogo")
            }

            Spacer(modifier = Modifier.height(BexSpacing.sm))
        }
    }
}
