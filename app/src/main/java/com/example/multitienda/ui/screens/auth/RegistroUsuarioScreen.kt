package com.example.multitienda.ui.screens.auth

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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.util.HapticFeedbackHelper
import com.example.multitienda.viewmodel.LoginViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistroUsuarioScreen(
    onRegistroExitoso: () -> Unit,
    onVolver: () -> Unit,
    viewModel: LoginViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.registroState.collectAsState()
    val perfilSeleccionado = PerfilAcceso.desdeRol(state.rolSeleccionado)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registro de Usuario") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.PersonAdd,
                contentDescription = "Crear Cuenta",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Crear Nueva Cuenta Corporativa",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Complete sus datos y asigne el rol operativo dentro de MultiTienda BexAI",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            CustomTextField(
                value = state.nombre,
                onValueChange = viewModel::onRegistroNombreChange,
                label = "Nombre y Apellido",
                isError = state.errorNombre != null,
                errorMessage = state.errorNombre,
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = "Nombre") }
            )

            CustomTextField(
                value = state.email,
                onValueChange = viewModel::onRegistroEmailChange,
                label = "Correo corporativo (ej: usuario@bexai.cl)",
                isError = state.errorEmail != null,
                errorMessage = state.errorEmail,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = "Correo") }
            )

            CustomTextField(
                value = state.password,
                onValueChange = viewModel::onRegistroPasswordChange,
                label = "Contraseña (mínimo 4 caracteres)",
                isError = state.errorPassword != null,
                errorMessage = state.errorPassword,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Contraseña") }
            )

            CustomTextField(
                value = state.confirmarPassword,
                onValueChange = viewModel::onRegistroConfirmarPasswordChange,
                label = "Confirmar Contraseña",
                isError = state.errorConfirmarPassword != null,
                errorMessage = state.errorConfirmarPassword,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Confirmar") }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Rol y Nivel de Privilegios:",
                        style = MaterialTheme.typography.labelMedium,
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
                            onClick = { viewModel.onRegistroRolChange("Operador") },
                            label = { Text("1. Operador", style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = state.rolSeleccionado == "Bodega",
                            onClick = { viewModel.onRegistroRolChange("Bodega") },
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
                            onClick = { viewModel.onRegistroRolChange("Auditor") },
                            label = { Text("3. Auditor", style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = state.rolSeleccionado == "Gerencial",
                            onClick = { viewModel.onRegistroRolChange("Gerencial") },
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

            Spacer(modifier = Modifier.height(20.dp))

            BotonAccion(
                texto = "Registrar Usuario",
                isLoading = state.isLoading,
                onClick = viewModel::registrarUsuario
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onVolver,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Volver al Inicio de Sesión")
            }
        }

        if (state.registroCompletado) {
            HapticFeedbackHelper.vibrarExito(context)
            AlertDialog(
                onDismissRequest = {
                    viewModel.consumirRegistroCompletado()
                    onRegistroExitoso()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                },
                title = { Text("¡Cuenta Registrada!") },
                text = {
                    Text(
                        "El usuario '${state.nombre}' (${state.email}) fue creado con el perfil '${perfilSeleccionado.tituloPuesto}'. Ya puede iniciar sesión."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.consumirRegistroCompletado()
                            onRegistroExitoso()
                        }
                    ) {
                        Text("Ir a Iniciar Sesión")
                    }
                }
            )
        }
    }
}
