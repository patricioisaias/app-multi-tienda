package com.example.multitienda.ui.screens.gerencial

import android.content.Intent
import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.multitienda.data.local.AppDatabase
import com.example.multitienda.ui.components.BotonAccion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ResultadoExportacionCsv(
    val nombreArchivo: String,
    val rutaGuardado: String,
    val totalFilas: Int,
    val contenidoCsv: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportarReportesScreen(onVolver: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var reporteSeleccionado by remember { mutableStateOf("Consolidado Global") }
    var formatoSeleccionado by remember { mutableStateOf("CSV para Excel (;)") }
    var exportando by remember { mutableStateOf(false) }
    var resultado by remember { mutableStateOf<ResultadoExportacionCsv?>(null) }

    val tiposReporte = listOf(
        "Consolidado Global",
        "Quiebres de Stock",
        "Auditoría de Movimientos"
    )

    val formatos = listOf("CSV para Excel (;)", "CSV Estándar (,)")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Exportar Reportes") },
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Generación de Informes Gerenciales",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Exporta datos reales desde el inventario local en formato CSV compatible con Excel y Google Sheets",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Tipo de informe:",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tiposReporte.forEach { tipo ->
                    FilterChip(
                        selected = reporteSeleccionado == tipo,
                        onClick = {
                            reporteSeleccionado = tipo
                            resultado = null
                        },
                        label = { Text(tipo) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Delimitador CSV:",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                formatos.forEach { formato ->
                    FilterChip(
                        selected = formatoSeleccionado == formato,
                        onClick = {
                            formatoSeleccionado = formato
                            resultado = null
                        },
                        label = { Text(formato) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            BotonAccion(
                texto = "Generar Archivo CSV",
                isLoading = exportando,
                leadingIcon = {
                    Icon(Icons.Default.FileDownload, contentDescription = null)
                },
                onClick = {
                    exportando = true
                    resultado = null
                    scope.launch {
                        try {
                            val sep = if (formatoSeleccionado.contains(";")) ";" else ","
                            val generado = withContext(Dispatchers.IO) {
                                generarArchivoCsvReal(
                                    context = context,
                                    tipoReporte = reporteSeleccionado,
                                    separador = sep
                                )
                            }
                            resultado = generado
                            Toast.makeText(
                                context,
                                "CSV generado con ${generado.totalFilas} registro(s)",
                                Toast.LENGTH_SHORT
                            ).show()
                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                "No se pudo generar el CSV: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        } finally {
                            exportando = false
                        }
                    }
                }
            )

            resultado?.let { csv ->
                Spacer(modifier = Modifier.height(20.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Archivo CSV Generado",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${csv.nombreArchivo} • ${csv.totalFilas} fila(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Guardado en: ${csv.rutaGuardado}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Reporte BexAI: ${csv.nombreArchivo}")
                                    putExtra(Intent.EXTRA_TEXT, csv.contenidoCsv)
                                }
                                context.startActivity(
                                    Intent.createChooser(sendIntent, "Compartir reporte CSV")
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Compartir Contenido CSV")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Vista previa (primeras líneas):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val lineasPreview = csv.contenidoCsv
                        .removePrefix("\uFEFF")
                        .lines()
                        .take(8)
                        .joinToString("\n")
                    Text(
                        text = lineasPreview,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            }
        }
    }
}

private suspend fun generarArchivoCsvReal(
    context: android.content.Context,
    tipoReporte: String,
    separador: String
): ResultadoExportacionCsv {
    val db = AppDatabase.getDatabase(context)
    val fechaArchivo = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
    val fechaLegible = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    val sb = StringBuilder("\uFEFF")
    val totalFilas: Int
    val prefijo: String

    when (tipoReporte) {
        "Quiebres de Stock" -> {
            prefijo = "Quiebres_Stock"
            val criticos = db.productoDAO().productosBajoStock().first()
            totalFilas = criticos.size
            sb.appendLine(
                listOf("CodigoBarras", "Nombre", "Categoria", "StockActual", "StockMinimo", "Deficit", "PrecioCLP")
                    .joinToString(separador)
            )
            criticos.forEach { p ->
                val deficit = (p.stockMinimo - p.stock).coerceAtLeast(0)
                sb.appendLine(
                    listOf(
                        escaparCsv(p.codigoBarras, separador),
                        escaparCsv(p.nombre, separador),
                        escaparCsv(p.categoria, separador),
                        p.stock.toString(),
                        p.stockMinimo.toString(),
                        deficit.toString(),
                        p.precio.toInt().toString()
                    ).joinToString(separador)
                )
            }
        }

        "Auditoría de Movimientos" -> {
            prefijo = "Auditoria_Movimientos"
            val movimientos = db.movimientoDAO().listarMovimientos().first()
            totalFilas = movimientos.size
            sb.appendLine(
                listOf("ID", "Fecha", "CodigoBarras", "Tipo", "Cantidad", "Sucursal", "Motivo")
                    .joinToString(separador)
            )
            movimientos.forEach { m ->
                sb.appendLine(
                    listOf(
                        m.id.toString(),
                        escaparCsv(fechaLegible.format(Date(m.fechaMillis)), separador),
                        escaparCsv(m.codigoBarras, separador),
                        escaparCsv(m.tipo, separador),
                        m.cantidad.toString(),
                        escaparCsv(m.tienda, separador),
                        escaparCsv(m.motivo, separador)
                    ).joinToString(separador)
                )
            }
        }

        else -> {
            prefijo = "Consolidado_Global"
            val productos = db.productoDAO().listarProductos().first()
            totalFilas = productos.size
            sb.appendLine(
                listOf("CodigoBarras", "Nombre", "Categoria", "Stock", "StockMinimo", "PrecioCLP", "ValorizacionCLP")
                    .joinToString(separador)
            )
            productos.forEach { p ->
                val valorizacion = (p.precio * p.stock).toLong()
                sb.appendLine(
                    listOf(
                        escaparCsv(p.codigoBarras, separador),
                        escaparCsv(p.nombre, separador),
                        escaparCsv(p.categoria, separador),
                        p.stock.toString(),
                        p.stockMinimo.toString(),
                        p.precio.toInt().toString(),
                        valorizacion.toString()
                    ).joinToString(separador)
                )
            }
        }
    }

    val nombreArchivo = "${prefijo}_${fechaArchivo}.csv"
    val directorio = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.cacheDir
    val archivo = File(directorio, nombreArchivo)
    archivo.writeText(sb.toString(), Charsets.UTF_8)

    return ResultadoExportacionCsv(
        nombreArchivo = nombreArchivo,
        rutaGuardado = archivo.absolutePath,
        totalFilas = totalFilas,
        contenidoCsv = sb.toString()
    )
}

private fun escaparCsv(valor: String, separador: String): String {
    val limpio = valor.replace("\r", " ").replace("\n", " ")
    return if (limpio.contains(separador) || limpio.contains("\"")) {
        "\"${limpio.replace("\"", "\"\"")}\""
    } else {
        limpio
    }
}
