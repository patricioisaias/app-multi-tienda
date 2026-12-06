package com.example.multitienda.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.ui.components.BexBadgeType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexInfoRow
import com.example.multitienda.ui.components.BexStatusBadge
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing

@Composable
fun PerfilUsuarioScreen(
    usuario: String = "Usuario",
    rol: String = "Operador",
    tienda: String = "Bodega Pudahuel (Central)",
    onEditarPerfil: () -> Unit = {},
    onCambiarTienda: () -> Unit,
    onCerrarSesion: () -> Unit,
    onVolver: () -> Unit
) {
    val perfil = PerfilAcceso.desdeRol(rol)
    val esRedGlobal = perfil.operaEnRedGlobal()
    val iniciales = usuario.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .let { partes ->
            when {
                partes.isEmpty() -> "U"
                partes.size == 1 -> partes.first().take(2).uppercase()
                else -> "${partes.first().first()}${partes.last().first()}".uppercase()
            }
        }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Mi Perfil",
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = BexSpacing.xl, vertical = BexSpacing.lg)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = iniciales,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            Spacer(modifier = Modifier.height(BexSpacing.md))

            Text(
                text = usuario,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(BexSpacing.xs))

            BexStatusBadge(
                texto = perfil.tituloPuesto,
                tipo = BexBadgeType.INFO
            )

            Spacer(modifier = Modifier.height(BexSpacing.xxl))

            BexCard {
                Column(
                    modifier = Modifier.padding(BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.md)
                ) {
                    BexInfoRow(
                        etiqueta = "Nombre",
                        valor = usuario
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BexInfoRow(
                        etiqueta = "Cargo",
                        valor = perfil.tituloPuesto
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BexInfoRow(
                        etiqueta = if (esRedGlobal) "Alcance" else "Sucursal asignada",
                        valor = if (esRedGlobal) "Red Comercial Multi-Tienda" else tienda
                    )
                }
            }

            Spacer(modifier = Modifier.height(BexSpacing.xxl))

            BotonAccion(
                texto = "Editar Mi Perfil",
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                onClick = onEditarPerfil
            )

            if (perfil.puedeAdministrarTiendas() || perfil.puedeSeleccionarTienda()) {
                Spacer(modifier = Modifier.height(BexSpacing.md))
                OutlinedButton(
                    onClick = onCambiarTienda,
                    shape = BexShapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(BexDimensions.buttonHeight)
                ) {
                    Icon(Icons.Default.Store, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        if (perfil.puedeAdministrarTiendas()) {
                            "Administrar Tiendas"
                        } else {
                            "Cambiar de Sucursal"
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(BexSpacing.xl))

            BotonAccion(
                texto = "Cerrar Sesión",
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
                onClick = onCerrarSesion
            )
        }
    }
}
