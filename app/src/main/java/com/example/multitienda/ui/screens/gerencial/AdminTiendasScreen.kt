package com.example.multitienda.ui.screens.gerencial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.multitienda.data.repository.TiendaRepository
import com.example.multitienda.ui.components.BexBadgeType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexStatusBadge
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.util.HapticFeedbackHelper
import kotlinx.coroutines.launch

@Composable
fun AdminTiendasScreen(onVolver: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tiendas by TiendaRepository.tiendas.collectAsState()
    var mensajeRestriccion by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        TiendaRepository.cargarTiendas(context)
        TiendaRepository.sincronizarDesdeServidor(context)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Administrar Tiendas",
                subtitulo = "Habilita o suspende sucursales operativas",
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = BexSpacing.lg)
        ) {
            mensajeRestriccion?.let { aviso ->
                BexCard(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.padding(BexSpacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = aviso,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.height(BexSpacing.sm))
            }

            LazyColumn(
                contentPadding = PaddingValues(vertical = BexSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
            ) {
                items(tiendas, key = { it.id }) { tienda ->
                    BexCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(BexSpacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Store,
                                    contentDescription = null,
                                    tint = if (tienda.habilitada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = tienda.nombre,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${tienda.tipo} · ${tienda.direccion}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    BexStatusBadge(
                                        texto = if (tienda.habilitada) "Habilitada" else "Suspendida",
                                        tipo = if (tienda.habilitada) BexBadgeType.SUCCESS else BexBadgeType.ERROR
                                    )
                                }
                            }
                            Switch(
                                checked = tienda.habilitada,
                                onCheckedChange = { nuevoEstado ->
                                    scope.launch {
                                        val cambiado = TiendaRepository.cambiarEstadoTiendaRemoto(
                                            context = context,
                                            id = tienda.id,
                                            nuevoEstado = nuevoEstado
                                        )
                                        if (!cambiado) {
                                            HapticFeedbackHelper.vibrarAlerta(context)
                                            mensajeRestriccion = "Debe mantener al menos una sucursal habilitada para operar."
                                        } else {
                                            mensajeRestriccion = null
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
