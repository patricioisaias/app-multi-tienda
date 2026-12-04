package com.example.multitienda.viewmodel

import android.app.Application
import com.example.multitienda.data.repository.MovimientoRepository
import com.example.multitienda.modelo.Movimiento
import com.example.multitienda.util.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas unitarias del historial de movimientos (IE 3.2.1 — Fase 5).
 * Cubre el filtro reactivo por código de barras y por tipo de movimiento.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistorialViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val application: Application = mockk(relaxed = true)
    private val movimientosFlow = MutableStateFlow<List<Movimiento>>(emptyList())
    private lateinit var movimientoRepository: MovimientoRepository
    private lateinit var viewModel: HistorialViewModel

    @Before
    fun setUp() {
        movimientoRepository = mockk(relaxed = true)
        every { movimientoRepository.movimientos } returns movimientosFlow

        viewModel = HistorialViewModel(application, movimientoRepository)
        movimientosFlow.value = listOf(
            movimiento(id = 1, codigoBarras = "7800000000010", tipo = "Entrada"),
            movimiento(id = 2, codigoBarras = "7800000000020", tipo = "Salida"),
            movimiento(id = 3, codigoBarras = "7800000000010", tipo = "Ajuste / Conteo")
        )
    }

    @Test
    fun `sin filtro muestra todos los movimientos`() =
        runTest(mainDispatcherRule.dispatcher) {
            backgroundScope.launch { viewModel.movimientos.collect { } }

            assertEquals(3, viewModel.movimientos.value.size)
            assertEquals("", viewModel.filtro.value)
        }

    @Test
    fun `filtro por codigo de barras muestra solo coincidencias`() =
        runTest(mainDispatcherRule.dispatcher) {
            backgroundScope.launch { viewModel.movimientos.collect { } }

            viewModel.onFiltroChange("7800000000010")

            val resultado = viewModel.movimientos.value
            assertEquals(2, resultado.size)
            assertEquals(listOf(1, 3), resultado.map { it.id })
            assertEquals("7800000000010", viewModel.filtro.value)
        }

    @Test
    fun `filtro por tipo de movimiento muestra solo coincidencias`() =
        runTest(mainDispatcherRule.dispatcher) {
            backgroundScope.launch { viewModel.movimientos.collect { } }

            viewModel.onFiltroChange("salida")

            val resultado = viewModel.movimientos.value
            assertEquals(1, resultado.size)
            assertEquals(2, resultado.first().id)
        }

    @Test
    fun `filtro vacio vuelve a mostrar todos los movimientos`() =
        runTest(mainDispatcherRule.dispatcher) {
            backgroundScope.launch { viewModel.movimientos.collect { } }

            viewModel.onFiltroChange("Entrada")
            assertEquals(1, viewModel.movimientos.value.size)

            viewModel.onFiltroChange("   ")
            assertEquals(3, viewModel.movimientos.value.size)
        }

    private fun movimiento(id: Int, codigoBarras: String, tipo: String) = Movimiento(
        id = id,
        codigoBarras = codigoBarras,
        tipo = tipo,
        cantidad = 1,
        motivo = "Test",
        tienda = "Santiago"
    )
}
