package com.example.multitienda

import com.example.multitienda.data.remote.CurrencyExchangeProvider
import com.example.multitienda.data.repository.MovimientoRepository
import com.example.multitienda.data.repository.ProductoRepository
import com.example.multitienda.modelo.Producto
import com.example.multitienda.util.MainDispatcherRule
import com.example.multitienda.viewmodel.DashboardViewModel
import com.example.multitienda.viewmodel.ReposicionViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas unitarias de Dashboard Gerencial, API Externa mindicador.cl y Reposición (Tests 8 al 10 de 10).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardYReposicionTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun test08_dashboard_calculaTotalSkusUnidadesYQuiebresCorrectamente() {
        // 1. Arrange: 2 productos (1 normal, 1 en quiebre)
        val listaPrueba = listOf(
            Producto(id = 1, codigoBarras = "111", nombre = "Leche", precio = 1000.0, stock = 20, stockMinimo = 10),
            Producto(id = 2, codigoBarras = "222", nombre = "Aceite", precio = 2000.0, stock = 3, stockMinimo = 5)
        )

        // 2. Act: Calcular KPIs ejecutivos desde el catálogo
        val metricas = DashboardViewModel.calcularMetricas(listaPrueba)

        // 3. Assert: 2 SKUs, 23 unidades, 1 quiebre (50%) y $26.000 CLP valorizados
        assertEquals(2, metricas.totalSkus)
        assertEquals(23, metricas.totalUnidades)
        assertEquals(1, metricas.totalQuiebres)
        assertEquals(50.0f, metricas.porcentajeQuiebre, 0.1f)
        assertEquals(26000.0, metricas.valorizacionTotalClp, 0.01)
    }

    @Test
    fun test09_apiExterna_convierteClpAUsdUsandoDolarObservado() {
        // 1. Arrange
        val montoClp = 95000.0
        val dolarObservado = 950.0

        // 2. Act
        val resultadoUsd = CurrencyExchangeProvider.convertirClpAUsd(montoClp, dolarObservado)

        // 3. Assert
        assertEquals(100.0, resultadoUsd, 0.01)
    }

    @Test
    fun test10_reposicion_valida_sumaStockYRegistraMovimientoDeAuditoria() = runTest {
        // 1. Arrange
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        val productoCritico = Producto(
            id = 5, codigoBarras = "780444", nombre = "Agua 500ml", precio = 790.0, stock = 2, stockMinimo = 10
        )
        coEvery { movRepo.registrar(any()) } returns 1L

        // 2. Act: Validar cantidad y ejecutar reposición de 15 unidades
        val errorCantidad = ReposicionViewModel.validarCantidad("15")
        val nuevoStock = ReposicionViewModel.ejecutarReposicion(
            producto = productoCritico,
            cantidad = 15,
            motivo = "Reposición urgente por quiebre",
            tienda = "Bodega Pudahuel (Central)",
            productoRepo = prodRepo,
            movimientoRepo = movRepo
        )

        // 3. Assert: Sin errores de validación, stock sube de 2 a 17 y queda registro en movimientos
        assertNull(errorCantidad)
        assertEquals(17, nuevoStock)
        coVerify(exactly = 1) { prodRepo.actualizarStock(5, 17) }
        coVerify(exactly = 1) {
            movRepo.registrar(match { it.tipo == ReposicionViewModel.TIPO_MOVIMIENTO_REPOSICION && it.cantidad == 15 })
        }
    }
}
