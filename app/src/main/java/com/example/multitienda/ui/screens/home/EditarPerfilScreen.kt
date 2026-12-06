package com.example.multitienda.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexSectionHeader
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.ui.theme.MultiTiendaTheme
import com.example.multitienda.util.BexFeedbackBus
import com.example.multitienda.viewmodel.EditarPerfilViewModel

/**
 * Edición del perfil personal.
 * Por seguridad, el campo de rol está ausente: ningún usuario (ni siquiera un Administrador)
 * puede modificar su propio rol desde Mi Perfil.
 */
@Composable
fun EditarPerfilScreen(
    nombreActual: String,
    rolActual: String,
    onPerfilActualizado: (nuevoNombre: String, nuevoPuesto: String) -> Unit,
    onVolver: () -> Unit,
    viewModel: EditarPerfilViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(nombreActual, rolActual) {
        viewModel.inicializar(nombreActual, rolActual)
    }

    LaunchedEffect(state.guardadoExitoso) {
        if (state.guardadoExitoso) {
            BexFeedbackBus.mostrarExito("Perfil actualizado correctamente.")
            viewModel.consumirGuardadoExitoso()
            onVolver()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Editar Mi Perfil",
                subtitulo = "Actualiza tu nombre o contraseña",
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
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    BexSectionHeader(titulo = "Información personal")
                    CustomTextField(
                        value = state.nombre,
                        onValueChange = viewModel::onNombreChange,
                        label = "Nombre y apellido",
                        isError = state.errorNombre != null,
                        errorMessage = state.errorNombre,
                        imeAction = ImeAction.Next,
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = "Nombre") }
                    )
                }
            }

            BexCard {
                Column(
                    modifier = Modifier.padding(BexSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.xs)
                ) {
                    BexSectionHeader(
                        titulo = "Cambiar contraseña (opcional)",
                        subtitulo = "Deja estos campos vacíos para mantener tu clave actual."
                    )
                    Spacer(modifier = Modifier.height(BexSpacing.xs))
                    CustomTextField(
                        value = state.nuevaPassword,
                        onValueChange = viewModel::onNuevaPasswordChange,
                        label = "Nueva contraseña (mín. 4 caracteres)",
                        isError = state.errorPassword != null,
                        errorMessage = state.errorPassword,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        ),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Nueva contraseña") }
                    )
                    CustomTextField(
                        value = state.confirmarPassword,
                        onValueChange = viewModel::onConfirmarPasswordChange,
                        label = "Confirmar nueva contraseña",
                        isError = state.errorConfirmarPassword != null,
                        errorMessage = state.errorConfirmarPassword,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        onImeAction = {
                            viewModel.guardarCambios(onPerfilActualizado = onPerfilActualizado)
                        },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Confirmar contraseña") }
                    )
                }
            }

            BotonAccion(
                texto = "Guardar Cambios",
                isLoading = state.isLoading,
                leadingIcon = { Icon(Icons.Default.Save, contentDescription = null) },
                onClick = {
                    viewModel.guardarCambios(onPerfilActualizado = onPerfilActualizado)
                }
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

            Spacer(modifier = Modifier.height(BexSpacing.xl))
        }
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
