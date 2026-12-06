package com.example.multitienda.ui.screens.inventario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.modelo.Branch
import com.example.multitienda.modelo.Producto
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexInfoRow
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.ui.components.ProductoInfoCard
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.ui.theme.MultiTiendaTheme
import com.example.multitienda.util.BexFeedbackBus
import com.example.multitienda.viewmodel.ProductoViewModel

@Composable
fun ConteoFisicoScreen(
    productoId: Int,
    sucursalId: String = Branch.ID_PUDAHUEL,
    tienda: String = "",
    solicitante: String = "",
    requiereAprobacion: Boolean = false,
    viewModel: ProductoViewModel = viewModel(),
    onRegistrado: () -> Unit = {},
    onVolver: () -> Unit = {}
) {
    val producto by viewModel.detalle.collectAsState()
    val error by viewModel.conteoError.collectAsState()
    val guardado by viewModel.conteoGuardado.collectAsState()

    var conteo by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }

    LaunchedEffect(productoId, sucursalId) {
        viewModel.limpiarErrorConteo()
        viewModel.cargarDetalleEnSucursal(productoId, sucursalId)
    }

    LaunchedEffect(guardado) {
        if (guardado) {
            BexFeedbackBus.mostrarExito(
                if (requiereAprobacion) "Conteo físico enviado a Bodega." else "Conteo físico registrado correctamente."
            )
            viewModel.consumirConteoGuardado()
            onRegistrado()
        }
    }

    ConteoContenido(
        producto = producto,
        conteo = conteo,
        motivo = motivo,
        error = error,
        requiereAprobacion = requiereAprobacion,
        onConteoChange = {
            conteo = it
            viewModel.limpiarErrorConteo()
        },
        onMotivoChange = { motivo = it },
        onRegistrar = {
            viewModel.registrarConteo(
                id = productoId,
                nuevoStockTexto = conteo,
                tienda = tienda,
                motivo = motivo,
                solicitante = solicitante,
                requiereAprobacion = requiereAprobacion,
                sucursalId = sucursalId
            )
        },
        onVolver = onVolver
    )
}

@Composable
private fun ConteoContenido(
    producto: Producto?,
    conteo: String,
    motivo: String,
    error: String?,
    requiereAprobacion: Boolean = false,
    onConteoChange: (String) -> Unit,
    onMotivoChange: (String) -> Unit,
    onRegistrar: () -> Unit,
    onVolver: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = if (requiereAprobacion) "Solicitar Conteo Físico" else "Conteo Físico",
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
                .imePadding()
                .padding(horizontal = BexSpacing.lg, vertical = BexSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(BexSpacing.md)
        ) {
            ProductoInfoCard(
                producto = producto,
                tituloSeccion = "Producto seleccionado"
            )

            BexCard {
                Column(
                    modifier = Modifier.padding(BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    CustomTextField(
                        value = conteo,
                        onValueChange = onConteoChange,
                        label = "Conteo real en pasillo",
                        isError = error != null,
                        errorMessage = error,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    CustomTextField(
                        value = motivo,
                        onValueChange = onMotivoChange,
                        label = "Observación (opcional)",
                        imeAction = ImeAction.Done,
                        onImeAction = onRegistrar
                    )

                    val conteoInt = conteo.trim().toIntOrNull()
                    if (conteoInt != null) {
                        val diferencia = conteoInt - producto.stock
                        val signo = if (diferencia >= 0) "+" else ""
                        BexInfoRow(
                            etiqueta = "Diferencia calculada",
                            valor = "$signo$diferencia uds",
                            valorColor = if (diferencia == 0) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }
            }

            BotonAccion(
                texto = if (requiereAprobacion) "Enviar Conteo a Bodega" else "Registrar Conteo",
                onClick = onRegistrar
            )

            OutlinedButton(
                onClick = onVolver,
                shape = BexShapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BexDimensions.buttonHeight)
            ) {
                Text("Volver")
            }

            Spacer(modifier = Modifier.height(BexSpacing.sm))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConteoFisicoPreview() {
    MultiTiendaTheme {
        ConteoContenido(
            producto = Producto(
                id = 1,
                codigoBarras = "7801234567890",
                nombre = "Leche Entera 1L",
                categoria = "Lácteos",
                precio = 1290.0,
                stock = 24,
                stockMinimo = 10
            ),
            conteo = "20",
            motivo = "Producto dañado en pasillo",
            error = null,
            onConteoChange = {},
            onMotivoChange = {},
            onRegistrar = {},
            onVolver = {}
        )
    }
}
