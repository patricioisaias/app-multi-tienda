package com.example.multitienda.ui.screens.auth

import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.util.HapticFeedbackHelper
import com.example.multitienda.viewmodel.RecuperarPasswordViewModel

@OptIn(ExperimentalMaterial3Api::class)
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
        topBar = {
            TopAppBar(
                title = { Text("Recuperar Contraseña") },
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
                imageVector = Icons.Default.Lock,
                contentDescription = "Recuperar contraseña",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Recuperar Contraseña",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Ingrese su correo corporativo registrado y defina una nueva contraseña.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            CustomTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = "Correo corporativo (ej: usuario@bexai.cl)",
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
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Confirmar contraseña") }
            )

            Spacer(modifier = Modifier.height(24.dp))

            BotonAccion(
                texto = "Actualizar Contraseña",
                isLoading = state.isLoading,
                onClick = viewModel::recuperar
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onVolver,
                modifier = Modifier.fillMaxWidth()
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
                        modifier = Modifier.size(48.dp)
                    )
                },
                title = { Text("¡Contraseña Actualizada!") },
                text = {
                    Text(
                        "Su contraseña fue actualizada correctamente en la base de datos. " +
                            "Ya puede iniciar sesión con su nueva clave."
                    )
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
