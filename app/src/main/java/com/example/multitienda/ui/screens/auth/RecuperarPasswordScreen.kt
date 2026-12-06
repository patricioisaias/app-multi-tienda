package com.example.multitienda.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexSectionHeader
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.util.HapticFeedbackHelper
import com.example.multitienda.viewmodel.RecuperarPasswordViewModel

@Composable
fun RecuperarPasswordScreen(
    onRecuperado: () -> Unit,
    onVolver: () -> Unit,
    viewModel: RecuperarPasswordViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.actualizado) {
        if (state.actualizado) HapticFeedbackHelper.vibrarExito(context)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Recuperar Contraseña",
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
                    BexSectionHeader(
                        titulo = "Restablecer acceso",
                        subtitulo = "Ingresa tu correo registrado y define una nueva contraseña."
                    )
                    Spacer(modifier = Modifier.height(BexSpacing.xs))

                    CustomTextField(
                        value = state.email,
                        onValueChange = viewModel::onEmailChange,
                        label = "Correo",
                        isError = state.errorEmail != null,
                        errorMessage = state.errorEmail,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = "Correo") }
                    )

                    CustomTextField(
                        value = state.nuevaPassword,
                        onValueChange = viewModel::onNuevaPasswordChange,
                        label = "Nueva contraseña (mínimo 4 caracteres)",
                        isError = state.errorPassword != null,
                        errorMessage = state.errorPassword,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Nueva contraseña") }
                    )

                    CustomTextField(
                        value = state.confirmarPassword,
                        onValueChange = viewModel::onConfirmarPasswordChange,
                        label = "Confirmar nueva contraseña",
                        isError = state.errorConfirmar != null,
                        errorMessage = state.errorConfirmar,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        onImeAction = viewModel::recuperar,
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Confirmar contraseña") }
                    )
                }
            }

            BotonAccion(
                texto = "Actualizar Contraseña",
                isLoading = state.isLoading,
                onClick = viewModel::recuperar
            )

            OutlinedButton(
                onClick = onVolver,
                shape = BexShapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BexDimensions.buttonHeight)
            ) {
                Text("Volver al Inicio de Sesión")
            }
        }

        if (state.actualizado) {
            AlertDialog(
                onDismissRequest = {
                    viewModel.consumirActualizado()
                    onRecuperado()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                },
                title = { Text("Contraseña actualizada") },
                text = {
                    Text("Tu contraseña fue actualizada correctamente. Ya puedes iniciar sesión con tu nueva clave.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.consumirActualizado()
                            onRecuperado()
                        }
                    ) {
                        Text("Ir a Iniciar Sesión")
                    }
                }
            )
        }
    }
}
