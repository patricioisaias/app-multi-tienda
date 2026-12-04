package com.example.multitienda

import android.app.Application
import com.example.multitienda.data.repository.MovimientoRepository
import com.example.multitienda.data.repository.ProductoRepository
import com.example.multitienda.data.repository.UsuarioRepository
import com.example.multitienda.modelo.Producto
import com.example.multitienda.util.MainDispatcherRule
import com.example.multitienda.viewmodel.AjusteViewModel
import com.example.multitienda.viewmodel.ProductoViewModel
import com.example.multitienda.viewmodel.RecuperarPasswordViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas unitarias de Catálogo, Ajustes de Stock y Recuperación de Clave (Tests 4 al 7 de 10).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class InventarioYAjusteTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun test04_crearProducto_conCamposInvalidos_marcaErroresYNoGuarda() = runTest {
        // 1. Arrange
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        every { prodRepo.productos } returns flowOf(emptyList())
        every { prodRepo.productosBajoStock() } returns flowOf(emptyList())
        val viewModel = ProductoViewModel(app, prodRepo, movRepo)

        // 2. Act
        viewModel.onCodigoBarrasChange("")
        viewModel.onNombreChange("Ab")
        viewModel.onPrecioChange("-500")
        viewModel.onStockChange("-1")
        viewModel.guardar()
        advanceUntilIdle()

        // 3. Assert
        val form = viewModel.form.value
        assertEquals("El código es obligatorio", form.errorCodigoBarras)
        assertEquals("Mínimo 3 caracteres", form.errorNombre)
        assertEquals("Precio inválido", form.errorPrecio)
        assertEquals("Stock inválido", form.errorStock)
        coVerify(exactly = 0) { prodRepo.insertar(any()) }
    }

    @Test
    fun test05_crearProducto_conCodigoDuplicado_bloqueaAlta() = runTest {
        // 1. Arrange
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        every { prodRepo.productos } returns flowOf(emptyList())
        every { prodRepo.productosBajoStock() } returns flowOf(emptyList())
        coEvery { prodRepo.obtenerPorCodigo("7801234567890") } returns Producto(
            id = 1, codigoBarras = "7801234567890", nombre = "Leche 1L", precio = 1290.0, stock = 10
        )
        val viewModel = ProductoViewModel(app, prodRepo, movRepo)

        // 2. Act
        viewModel.onCodigoBarrasChange("7801234567890")
        viewModel.onNombreChange("Leche Duplicada")
        viewModel.onPrecioChange("1500")
        viewModel.onStockChange("20")
        viewModel.onStockMinimoChange("5")
        viewModel.guardar()
        advanceUntilIdle()

        // 3. Assert
        assertEquals("Ya existe un producto con este código", viewModel.form.value.errorCodigoBarras)
        assertFalse(viewModel.form.value.guardado)
        coVerify(exactly = 0) { prodRepo.insertar(any()) }
    }

    @Test
    fun test06_ajusteSalida_cuandoCantidadSuperaStock_muestraStockInsuficiente() = runTest {
        // 1. Arrange
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        coEvery { prodRepo.obtenerPorCodigo("780111") } returns Producto(
            id = 2, codigoBarras = "780111", nombre = "Aceite 900ml", precio = 2490.0, stock = 5
        )
        val viewModel = AjusteViewModel(app, prodRepo, movRepo)

        // 2. Act: Intentar retirar 20 unidades cuando solo hay 5 disponibles
        viewModel.registrar("780111", "Salida", 20, "Venta mayorista", "Bodega Pudahuel")
        advanceUntilIdle()

        // 3. Assert
        assertEquals("Stock insuficiente: disponible 5", viewModel.estado.value.error)
        assertFalse(viewModel.estado.value.confirmado)
        coVerify(exactly = 0) { prodRepo.actualizarStock(any(), any()) }
    }

    @Test
    fun test07_recuperarPassword_conCorreoRegistrado_actualizaClaveConExito() = runTest {
        // 1. Arrange
        val app = mockk<Application>(relaxed = true)
        val userRepo = mockk<UsuarioRepository>(relaxed = true)
        coEvery { userRepo.actualizarPassword("test2@bexai.cl", "9876") } returns true
        val viewModel = RecuperarPasswordViewModel(app, userRepo)

        // 2. Act
        viewModel.onEmailChange("test2@bexai.cl")
        viewModel.onNuevaPasswordChange("9876")
        viewModel.onConfirmarPasswordChange("9876")
        viewModel.recuperar()
        advanceUntilIdle()

        // 3. Assert
        assertTrue(viewModel.state.value.actualizado)
        coVerify(exactly = 1) { userRepo.actualizarPassword("test2@bexai.cl", "9876") }
    }
}
