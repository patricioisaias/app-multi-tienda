package com.example.multitienda.ui.components

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.multitienda.data.repository.ResultadoProductoExterno
import com.example.multitienda.modelo.ProductoFormModel
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing

@Composable
fun ProductoFormulario(
    form: ProductoFormModel,
    onCodigoBarrasChange: (String) -> Unit,
    onNombreChange: (String) -> Unit,
    onCategoriaChange: (String) -> Unit,
    onPrecioChange: (String) -> Unit,
    onStockChange: (String) -> Unit,
    onStockMinimoChange: (String) -> Unit,
    onEscanearCodigo: (() -> Unit)? = null,
    estadoExterno: ResultadoProductoExterno = ResultadoProductoExterno.Inactivo,
    onConsultarApiExterna: (() -> Unit)? = null,
    onAplicarExterno: (() -> Unit)? = null,
    onGuardar: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = BexSpacing.lg, vertical = BexSpacing.sm)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(BexSpacing.md)
    ) {
        Text(
            text = "Complete los datos del producto",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        BexCard {
            Column(
                modifier = Modifier.padding(BexSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(BexSpacing.xs)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CustomTextField(
                        value = form.codigoBarras,
                        onValueChange = onCodigoBarrasChange,
                        label = "Código de barras",
                        modifier = Modifier.weight(1f),
                        isError = form.errorCodigoBarras != null,
                        errorMessage = form.errorCodigoBarras,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        testTag = "producto_codigo"
                    )

                    if (onEscanearCodigo != null) {
                        Spacer(modifier = Modifier.width(BexSpacing.sm))
                        OutlinedButton(
                            onClick = onEscanearCodigo,
                            shape = BexShapes.small,
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("producto_escanear")
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = "Escanear código de barras"
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Escanear")
                        }
                    }
                }

                if (onConsultarApiExterna != null) {
                    OutlinedButton(
                        onClick = onConsultarApiExterna,
                        enabled = estadoExterno !is ResultadoProductoExterno.Cargando,
                        shape = BexShapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = BexSpacing.xs)
                    ) {
                        if (estadoExterno is ResultadoProductoExterno.Cargando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Consultando Open Food Facts...")
                        } else {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Autocompletar desde Open Food Facts")
                        }
                    }

                    when (estadoExterno) {
                        is ResultadoProductoExterno.Encontrado -> {
                            val info = estadoExterno.info
                            BexCard(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                                modifier = Modifier.padding(top = BexSpacing.xs)
                            ) {
                                Column(
                                    modifier = Modifier.padding(BexSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Encontrado en Open Food Facts: ${info.nombre}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "${info.marca} · ${info.categoria} · ${info.unidadMedida}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                    if (onAplicarExterno != null) {
                                        TextButton(onClick = onAplicarExterno) {
                                            Text("Reemplazar nombre y categoría")
                                        }
                                    }
                                }
                            }
                        }

                        is ResultadoProductoExterno.NoEncontrado -> {
                            Text(
                                text = "Código ${estadoExterno.codigo} no encontrado en Open Food Facts. Puedes ingresarlo manualmente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = BexSpacing.xs)
                            )
                        }

                        is ResultadoProductoExterno.Error -> {
                            Text(
                                text = estadoExterno.mensaje,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = BexSpacing.xs)
                            )
                        }

                        else -> Unit
                    }
                }

                CustomTextField(
                    value = form.nombre,
                    onValueChange = onNombreChange,
                    label = "Nombre del producto",
                    isError = form.errorNombre != null,
                    errorMessage = form.errorNombre,
                    testTag = "producto_nombre"
                )

                CustomTextField(
                    value = form.categoria,
                    onValueChange = onCategoriaChange,
                    label = "Categoría",
                    isError = form.errorCategoria != null,
                    errorMessage = form.errorCategoria,
                    testTag = "producto_categoria"
                )

                CustomTextField(
                    value = form.precio,
                    onValueChange = onPrecioChange,
                    label = "Precio (CLP)",
                    isError = form.errorPrecio != null,
                    errorMessage = form.errorPrecio,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    testTag = "producto_precio"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    CustomTextField(
                        value = form.stock,
                        onValueChange = onStockChange,
                        label = "Stock actual",
                        modifier = Modifier.weight(1f),
                        isError = form.errorStock != null,
                        errorMessage = form.errorStock,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        testTag = "producto_stock"
                    )

                    CustomTextField(
                        value = form.stockMinimo,
                        onValueChange = onStockMinimoChange,
                        label = "Stock mínimo",
                        modifier = Modifier.weight(1f),
                        isError = form.errorStockMinimo != null,
                        errorMessage = form.errorStockMinimo,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        testTag = "producto_stock_minimo"
                    )
                }
            }
        }

        BotonAccion(
            texto = "Guardar",
            isLoading = form.guardando,
            onClick = onGuardar,
            modifier = Modifier.testTag("producto_guardar")
        )

        OutlinedButton(
            onClick = onVolver,
            shape = BexShapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .height(BexDimensions.buttonHeight)
                .testTag("producto_volver")
        ) {
            Text("Volver")
        }

        Spacer(modifier = Modifier.height(BexSpacing.sm))
    }
}
