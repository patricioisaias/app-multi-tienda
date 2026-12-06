package com.example.multitienda.ui.components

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
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.multitienda.data.repository.CategoriaRepository
import com.example.multitienda.data.repository.ResultadoProductoExterno
import com.example.multitienda.modelo.Branch
import com.example.multitienda.modelo.ProductoFormModel
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductoFormulario(
    form: ProductoFormModel,
    onCodigoBarrasChange: (String) -> Unit,
    onNombreChange: (String) -> Unit,
    onCategoriaChange: (String) -> Unit,
    onPrecioChange: (String) -> Unit,
    onStockChange: (String) -> Unit,
    onStockMinimoChange: (String) -> Unit,
    onMarcaChange: ((String) -> Unit)? = null,
    onSucursalChange: ((String) -> Unit)? = null,
    sucursalesDisponibles: List<Branch> = Branch.predeterminadas,
    onImagenUrlChange: ((String?) -> Unit)? = null,
    categoriasDisponibles: List<String> = CategoriaRepository.categoriasIniciales.map { it.nombre },
    onEscanearCodigo: (() -> Unit)? = null,
    estadoExterno: ResultadoProductoExterno = ResultadoProductoExterno.Inactivo,
    onConsultarApiExterna: (() -> Unit)? = null,
    onAplicarExterno: (() -> Unit)? = null,
    onGuardar: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuCategoriaAbierto by remember { mutableStateOf(false) }
    var menuSucursalAbierto by remember { mutableStateOf(false) }
    val opcionesCategoria = remember(categoriasDisponibles, form.categoria) {
        val lista = categoriasDisponibles.filter { it.isNotBlank() }.distinct().toMutableList()
        if (form.categoria.isNotBlank() && lista.none { it.equals(form.categoria, ignoreCase = true) }) {
            lista.add(0, form.categoria)
        }
        if (lista.isEmpty()) listOf("General") else lista
    }
    val sucursalesLista = remember(sucursalesDisponibles) {
        sucursalesDisponibles.ifEmpty { Branch.predeterminadas }
    }
    val nombreSucursalSeleccionada = remember(sucursalesLista, form.sucursalId) {
        sucursalesLista.firstOrNull { it.id == form.sucursalId }?.nombre
            ?: Branch.resolverNombreDesdeId(form.sucursalId)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = BexSpacing.lg, vertical = BexSpacing.sm)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(BexSpacing.md)
    ) {
        Text(
            text = "Complete los datos del producto",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (onImagenUrlChange != null) {
            SelectorFotografiaProducto(
                imagenUrl = form.imagenUrl,
                nombreProducto = form.nombre,
                onImagenSeleccionada = onImagenUrlChange
            )
        }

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
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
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
                                        text = "Datos recuperados de Open Food Facts",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = buildString {
                                            append(info.nombre)
                                            if (info.marca.isNotBlank()) {
                                                append(" · Marca: ")
                                                append(info.marca)
                                            }
                                            append(" · Código: ")
                                            append(info.codigoBarras)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = "Completa manualmente la categoría interna de BexAi, precio, stock y sucursal.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                                    )
                                    if (onAplicarExterno != null) {
                                        TextButton(onClick = onAplicarExterno) {
                                            Text("Reaplicar nombre, marca y fotografía")
                                        }
                                    }
                                }
                            }
                        }

                        is ResultadoProductoExterno.DuplicadoLocal -> {
                            BexCard(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                                modifier = Modifier.padding(top = BexSpacing.xs)
                            ) {
                                Text(
                                    text = "El código ${estadoExterno.codigo} ya existe en el catálogo ('${estadoExterno.nombreExistente}'). No se sobrescribirá el producto registrado.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(BexSpacing.md)
                                )
                            }
                        }

                        is ResultadoProductoExterno.NoEncontrado -> {
                            Text(
                                text = "Código ${estadoExterno.codigo} no encontrado en Open Food Facts. Puedes continuar con el registro manual.",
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
                    imeAction = ImeAction.Next,
                    testTag = "producto_nombre"
                )

                if (onMarcaChange != null) {
                    CustomTextField(
                        value = form.marca,
                        onValueChange = onMarcaChange,
                        label = "Marca (opcional)",
                        imeAction = ImeAction.Next,
                        testTag = "producto_marca"
                    )
                }

                // Selector desplegable de categorías internas de BexAi (manual, nunca desde Open Food Facts)
                ExposedDropdownMenuBox(
                    expanded = menuCategoriaAbierto,
                    onExpandedChange = { menuCategoriaAbierto = !menuCategoriaAbierto },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    OutlinedTextField(
                        value = form.categoria,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Categoría BexAi") },
                        placeholder = { Text("Seleccionar categoría") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuCategoriaAbierto)
                        },
                        isError = form.errorCategoria != null,
                        shape = BexShapes.small,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("producto_categoria")
                    )

                    ExposedDropdownMenu(
                        expanded = menuCategoriaAbierto,
                        onDismissRequest = { menuCategoriaAbierto = false }
                    ) {
                        opcionesCategoria.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    onCategoriaChange(cat)
                                    menuCategoriaAbierto = false
                                }
                            )
                        }
                    }
                }
                if (form.errorCategoria != null) {
                    Text(
                        text = form.errorCategoria,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                // Selector de sucursal donde se asignará el inventario independiente (BranchInventory)
                if (onSucursalChange != null) {
                    ExposedDropdownMenuBox(
                        expanded = menuSucursalAbierto,
                        onExpandedChange = { menuSucursalAbierto = !menuSucursalAbierto },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        OutlinedTextField(
                            value = nombreSucursalSeleccionada,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Sucursal de inventario") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuSucursalAbierto)
                            },
                            shape = BexShapes.small,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("producto_sucursal")
                        )

                        ExposedDropdownMenu(
                            expanded = menuSucursalAbierto,
                            onDismissRequest = { menuSucursalAbierto = false }
                        ) {
                            sucursalesLista.forEach { sucursal ->
                                DropdownMenuItem(
                                    text = { Text(sucursal.nombre) },
                                    onClick = {
                                        onSucursalChange(sucursal.id)
                                        menuSucursalAbierto = false
                                    }
                                )
                            }
                        }
                    }
                }

                CustomTextField(
                    value = form.precio,
                    onValueChange = onPrecioChange,
                    label = "Precio (CLP)",
                    isError = form.errorPrecio != null,
                    errorMessage = form.errorPrecio,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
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
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        testTag = "producto_stock"
                    )

                    CustomTextField(
                        value = form.stockMinimo,
                        onValueChange = onStockMinimoChange,
                        label = "Stock mínimo",
                        modifier = Modifier.weight(1f),
                        isError = form.errorStockMinimo != null,
                        errorMessage = form.errorStockMinimo,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        onImeAction = onGuardar,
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

        Spacer(modifier = Modifier.height(BexSpacing.xxl))
    }
}
