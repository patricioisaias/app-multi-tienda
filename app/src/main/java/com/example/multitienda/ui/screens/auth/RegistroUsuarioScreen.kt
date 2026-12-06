package com.example.multitienda.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexSectionHeader
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.util.BexFeedbackBus
import com.example.multitienda.util.HapticFeedbackHelper
import com.example.multitienda.viewmodel.LoginViewModel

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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Nuevo Usuario",
                subtitulo = "Alta de cuenta y asignación de perfil",
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .padding(horizontal = BexSpacing.lg, vertical = BexSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(BexSpacing.md)
        ) {
            BexCard {
                Column(
                    modifier = Modifier.padding(BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.xs)
                ) {
                    BexSectionHeader(titulo = "Datos de la cuenta")
                    Spacer(modifier = Modifier.height(BexSpacing.xs))

                    CustomTextField(
                        value = state.nombre,
                        onValueChange = viewModel::onRegistroNombreChange,
                        label = "Nombre y apellido",
                        isError = state.errorNombre != null,
                        errorMessage = state.errorNombre,
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = "Nombre") }
                    )

                    CustomTextField(
                        value = state.email,
                        onValueChange = viewModel::onRegistroEmailChange,
                        label = "Correo",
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
                        label = "Confirmar contraseña",
                        isError = state.errorConfirmarPassword != null,
                        errorMessage = state.errorConfirmarPassword,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Confirmar") }
                    )
                }
            }

            BexCard {
                Column(
                    modifier = Modifier.padding(BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    BexSectionHeader(
                        titulo = "Perfil asignado",
                        subtitulo = perfilSeleccionado.tituloPuesto
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                    ) {
                        FilterChip(
                            selected = state.rolSeleccionado == "Operador",
                            onClick = { viewModel.onRegistroRolChange("Operador") },
                            label = { Text("Operador", style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = state.rolSeleccionado == "Bodega",
                            onClick = { viewModel.onRegistroRolChange("Bodega") },
                            label = { Text("Bodega", style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                    ) {
                        FilterChip(
                            selected = state.rolSeleccionado == "Admin",
                            onClick = { viewModel.onRegistroRolChange("Admin") },
                            label = { Text("Admin", style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = state.rolSeleccionado == "Gerencial",
                            onClick = { viewModel.onRegistroRolChange("Gerencial") },
                            label = { Text("Gerencial", style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            BotonAccion(
                texto = "Registrar Usuario",
                isLoading = state.isLoading,
                onClick = viewModel::registrarUsuario
            )

            OutlinedButton(
                onClick = onVolver,
                shape = BexShapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BexDimensions.buttonHeight)
            ) {
                Text("Cancelar")
            }

            Spacer(modifier = Modifier.height(BexSpacing.sm))
        }

        if (state.registroCompletado) {
            androidx.compose.runtime.LaunchedEffect(Unit) {
                HapticFeedbackHelper.vibrarExito(context)
                BexFeedbackBus.mostrarExito("Usuario '${state.nombre}' creado correctamente.")
            }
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
                        modifier = Modifier.size(44.dp)
                    )
                },
                title = { Text("Cuenta registrada") },
                text = {
                    Text(
                        "El usuario '${state.nombre}' (${state.email}) fue creado con el perfil '${perfilSeleccionado.tituloPuesto}'."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.consumirRegistroCompletado()
                            onRegistroExitoso()
                        }
                    ) {
                        Text("Aceptar")
                    }
                }
            )
        }
    }
}
