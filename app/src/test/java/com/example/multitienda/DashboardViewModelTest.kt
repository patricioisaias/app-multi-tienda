package com.example.multitienda

import com.example.multitienda.data.remote.CurrencyExchangeProvider
import com.example.multitienda.data.remote.ExternalCurrencyApiService
import com.example.multitienda.data.remote.MindicadorDolarResponse
import com.example.multitienda.data.remote.MindicadorSerieDto
import com.example.multitienda.modelo.Producto
import com.example.multitienda.viewmodel.DashboardViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias del Módulo Gerencial y API Externa (Fase 5 - Angelo, IE 3.2.1).
 * Valida:
 * - Cálculos de KPIs de DashboardViewModel (SKUs, unidades, quiebres, porcentaje, valorización CLP).
 * - Consumo de ExternalCurrencyApiService (mindicador.cl) con éxito y respaldo offline ante errores.
 * - Conversión CLP -> USD y formateo de montos/fechas.
 */
class DashboardViewModelTest {

    @Test
    fun calcularMetricas_conProductosMixtos_calculaSkusUnidadesQuiebresYValorizacionClp() {
        val productos = listOf(
            Producto(id = 1, codigoBarras = "7801", nombre = "Leche 1L", precio = 1000.0, stock = 20, stockMinimo = 10),
            Producto(id = 2, codigoBarras = "7802", nombre = "Arroz 1kg", precio = 1500.0, stock = 5, stockMinimo = 10),
            Producto(id = 3, codigoBarras = "7803", nombre = "Aceite", precio = 2500.0, stock = 2, stockMinimo = 5),
            Producto(id = 4, codigoBarras = "7804", nombre = "Agua 500ml", precio = 800.0, stock = 0, stockMinimo = 15)
        )

        val metricas = DashboardViewModel.calcularMetricas(productos)

        assertEquals(4, metricas.totalSkus)
        assertEquals(27, metricas.totalUnidades)
        assertEquals(3, metricas.totalQuiebres)
        assertEquals(75.0f, metricas.porcentajeQuiebre, 0.01f)
        // 20*1000 + 5*1500 + 2*2500 + 0*800 = 20000 + 7500 + 5000 = 32500
        assertEquals(32500.0, metricas.valorizacionTotalClp, 0.01)
    }

    @Test
    fun calcularMetricas_listaVacia_retornaCerosSinDivisionPorCero() {
        val metricas = DashboardViewModel.calcularMetricas(emptyList())

        assertEquals(0, metricas.totalSkus)
        assertEquals(0, metricas.totalUnidades)
        assertEquals(0, metricas.totalQuiebres)
        assertEquals(0.0f, metricas.porcentajeQuiebre, 0.01f)
        assertEquals(0.0, metricas.valorizacionTotalClp, 0.01)
    }

    @Test
    fun calcularMetricas_todosBajoStockMinimo_retornaCienPorCientoQuiebre() {
        val productos = listOf(
            Producto(id = 1, codigoBarras = "7801", nombre = "Item A", precio = 500.0, stock = 1, stockMinimo = 5),
            Producto(id = 2, codigoBarras = "7802", nombre = "Item B", precio = 700.0, stock = 0, stockMinimo = 10)
        )

        val metricas = DashboardViewModel.calcularMetricas(productos)

        assertEquals(2, metricas.totalQuiebres)
        assertEquals(100.0f, metricas.porcentajeQuiebre, 0.01f)
        assertEquals(500.0, metricas.valorizacionTotalClp, 0.01)
    }

    @Test
    fun calcularMetricas_stockExactoIgualAlMinimo_cuentaComoQuiebre() {
        val productos = listOf(
            Producto(id = 1, codigoBarras = "7801", nombre = "Café", precio = 4000.0, stock = 6, stockMinimo = 6)
        )

        val metricas = DashboardViewModel.calcularMetricas(productos)

        assertEquals(1, metricas.totalQuiebres)
        assertEquals(100.0f, metricas.porcentajeQuiebre, 0.01f)
        assertEquals(24000.0, metricas.valorizacionTotalClp, 0.01)
    }

    @Test
    fun currencyExchangeProvider_conApiExitosa_actualizaValorDolarEnVivo() = runBlocking {
        val fakeApi = object : ExternalCurrencyApiService {
            override suspend fun obtenerDolarObservado(): MindicadorDolarResponse {
                return MindicadorDolarResponse(
                    codigo = "dolar",
                    nombre = "Dólar observado",
                    unidadMedida = "Pesos",
                    serie = listOf(
                        MindicadorSerieDto(fecha = "2026-12-03T03:00:00.000Z", valor = 1024.61)
                    )
                )
            }
        }

        CurrencyExchangeProvider.cargarDolar(forzar = true, servicio = fakeApi)
        val estado = CurrencyExchangeProvider.estado.value

        assertTrue(estado.esDatoEnVivo)
        assertFalse(estado.cargando)
        assertEquals(1024.61, estado.valorDolar, 0.001)
        assertEquals("2026-12-03", estado.fecha)
        assertTrue(estado.mensajeEstado.contains("mindicador.cl"))
    }

    @Test
    fun currencyExchangeProvider_cuandoFallaRed_mantieneFallbackSinLanzarExcepcion() = runBlocking {
        val failingApi = object : ExternalCurrencyApiService {
            override suspend fun obtenerDolarObservado(): MindicadorDolarResponse {
                throw RuntimeException("Sin conexión a Internet")
            }
        }

        CurrencyExchangeProvider.cargarDolar(forzar = true, servicio = failingApi)
        val estado = CurrencyExchangeProvider.estado.value

        assertFalse(estado.esDatoEnVivo)
        assertFalse(estado.cargando)
        assertTrue(estado.valorDolar > 0.0)
        assertTrue(estado.mensajeEstado.contains("referencial", ignoreCase = true))
    }

    @Test
    fun currencyExchangeProvider_convertirClpAUsdYFormatos_calculaExactamente() {
        val usd = CurrencyExchangeProvider.convertirClpAUsd(montoClp = 100000.0, valorDolar = 1000.0)
        assertEquals(100.0, usd, 0.001)

        assertEquals(0.0, CurrencyExchangeProvider.convertirClpAUsd(montoClp = 0.0, valorDolar = 1000.0), 0.001)
        assertEquals(0.0, CurrencyExchangeProvider.convertirClpAUsd(montoClp = 5000.0, valorDolar = 0.0), 0.001)
        assertEquals(0.0, CurrencyExchangeProvider.convertirClpAUsd(montoClp = -500.0, valorDolar = 950.0), 0.001)

        assertEquals("$125.000 CLP", CurrencyExchangeProvider.formatearClp(125000.0))
        assertEquals("US$ 100.00", CurrencyExchangeProvider.formatearUsd(100.0))
        assertEquals("2026-12-03", CurrencyExchangeProvider.formatearFechaIndicador("2026-12-03T03:00:00.000Z"))
        assertEquals("Hoy", CurrencyExchangeProvider.formatearFechaIndicador(""))
    }
}
