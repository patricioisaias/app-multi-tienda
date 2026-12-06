package com.example.multitienda.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.multitienda.data.remote.CurrencyExchangeProvider
import com.example.multitienda.modelo.Producto
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexOnSuccessContainer
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.ui.theme.BexSuccessContainer

enum class BexBadgeType {
    SUCCESS,
    WARNING,
    ERROR,
    INFO,
    NEUTRAL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BexTopBar(
    titulo: String,
    subtitulo: String? = null,
    onVolver: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitulo.isNullOrBlank()) {
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            if (onVolver != null) {
                IconButton(onClick = onVolver) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver"
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

@Composable
fun BexSectionHeader(
    titulo: String,
    subtitulo: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (!subtitulo.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun BexCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = BexShapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(BexDimensions.cardBorderWidth, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = content
    )
}

@Composable
fun BexStatusBadge(
    texto: String,
    tipo: BexBadgeType,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (tipo) {
        BexBadgeType.SUCCESS -> BexSuccessContainer to BexOnSuccessContainer
        BexBadgeType.WARNING -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        BexBadgeType.ERROR -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        BexBadgeType.INFO -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        BexBadgeType.NEUTRAL -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        shape = BexShapes.pill,
        color = bg
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun BexInfoRow(
    etiqueta: String,
    valor: String,
    valorColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valorColor,
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun BexEmptyState(
    icono: ImageVector,
    titulo: String,
    descripcion: String,
    modifier: Modifier = Modifier,
    accionTexto: String? = null,
    onAccion: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = BexSpacing.xxl, vertical = BexSpacing.section),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(BexShapes.large)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(BexSpacing.lg))
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(BexSpacing.xs))
        Text(
            text = descripcion,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (!accionTexto.isNullOrBlank() && onAccion != null) {
            Spacer(modifier = Modifier.height(BexSpacing.lg))
            OutlinedButton(
                onClick = onAccion,
                shape = BexShapes.medium
            ) {
                Text(accionTexto)
            }
        }
    }
}

@Composable
fun BexActionCard(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destacado: Boolean = false,
    badgeTexto: String? = null,
    badgeTipo: BexBadgeType = BexBadgeType.WARNING
) {
    val containerColor = if (destacado) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (destacado) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val iconBg = if (destacado) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    }
    val iconTint = if (destacado) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(BexShapes.medium)
            .clickable(onClick = onClick),
        shape = BexShapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(BexDimensions.cardBorderWidth, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BexSpacing.lg, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(BexShapes.small)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = titulo,
                    tint = iconTint,
                    modifier = Modifier.size(BexDimensions.iconMd)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!badgeTexto.isNullOrBlank()) {
                        BexStatusBadge(texto = badgeTexto, tipo = badgeTipo)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Ficha informativa reutilizable de un producto de inventario.
 * Muestra nombre, SKU/código, categoría, precio CLP, unidad de medida y stock actual/mínimo.
 */
@Composable
fun ProductoInfoCard(
    producto: Producto,
    modifier: Modifier = Modifier,
    tituloSeccion: String? = null,
    mostrarImagenAmpliada: Boolean = false
) {
    val bajoStock = producto.stock < producto.stockMinimo
    val unidadMedida = inferirUnidadMedida(producto.nombre)

    BexCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = if (bajoStock) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
    ) {
        Column(
            modifier = Modifier.padding(BexSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!tituloSeccion.isNullOrBlank()) {
                Text(
                    text = tituloSeccion,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (mostrarImagenAmpliada) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    ProductoImagenCuadrada(
                        imagenUrl = producto.imagenUrl,
                        nombreProducto = producto.nombre,
                        shape = BexShapes.medium,
                        tamanoIconoPlaceholder = 52.dp,
                        mostrarEtiquetaSinFoto = true,
                        habilitarAmpliacion = true,
                        tamanoCargaPx = 1024,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = BexSpacing.sm)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                if (!mostrarImagenAmpliada) {
                    ProductoImagenCuadrada(
                        imagenUrl = producto.imagenUrl,
                        nombreProducto = producto.nombre,
                        shape = BexShapes.small,
                        tamanoIconoPlaceholder = 28.dp,
                        habilitarAmpliacion = true,
                        tamanoCargaPx = 384,
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = producto.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "SKU / Código: ${producto.codigoBarras}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                BexStatusBadge(
                    texto = if (bajoStock) "Bajo stock" else "Disponible",
                    tipo = if (bajoStock) BexBadgeType.ERROR else BexBadgeType.SUCCESS
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            BexInfoRow(
                etiqueta = "Stock actual",
                valor = "${producto.stock} ($unidadMedida)",
                valorColor = if (bajoStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            BexInfoRow(
                etiqueta = "Stock mínimo",
                valor = "${producto.stockMinimo} ($unidadMedida)"
            )
            BexInfoRow(
                etiqueta = "Precio",
                valor = CurrencyExchangeProvider.formatearClp(producto.precio)
            )
            BexInfoRow(
                etiqueta = "Categoría",
                valor = producto.categoria
            )
            if (producto.marca.isNotBlank()) {
                BexInfoRow(
                    etiqueta = "Marca",
                    valor = producto.marca
                )
            }
            BexInfoRow(
                etiqueta = "Sucursal",
                valor = producto.sucursal,
                valorColor = MaterialTheme.colorScheme.primary
            )
            BexInfoRow(
                etiqueta = "Unidad de medida",
                valor = unidadMedida
            )
        }
    }
}

/**
 * Extrae una presentación/unidad legible si viene explícita en el nombre del producto
 * (ej. "1L", "500ml", "1kg", "900g"), o devuelve "Unidad" como estándar de inventario.
 */
fun inferirUnidadMedida(nombreProducto: String): String {
    val match = Regex("""(\d+(?:[.,]\d+)?\s*(?:ml|l|lt|lts|kg|g|gr|cc|un|uds))\b""", RegexOption.IGNORE_CASE)
        .find(nombreProducto)
    return match?.value?.trim()?.let { "Unidad ($it)" } ?: "Unidad"
}
