package com.example.multitienda.ui.screens.scanner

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.multitienda.data.local.AppDatabase
import com.example.multitienda.data.repository.InventarioSucursalRepository
import com.example.multitienda.data.repository.ProductoExternoRepository
import com.example.multitienda.data.repository.ProductoRepository
import com.example.multitienda.data.repository.ResultadoProductoExterno
import com.example.multitienda.modelo.Branch
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.Producto
import com.example.multitienda.ui.components.BexBadgeType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexInfoRow
import com.example.multitienda.ui.components.BexStatusBadge
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.components.ProductoInfoCard
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.util.HapticFeedbackHelper
import kotlinx.coroutines.launch

@Composable
fun ResultadoScannerScreen(
    codigo: String,
    rol: String = "Operador",
    tiendaActiva: String = Branch.NOMBRE_PUDAHUEL,
    onAjustarStock: (String) -> Unit,
    onModificarStockDirecto: (Int, String) -> Unit = { _, _ -> },
    onEscanearOtro: () -> Unit,
    onVolverMenu: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val externoRepo = remember { ProductoExternoRepository() }
    val perfil = PerfilAcceso.desdeRol(rol)
    val sucursalActivaId = remember(tiendaActiva) { Branch.resolverIdDesdeNombre(tiendaActiva) }

    var productoEncontrado by remember { mutableStateOf<Producto?>(null) }
    var busquedaFinalizada by remember { mutableStateOf(false) }
    var resultadoExterno by remember { mutableStateOf<ResultadoProductoExterno>(ResultadoProductoExterno.Inactivo) }

    fun consultarApiExterna() {
        resultadoExterno = ResultadoProductoExterno.Cargando
        scope.launch {
            resultadoExterno = externoRepo.consultarPorCodigo(codigo)
        }
    }

    // Buscar primero en inventario de la sucursal activa; si no está registrado, consultar Open Food Facts
    LaunchedEffect(codigo, sucursalActivaId) {
        val db = AppDatabase.getDatabase(context)
        val invRepo = InventarioSucursalRepository(db.branchDAO(), db.branchInventoryDAO(), db.productoDAO())
        val prodRepo = ProductoRepository(db.productoDAO())
        val detalleSucursal = invRepo.obtenerDetallePorCodigo(codigo, sucursalActivaId)
        val prod = detalleSucursal?.aProductoDeSucursal()
            ?: prodRepo.obtenerPorCodigo(codigo)?.copy(
                stock = 0,
                sucursal = Branch.resolverNombreDesdeId(sucursalActivaId)
            )
        productoEncontrado = prod
        busquedaFinalizada = true
        if (prod == null || prod.stock < prod.stockMinimo) {
            HapticFeedbackHelper.vibrarAlerta(context)
        } else {
            HapticFeedbackHelper.vibrarExito(context)
        }
        if (prod == null) {
            resultadoExterno = ResultadoProductoExterno.Cargando
            resultadoExterno = externoRepo.consultarPorCodigo(codigo)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Resultado de Escaneo",
                onVolver = onVolverMenu
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = BexSpacing.lg, vertical = BexSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(BexSpacing.md)
        ) {
            // Tarjeta con el código capturado
            BexCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(BexSpacing.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCode,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Código capturado",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                        )
                        Text(
                            text = codigo,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (busquedaFinalizada) {
                val prod = productoEncontrado
                if (prod != null) {
                    ProductoInfoCard(
                        producto = prod,
                        tituloSeccion = "Producto registrado en inventario"
                    )

                    // Opción para enriquecer / contrastar ficha con la API externa Open Food Facts
                    if (resultadoExterno is ResultadoProductoExterno.Inactivo) {
                        OutlinedButton(
                            onClick = { consultarApiExterna() },
                            shape = BexShapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Consultar referencia en Open Food Facts")
                        }
                    }
                } else {
                    BexCard(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                    ) {
                        Row(
                            modifier = Modifier.padding(BexSpacing.lg),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Código no registrado en catálogo local",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Un Administrador debe dar de alta este SKU antes de registrar movimientos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                // Tarjeta de respuesta real de la API externa Open Food Facts
                when (val ext = resultadoExterno) {
                    ResultadoProductoExterno.Inactivo,
                    is ResultadoProductoExterno.DuplicadoLocal -> Unit

                    ResultadoProductoExterno.Cargando -> {
                        BexCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(BexSpacing.lg),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                                Column {
                                    Text(
                                        text = "Consultando catálogo global...",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Open Food Facts API (world.openfoodfacts.org)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    is ResultadoProductoExterno.Encontrado -> {
                        val info = ext.info
                        BexCard(
                            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                        ) {
                            Column(
                                modifier = Modifier.padding(BexSpacing.lg),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CloudDownload,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Referencia externa",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    BexStatusBadge(
                                        texto = "Open Food Facts",
                                        tipo = BexBadgeType.SUCCESS
                                    )
                                }

                                Text(
                                    text = info.nombre,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                BexInfoRow("Marca", info.marca)
                                BexInfoRow("Categoría", info.categoria)
                                BexInfoRow("Unidad / Contenido", info.unidadMedida)
                                BexInfoRow("Código EAN", info.codigoBarras)
                            }
                        }
                    }

                    is ResultadoProductoExterno.NoEncontrado -> {
                        BexCard {
                            Row(
                                modifier = Modifier.padding(BexSpacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Sin coincidencia en Open Food Facts para el código ${ext.codigo}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is ResultadoProductoExterno.Error -> {
                        BexCard(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                        ) {
                            Column(
                                modifier = Modifier.padding(BexSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = ext.mensaje,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                OutlinedButton(
                                    onClick = { consultarApiExterna() },
                                    shape = BexShapes.small
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reintentar consulta")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(BexSpacing.sm))

            val prod = productoEncontrado
            if (prod != null) {
                when {
                    perfil.puedeModificarStockDirecto() -> {
                        BotonAccion(
                            texto = "Modificar Stock",
                            leadingIcon = { Icon(Icons.Default.Inventory2, contentDescription = null) },
                            onClick = { onModificarStockDirecto(prod.id, sucursalActivaId) }
                        )
                    }
                    perfil.puedeSolicitarMovimientos() -> {
                        BotonAccion(
                            texto = "Solicitar Movimiento de Stock",
                            leadingIcon = { Icon(Icons.Default.EditCalendar, contentDescription = null) },
                            onClick = { onAjustarStock(codigo) }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onEscanearOtro,
                shape = BexShapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BexDimensions.buttonHeight)
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Escanear Otro Código")
            }

            OutlinedButton(
                onClick = onVolverMenu,
                shape = BexShapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BexDimensions.buttonHeight)
            ) {
                Text("Volver al Menú")
            }

            Spacer(modifier = Modifier.height(BexSpacing.md))
        }
    }
}
