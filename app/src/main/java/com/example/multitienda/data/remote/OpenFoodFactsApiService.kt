package com.example.multitienda.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * DTOs y cliente Retrofit para la API pública y gratuita Open Food Facts v2.
 *
 * Endpoint: GET https://world.openfoodfacts.org/api/v2/product/{barcode}.json
 * No requiere API Key ni autenticación. Permite recuperar nombre, marca, código
 * de barras y fotografía frontal (`image_front_url` / `selected_images`).
 */
data class OpenFoodFactsSelectedImageVariantDto(
    val display: Map<String, String>? = null,
    val small: Map<String, String>? = null
)

data class OpenFoodFactsSelectedImagesDto(
    val front: OpenFoodFactsSelectedImageVariantDto? = null
)

data class OpenFoodFactsProductDto(
    val code: String? = null,
    @SerializedName("product_name")
    val productName: String? = null,
    @SerializedName("product_name_es")
    val productNameEs: String? = null,
    val brands: String? = null,
    val categories: String? = null,
    val quantity: String? = null,
    @SerializedName("image_front_url")
    val imageFrontUrl: String? = null,
    @SerializedName("image_front_small_url")
    val imageFrontSmallUrl: String? = null,
    @SerializedName("selected_images")
    val selectedImages: OpenFoodFactsSelectedImagesDto? = null
)

data class OpenFoodFactsResponseDto(
    val code: String? = null,
    val status: Int = 0,
    @SerializedName("status_verbose")
    val statusVerbose: String? = null,
    val product: OpenFoodFactsProductDto? = null
)

interface OpenFoodFactsApiService {
    @Headers("User-Agent: BexAI-MultiTienda-Android/1.0 (contacto@bexai.cl; DSY1105-DuocUC)")
    @GET("api/v2/product/{barcode}.json")
    suspend fun consultarProductoPorCodigo(
        @Path("barcode") codigoBarras: String,
        @Query("fields") fields: String =
            "code,product_name,product_name_es,brands,categories,quantity,image_front_url,image_front_small_url,selected_images"
    ): Response<OpenFoodFactsResponseDto>
}
