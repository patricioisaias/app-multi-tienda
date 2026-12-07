package cl.duoc.bexai.ui.screens.inventario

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.bexai.modelo.Producto
import cl.duoc.bexai.ui.components.BexCard
import cl.duoc.bexai.ui.components.BexTopBar
import cl.duoc.bexai.ui.components.BotonAccion
import cl.duoc.bexai.ui.components.ProductoInfoCard
import cl.duoc.bexai.ui.theme.BexDimensions
import cl.duoc.bexai.ui.theme.BexShapes
import cl.duoc.bexai.ui.theme.BexSpacing
import cl.duoc.bexai.ui.theme.MultiTiendaTheme
import cl.duoc.bexai.viewmodel.ProductoViewModel

@Composable
fun ConfirmarEliminarScreen(
    productoId: Int,
    viewModel: ProductoViewModel = viewModel(),
    onEliminado: () -> Unit = {},
    onVolver: () -> Unit = {}
) {
    val producto by viewModel.detalle.collectAsState()
    val eliminando by viewModel.eliminando.collectAsState()

    LaunchedEffect(productoId) {
        viewModel.cargarDetalle(productoId)
    }

    ConfirmarEliminarContenido(
        producto = producto,
        eliminando = eliminando,
        onConfirmar = {
            producto?.let {
                viewModel.eliminar(it, onCompletado = onEliminado)
            }
        },
        onVolver = onVolver
    )
}

@Composable
private fun ConfirmarEliminarContenido(
    producto: Producto?,
    eliminando: Boolean = false,
    onConfirmar: () -> Unit,
    onVolver: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Eliminar Producto",
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        if (producto == null) {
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
                .padding(horizontal = BexSpacing.lg, vertical = BexSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(BexSpacing.md)
        ) {
            BexCard(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
            ) {
                Row(
                    modifier = Modifier.padding(BexSpacing.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Esta acción no se puede deshacer",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "El producto se eliminará de forma permanente del catálogo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            ProductoInfoCard(producto = producto)

            Spacer(modifier = Modifier.height(BexSpacing.sm))

            BotonAccion(
                texto = if (eliminando) "Eliminando..." else "Sí, eliminar producto",
                isLoading = eliminando,
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                onClick = onConfirmar
            )

            OutlinedButton(
                onClick = onVolver,
                enabled = !eliminando,
                shape = BexShapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BexDimensions.buttonHeight)
            ) {
                Text("Cancelar")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConfirmarEliminarPreview() {
    MultiTiendaTheme {
        ConfirmarEliminarContenido(
            producto = Producto(
                id = 1,
                codigoBarras = "7801234567890",
                nombre = "Leche Entera 1L",
                categoria = "Lácteos",
                precio = 1290.0,
                stock = 24,
                stockMinimo = 10
            ),
            onConfirmar = {},
            onVolver = {}
        )
    }
}
