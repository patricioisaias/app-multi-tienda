package com.example.multitienda.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.ui.theme.MultiTiendaTheme
import com.example.multitienda.util.HapticFeedbackHelper
import com.example.multitienda.viewmodel.EditarPerfilViewModel

/**
 * Pantalla de Modificación de Perfil del usuario activo (Fase 2 - Angelo).
 * Permite editar Nombre, Puesto/Rol y Contraseña opcional con validaciones y feedback háptico.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditarPerfilScreen(
    nombreActual: String,
    rolActual: String,
    onPerfilActualizado: (nuevoNombre: String, nuevoPuesto: String) -> Unit,
    onVolver: () -> Unit,
    viewModel: EditarPerfilViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()

    LaunchedEffect(nombreActual, rolActual) {
        viewModel.inicializar(nombreActual, rolActual)
    }

    LaunchedEffect(state.guardadoExitoso) {
        if (state.guardadoExitoso) {
            HapticFeedbackHelper.vibrarDoblePulso(context)
        }
    }

    val perfilSeleccionado = PerfilAcceso.desdeRol(state.rolSeleccionado)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Editar Mi Perfil") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.ManageAccounts,
                contentDescription = "Editar Perfil",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Actualizar Datos de Cuenta",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Los cambios se reflejarán de inmediato en tu sesión activa",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 1. Nombre del usuario
            CustomTextField(
                value = state.nombre,
                onValueChange = viewModel::onNombreChange,
                label = "Nombre y Apellido",
                isError = state.errorNombre != null,
                errorMessage = state.errorNombre,
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = "Nombre") }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Selector polimórfico de Puesto / Rol
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Puesto / Rol Operativo:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.rolSeleccionado == "Operador",
                            onClick = { viewModel.onRolChange("Operador") },
                            label = { Text("1. Operador", style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = state.rolSeleccionado == "Bodega",
                            onClick = { viewModel.onRolChange("Bodega") },
                            label = { Text("2. Bodega", style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.rolSeleccionado == "Auditor",
                            onClick = { viewModel.onRolChange("Auditor") },
                            label = { Text("3. Auditor", style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = state.rolSeleccionado == "Gerencial",
                            onClick = { viewModel.onRolChange("Gerencial") },
                            label = { Text("4. Gerencial", style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${perfilSeleccionado.tituloPuesto} (Nivel ${perfilSeleccionado.nivelAcceso}): ${perfilSeleccionado.obtenerDescripcionResponsabilidad()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Cambio opcional de contraseña
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Cambiar Contraseña (Opcional)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Deje estos campos vacíos si desea conservar su clave actual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    CustomTextField(
                        value = state.nuevaPassword,
                        onValueChange = viewModel::onNuevaPasswordChange,
                        label = "Nueva Contraseña (mín. 4 caracteres)",
                        isError = state.errorPassword != null,
                        errorMessage = state.errorPassword,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Nueva contraseña") }
                    )
                    CustomTextField(
                        value = state.confirmarPassword,
                        onValueChange = viewModel::onConfirmarPasswordChange,
                        label = "Confirmar Nueva Contraseña",
                        isError = state.errorConfirmarPassword != null,
                        errorMessage = state.errorConfirmarPassword,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Confirmar contraseña") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            BotonAccion(
                texto = "Guardar Cambios",
                isLoading = state.isLoading,
                leadingIcon = { Icon(Icons.Default.Save, contentDescription = null) },
                onClick = {
                    viewModel.guardarCambios(onPerfilActualizado = onPerfilActualizado)
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onVolver,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancelar")
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (state.guardadoExitoso) {
        AlertDialog(
            onDismissRequest = {
                viewModel.consumirGuardadoExitoso()
                onVolver()
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = { Text("Perfil Actualizado") },
            text = { Text(state.mensajeResumen) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.consumirGuardadoExitoso()
                        onVolver()
                    }
                ) {
                    Text("Aceptar")
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EditarPerfilScreenPreview() {
    MultiTiendaTheme {
        EditarPerfilScreen(
            nombreActual = "Angelo Ponce",
            rolActual = "Gerencial",
            onPerfilActualizado = { _, _ -> },
            onVolver = {}
        )
    }
}
