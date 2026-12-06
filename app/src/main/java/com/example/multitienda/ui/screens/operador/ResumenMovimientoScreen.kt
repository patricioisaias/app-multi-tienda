package com.example.multitienda.ui.screens.operador

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.multitienda.ui.components.BexBadgeType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexInfoRow
import com.example.multitienda.ui.components.BexStatusBadge
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ResumenMovimientoScreen(
    codigo: String,
    tipo: String,
    cantidad: Int,
    motivo: String,
    tienda: String = "Bodega Pudahuel (Central)",
    onNuevoAjuste: () -> Unit,
    onVolverMenu: () -> Unit
) {
    val fechaHora = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = BexSpacing.xl, vertical = BexSpacing.lg)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Éxito",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(BexSpacing.md))
            Text(
                text = "Solicitud enviada a Bodega",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(BexSpacing.xs))
            Text(
                text = "El Encargado de Bodega deberá confirmar o ajustar este cambio para actualizar el stock.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(BexSpacing.md))
            BexStatusBadge(
                texto = "Pendiente de confirmación",
                tipo = BexBadgeType.WARNING
            )

            Spacer(modifier = Modifier.height(BexSpacing.xl))

            BexCard {
                Column(
                    modifier = Modifier.padding(BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BexInfoRow("SKU / Código", codigo.ifBlank { "N/A" })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BexInfoRow("Tipo de movimiento", tipo)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BexInfoRow("Cantidad solicitada", "$cantidad uds")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BexInfoRow("Sucursal", tienda)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BexInfoRow("Fecha y hora", fechaHora)
                    if (motivo.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BexInfoRow("Observación", motivo)
                    }
                }
            }

            Spacer(modifier = Modifier.height(BexSpacing.xxl))

            BotonAccion(
                texto = "Solicitar Otro Movimiento",
                onClick = onNuevoAjuste
            )

            Spacer(modifier = Modifier.height(BexSpacing.sm))

            OutlinedButton(
                onClick = onVolverMenu,
                shape = BexShapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BexDimensions.buttonHeight)
            ) {
                Text("Volver al Menú Principal")
            }
        }
    }
}
