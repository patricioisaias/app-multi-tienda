package com.example.multitienda.data.repository

import com.example.multitienda.data.remote.OpenFoodFactsApiService
import com.example.multitienda.data.remote.OpenFoodFactsProductDto
import com.example.multitienda.data.remote.RetrofitClient
import com.google.gson.JsonParseException
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Modelo limpio de dominio para la ficha externa obtenida desde Open Food Facts.
 * Separado de la persistencia local de inventario.
 */
data class ProductoExternoInfo(
    val codigoBarras: String,
    val nombre: String,
    val marca: String,
    val categoria: String = "",
    val unidadMedida: String = "Unidad",
    val imagenUrl: String? = null
)

/**
 * Estados explícitos para la consulta HTTP a la API externa.
 */
sealed interface ResultadoProductoExterno {
    data object Inactivo : ResultadoProductoExterno
    data object Cargando : ResultadoProductoExterno
    data class Encontrado(val info: ProductoExternoInfo) : ResultadoProductoExterno
    data class NoEncontrado(val codigo: String) : ResultadoProductoExterno
    data class DuplicadoLocal(val codigo: String, val nombreExistente: String) : ResultadoProductoExterno
    data class Error(val mensaje: String) : ResultadoProductoExterno
}

/**
 * Servicio/repositorio específico para consultar productos reales por código de barras
 * en la API REST pública Open Food Facts (https://world.openfoodfacts.org).
 *
 * - Maneja explícitamente errores HTTP (404, 429 rate-limit, 5xx), JSON y conectividad.
 * - Extrae nombre, marca, código de barras y fotografía frontal (`image_front_url` / `selected_images`).
 * - No sobrescribe ni persiste registros en el inventario interno.
 */
class ProductoExternoRepository(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val apiProvider: () -> OpenFoodFactsApiService = { RetrofitClient.openFoodFactsApi }
) {
    suspend fun consultarPorCodigo(codigoBarras: String): ResultadoProductoExterno {
        val codigo = codigoBarras.trim()
        if (codigo.length < 4) {
            return ResultadoProductoExterno.Error("Ingrese un código de barras válido para consultar.")
        }

        return try {
            val response = withContext(ioDispatcher) {
                apiProvider().consultarProductoPorCodigo(codigo)
            }

            when (response.code()) {
                404 -> return ResultadoProductoExterno.NoEncontrado(codigo)
                429 -> return ResultadoProductoExterno.Error(
                    "Límite temporal de consultas alcanzado en Open Food Facts. Continúa con el registro manual o reintenta en unos segundos."
                )
            }

            if (!response.isSuccessful) {
                return ResultadoProductoExterno.Error(
                    "El servicio externo respondió con código HTTP ${response.code()}."
                )
            }

            val body = response.body()
            val dto = body?.product
            if (body == null || body.status != 1 || dto == null) {
                return ResultadoProductoExterno.NoEncontrado(codigo)
            }

            val nombreBase = listOf(dto.productNameEs, dto.productName)
                .firstOrNull { !it.isNullOrBlank() }
                ?.trim()
                .orEmpty()

            if (nombreBase.isBlank()) {
                return ResultadoProductoExterno.NoEncontrado(codigo)
            }

            val marca = dto.brands
                ?.split(",")
                ?.firstOrNull { it.isNotBlank() }
                ?.trim()
                .orEmpty()

            val categoriaReferencia = dto.categories
                ?.split(",")
                ?.map { it.trim().removePrefix("en:").removePrefix("es:") }
                ?.firstOrNull { it.isNotBlank() }
                ?.replaceFirstChar { it.uppercase() }
                ?: "General"

            val unidad = dto.quantity?.trim()?.takeIf { it.isNotBlank() } ?: "Unidad"

            val nombreCompleto = if (unidad != "Unidad" && !nombreBase.contains(unidad, ignoreCase = true)) {
                "$nombreBase $unidad"
            } else {
                nombreBase
            }

            val imagenFrontal = extraerImagenFrontal(dto)

            ResultadoProductoExterno.Encontrado(
                ProductoExternoInfo(
                    codigoBarras = dto.code?.takeIf { it.isNotBlank() } ?: codigo,
                    nombre = nombreCompleto,
                    marca = marca,
                    categoria = categoriaReferencia,
                    unidadMedida = unidad,
                    imagenUrl = imagenFrontal
                )
            )
        } catch (_: IOException) {
            ResultadoProductoExterno.Error(
                "Sin conexión a Internet o tiempo de espera agotado al consultar Open Food Facts."
            )
        } catch (_: JsonParseException) {
            ResultadoProductoExterno.Error(
                "La respuesta de Open Food Facts no tiene un formato JSON válido."
            )
        } catch (_: Exception) {
            ResultadoProductoExterno.Error(
                "No se pudo interpretar la respuesta del catálogo externo."
            )
        }
    }

    internal fun extraerImagenFrontal(dto: OpenFoodFactsProductDto): String? {
        val directa = dto.imageFrontUrl?.trim()?.takeIf { it.startsWith("http", ignoreCase = true) }
        if (directa != null) return directa

        val front = dto.selectedImages?.front
        val seleccionadaDisplay = front?.display?.let { mapa ->
            mapa["es"] ?: mapa["en"] ?: mapa.values.firstOrNull { it.startsWith("http", ignoreCase = true) }
        }?.trim()?.takeIf { it.startsWith("http", ignoreCase = true) }
        if (seleccionadaDisplay != null) return seleccionadaDisplay

        val seleccionadaSmall = front?.small?.let { mapa ->
            mapa["es"] ?: mapa["en"] ?: mapa.values.firstOrNull { it.startsWith("http", ignoreCase = true) }
        }?.trim()?.takeIf { it.startsWith("http", ignoreCase = true) }
        if (seleccionadaSmall != null) return seleccionadaSmall

        return dto.imageFrontSmallUrl?.trim()?.takeIf { it.startsWith("http", ignoreCase = true) }
    }
}
