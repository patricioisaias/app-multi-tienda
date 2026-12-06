package com.example.multitienda.ui.screens.scanner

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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.multitienda.ui.components.BexCard
import com.example.multitienda.ui.components.BexSectionHeader
import com.example.multitienda.ui.components.BexTopBar
import com.example.multitienda.ui.components.BotonAccion
import com.example.multitienda.ui.components.CustomTextField
import com.example.multitienda.ui.theme.BexDimensions
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.util.HapticFeedbackHelper

@Composable
fun EntradaManualCodigoScreen(
    onCodigoIngresado: (String) -> Unit,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    var codigo by remember { mutableStateOf("") }
    var errorCodigo by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BexTopBar(
                titulo = "Entrada Manual de Código",
                subtitulo = "Ingresa el código de barras manualmente",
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
                    BexSectionHeader(
                        titulo = "Código de barras",
                        subtitulo = "Útil si la etiqueta está dañada o no hay cámara disponible."
                    )
                    CustomTextField(
                        value = codigo,
                        onValueChange = {
                            codigo = it
                            errorCodigo = null
                        },
                        label = "Código de barras / SKU",
                        isError = errorCodigo != null,
                        errorMessage = errorCodigo,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        leadingIcon = { Icon(Icons.Default.QrCode, contentDescription = null) }
                    )
                }
            }

            BotonAccion(
                texto = "Buscar Código",
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null) },
                onClick = {
                    val codLimpio = codigo.trim()
                    if (codLimpio.isBlank()) {
                        errorCodigo = "El código no puede estar vacío"
                    } else if (codLimpio.length < 3) {
                        errorCodigo = "El código debe tener al menos 3 caracteres"
                    } else {
                        HapticFeedbackHelper.vibrarExito(context)
                        onCodigoIngresado(codLimpio)
                    }
                }
            )

            OutlinedButton(
                onClick = onVolver,
                shape = BexShapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BexDimensions.buttonHeight)
            ) {
                Text("Volver")
            }

            Spacer(modifier = Modifier.height(BexSpacing.sm))
        }
    }
}
