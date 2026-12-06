package com.example.multitienda.ui.screens.inventario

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import com.example.multitienda.modelo.Branch
import com.example.multitienda.modelo.Movimiento
import com.example.multitienda.ui.components.BexBadgeType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexEmptyState
import com.example.multitienda.ui.components.BexStatusBadge
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.util.HapticFeedbackHelper
import com.example.multitienda.viewmodel.SolicitudesBodegaViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SolicitudesBodegaScreen(
    usuarioActual: String = "Encargado de Bodega",
    sucursalActivaId: String? = null,
    sucursalActivaNombre: String = "",
    onVolver: () -> Unit,
    viewModel: SolicitudesBodegaViewModel = viewModel()
) {
    val context = LocalContext.current
    val pendientesAll by viewModel.pendientes.collectAsState()
    val historialAll by viewModel.movimientos.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    val pendientes = remember(pendientesAll, sucursalActivaId) {
        if (sucursalActivaId.isNullOrBlank()) pendientesAll
        else pendientesAll.filter { mov ->
            val movSuc = mov.sucursalId.ifBlank { Branch.resolverIdDesdeNombre(mov.tienda) }
            movSuc == sucursalActivaId
        }
    }
    val historial = remember(historialAll, sucursalActivaId) {
        if (sucursalActivaId.isNullOrBlank()) historialAll
        else historialAll.filter { mov ->
            val movSuc = mov.sucursalId.ifBlank { Branch.resolverIdDesdeNombre(mov.tienda) }
            movSuc == sucursalActivaId
        }
    }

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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Solicitudes y Reposiciones",
                subtitulo = "${pendientes.size} pendiente(s)" +
                    if (sucursalActivaNombre.isNotBlank()) " · $sucursalActivaNombre" else " de revisión",
                onVolver = onVolver
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = BexSpacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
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

            Spacer(modifier = Modifier.height(BexSpacing.sm))

            if (listaVisible.isEmpty()) {
                BexEmptyState(
                    icono = Icons.AutoMirrored.Filled.FactCheck,
                    titulo = if (soloPendientes) "Sin solicitudes pendientes" else "Historial vacío",
                    descripcion = if (soloPendientes) {
                        "Todas las solicitudes enviadas por terreno ya fueron resueltas."
                    } else {
                        "Aún no se han registrado movimientos en el historial."
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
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
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${solicitud.tipo} · SKU ${solicitud.codigoBarras}",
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
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        )
                    )
                    CustomTextField(
                        value = uiState.motivoEditado,
                        onValueChange = viewModel::onMotivoEditadoChange,
                        label = "Observación / motivo",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        onImeAction = {
                            if (!uiState.procesando) {
                                viewModel.confirmarModificacionYAcreditar(usuarioActual)
                            }
                        }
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
    val badgeTipo = when (movimiento.estado) {
        Movimiento.ESTADO_PENDIENTE -> BexBadgeType.WARNING
        Movimiento.ESTADO_RECHAZADO -> BexBadgeType.ERROR
        else -> BexBadgeType.SUCCESS
    }
    val cantidadMostrar = SolicitudesBodegaViewModel.obtenerCantidadBase(movimiento)
    val etiquetaCantidad = if (SolicitudesBodegaViewModel.esTipoConteo(movimiento.tipo)) {
        "Stock solicitado: $cantidadMostrar uds (dif: ${movimiento.cantidad})"
    } else {
        "Cantidad solicitada: $cantidadMostrar uds"
    }

    BexCard(
        borderColor = if (esPendiente) {
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
    ) {
        Column(
            modifier = Modifier.padding(BexSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = movimiento.tipo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                BexStatusBadge(
                    texto = movimiento.estado,
                    tipo = badgeTipo
                )
            }

            Text(
                text = "SKU: ${movimiento.codigoBarras} · ${formatearFechaSolicitud(movimiento.fechaMillis)}",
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
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (esPendiente) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    Button(
                        onClick = onConfirmar,
                        enabled = habilitado,
                        shape = BexShapes.small,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Acreditar")
                    }
                    OutlinedButton(
                        onClick = onModificar,
                        enabled = habilitado,
                        shape = BexShapes.small,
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
                    shape = BexShapes.small,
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
