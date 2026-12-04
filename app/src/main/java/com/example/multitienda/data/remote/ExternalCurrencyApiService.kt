package com.example.multitienda.data.remote

import com.google.gson.annotations.SerializedName
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import retrofit2.http.GET

/**
 * DTOs y servicio Retrofit para el consumo de la API Externa Pública oficial
 * https://mindicador.cl/api/dolar (Indicador IE 3.1.3 - Fase 4 Angelo).
 */
data class MindicadorSerieDto(
    val fecha: String = "",
    val valor: Double = 0.0
)

data class MindicadorDolarResponse(
    val codigo: String = "",
    val nombre: String = "",
    @SerializedName("unidad_medida")
    val unidadMedida: String = "",
    val serie: List<MindicadorSerieDto> = emptyList()
)

interface ExternalCurrencyApiService {
    @GET("api/dolar")
    suspend fun obtenerDolarObservado(): MindicadorDolarResponse
}

data class IndicadorDolarUiState(
    val valorDolar: Double = CurrencyExchangeProvider.VALOR_REFERENCIAL_FALLBACK,
    val fecha: String = "",
    val cargando: Boolean = false,
    val esDatoEnVivo: Boolean = false,
    val mensajeEstado: String = "Consultando mindicador.cl..."
)

/**
 * Proveedor compartido de tipo de cambio CLP -> USD usando RetrofitClient.retrofitApiExterna.
 * Implementa caché en memoria y respaldo referencial seguro si no hay conexión a Internet.
 */
object CurrencyExchangeProvider {

    const val VALOR_REFERENCIAL_FALLBACK = 950.0

    private val apiService: ExternalCurrencyApiService by lazy {
        RetrofitClient.retrofitApiExterna.create(ExternalCurrencyApiService::class.java)
    }

    private val _estado = MutableStateFlow(IndicadorDolarUiState())
    val estado: StateFlow<IndicadorDolarUiState> = _estado.asStateFlow()

    suspend fun cargarDolar(
        forzar: Boolean = false,
        servicio: ExternalCurrencyApiService = apiService
    ) {
        val actual = _estado.value
        if (!forzar && actual.esDatoEnVivo && actual.valorDolar > 0.0) {
            return
        }

        _estado.update { it.copy(cargando = true, mensajeEstado = "Consultando mindicador.cl...") }

        try {
            val respuesta = withContext(Dispatchers.IO) {
                servicio.obtenerDolarObservado()
            }
            val registro = respuesta.serie.firstOrNull { it.valor > 0.0 }
            if (registro != null) {
                val fechaLimpia = formatearFechaIndicador(registro.fecha)
                _estado.value = IndicadorDolarUiState(
                    valorDolar = registro.valor,
                    fecha = fechaLimpia,
                    cargando = false,
                    esDatoEnVivo = true,
                    mensajeEstado = "En vivo · mindicador.cl ($fechaLimpia)"
                )
            } else {
                _estado.update {
                    it.copy(
                        cargando = false,
                        esDatoEnVivo = false,
                        mensajeEstado = "Sin datos recientes · Valor referencial"
                    )
                }
            }
        } catch (_: Exception) {
            _estado.update {
                it.copy(
                    cargando = false,
                    esDatoEnVivo = false,
                    mensajeEstado = "Sin conexión · Valor referencial CLP/USD"
                )
            }
        }
    }

    fun convertirClpAUsd(montoClp: Double, valorDolar: Double): Double {
        if (montoClp <= 0.0 || valorDolar <= 0.0) return 0.0
        return montoClp / valorDolar
    }

    fun formatearClp(monto: Double): String {
        val entero = kotlin.math.round(monto).toLong()
        return "$${String.format(Locale.US, "%,d", entero).replace(',', '.')} CLP"
    }

    fun formatearUsd(montoUsd: Double): String {
        return "US$ ${String.format(Locale.US, "%,.2f", montoUsd)}"
    }

    fun formatearFechaIndicador(fechaIso: String): String {
        val limpia = fechaIso.trim()
        return if (limpia.length >= 10) limpia.substring(0, 10) else limpia.ifEmpty { "Hoy" }
    }
}
