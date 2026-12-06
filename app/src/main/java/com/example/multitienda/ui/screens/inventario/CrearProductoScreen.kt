package com.example.multitienda.ui.screens.inventario

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.ProductoFormulario
import com.example.multitienda.ui.screens.scanner.ScannerScreen
import com.example.multitienda.viewmodel.ProductoViewModel

@Composable
fun CrearProductoScreen(
    tienda: String = "",
    usuarioActual: String = "Administrador",
    viewModel: ProductoViewModel = viewModel(),
    onGuardado: () -> Unit = {},
    onVolver: () -> Unit = {}
) {
    val form by viewModel.form.collectAsState()
    val estadoExterno by viewModel.estadoExterno.collectAsState()
    val categorias by viewModel.categoriasDisponibles.collectAsState()
    val sucursales by viewModel.sucursalesDisponibles.collectAsState()
    var mostrarEscaner by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.limpiarFormulario(tienda)
        viewModel.limpiarConsultaExterna()
    }

    LaunchedEffect(form.guardado) {
        if (form.guardado) {
            viewModel.consumirGuardado()
            onGuardado()
        }
    }

    if (mostrarEscaner) {
        ScannerScreen(
            onCodigoDetectado = { codigo ->
                viewModel.onCodigoBarrasChange(codigo)
                viewModel.consultarProductoExterno(codigo)
                mostrarEscaner = false
            },
            onNavigateToManual = { mostrarEscaner = false },
            onVolver = { mostrarEscaner = false }
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Nuevo Producto",
                subtitulo = tienda.ifBlank { "Alta en catálogo" },
                onVolver = onVolver
            )
        }
    ) { paddingValues ->
        ProductoFormulario(
            form = form,
            onCodigoBarrasChange = viewModel::onCodigoBarrasChange,
            onNombreChange = viewModel::onNombreChange,
            onCategoriaChange = viewModel::onCategoriaChange,
            onPrecioChange = viewModel::onPrecioChange,
            onStockChange = viewModel::onStockChange,
            onStockMinimoChange = viewModel::onStockMinimoChange,
            onMarcaChange = viewModel::onMarcaChange,
            onSucursalChange = viewModel::onSucursalIdChange,
            sucursalesDisponibles = sucursales,
            onImagenUrlChange = viewModel::onImagenUrlChange,
            categoriasDisponibles = categorias.map { it.nombre },
            onEscanearCodigo = { mostrarEscaner = true },
            estadoExterno = estadoExterno,
            onConsultarApiExterna = { viewModel.consultarProductoExterno() },
            onAplicarExterno = { viewModel.aplicarDatosExternosAlFormulario() },
            onGuardar = { viewModel.guardar(tienda, usuarioActual) },
            onVolver = onVolver,
            modifier = Modifier.padding(paddingValues)
        )
    }
}
