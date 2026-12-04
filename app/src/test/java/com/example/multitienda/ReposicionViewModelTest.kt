package com.example.multitienda

import com.example.multitienda.data.local.MovimientoDAO
import com.example.multitienda.data.local.ProductoDAO
import com.example.multitienda.data.repository.MovimientoRepository
import com.example.multitienda.data.repository.ProductoRepository
import com.example.multitienda.modelo.Movimiento
import com.example.multitienda.modelo.Producto
import com.example.multitienda.viewmodel.ReposicionViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas unitarias de ReposicionViewModel y flujo de reposición urgente (Fase 5 - Angelo, IE 3.2.1).
 * Utiliza DAOs en memoria (FakeProductoDAO / FakeMovimientoDAO) para validar la lógica de negocio
 * y persistencia de forma determinística sin requerir emulador.
 */
class ReposicionViewModelTest {

    @Test
    fun validarCantidad_valoresInvalidos_retornaMensajeDeError() {
        assertNotNull(ReposicionViewModel.validarCantidad(""))
        assertNotNull(ReposicionViewModel.validarCantidad("   "))
        assertNotNull(ReposicionViewModel.validarCantidad("abc"))
        assertNotNull(ReposicionViewModel.validarCantidad("0"))
        assertNotNull(ReposicionViewModel.validarCantidad("-15"))
    }

    @Test
    fun validarCantidad_enterosPositivos_retornaNullValido() {
        assertNull(ReposicionViewModel.validarCantidad("1"))
        assertNull(ReposicionViewModel.validarCantidad("10"))
        assertNull(ReposicionViewModel.validarCantidad(" 250 "))
    }

    @Test
    fun ejecutarReposicion_actualizaStockYRegistraMovimientoAuditoria() = runBlocking {
        val productoDao = FakeProductoDAO()
        val movimientoDao = FakeMovimientoDAO()
        val productoRepo = ProductoRepository(productoDao)
        val movimientoRepo = MovimientoRepository(movimientoDao)

        val prodInicial = Producto(
            id = 1,
            codigoBarras = "7804443332221",
            nombre = "Agua Mineral 500ml",
            categoria = "Bebidas",
            precio = 790.0,
            stock = 0,
            stockMinimo = 20
        )
        productoRepo.insertar(prodInicial)

        val nuevoStock = ReposicionViewModel.ejecutarReposicion(
            producto = prodInicial,
            cantidad = 35,
            motivo = "Reposición urgente por quiebre total",
            tienda = "Sucursal Santiago Centro",
            productoRepo = productoRepo,
            movimientoRepo = movimientoRepo,
            fechaMillis = 1796178000000L
        )

        assertEquals(35, nuevoStock)
        assertEquals(35, productoRepo.obtenerPorId(1)?.stock)

        val movimientos = movimientoRepo.movimientos.first()
        assertEquals(1, movimientos.size)
        val mov = movimientos.first()
        assertEquals("7804443332221", mov.codigoBarras)
        assertEquals(ReposicionViewModel.TIPO_MOVIMIENTO_REPOSICION, mov.tipo)
        assertEquals(35, mov.cantidad)
        assertEquals("Sucursal Santiago Centro", mov.tienda)
        assertEquals(1796178000000L, mov.fechaMillis)
    }

    @Test
    fun ejecutarReposicion_conTiendaEnBlanco_asignaBodegaCentralPorDefecto() = runBlocking {
        val productoDao = FakeProductoDAO()
        val movimientoDao = FakeMovimientoDAO()
        val productoRepo = ProductoRepository(productoDao)
        val movimientoRepo = MovimientoRepository(movimientoDao)

        val prod = Producto(id = 2, codigoBarras = "7801112223334", nombre = "Aceite", stock = 3, stockMinimo = 6)
        productoRepo.insertar(prod)

        ReposicionViewModel.ejecutarReposicion(
            producto = prod,
            cantidad = 10,
            motivo = "  Reposición de seguridad  ",
            tienda = "   ",
            productoRepo = productoRepo,
            movimientoRepo = movimientoRepo
        )

        val mov = movimientoRepo.movimientos.first().first()
        assertEquals(ReposicionViewModel.TIENDA_DEFECTO, mov.tienda)
        assertEquals("Reposición de seguridad", mov.motivo)
        assertEquals(13, productoRepo.obtenerPorId(2)?.stock)
    }

    @Test
    fun ejecutarReposicion_sacaProductoDeAlertasDeQuiebreAlSuperarMinimo() = runBlocking {
        val productoDao = FakeProductoDAO()
        val movimientoDao = FakeMovimientoDAO()
        val productoRepo = ProductoRepository(productoDao)
        val movimientoRepo = MovimientoRepository(movimientoDao)

        val prod = Producto(id = 3, codigoBarras = "7809876543210", nombre = "Arroz 1kg", stock = 8, stockMinimo = 12)
        productoRepo.insertar(prod)

        assertEquals(1, productoRepo.productosBajoStock().first().size)

        ReposicionViewModel.ejecutarReposicion(
            producto = prod,
            cantidad = 10,
            motivo = "Reabastecimiento semanal",
            tienda = "Bodega Pudahuel (Central)",
            productoRepo = productoRepo,
            movimientoRepo = movimientoRepo
        )

        assertEquals(18, productoRepo.obtenerPorId(3)?.stock)
        assertEquals(0, productoRepo.productosBajoStock().first().size)
    }

