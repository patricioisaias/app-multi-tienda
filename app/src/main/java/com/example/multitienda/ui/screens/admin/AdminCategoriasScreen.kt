package com.example.multitienda.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.ui.components.BexBadgeType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexEmptyState
import com.example.multitienda.ui.components.BexStatusBadge
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.util.BexFeedbackBus
import com.example.multitienda.viewmodel.AdminCategoriasViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCategoriasScreen(
    onVolver: () -> Unit,
    viewModel: AdminCategoriasViewModel = viewModel()
) {
    val categorias by viewModel.categoriasConConteo.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.sincronizar()
    }

    LaunchedEffect(uiState.mensajeExito, uiState.mensajeError) {
        uiState.mensajeExito?.let {
            BexFeedbackBus.mostrarExito(it)
            viewModel.consumirMensajes()
        }
        uiState.mensajeError?.let {
            BexFeedbackBus.mostrarError(it)
            viewModel.consumirMensajes()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Gestionar Categorías",
                subtitulo = "${categorias.size} categoría(s) registradas",
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = BexSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
        ) {
            BotonAccion(
                texto = "Nueva Categoría",
                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                onClick = viewModel::abrirCrear
            )

            if (categorias.isEmpty()) {
                BexEmptyState(
                    icono = Icons.Default.Category,
                    titulo = "Sin categorías",
                    descripcion = "Crea una categoría para clasificar los productos del catálogo.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    items(categorias, key = { it.categoria.id }) { item ->
                        BexCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(BexSpacing.lg),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = item.categoria.nombre,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (item.categoria.descripcion.isNotBlank()) {
                                        Text(
                                            text = item.categoria.descripcion,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    BexStatusBadge(
                                        texto = "${item.cantidadProductos} producto(s)",
                                        tipo = if (item.cantidadProductos > 0) BexBadgeType.INFO else BexBadgeType.NEUTRAL
                                    )
                                }
                                Row {
                                    IconButton(onClick = { viewModel.abrirEditar(item.categoria) }) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Editar categoría",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { viewModel.solicitarEliminar(item) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar categoría",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Diálogo Crear / Editar categoría
    if (uiState.dialogoVisible) {
        val esEdicion = uiState.categoriaEditando != null
        AlertDialog(
            onDismissRequest = viewModel::cerrarDialogo,
            title = { Text(if (esEdicion) "Editar Categoría" else "Nueva Categoría") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomTextField(
                        value = uiState.nombre,
                        onValueChange = viewModel::onNombreChange,
                        label = "Nombre de categoría",
                        isError = uiState.errorNombre != null,
                        errorMessage = uiState.errorNombre,
                        imeAction = ImeAction.Next
                    )
                    CustomTextField(
                        value = uiState.descripcion,
                        onValueChange = viewModel::onDescripcionChange,
                        label = "Descripción (opcional)",
                        imeAction = ImeAction.Done,
                        onImeAction = viewModel::guardar
                    )
                    if (esEdicion) {
                        Text(
                            text = "Si cambias el nombre, todos los productos de esta categoría se actualizarán automáticamente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::guardar,
                    enabled = !uiState.procesando
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = viewModel::cerrarDialogo) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo de confirmación de eliminación segura (con reasignación si hay productos en uso)
    uiState.categoriaAEliminar?.let { item ->
        val alternativas = categorias
            .map { it.categoria.nombre }
            .filterNot { it.equals(item.categoria.nombre, ignoreCase = true) }
        var expandirDestino by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = viewModel::cancelarEliminar,
            title = { Text("Eliminar Categoría") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "¿Deseas eliminar la categoría '${item.categoria.nombre}'?",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (item.cantidadProductos > 0) {
                        if (alternativas.isEmpty()) {
                            Text(
                                text = "Esta categoría tiene ${item.cantidadProductos} producto(s) asociado(s) y no existe otra categoría para reasignarlos. Crea otra categoría antes de eliminarla.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Text(
                                text = "Tiene ${item.cantidadProductos} producto(s) asociado(s). Selecciona la categoría destino para reasignarlos de forma segura:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            ExposedDropdownMenuBox(
                                expanded = expandirDestino,
                                onExpandedChange = { expandirDestino = !expandirDestino }
                            ) {
                                OutlinedTextField(
                                    value = uiState.categoriaReasignacion,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Reasignar productos a") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandirDestino)
                                    },
                                    shape = BexShapes.small,
                                    modifier = Modifier
                                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = expandirDestino,
                                    onDismissRequest = { expandirDestino = false }
                                ) {
                                    alternativas.forEach { nombreDestino ->
                                        DropdownMenuItem(
                                            text = { Text(nombreDestino) },
                                            onClick = {
                                                viewModel.onCategoriaReasignacionChange(nombreDestino)
                                                expandirDestino = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Esta categoría no tiene productos asociados y puede eliminarse de forma segura.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmarEliminar,
                    enabled = !uiState.procesando && (item.cantidadProductos == 0 || alternativas.isNotEmpty()),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(if (item.cantidadProductos > 0) "Reasignar y Eliminar" else "Eliminar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = viewModel::cancelarEliminar) {
                    Text("Cancelar")
                }
            }
        )
    }
}
