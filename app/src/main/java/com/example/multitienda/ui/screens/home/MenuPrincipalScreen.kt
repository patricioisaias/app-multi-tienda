package com.example.multitienda.ui.screens.home

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.PerfilAdmin
import com.example.multitienda.modelo.PerfilBodega
import com.example.multitienda.modelo.PerfilGerencial
import com.example.multitienda.modelo.PerfilOperador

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
    onNavigateToAdminTiendas: () -> Unit = {},
    onNavigateToExportar: () -> Unit = {},
    onNavigateToPerfil: () -> Unit = {},
    onCambiarTienda: () -> Unit = {}
) {
    // Polimorfismo POO (IE 1.3.1): Resolución dinámica de privilegios según la subclase de PerfilAcceso
    val perfil: PerfilAcceso = PerfilAcceso.desdeRol(rol)
    val esRedGlobal = perfil.operaEnRedGlobal()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Cabecera de Usuario
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Bienvenido, $usuario",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${perfil.tituloPuesto} (Nivel ${perfil.nivelAcceso})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Tarjeta de Sucursal Activa / Visión de Red
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Store,
                        contentDescription = "Sucursal",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (esRedGlobal) "Visión de Red:" else "Sucursal Activa:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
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

        Spacer(modifier = Modifier.height(16.dp))

        // Acceso directo a Mi Perfil
        OpcionMenuCard(
            titulo = "Mi Perfil",
            descripcion = "Consulta tus privilegios de acceso o cierra tu sesión",
            icono = Icons.Default.Person,
            colorContenedor = MaterialTheme.colorScheme.surfaceVariant,
            colorTexto = MaterialTheme.colorScheme.onSurfaceVariant,
            onClick = onNavigateToPerfil,
            iconSize = 24.dp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Título dinámico provisto por polimorfismo
        Text(
            text = perfil.obtenerTituloSeccionMenu(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(10.dp))

        // ====================================================
        // FUNCIONALIDADES SEGÚN LOS 4 ROLES DIFERENCIADOS
        // ====================================================
        when (perfil) {
            is PerfilOperador -> {
                OpcionMenuCard(
                    titulo = "Escanear Producto",
                    descripcion = "Usa la cámara para escanear códigos de barra y solicitar ajustes",
                    icono = Icons.Default.QrCodeScanner,
                    colorContenedor = MaterialTheme.colorScheme.secondaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onNavigateToScanner
                )

                Spacer(modifier = Modifier.height(10.dp))

                OpcionMenuCard(
                    titulo = "Consultar Stock Disponible",
                    descripcion = "Revisa las existencias actuales en el catálogo",
                    icono = Icons.Default.Inventory2,
                    colorContenedor = MaterialTheme.colorScheme.secondaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onNavigateToCatalogo
                )

                Spacer(modifier = Modifier.height(10.dp))

                OpcionMenuCard(
                    titulo = "Solicitar Movimiento",
                    descripcion = "Envía solicitudes de entrada, salida o ajuste al Encargado de Bodega",
                    icono = Icons.Default.EditCalendar,
                    onClick = onNavigateToAjuste
                )

                Spacer(modifier = Modifier.height(10.dp))

                OpcionMenuCard(
                    titulo = "Conteo Físico",
                    descripcion = "Envía un conteo de pasillo para validación del Encargado de Bodega",
                    icono = Icons.AutoMirrored.Filled.Rule,
                    onClick = onNavigateToConteo
                )

                Spacer(modifier = Modifier.height(10.dp))

                OpcionMenuCard(
                    titulo = "Solicitar Reposición",
                    descripcion = "Revisa productos con stock crítico y envía solicitud a Bodega",
                    icono = Icons.Default.Warning,
                    onClick = onNavigateToAlertas
                )
            }

            is PerfilBodega -> {
                val descripcionSolicitudes = if (solicitudesPendientes > 0) {
                    "$solicitudesPendientes solicitud(es) pendiente(s) por confirmar, modificar o rechazar"
                } else {
                    "Revisa el historial de solicitudes de movimiento y reposición"
                }

                OpcionMenuCard(
                    titulo = "Solicitudes de Movimientos y Reposición",
                    descripcion = descripcionSolicitudes,
                    icono = Icons.Default.FactCheck,
                    colorContenedor = MaterialTheme.colorScheme.secondaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onNavigateToSolicitudesBodega
                )

                Spacer(modifier = Modifier.height(10.dp))

                OpcionMenuCard(
                    titulo = "Consultar Stock Disponible",
                    descripcion = "Revisa el catálogo completo de productos y existencias",
                    icono = Icons.Default.Inventory2,
                    onClick = onNavigateToCatalogo
                )

                Spacer(modifier = Modifier.height(10.dp))

                OpcionMenuCard(
                    titulo = "Control de Diferencias",
                    descripcion = "Compara el inventario físico con el sistema para detectar descuadres",
                    icono = Icons.AutoMirrored.Filled.Rule,
                    onClick = onNavigateToDiferencias
                )
            }

            is PerfilAdmin -> {
                OpcionMenuCard(
                    titulo = "Gestionar Usuarios",
                    descripcion = "Agrega nuevos usuarios y modifica roles o datos de cuentas existentes",
                    icono = Icons.Default.ManageAccounts,
                    colorContenedor = MaterialTheme.colorScheme.secondaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onNavigateToAdminUsuarios
                )

                Spacer(modifier = Modifier.height(10.dp))

                OpcionMenuCard(
                    titulo = "Ingresar Producto con Escáner",
                    descripcion = "Da de alta productos nuevos escaneando su código de barras",
                    icono = Icons.Default.Add,
                    colorContenedor = MaterialTheme.colorScheme.secondaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onNavigateToCrearProducto
                )

                Spacer(modifier = Modifier.height(10.dp))

                OpcionMenuCard(
                    titulo = "Verificar Catálogo",
                    descripcion = "Inspecciona, edita o elimina productos registrados en el catálogo",
                    icono = Icons.Default.Inventory2,
                    onClick = onNavigateToCatalogo
                )

                Spacer(modifier = Modifier.height(10.dp))

                OpcionMenuCard(
                    titulo = "Administrar Tiendas",
                    descripcion = "Habilita o suspende las sucursales y bodegas de la red",
                    icono = Icons.Default.Store,
                    onClick = onNavigateToAdminTiendas
                )
            }

            is PerfilGerencial -> {
                OpcionMenuCard(
                    titulo = "Tablero Analítico (Dashboard)",
                    descripcion = "Visualiza métricas clave, volumen de stock y valorización en CLP",
                    icono = Icons.Default.Assessment,
                    colorContenedor = MaterialTheme.colorScheme.secondaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onNavigateToDashboard
                )

                Spacer(modifier = Modifier.height(10.dp))

                OpcionMenuCard(
                    titulo = "Exportar Reportes",
                    descripcion = "Genera y descarga informes consolidados en Excel o CSV",
                    icono = Icons.Default.FileDownload,
                    onClick = onNavigateToExportar
                )
            }
        }
    }
}

@Composable
private fun OpcionMenuCard(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    colorContenedor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceVariant,
    colorTexto: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit,
    iconSize: Dp = 36.dp
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.elevatedCardColors(containerColor = colorContenedor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icono,
                contentDescription = titulo,
                tint = colorTexto,
                modifier = Modifier.size(iconSize)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colorTexto
                )
                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorTexto.copy(alpha = 0.8f)
                )
            }
        }
    }
}
