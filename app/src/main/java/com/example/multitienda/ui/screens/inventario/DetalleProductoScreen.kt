package com.example.multitienda.ui.screens.inventario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.PerfilOperador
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
    onModificarStock: (Int) -> Unit = {},
    onVolver: () -> Unit = {}
) {
    val producto by viewModel.detalle.collectAsState()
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
                BotonAccion(
                    texto = "Modificar Stock",
                    leadingIcon = { Icon(Icons.Default.Inventory2, contentDescription = null) },
                    onClick = { onModificarStock(productoActual.id) }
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
