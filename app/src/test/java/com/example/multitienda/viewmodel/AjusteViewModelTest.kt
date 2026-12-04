package com.example.multitienda.viewmodel

import android.app.Application
import com.example.multitienda.data.repository.MovimientoRepository
import com.example.multitienda.data.repository.ProductoRepository
import com.example.multitienda.modelo.Producto
import com.example.multitienda.util.MainDispatcherRule
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas unitarias del ajuste de inventario (IE 3.2.1 — Fase 5).
 * Cubre validaciones de cantidad, Entrada, Salida, Ajuste/Conteo,
 * stock insuficiente y manejo de excepciones.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AjusteViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val application: Application = mockk(relaxed = true)
    private lateinit var productoRepository: ProductoRepository
    private lateinit var movimientoRepository: MovimientoRepository
    private lateinit var viewModel: AjusteViewModel

    @Before
    fun setUp() {
        productoRepository = mockk(relaxed = true)
        movimientoRepository = mockk(relaxed = true)
        coEvery { productoRepository.sembrarSiVacio() } just Runs

        viewModel = AjusteViewModel(application, productoRepository, movimientoRepository)
    }

    @Test
    fun `entrada con cantidad cero muestra error`() =
        runTest(mainDispatcherRule.dispatcher) {
            viewModel.registrar("7800000000010", "Entrada", 0, "motivo", "Santiago")

            assertNotNull(viewModel.estado.value.error)
            coVerify(exactly = 0) { productoRepository.obtenerPorCodigo(any()) }
        }

    @Test
    fun `conteo con cantidad negativa muestra error`() =
        runTest(mainDispatcherRule.dispatcher) {
            viewModel.registrar("7800000000010", "Ajuste / Conteo", -1, "motivo", "Santiago")

            assertNotNull(viewModel.estado.value.error)
            coVerify(exactly = 0) { productoRepository.actualizarStock(any(), any()) }
        }

    @Test
    fun `producto inexistente muestra error`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery {
                productoRepository.obtenerPorCodigo("0000000000000")
            } returns null

            viewModel.registrar("0000000000000", "Entrada", 5, "motivo", "Santiago")
            advanceUntilIdle()

            assertNotNull(viewModel.estado.value.error)
            coVerify(exactly = 0) { productoRepository.actualizarStock(any(), any()) }
        }

    @Test
    fun `entrada valida suma stock y registra movimiento`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery {
                productoRepository.obtenerPorCodigo("7800000000010")
            } returns producto(stock = 10)

            viewModel.registrar("7800000000010", "Entrada", 5, "Compra", "Santiago")
            advanceUntilIdle()

            coVerify { productoRepository.actualizarStock(1, 15) }
            coVerify {
                movimientoRepository.registrar(
                    match {
                        it.tipo == "Entrada" && it.cantidad == 5 && it.motivo == "Compra"
                    }
                )
            }
            assertTrue(viewModel.estado.value.confirmado)
            assertNull(viewModel.estado.value.error)
        }

    @Test
    fun `salida con stock insuficiente muestra error y no actualiza`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery {
                productoRepository.obtenerPorCodigo("7800000000010")
            } returns producto(stock = 3)

            viewModel.registrar("7800000000010", "Salida", 5, "Venta", "Santiago")
            advanceUntilIdle()

            assertNotNull(viewModel.estado.value.error)
            coVerify(exactly = 0) { productoRepository.actualizarStock(any(), any()) }
            coVerify(exactly = 0) { movimientoRepository.registrar(any()) }
        }

    @Test
    fun `salida valida resta stock y registra cantidad negativa`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery {
                productoRepository.obtenerPorCodigo("7800000000010")
            } returns producto(stock = 10)

            viewModel.registrar("7800000000010", "Salida", 4, "Venta", "Santiago")
            advanceUntilIdle()

            coVerify { productoRepository.actualizarStock(1, 6) }
            coVerify {
                movimientoRepository.registrar(
                    match { it.tipo == "Salida" && it.cantidad == -4 }
                )
            }
            assertTrue(viewModel.estado.value.confirmado)
        }

    @Test
    fun `ajuste por conteo deja el stock exacto indicado`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery {
                productoRepository.obtenerPorCodigo("7800000000010")
            } returns producto(stock = 10)

            viewModel.registrar("7800000000010", "Ajuste / Conteo", 7, "Conteo físico", "Santiago")
            advanceUntilIdle()

            coVerify { productoRepository.actualizarStock(1, 7) }
            coVerify {
                movimientoRepository.registrar(
                    match { it.tipo == "Ajuste / Conteo" && it.cantidad == -3 }
                )
            }
            assertTrue(viewModel.estado.value.confirmado)
        }

    @Test
    fun `tipo de movimiento invalido muestra error`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery {
                productoRepository.obtenerPorCodigo("7800000000010")
            } returns producto(stock = 10)

            viewModel.registrar("7800000000010", "Otro", 1, "motivo", "Santiago")
            advanceUntilIdle()

            assertNotNull(viewModel.estado.value.error)
            coVerify(exactly = 0) { productoRepository.actualizarStock(any(), any()) }
        }

    @Test
    fun `excepcion del repositorio se informa sin romper el viewmodel`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery {
                productoRepository.obtenerPorCodigo("7800000000010")
            } returns producto(stock = 10)
            coEvery {
                productoRepository.actualizarStock(1, 15)
            } throws RuntimeException("fallo de base de datos")

            viewModel.registrar("7800000000010", "Entrada", 5, "Compra", "Santiago")
            advanceUntilIdle()

            val error = viewModel.estado.value.error
            assertNotNull(error)
            assertTrue(error.orEmpty().contains("fallo de base de datos"))
            assertFalse(viewModel.estado.value.confirmado)
        }

    @Test
    fun `consumir confirmado y limpiar error reinician el estado`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery {
                productoRepository.obtenerPorCodigo("7800000000010")
            } returns producto(stock = 10)

            viewModel.registrar("7800000000010", "Entrada", 5, "Compra", "Santiago")
            advanceUntilIdle()
            assertTrue(viewModel.estado.value.confirmado)

            viewModel.consumirConfirmado()
            assertFalse(viewModel.estado.value.confirmado)

            viewModel.registrar("7800000000010", "Entrada", 0, "Compra", "Santiago")
            assertNotNull(viewModel.estado.value.error)

            viewModel.limpiarError()
            assertNull(viewModel.estado.value.error)
        }

    private fun producto(stock: Int) = Producto(
        id = 1,
        codigoBarras = "7800000000010",
        nombre = "Producto Test",
        categoria = "Abarrotes",
        precio = 1290.0,
        stock = stock,
        stockMinimo = 5
    )
}
