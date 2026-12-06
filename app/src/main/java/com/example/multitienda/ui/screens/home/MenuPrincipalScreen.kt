package com.example.multitienda.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.PerfilAdmin
import com.example.multitienda.modelo.PerfilBodega
import com.example.multitienda.modelo.PerfilGerencial
import com.example.multitienda.modelo.PerfilOperador
import com.example.multitienda.ui.components.BexActionCard
import com.example.multitienda.ui.components.BexBadgeType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexSectionHeader
import com.example.multitienda.ui.components.BexStatusBadge
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing

@Composable
fun MenuPrincipalScreen(
    usuario: String = "Usuario",
    rol: String = "Operador",
    tiendaActiva: String = "Bodega Pudahuel (Central)",
    solicitudesPendientes: Int = 0,
    onNavigateToScanner: () -> Unit = {},
    onNavigateToAjuste: () -> Unit = {},
    onNavigateToConteo: () -> Unit = {},
    onNavigateToCrearProducto: () -> Unit = {},
    onNavigateToCatalogo: () -> Unit = {},
    onNavigateToDiferencias: () -> Unit = {},
    onNavigateToAlertas: () -> Unit = {},
    onNavigateToDashboard: () -> Unit = {},
    onNavigateToSolicitudesBodega: () -> Unit = {},
    onNavigateToAdminUsuarios: () -> Unit = {},
    onNavigateToAdminCategorias: () -> Unit = {},
    onNavigateToAdminTiendas: () -> Unit = {},
    onNavigateToExportar: () -> Unit = {},
    onNavigateToPerfil: () -> Unit = {},
    onCambiarTienda: () -> Unit = {}
) {
    // Polimorfismo POO (IE 1.3.1): resolución dinámica del perfil sin exponer nomenclaturas técnicas en UI
    val perfil: PerfilAcceso = PerfilAcceso.desdeRol(rol)
    val esRedGlobal = perfil.operaEnRedGlobal()
    val iniciales = obtenerIniciales(usuario)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = BexSpacing.lg, vertical = BexSpacing.md)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(BexSpacing.md)
        ) {
            // Cabecera de Usuario minimalista con avatar de iniciales y acceso a Mi Perfil
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = BexSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(onClick = onNavigateToPerfil),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = iniciales,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Hola, $usuario",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        BexStatusBadge(
                            texto = perfil.tituloPuesto,
                            tipo = BexBadgeType.INFO
                        )
                    }
                }

                // Único acceso unificado a Mi Perfil en la barra superior para todos los roles
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(BexShapes.small)
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable(onClick = onNavigateToPerfil),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Mi Perfil",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Tarjeta de Sucursal Activa / Visión de Red
            BexCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = BexSpacing.lg, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(BexShapes.small)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Store,
                                contentDescription = "Sucursal",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (esRedGlobal) "Alcance operativo" else "Sucursal activa",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            )
                            Text(
                                text = if (esRedGlobal) "Red Comercial Multi-Tienda" else tiendaActiva,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    if (perfil.puedeAdministrarTiendas()) {
                        TextButton(onClick = onNavigateToAdminTiendas) {
                            Text("Tiendas")
                        }
                    } else if (perfil.puedeSeleccionarTienda()) {
                        TextButton(onClick = onCambiarTienda) {
                            Text("Cambiar")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(BexSpacing.xs))

            BexSectionHeader(
                titulo = perfil.obtenerTituloSeccionMenu(),
                subtitulo = "Selecciona una acción para continuar"
            )

            // ====================================================
            // FUNCIONALIDADES SEGÚN LOS 4 ROLES DIFERENCIADOS
            // ====================================================
            when (perfil) {
                is PerfilOperador -> {
                    BexActionCard(
                        titulo = "Escanear Producto",
                        descripcion = "Escanea códigos de barras con la cámara y consulta su ficha",
                        icono = Icons.Default.QrCodeScanner,
                        destacado = true,
                        onClick = onNavigateToScanner
                    )

                    BexActionCard(
                        titulo = "Solicitar Movimiento",
                        descripcion = "Envía solicitudes de entrada, salida o ajuste a Bodega",
                        icono = Icons.Default.EditCalendar,
                        destacado = true,
                        onClick = onNavigateToAjuste
                    )

                    BexActionCard(
                        titulo = "Consultar Stock Disponible",
                        descripcion = "Revisa existencias actuales y toca un producto para solicitar movimiento",
                        icono = Icons.Default.Inventory2,
                        onClick = onNavigateToCatalogo
                    )

                    BexActionCard(
                        titulo = "Alertas de Reposición",
                        descripcion = "Revisa productos con stock crítico y solicita reposición a Bodega",
                        icono = Icons.Default.Warning,
                        onClick = onNavigateToAlertas
                    )
                }

                is PerfilBodega -> {
                    val descripcionSolicitudes = if (solicitudesPendientes > 0) {
                        "Tienes solicitudes por acreditar, modificar o rechazar"
                    } else {
                        "Revisa el historial de solicitudes de movimiento y reposición"
                    }

                    BexActionCard(
                        titulo = "Solicitudes de Movimientos y Reposición",
                        descripcion = descripcionSolicitudes,
                        icono = Icons.AutoMirrored.Filled.FactCheck,
                        destacado = true,
                        badgeTexto = if (solicitudesPendientes > 0) "$solicitudesPendientes pend." else null,
                        badgeTipo = BexBadgeType.WARNING,
                        onClick = onNavigateToSolicitudesBodega
                    )

                    BexActionCard(
                        titulo = "Stock Disponible",
                        descripcion = "Consulta el catálogo y modifica directamente el stock de cada producto",
                        icono = Icons.Default.Inventory2,
                        destacado = true,
                        onClick = onNavigateToCatalogo
                    )

                    BexActionCard(
                        titulo = "Diferencias de Inventario",
                        descripcion = "Revisa diferencias de conteo físico y productos bajo stock mínimo",
                        icono = Icons.AutoMirrored.Filled.Rule,
                        onClick = onNavigateToDiferencias
                    )
                }

                is PerfilAdmin -> {
                    BexActionCard(
                        titulo = "Gestionar Usuarios",
                        descripcion = "Crea cuentas nuevas y actualiza roles o datos existentes",
                        icono = Icons.Default.ManageAccounts,
                        destacado = true,
                        onClick = onNavigateToAdminUsuarios
                    )

                    BexActionCard(
                        titulo = "Ingresar Producto con Escáner",
                        descripcion = "Da de alta artículos escaneando su código de barras",
                        icono = Icons.Default.Add,
                        destacado = true,
                        onClick = onNavigateToCrearProducto
                    )

                    BexActionCard(
                        titulo = "Consultar Stock Disponible",
                        descripcion = "Revisa el catálogo, modifica stock directamente o edita productos",
                        icono = Icons.Default.Inventory2,
                        onClick = onNavigateToCatalogo
                    )

                    BexActionCard(
                        titulo = "Gestionar Categorías",
                        descripcion = "Crea, edita o elimina categorías de productos de forma segura",
                        icono = Icons.Default.Category,
                        onClick = onNavigateToAdminCategorias
                    )

                    BexActionCard(
                        titulo = "Administrar Tiendas",
                        descripcion = "Habilita o suspende las sucursales y bodegas de la red",
                        icono = Icons.Default.Store,
                        onClick = onNavigateToAdminTiendas
                    )
                }

                is PerfilGerencial -> {
                    BexActionCard(
                        titulo = "Tablero Analítico (Dashboard)",
                        descripcion = "Visualiza métricas clave, volumen de stock y valorización en CLP",
                        icono = Icons.Default.Assessment,
                        destacado = true,
                        onClick = onNavigateToDashboard
                    )

                    BexActionCard(
                        titulo = "Exportar Reportes",
                        descripcion = "Genera y comparte informes consolidados en formato CSV",
                        icono = Icons.Default.FileDownload,
                        onClick = onNavigateToExportar
                    )
                }
            }

            Spacer(modifier = Modifier.height(BexSpacing.sm))
        }
    }
}

private fun obtenerIniciales(nombre: String): String {
    val partes = nombre.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        partes.isEmpty() -> "U"
        partes.size == 1 -> partes.first().take(2).uppercase()
        else -> "${partes.first().first()}${partes.last().first()}".uppercase()
    }
}
