package com.example.multitienda.ui.screens.gerencial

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexSectionHeader
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.ui.components.ProductoInfoCard
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.util.HapticFeedbackHelper
import com.example.multitienda.viewmodel.ReposicionViewModel

@Composable
fun DeclararReposicionScreen(
    productoId: Int,
    tiendaActiva: String = "Bodega Pudahuel (Central)",
    solicitante: String = "",
    onVolver: () -> Unit,
    viewModel: ReposicionViewModel = viewModel()
) {
    val context = LocalContext.current
    val estado by viewModel.estado.collectAsState()
    var mostrarDialogoExito by remember { mutableStateOf(false) }

    LaunchedEffect(productoId, tiendaActiva) {
        viewModel.cargarProducto(productoId, tiendaActiva)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Solicitar Reposición",
                subtitulo = tiendaActiva,
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        val prod = estado.producto

        if (prod == null) {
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
                producto = prod,
                tituloSeccion = "Producto con stock crítico"
            )

            BexCard {
                Column(
                    modifier = Modifier.padding(BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    BexSectionHeader(
                        titulo = "Detalle de reposición",
                        subtitulo = "La solicitud se enviará a Bodega para confirmación"
                    )

                    CustomTextField(
                        value = estado.cantidad,
                        onValueChange = { viewModel.onCantidadChange(it) },
                        label = "Cantidad a reponer",
                        isError = estado.errorCantidad != null,
                        errorMessage = estado.errorCantidad,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        leadingIcon = {
                            Icon(Icons.Default.AddShoppingCart, contentDescription = null)
                        }
                    )

                    CustomTextField(
                        value = estado.motivo,
                        onValueChange = { viewModel.onMotivoChange(it) },
                        label = "Motivo de la reposición",
                        imeAction = ImeAction.Done
                    )
                }
            }

            estado.mensajeError?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            BotonAccion(
                texto = "Enviar Solicitud de Reposición",
                isLoading = estado.cargando,
                onClick = {
                    viewModel.confirmarReposicion(
                        tienda = tiendaActiva,
                        solicitante = solicitante,
                        requiereAprobacion = true
                    ) {
                        HapticFeedbackHelper.vibrarDoblePulso(context)
                        mostrarDialogoExito = true
                    }
                }
            )

            OutlinedButton(
                onClick = onVolver,
                shape = BexShapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BexDimensions.buttonHeight)
            ) {
                Text("Cancelar")
            }

            Spacer(modifier = Modifier.height(BexSpacing.sm))
        }

        if (mostrarDialogoExito) {
            AlertDialog(
                onDismissRequest = {
                    mostrarDialogoExito = false
                    viewModel.resetEstado()
                    onVolver()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                },
                title = { Text("Solicitud enviada") },
                text = {
                    Text("La solicitud de reposición quedó pendiente de confirmación por el Encargado de Bodega.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            mostrarDialogoExito = false
                            viewModel.resetEstado()
                            onVolver()
                        }
                    ) {
                        Text("Aceptar")
                    }
                }
            )
        }
    }
}
