package com.example.multitienda.viewmodel

import android.app.Application
import com.example.multitienda.data.repository.MovimientoRepository
import com.example.multitienda.data.repository.ProductoRepository
import com.example.multitienda.modelo.Producto
import com.example.multitienda.util.MainDispatcherRule
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas unitarias de la lógica del catálogo (IE 3.2.1 — Fase 5).
 * Cubre validaciones del formulario, creación, edición, duplicados,
 * conteo físico y filtro de búsqueda.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProductoViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val application: Application = mockk(relaxed = true)
    private lateinit var productoRepository: ProductoRepository
    private lateinit var movimientoRepository: MovimientoRepository
    private lateinit var viewModel: ProductoViewModel

    private val productosFlow = MutableStateFlow<List<Producto>>(emptyList())
    private val bajoStockFlow = MutableStateFlow<List<Producto>>(emptyList())

    @Before
    fun setUp() {
        productoRepository = mockk(relaxed = true)
        movimientoRepository = mockk(relaxed = true)

        every { productoRepository.productos } returns productosFlow
        every { productoRepository.productosBajoStock() } returns bajoStockFlow
        coEvery { productoRepository.sembrarSiVacio() } just Runs
        coEvery { productoRepository.sincronizarDesdeServidor() } just Runs

        viewModel = ProductoViewModel(application, productoRepository, movimientoRepository)
    }

    @Test
    fun `guardar con datos invalidos marca errores y no persiste`() =
        runTest(mainDispatcherRule.dispatcher) {
            viewModel.guardar()

            val form = viewModel.form.value
            assertNotNull(form.errorCodigoBarras)
            assertNotNull(form.errorNombre)
            assertNotNull(form.errorPrecio)
            assertNotNull(form.errorStock)
            assertFalse(form.guardando)

            coVerify(exactly = 0) { productoRepository.insertar(any()) }
            coVerify(exactly = 0) { productoRepository.actualizar(any()) }
        }

    @Test
    fun `guardar producto nuevo lo inserta y registra movimiento de entrada`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery { productoRepository.obtenerPorCodigo("7800000000010") } returns null
            coEvery { productoRepository.insertar(any()) } returns 1L

            llenarFormularioValido()
            viewModel.guardar(tienda = "Santiago")
            advanceUntilIdle()

            val form = viewModel.form.value
            assertTrue(form.guardado)
            assertFalse(form.guardando)

            coVerify {
                productoRepository.insertar(
                    match { it.codigoBarras == "7800000000010" && it.stock == 10 }
                )
            }
            coVerify {
                movimientoRepository.registrar(
                    match {
                        it.tipo == "Entrada" &&
                            it.cantidad == 10 &&
                            it.tienda == "Santiago"
                    }
                )
            }
        }

    @Test
    fun `guardar con codigo duplicado marca error y no inserta`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery {
                productoRepository.obtenerPorCodigo("7800000000010")
            } returns producto(id = 99)

            llenarFormularioValido()
            viewModel.guardar()
            advanceUntilIdle()

            val form = viewModel.form.value
            assertNotNull(form.errorCodigoBarras)
            assertFalse(form.guardando)

            coVerify(exactly = 0) { productoRepository.insertar(any()) }
        }

    @Test
    fun `guardar edicion actualiza producto y registra diferencia de stock`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery { productoRepository.obtenerPorId(7) } returns
                producto(id = 7, stock = 10)
            coEvery { productoRepository.obtenerPorCodigo("7800000000010") } returns
                producto(id = 7, stock = 10)

            viewModel.cargarParaEditar(7)
            advanceUntilIdle()
            assertEquals(7, viewModel.form.value.id)

            viewModel.onStockChange("15")
            viewModel.guardar()
            advanceUntilIdle()

            assertTrue(viewModel.form.value.guardado)
            coVerify {
                productoRepository.actualizar(match { it.id == 7 && it.stock == 15 })
            }
            coVerify {
                movimientoRepository.registrar(
                    match { it.tipo == "Entrada" && it.cantidad == 5 }
                )
            }
        }

    @Test
    fun `registrar conteo invalido muestra error sin tocar el repositorio`() =
        runTest(mainDispatcherRule.dispatcher) {
            viewModel.registrarConteo(1, "-3", "Santiago", "Conteo")

            assertNotNull(viewModel.conteoError.value)
            coVerify(exactly = 0) { productoRepository.actualizarStock(any(), any()) }
        }

    @Test
    fun `registrar conteo valido actualiza stock y registra movimiento`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery { productoRepository.obtenerPorId(1) } returns
                producto(id = 1, stock = 10)

            viewModel.registrarConteo(1, "7", "Santiago", "Conteo físico")
            advanceUntilIdle()

            coVerify { productoRepository.actualizarStock(1, 7) }
            coVerify {
                movimientoRepository.registrar(
                    match { it.tipo == "Conteo" && it.cantidad == -3 }
                )
            }
            assertEquals(7, viewModel.detalle.value?.stock)
            assertTrue(viewModel.conteoGuardado.value)
        }

    @Test
    fun `busqueda filtra por nombre ignorando mayusculas`() =
        runTest(mainDispatcherRule.dispatcher) {
            backgroundScope.launch { viewModel.productos.collect { } }

            productosFlow.value = listOf(
                producto(id = 1, nombre = "Leche Entera 1L"),
                producto(id = 2, nombre = "Arroz Grado 1")
            )
            assertEquals(2, viewModel.productos.value.size)

            viewModel.onBusquedaChange("leche")
            assertEquals(1, viewModel.productos.value.size)
            assertEquals("Leche Entera 1L", viewModel.productos.value.first().nombre)

            viewModel.onBusquedaChange("   ")
            assertEquals(2, viewModel.productos.value.size)
        }

    @Test
    fun `limpiar formulario y consumir guardado reinician el estado`() =
        runTest(mainDispatcherRule.dispatcher) {
            llenarFormularioValido()
            viewModel.consumirGuardado()
            viewModel.limpiarFormulario()

            val form = viewModel.form.value
            assertEquals("", form.codigoBarras)
            assertEquals("", form.nombre)
            assertFalse(form.guardado)
        }

    private fun llenarFormularioValido() {
        viewModel.onCodigoBarrasChange("7800000000010")
        viewModel.onNombreChange("Producto Test")
        viewModel.onCategoriaChange("Abarrotes")
        viewModel.onPrecioChange("1290")
        viewModel.onStockChange("10")
        viewModel.onStockMinimoChange("5")
    }

    private fun producto(
        id: Int = 0,
        codigoBarras: String = "7800000000010",
        nombre: String = "Producto Test",
        categoria: String = "Abarrotes",
        precio: Double = 1290.0,
        stock: Int = 10,
        stockMinimo: Int = 5
    ) = Producto(
        id = id,
        codigoBarras = codigoBarras,
        nombre = nombre,
        categoria = categoria,
        precio = precio,
        stock = stock,
        stockMinimo = stockMinimo
    )
}