    @Test
    fun ejecutarReposicion_multiplesOrdenesConsecutivas_acumulaHistorialYStock() = runBlocking {
        val productoDao = FakeProductoDAO()
        val movimientoDao = FakeMovimientoDAO()
        val productoRepo = ProductoRepository(productoDao)
        val movimientoRepo = MovimientoRepository(movimientoDao)

        val prod = Producto(id = 4, codigoBarras = "7807778889990", nombre = "Café 250g", stock = 2, stockMinimo = 6)
        productoRepo.insertar(prod)

        val stock1 = ReposicionViewModel.ejecutarReposicion(
            producto = prod,
            cantidad = 5,
            motivo = "Primera entrega",
            tienda = "Tienda Providencia",
            productoRepo = productoRepo,
            movimientoRepo = movimientoRepo,
            fechaMillis = 1000L
        )
        val prodActualizado = productoRepo.obtenerPorId(4)!!
        val stock2 = ReposicionViewModel.ejecutarReposicion(
            producto = prodActualizado,
            cantidad = 8,
            motivo = "Segunda entrega",
            tienda = "Tienda Providencia",
            productoRepo = productoRepo,
            movimientoRepo = movimientoRepo,
            fechaMillis = 2000L
        )

        assertEquals(7, stock1)
        assertEquals(15, stock2)
        assertEquals(15, productoRepo.obtenerPorId(4)?.stock)

        val historial = movimientoRepo.porProducto("7807778889990").first()
        assertEquals(2, historial.size)
        assertEquals("Segunda entrega", historial[0].motivo)
        assertEquals("Primera entrega", historial[1].motivo)
    }

    @Test
    fun productoRepository_sembrarSiVacio_insertaSeisProductosYDetectaTresQuiebres() = runBlocking {
        val productoDao = FakeProductoDAO()
        val productoRepo = ProductoRepository(productoDao)

        productoRepo.sembrarSiVacio()
        // Llamar dos veces no debe duplicar productos
        productoRepo.sembrarSiVacio()

        val todos = productoRepo.productos.first()
        val quiebres = productoRepo.productosBajoStock().first()

        assertEquals(6, todos.size)
        assertEquals(3, quiebres.size)
    }

    // =========================================================================
    // DAOs en memoria (Test Doubles) para pruebas unitarias JVM rápidas
    // =========================================================================

    private class FakeProductoDAO : ProductoDAO {
        private val items = MutableStateFlow<List<Producto>>(emptyList())
        private var nextId = 1

        override suspend fun agregarProducto(producto: Producto): Long {
            val asignado = if (producto.id == 0) producto.copy(id = nextId++) else {
                if (producto.id >= nextId) nextId = producto.id + 1
                producto
            }
            items.value = items.value.filterNot { it.id == asignado.id } + asignado
            return asignado.id.toLong()
        }

        override suspend fun eliminarProducto(producto: Producto) {
            items.value = items.value.filterNot { it.id == producto.id }
        }

        override suspend fun actualizarProducto(producto: Producto) {
            items.value = items.value.map { if (it.id == producto.id) producto else it }
        }

        override fun listarProductos(): Flow<List<Producto>> =
            items.map { lista -> lista.sortedBy { it.id } }

        override fun listarProductosOrdenados(): Flow<List<Producto>> =
            items.map { lista -> lista.sortedBy { it.nombre } }

        override suspend fun obtenerPorId(id: Int): Producto? =
            items.value.find { it.id == id }

        override suspend fun obtenerPorCodigo(codigo: String): Producto? =
            items.value.find { it.codigoBarras == codigo }

        override fun buscarPorNombre(texto: String): Flow<List<Producto>> =
            items.map { lista ->
                lista.filter { it.nombre.contains(texto, ignoreCase = true) }.sortedBy { it.nombre }
            }

        override fun productosBajoStock(): Flow<List<Producto>> =
            items.map { lista ->
                lista.filter { it.stock <= it.stockMinimo }.sortedBy { it.stock }
            }

        override suspend fun actualizarStock(id: Int, nuevoStock: Int) {
            items.value = items.value.map { if (it.id == id) it.copy(stock = nuevoStock) else it }
        }

        override suspend fun contarProductos(): Int = items.value.size
    }

    private class FakeMovimientoDAO : MovimientoDAO {
        private val items = MutableStateFlow<List<Movimiento>>(emptyList())
        private var nextId = 1

        override suspend fun agregarMovimiento(movimiento: Movimiento): Long {
            val asignado = if (movimiento.id == 0) movimiento.copy(id = nextId++) else movimiento
            items.value = items.value + asignado
            return asignado.id.toLong()
        }

        override fun listarMovimientos(): Flow<List<Movimiento>> =
            items.map { lista -> lista.sortedByDescending { it.fechaMillis } }

        override fun listarPorProducto(codigo: String): Flow<List<Movimiento>> =
            items.map { lista ->
                lista.filter { it.codigoBarras == codigo }.sortedByDescending { it.fechaMillis }
            }
    }
}
