package com.example.multitienda.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.Usuario
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.viewmodel.AdminUsuariosViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminUsuariosScreen(
    onAgregarUsuario: () -> Unit,
    onVolver: () -> Unit,
    viewModel: AdminUsuariosViewModel = viewModel()
) {
    val usuarios by viewModel.usuarios.collectAsState()
    val busqueda by viewModel.busqueda.collectAsState()
    val edicion by viewModel.edicionState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.sincronizar()
    }

    LaunchedEffect(edicion.mensajeExito) {
        edicion.mensajeExito?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumirMensajeExito()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gestión de Usuarios") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Button(
                onClick = onAgregarUsuario,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Agregar Nuevo Usuario")
            }

            Spacer(modifier = Modifier.height(10.dp))

            CustomTextField(
                value = busqueda,
                onValueChange = viewModel::onBusquedaChange,
                label = "Buscar por nombre, correo o rol",
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") }
            )

            Text(
                text = "${usuarios.size} usuario(s) registrado(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp)
            )

            if (usuarios.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No se encontraron usuarios.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(usuarios, key = { it.email }) { usuario ->
                        UsuarioAdminCard(
                            usuario = usuario,
                            onEditar = { viewModel.iniciarEdicion(usuario) }
                        )
                    }
                }
            }
        }
    }

    if (edicion.visible) {
        val perfil = PerfilAcceso.desdeRol(edicion.rolSeleccionado)
        AlertDialog(
            onDismissRequest = viewModel::cerrarEdicion,
            title = { Text("Modificar Usuario") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = edicion.email,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )

                    CustomTextField(
                        value = edicion.nombre,
                        onValueChange = viewModel::onNombreChange,
                        label = "Nombre y Apellido",
                        isError = edicion.errorNombre != null,
                        errorMessage = edicion.errorNombre,
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) }
                    )

                    Text(
                        text = "Rol asignado:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = edicion.rolSeleccionado == "Operador",
                            onClick = { viewModel.onRolChange("Operador") },
                            label = { Text("Operador", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = edicion.rolSeleccionado == "Bodega",
                            onClick = { viewModel.onRolChange("Bodega") },
                            label = { Text("Bodega", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = edicion.rolSeleccionado == "Admin",
                            onClick = { viewModel.onRolChange("Admin") },
                            label = { Text("Admin", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = edicion.rolSeleccionado == "Gerencial",
                            onClick = { viewModel.onRolChange("Gerencial") },
                            label = { Text("Gerencial", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "${perfil.tituloPuesto} (Nivel ${perfil.nivelAcceso})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    CustomTextField(
                        value = edicion.nuevaPassword,
                        onValueChange = viewModel::onNuevaPasswordChange,
                        label = "Nueva contraseña (opcional)",
                        isError = edicion.errorPassword != null,
                        errorMessage = edicion.errorPassword,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::guardarEdicion,
                    enabled = !edicion.guardando
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = viewModel::cerrarEdicion) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun UsuarioAdminCard(
    usuario: Usuario,
    onEditar: () -> Unit
) {
    val perfil = PerfilAcceso.desdeRol(usuario.rol)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = usuario.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = usuario.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                AssistChip(
                    onClick = onEditar,
                    label = {
                        Text(
                            text = "${perfil.tituloPuesto} (Nivel ${perfil.nivelAcceso})",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }
            IconButton(onClick = onEditar) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Modificar usuario",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
