package com.example.multitienda.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.multitienda.ui.theme.BexShapes
import com.example.multitienda.ui.theme.BexSpacing
import com.example.multitienda.util.BexFeedbackBus
import com.example.multitienda.util.ProductoImageManager
import kotlinx.coroutines.launch

/**
 * Contenedor de fotografía de producto estrictamente cuadrado (1:1).
 *
 * - Muestra miniatura o vista ampliada manteniendo coherencia visual Material 3.
 * - Si no existe fotografía o falla la carga, muestra una imagen genérica minimalista.
 * - Con [habilitarAmpliacion] = true, tocar una fotografía válida abre un visor 1:1 ampliado.
 */
@Composable
fun ProductoImagenCuadrada(
    imagenUrl: String?,
    nombreProducto: String,
    modifier: Modifier = Modifier,
    shape: Shape = BexShapes.small,
    tamanoIconoPlaceholder: Dp = 26.dp,
    mostrarEtiquetaSinFoto: Boolean = false,
    habilitarAmpliacion: Boolean = false,
    tamanoCargaPx: Int = 512
) {
    val context = LocalContext.current
    var bitmap by remember(imagenUrl) { mutableStateOf<Bitmap?>(null) }
    var cargando by remember(imagenUrl) { mutableStateOf(!imagenUrl.isNullOrBlank()) }
    var mostrarVisor by remember { mutableStateOf(false) }

    LaunchedEffect(imagenUrl, tamanoCargaPx) {
        if (imagenUrl.isNullOrBlank()) {
            bitmap = null
            cargando = false
        } else {
            cargando = true
            bitmap = ProductoImageManager.cargarBitmap(
                context = context,
                referencia = imagenUrl,
                tamanoObjetivoPx = tamanoCargaPx
            )
            cargando = false
        }
    }

    val puedeAmpliar = habilitarAmpliacion && bitmap != null && bitmap?.isRecycled == false

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .then(
                if (puedeAmpliar) {
                    Modifier.clickable { mostrarVisor = true }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        when {
            bmp != null && !bmp.isRecycled -> {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Fotografía de $nombreProducto",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (habilitarAmpliacion) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ZoomIn,
                            contentDescription = "Ampliar fotografía",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            cargando -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            else -> {
                // Imagen genérica minimalista cuando el producto no tiene fotografía
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = "Sin fotografía de $nombreProducto",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(tamanoIconoPlaceholder)
                    )
                    if (mostrarEtiquetaSinFoto) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Sin fotografía",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    if (mostrarVisor && bitmap != null && bitmap?.isRecycled == false) {
        Dialog(onDismissRequest = { mostrarVisor = false }) {
            Surface(
                shape = BexShapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(BexSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = nombreProducto.ifBlank { "Fotografía del producto" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { mostrarVisor = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar")
                        }
                    }
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = "Fotografía ampliada de $nombreProducto",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(BexShapes.medium)
                    )
                }
            }
        }
    }
}

/**
 * Selector y gestor de fotografía 1:1 para formularios y detalle de producto.
 * Permite tomar foto con cámara, elegir desde galería, reemplazar y eliminar.
 */
@Composable
fun SelectorFotografiaProducto(
    imagenUrl: String?,
    nombreProducto: String,
    onImagenSeleccionada: (String?) -> Unit,
    modifier: Modifier = Modifier,
    tituloSeccion: String = "Fotografía del producto"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var procesando by remember { mutableStateOf(false) }
    var uriCapturaPendiente by remember { mutableStateOf<Uri?>(null) }
    var mostrarMenuReemplazar by remember { mutableStateOf(false) }
    var confirmarEliminar by remember { mutableStateOf(false) }

    fun procesarUri(uri: Uri) {
        scope.launch {
            procesando = true
            val rutaAnterior = imagenUrl
            val rutaNueva = ProductoImageManager.guardarImagenDesdeUri(context, uri)
            procesando = false
            if (rutaNueva != null) {
                if (rutaAnterior != null && rutaAnterior != rutaNueva) {
                    ProductoImageManager.eliminarArchivoLocalSiAplica(context, rutaAnterior)
                }
                onImagenSeleccionada(rutaNueva)
            } else {
                BexFeedbackBus.mostrarError("No se pudo procesar la fotografía seleccionada.")
            }
        }
    }

    val launcherGaleria = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            procesarUri(uri)
        }
    }

    val launcherCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { exito: Boolean ->
        val uri = uriCapturaPendiente
        uriCapturaPendiente = null
        if (exito && uri != null) {
            procesarUri(uri)
        }
    }

    fun abrirCamaraDirecto() {
        runCatching {
            val captura = ProductoImageManager.crearArchivoCapturaCamara(context)
            uriCapturaPendiente = captura.uri
            launcherCamara.launch(captura.uri)
        }.onFailure {
            BexFeedbackBus.mostrarError("No se pudo abrir la cámara en este dispositivo.")
        }
    }

    val launcherPermisoCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido: Boolean ->
        if (concedido) {
            abrirCamaraDirecto()
        } else {
            BexFeedbackBus.mostrarError("Se requiere permiso de cámara para tomar fotografías.")
        }
    }

    fun iniciarCamara() {
        val tienePermiso = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (tienePermiso) {
            abrirCamaraDirecto()
        } else {
            launcherPermisoCamara.launch(Manifest.permission.CAMERA)
        }
    }

    val tieneImagen = !imagenUrl.isNullOrBlank()

    BexCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(BexSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(BexSpacing.md)
        ) {
            BexSectionHeader(
                titulo = tituloSeccion,
                subtitulo = "Formato cuadrado 1:1 · Cámara o galería"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BexSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(108.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ProductoImagenCuadrada(
                        imagenUrl = imagenUrl,
                        nombreProducto = nombreProducto.ifBlank { "Producto" },
                        shape = BexShapes.medium,
                        tamanoIconoPlaceholder = 34.dp,
                        mostrarEtiquetaSinFoto = true,
                        habilitarAmpliacion = tieneImagen,
                        tamanoCargaPx = 512,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (procesando) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(BexShapes.medium)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(BexSpacing.sm)
                ) {
                    if (!tieneImagen) {
                        OutlinedButton(
                            onClick = { iniciarCamara() },
                            enabled = !procesando,
                            shape = BexShapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tomar foto")
                        }
                        OutlinedButton(
                            onClick = { launcherGaleria.launch("image/*") },
                            enabled = !procesando,
                            shape = BexShapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Galería")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { mostrarMenuReemplazar = true },
                            enabled = !procesando,
                            shape = BexShapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reemplazar")
                        }
                        OutlinedButton(
                            onClick = { confirmarEliminar = true },
                            enabled = !procesando,
                            shape = BexShapes.small,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Eliminar foto")
                        }
                    }
                }
            }
        }
    }

    if (mostrarMenuReemplazar) {
        AlertDialog(
            onDismissRequest = { mostrarMenuReemplazar = false },
            title = { Text("Reemplazar fotografía") },
            text = {
                Text("Elige cómo deseas cargar la nueva fotografía cuadrada (1:1) del producto.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarMenuReemplazar = false
                        iniciarCamara()
                    }
                ) {
                    Text("Tomar foto")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        mostrarMenuReemplazar = false
                        launcherGaleria.launch("image/*")
                    }
                ) {
                    Text("Elegir de galería")
                }
            }
        )
    }

    if (confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text("Eliminar fotografía") },
            text = { Text("El producto volverá a mostrar la imagen genérica hasta que cargues una nueva foto.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarEliminar = false
                        ProductoImageManager.eliminarArchivoLocalSiAplica(context, imagenUrl)
                        onImagenSeleccionada(null)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarEliminar = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
