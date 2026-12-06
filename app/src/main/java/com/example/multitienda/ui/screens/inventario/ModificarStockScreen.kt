package com.example.multitienda.ui.screens.inventario

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.ui.components.BexBadgeType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexInfoRow
import com.example.multitienda.ui.components.BexSectionHeader
import com.example.multitienda.ui.components.BexStatusBadge
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.ui.components.ProductoInfoCard
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.util.HapticFeedbackHelper
import com.example.multitienda.viewmodel.ProductoViewModel

private enum class ModoModificacionStock(
    val etiqueta: String,
    val labelCampo: String,
    val tipoMovimiento: String
) {
    STOCK_EXACTO("Nuevo stock", "Nuevo stock total", "Ajuste / Conteo"),
    ENTRADA("Sumar (+)", "Unidades a sumar", "Entrada"),
    SALIDA("Restar (-)", "Unidades a descontar", "Salida")
}

private val MOTIVOS_RAPIDOS_STOCK = listOf(
    "Corrección de registro",
    "Conteo físico",
    "Reposición directa",
    "Merma / ajuste"
)

@Composable
fun ModificarStockScreen(
    productoId: Int,
    tienda: String = "",
    rol: String = "Bodega",
    usuarioActual: String = "Encargado de Bodega",
    viewModel: ProductoViewModel = viewModel(),
    onVerDetalleProducto: (() -> Unit)? = null,
    onGuardado: () -> Unit = {},
    onVolver: () -> Unit = {}
) {
    val context = LocalContext.current
    val perfil = PerfilAcceso.desdeRol(rol)
    val producto by viewModel.detalle.collectAsState()
    val errorViewModel by viewModel.conteoError.collectAsState()
    val guardado by viewModel.conteoGuardado.collectAsState()

    var modo by remember { mutableStateOf(ModoModificacionStock.STOCK_EXACTO) }
    var valorTexto by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }
    var errorLocal by remember { mutableStateOf<String?>(null) }
    var errorMotivo by remember { mutableStateOf<String?>(null) }
    var mostrarConfirmacion by remember { mutableStateOf(false) }

    LaunchedEffect(productoId) {
        viewModel.limpiarErrorConteo()
        viewModel.cargarDetalle(productoId)
    }

    LaunchedEffect(guardado) {
        if (guardado) {
            HapticFeedbackHelper.vibrarExito(context)
            viewModel.consumirConteoGuardado()
            onGuardado()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Modificar Stock",
                subtitulo = tienda.ifBlank { perfil.tituloPuesto },
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        val prod = producto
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

        val valorNumerico = valorTexto.trim().toIntOrNull()
        val stockCalculado: Int? = when (modo) {
            ModoModificacionStock.STOCK_EXACTO -> valorNumerico
            ModoModificacionStock.ENTRADA -> valorNumerico?.let { prod.stock + it }
            ModoModificacionStock.SALIDA -> valorNumerico?.let { prod.stock - it }
        }
        val diferencia = stockCalculado?.let { it - prod.stock }
        val errorMostrar = errorLocal ?: errorViewModel

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .padding(horizontal = BexSpacing.lg, vertical = BexSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(BexSpacing.lg)
        ) {
            ProductoInfoCard(
                producto = prod,
                tituloSeccion = "Producto seleccionado"
            )

            BexCard {
                Column(
                    modifier = Modifier.padding(BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.md)
                ) {
                    BexSectionHeader(
                        titulo = "Ajuste de existencias",
                        subtitulo = "Elige si ingresar el stock final o sumar/restar unidades."
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                    ) {
                        ModoModificacionStock.entries.forEach { opcion ->
                            FilterChip(
                                selected = modo == opcion,
                                onClick = {
                                    modo = opcion
                                    errorLocal = null
                                    viewModel.limpiarErrorConteo()
                                },
                                label = {
                                    Text(
                                        text = opcion.etiqueta,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    CustomTextField(
                        value = valorTexto,
                        onValueChange = {
                            valorTexto = it
                            errorLocal = null
                            viewModel.limpiarErrorConteo()
                        },
                        label = modo.labelCampo,
                        isError = errorMostrar != null,
                        errorMessage = errorMostrar,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        leadingIcon = { Icon(Icons.Default.Inventory2, contentDescription = null) }
                    )

                    CustomTextField(
                        value = motivo,
                        onValueChange = {
                            motivo = it
                            errorMotivo = null
                        },
                        label = "Motivo del ajuste",
                        isError = errorMotivo != null,
                        errorMessage = errorMotivo,
                        imeAction = ImeAction.Done
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(BexSpacing.xs)
                    ) {
                        MOTIVOS_RAPIDOS_STOCK.forEach { sugerencia ->
                            FilterChip(
                                selected = motivo.equals(sugerencia, ignoreCase = true),
                                onClick = {
                                    motivo = sugerencia
                                    errorMotivo = null
                                },
                                label = {
                                    Text(
                                        text = sugerencia,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }

                    if (stockCalculado != null && diferencia != null) {
                        val esNegativo = stockCalculado < 0
                        BexCard(
                            containerColor = if (esNegativo) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            borderColor = if (esNegativo) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(BexSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Vista previa del cambio",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val signo = if (diferencia >= 0) "+" else ""
                                    BexStatusBadge(
                                        texto = "$signo$diferencia uds",
                                        tipo = when {
                                            esNegativo -> BexBadgeType.ERROR
                                            diferencia > 0 -> BexBadgeType.SUCCESS
                                            diferencia < 0 -> BexBadgeType.WARNING
                                            else -> BexBadgeType.NEUTRAL
                                        }
                                    )
                                }
                                BexInfoRow(
                                    etiqueta = "Stock actual → Nuevo stock",
                                    valor = "${prod.stock} → $stockCalculado",
                                    valorColor = if (esNegativo) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                        }
                    }
                }
            }

            BotonAccion(
                texto = "Guardar Nuevo Stock",
                leadingIcon = { Icon(Icons.Default.Save, contentDescription = null) },
                onClick = {
                    val num = valorTexto.trim().toIntOrNull()
                    val motivoLimpio = motivo.trim()
                    when {
                        num == null -> {
                            errorLocal = "Ingrese una cantidad numérica válida"
                        }
                        modo == ModoModificacionStock.STOCK_EXACTO && num < 0 -> {
                            errorLocal = "El nuevo stock debe ser 0 o mayor"
                        }
                        modo != ModoModificacionStock.STOCK_EXACTO && num <= 0 -> {
                            errorLocal = "Ingrese una cantidad mayor a 0"
                        }
                        modo == ModoModificacionStock.SALIDA && num > prod.stock -> {
                            errorLocal = "Stock insuficiente: disponible ${prod.stock}"
                        }
                        motivoLimpio.isEmpty() -> {
                            errorLocal = null
                            errorMotivo = "Indica o selecciona un motivo del ajuste para el registro"
                        }
                        else -> {
                            errorLocal = null
                            errorMotivo = null
                            mostrarConfirmacion = true
                        }
                    }
                }
            )

            OutlinedButton(
                onClick = onVolver,
                shape = BexShapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Cancelar")
            }

            if (onVerDetalleProducto != null) {
                OutlinedButton(
                    onClick = onVerDetalleProducto,
                    shape = BexShapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ver Ficha / Editar Producto")
                }
            }

            Spacer(modifier = Modifier.height(BexSpacing.md))
        }

        if (mostrarConfirmacion && stockCalculado != null && diferencia != null) {
            val signo = if (diferencia >= 0) "+" else ""
            AlertDialog(
                onDismissRequest = { mostrarConfirmacion = false },
                title = { Text("Confirmar modificación de stock") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = prod.nombre,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "SKU: ${prod.codigoBarras}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider()
                        BexInfoRow("Stock anterior", "${prod.stock} uds")
                        BexInfoRow("Stock nuevo", "$stockCalculado uds", MaterialTheme.colorScheme.primary)
                        BexInfoRow("Diferencia", "$signo$diferencia uds")
                        BexInfoRow("Responsable", usuarioActual.ifBlank { perfil.tituloPuesto })
                        BexInfoRow("Motivo", motivo.trim())
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            mostrarConfirmacion = false
                            viewModel.modificarStockDirecto(
                                id = prod.id,
                                nuevoStock = stockCalculado,
                                tipoMovimiento = modo.tipoMovimiento,
                                motivo = motivo,
                                tienda = tienda,
                                usuario = usuarioActual
                            )
                        }
                    ) {
                        Text("Confirmar")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { mostrarConfirmacion = false }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}
