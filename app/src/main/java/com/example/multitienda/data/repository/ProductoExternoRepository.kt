package com.example.multitienda.data.repository

import com.example.multitienda.data.remote.OpenFoodFactsApiService
import com.example.multitienda.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Modelo limpio de dominio para la ficha externa obtenida desde Open Food Facts.
 */
data class ProductoExternoInfo(
    val codigoBarras: String,
    val nombre: String,
    val marca: String,
    val categoria: String,
    val unidadMedida: String
)

/**
 * Estados explícitos para la consulta HTTP a la API externa.
 */
sealed interface ResultadoProductoExterno {
    data object Inactivo : ResultadoProductoExterno
    data object Cargando : ResultadoProductoExterno
    data class Encontrado(val info: ProductoExternoInfo) : ResultadoProductoExterno
    data class NoEncontrado(val codigo: String) : ResultadoProductoExterno
    data class Error(val mensaje: String) : ResultadoProductoExterno
}

/**
 * Capa de datos desacoplada para consultar productos reales por código de barras
 * en la API REST pública Open Food Facts (https://world.openfoodfacts.org).
 */
class ProductoExternoRepository(
    private val apiProvider: () -> OpenFoodFactsApiService = { RetrofitClient.openFoodFactsApi }
) {
    suspend fun consultarPorCodigo(codigoBarras: String): ResultadoProductoExterno {
        val codigo = codigoBarras.trim()
        if (codigo.length < 4) {
            return ResultadoProductoExterno.Error("Ingrese un código de barras válido para consultar.")
        }

        return try {
            val response = withContext(Dispatchers.IO) {
                apiProvider().consultarProductoPorCodigo(codigo)
            }

            if (response.code() == 404) {
                return ResultadoProductoExterno.NoEncontrado(codigo)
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

            val categoriaPrincipal = dto.categories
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

            ResultadoProductoExterno.Encontrado(
                ProductoExternoInfo(
                    codigoBarras = dto.code?.takeIf { it.isNotBlank() } ?: codigo,
                    nombre = nombreCompleto,
                    marca = marca.ifBlank { "Sin marca declarada" },
                    categoria = categoriaPrincipal,
                    unidadMedida = unidad
                )
            )
        } catch (_: IOException) {
            ResultadoProductoExterno.Error(
                "Sin conexión a Internet o tiempo de espera agotado al consultar Open Food Facts."
            )
        } catch (_: Exception) {
            ResultadoProductoExterno.Error(
                "No se pudo interpretar la respuesta del catálogo externo."
            )
        }
    }
}
