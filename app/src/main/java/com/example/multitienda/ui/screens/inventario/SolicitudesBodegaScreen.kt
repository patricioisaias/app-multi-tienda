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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.modelo.Movimiento
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.util.HapticFeedbackHelper
import com.example.multitienda.viewmodel.SolicitudesBodegaViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolicitudesBodegaScreen(
    usuarioActual: String = "Encargado de Bodega",
    onVolver: () -> Unit,
    viewModel: SolicitudesBodegaViewModel = viewModel()
) {
    val context = LocalContext.current
    val pendientes by viewModel.pendientes.collectAsState()
    val historial by viewModel.movimientos.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    var soloPendientes by remember { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.mensaje, uiState.error) {
        val msg = uiState.mensaje ?: uiState.error
        if (msg != null) {
            if (uiState.mensaje != null) {
                HapticFeedbackHelper.vibrarExito(context)
            } else {
                HapticFeedbackHelper.vibrarAlerta(context)
            }
            snackbarHostState.showSnackbar(msg)
            viewModel.consumirMensajes()
        }
    }

    val listaVisible = if (soloPendientes) pendientes else historial

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Solicitudes y Reposiciones") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = soloPendientes,
                    onClick = { soloPendientes = true },
                    label = { Text("Pendientes (${pendientes.size})") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = !soloPendientes,
                    onClick = { soloPendientes = false },
                    label = { Text("Historial (${historial.size})") },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (listaVisible.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (soloPendientes) {
                            "No hay solicitudes pendientes de confirmación."
                        } else {
                            "Aún no hay movimientos registrados en el historial."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(listaVisible, key = { it.id }) { movimiento ->
                        SolicitudBodegaCard(
                            movimiento = movimiento,
                            habilitado = !uiState.procesando,
                            onConfirmar = { viewModel.confirmarSolicitud(movimiento, usuarioActual) },
                            onModificar = { viewModel.iniciarModificacion(movimiento) },
                            onRechazar = { viewModel.rechazarSolicitud(movimiento, usuarioActual) }
                        )
                    }
                }
            }
        }
    }

    uiState.solicitudEnEdicion?.let { solicitud ->
        val esConteo = SolicitudesBodegaViewModel.esTipoConteo(solicitud.tipo)
        AlertDialog(
            onDismissRequest = viewModel::cerrarModificacion,
            title = { Text("Modificar y Acreditar") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${solicitud.tipo} · Código ${solicitud.codigoBarras}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    CustomTextField(
                        value = uiState.cantidadEditada,
                        onValueChange = viewModel::onCantidadEditadaChange,
                        label = if (esConteo) "Stock final acreditado" else "Cantidad acreditada",
                        isError = uiState.errorCantidad != null,
                        errorMessage = uiState.errorCantidad,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    CustomTextField(
                        value = uiState.motivoEditado,
                        onValueChange = viewModel::onMotivoEditadoChange,
                        label = "Observación / motivo"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmarModificacionYAcreditar(usuarioActual) },
                    enabled = !uiState.procesando
                ) {
                    Text("Acreditar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = viewModel::cerrarModificacion) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun SolicitudBodegaCard(
    movimiento: Movimiento,
    habilitado: Boolean,
    onConfirmar: () -> Unit,
    onModificar: () -> Unit,
    onRechazar: () -> Unit
) {
    val esPendiente = movimiento.estado == Movimiento.ESTADO_PENDIENTE
    val colorEstado = when (movimiento.estado) {
        Movimiento.ESTADO_PENDIENTE -> MaterialTheme.colorScheme.tertiary
        Movimiento.ESTADO_RECHAZADO -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    val cantidadMostrar = SolicitudesBodegaViewModel.obtenerCantidadBase(movimiento)
    val etiquetaCantidad = if (SolicitudesBodegaViewModel.esTipoConteo(movimiento.tipo)) {
        "Stock solicitado: $cantidadMostrar (dif: ${movimiento.cantidad})"
    } else {
        "Cantidad solicitada: $cantidadMostrar"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (esPendiente) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = movimiento.tipo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = movimiento.estado,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorEstado
                )
            }

            Text(
                text = "Código: ${movimiento.codigoBarras} · ${formatearFechaSolicitud(movimiento.fechaMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = etiquetaCantidad,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (movimiento.motivo.isNotBlank()) {
                Text(
                    text = "Motivo: ${movimiento.motivo}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (movimiento.tienda.isNotBlank()) {
                Text(
                    text = "Sucursal: ${movimiento.tienda}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (movimiento.solicitante.isNotBlank()) {
                Text(
                    text = "Solicitado por: ${movimiento.solicitante}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (movimiento.aprobadoPor.isNotBlank()) {
                Text(
                    text = "Resuelto por: ${movimiento.aprobadoPor}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = colorEstado
                )
            }

            if (esPendiente) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onConfirmar,
                        enabled = habilitado,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Acreditar")
                    }
                    OutlinedButton(
                        onClick = onModificar,
                        enabled = habilitado,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Modificar")
                    }
                }
                OutlinedButton(
                    onClick = onRechazar,
                    enabled = habilitado,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Default.Close, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Rechazar Solicitud")
                }
            }
        }
    }
}

private fun formatearFechaSolicitud(millis: Long): String {
    val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return formato.format(Date(millis))
}
