package com.example.multitienda.ui.screens.operador

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
import com.example.multitienda.ui.screens.scanner.ScannerScreen
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.util.BexFeedbackBus
import com.example.multitienda.viewmodel.AjusteViewModel

private data class AjustePendiente(
    val codigo: String,
    val tipo: String,
    val cantidad: Int,
    val motivo: String
)

@Composable
fun FormularioAjusteScreen(
    codigoInicial: String = "",
    tienda: String = "",
    solicitante: String = "",
    onAbrirScanner: () -> Unit = {},
    onAjusteConfirmado: (codigo: String, tipo: String, cantidad: Int, motivo: String) -> Unit,
    onVolver: () -> Unit,
    viewModel: AjusteViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsState()
    var ajustePendiente by remember { mutableStateOf<AjustePendiente?>(null) }
    var codigo by remember(codigoInicial) { mutableStateOf(codigoInicial) }
    var tipoMovimiento by remember { mutableStateOf("Entrada") }
    var cantidad by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }
    var mostrarEscaner by remember { mutableStateOf(false) }

    var errorCodigo by remember { mutableStateOf<String?>(null) }
    var errorCantidad by remember { mutableStateOf<String?>(null) }

    val tipos = listOf("Entrada", "Salida", "Ajuste / Conteo")

    // Consultar ficha del producto en la sucursal activa cada vez que cambia el código
    LaunchedEffect(codigo, tienda) {
        viewModel.buscarProductoPorCodigo(codigo, tienda)
    }

    LaunchedEffect(estado.confirmado) {
        if (estado.confirmado) {
            BexFeedbackBus.mostrarExito("Solicitud de movimiento enviada a Bodega.")
            viewModel.consumirConfirmado()
            ajustePendiente?.let { pendiente ->
                onAjusteConfirmado(
                    pendiente.codigo,
                    pendiente.tipo,
                    pendiente.cantidad,
                    pendiente.motivo
                )
            }
            ajustePendiente = null
        }
    }

    if (mostrarEscaner) {
        ScannerScreen(
            onCodigoDetectado = { codigoEscaneado ->
                codigo = codigoEscaneado
                errorCodigo = null
                viewModel.limpiarError()
                mostrarEscaner = false
            },
            onNavigateToManual = { mostrarEscaner = false },
            onVolver = { mostrarEscaner = false }
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Solicitar Movimiento",
                subtitulo = tienda.ifBlank { "Envío a confirmación de Bodega" },
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .padding(horizontal = BexSpacing.lg, vertical = BexSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(BexSpacing.md)
        ) {
            BexCard {
                Column(
                    modifier = Modifier.padding(BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    BexSectionHeader(
                        titulo = "Producto a mover",
                        subtitulo = "Escanea o ingresa el código de barras para ver su ficha"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CustomTextField(
                            value = codigo,
                            onValueChange = {
                                codigo = it
                                errorCodigo = null
                                viewModel.limpiarError()
                            },
                            label = "Código de barras / SKU",
                            isError = errorCodigo != null,
                            errorMessage = errorCodigo,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(BexSpacing.sm))
                        OutlinedButton(
                            onClick = { mostrarEscaner = true },
                            shape = BexShapes.small,
                            modifier = Modifier.height(54.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Escanear")
                        }
                    }
                }
            }

            // Ficha informativa del producto seleccionado (sin salir del formulario)
            when {
                estado.buscandoProducto -> {
                    BexCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(BexSpacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BexSpacing.md)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Buscando producto en inventario...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                estado.productoSeleccionado != null -> {
                    ProductoInfoCard(
                        producto = estado.productoSeleccionado!!,
                        tituloSeccion = "Ficha del producto"
                    )
                }

                estado.codigoConsultado.length >= 3 -> {
                    BexCard(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                    ) {
                        Row(
                            modifier = Modifier.padding(BexSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "No se encontró un producto con el código ${estado.codigoConsultado}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            BexCard {
                Column(
                    modifier = Modifier.padding(BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    Text(
                        text = "Tipo de movimiento",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                    ) {
                        tipos.forEach { tipo ->
                            FilterChip(
                                selected = tipoMovimiento == tipo,
                                onClick = {
                                    tipoMovimiento = tipo
                                    errorCantidad = null
                                    viewModel.limpiarError()
                                },
                                label = {
                                    Text(
                                        text = tipo,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                    }

                    CustomTextField(
                        value = cantidad,
                        onValueChange = {
                            cantidad = it
                            errorCantidad = null
                            viewModel.limpiarError()
                        },
                        label = if (tipoMovimiento == "Ajuste / Conteo") {
                            "Nuevo stock contado"
                        } else {
                            "Cantidad a registrar"
                        },
                        isError = errorCantidad != null,
                        errorMessage = errorCantidad,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    CustomTextField(
                        value = motivo,
                        onValueChange = {
                            motivo = it
                            viewModel.limpiarError()
                        },
                        label = "Motivo u observación (opcional)",
                        imeAction = ImeAction.Done
                    )
                }
            }

            estado.error?.let { mensaje ->
                BexCard(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                ) {
                    Text(
                        text = mensaje,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(BexSpacing.md)
                    )
                }
            }

            BotonAccion(
                texto = "Enviar Solicitud a Bodega",
                isLoading = estado.cargando,
                onClick = {
                    var valido = true
                    if (codigo.isBlank()) {
                        errorCodigo = "El código es obligatorio"
                        valido = false
                    }
                    val cantInt = cantidad.toIntOrNull()
                    val esConteo = tipoMovimiento == "Ajuste / Conteo"
                    if (cantInt == null || (!esConteo && cantInt <= 0) || (esConteo && cantInt < 0)) {
                        errorCantidad = if (esConteo) {
                            "Ingrese una cantidad válida (0 o más)"
                        } else {
                            "Ingrese una cantidad válida mayor a 0"
                        }
                        valido = false
                    }

                    if (valido) {
                        val cantidadValida = cantInt ?: 0
                        val motivoFinal = motivo.trim()
                        ajustePendiente = AjustePendiente(
                            codigo = codigo.trim(),
                            tipo = tipoMovimiento,
                            cantidad = cantidadValida,
                            motivo = motivoFinal
                        )
                        viewModel.registrar(
                            codigo = codigo.trim(),
                            tipo = tipoMovimiento,
                            cantidad = cantidadValida,
                            motivo = motivoFinal,
                            tienda = tienda,
                            solicitante = solicitante,
                            requiereAprobacion = true
                        )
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
                Text("Volver al Menú")
            }

            Spacer(modifier = Modifier.height(BexSpacing.md))
        }
    }
}
