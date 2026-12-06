package com.example.multitienda.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.multitienda.data.repository.TiendaRepository
import com.example.multitienda.ui.components.BexBadgeType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexStatusBadge
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing

@Composable
fun SeleccionTiendaScreen(
    onTiendaSeleccionada: (String) -> Unit,
    onVolver: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val tiendas by TiendaRepository.tiendas.collectAsState()

    LaunchedEffect(Unit) {
        TiendaRepository.cargarTiendas(context)
        TiendaRepository.sincronizarDesdeServidor(context)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Seleccionar Sucursal",
                subtitulo = "Elige la tienda o bodega donde operarás",
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = BexSpacing.lg),
            contentPadding = PaddingValues(vertical = BexSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
        ) {
            items(tiendas, key = { it.id }) { tienda ->
                BexCard(
                    modifier = Modifier
                        .clip(BexShapes.medium)
                        .then(
                            if (tienda.habilitada) {
                                Modifier.clickable { onTiendaSeleccionada(tienda.nombre) }
                            } else Modifier
                        ),
                    containerColor = if (tienda.habilitada) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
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
                                contentDescription = "Tienda",
                                tint = if (tienda.habilitada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = tienda.nombre,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (tienda.habilitada) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = tienda.direccion,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                BexStatusBadge(
                                    texto = if (tienda.habilitada) "Operativa" else "Suspendida",
                                    tipo = if (tienda.habilitada) BexBadgeType.SUCCESS else BexBadgeType.ERROR
                                )
                            }
                        }
                        Icon(
                            imageVector = if (tienda.habilitada) Icons.Default.ChevronRight else Icons.Default.Block,
                            contentDescription = if (tienda.habilitada) "Seleccionar" else "Suspendida",
                            tint = if (tienda.habilitada) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
