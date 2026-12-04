package com.example.multitienda.data.repository

import com.example.multitienda.data.local.ProductoDAO
import com.example.multitienda.data.remote.ProductoApiService
import com.example.multitienda.data.remote.ProductoRemotoDto
import com.example.multitienda.data.remote.RetrofitClient
import com.example.multitienda.data.remote.StockRequestDto
import com.example.multitienda.modelo.Producto
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio del catálogo con estrategia Offline-First (IE 3.1.2).
 *
 * Room es siempre la fuente de verdad reactiva para la UI. Cada operación CRUD
 * se persiste primero en Room y luego se intenta replicar contra el
 * Microservicio 2 (`ms-productos`, puerto 8082) mediante Retrofit.
 *
 * Si el microservicio está apagado o no hay red, las excepciones se capturan
 * y la aplicación sigue operando con los datos locales.
 */
class ProductoRepository(
    private val dao: ProductoDAO,
    private val api: ProductoApiService = RetrofitClient.productoApi
) {

    val productos: Flow<List<Producto>> = dao.listarProductosOrdenados()

    fun buscar(texto: String): Flow<List<Producto>> =
        if (texto.isBlank()) productos else dao.buscarPorNombre(texto.trim())

    fun productosBajoStock(): Flow<List<Producto>> = dao.productosBajoStock()

    suspend fun obtenerPorId(id: Int): Producto? = dao.obtenerPorId(id)

    suspend fun obtenerPorCodigo(codigo: String): Producto? =
        dao.obtenerPorCodigo(codigo.trim())

    /**
     * Descarga el catálogo completo desde MS-2 y lo replica en Room.
     *
     * El emparejamiento se hace por `codigoBarras` (no por `id`) para conservar
     * los identificadores locales y evitar migraciones de esquema.
     */
    suspend fun sincronizarDesdeServidor() {
        try {
            val respuesta = api.listarProductos()
            if (!respuesta.isSuccessful) return

            respuesta.body().orEmpty().forEach { remoto ->
                if (remoto.codigoBarras.isBlank()) return@forEach

                val local = dao.obtenerPorCodigo(remoto.codigoBarras)
                val producto = remoto.aProducto(idLocal = local?.id ?: 0)

                if (local == null) {
                    dao.agregarProducto(producto)
                } else {
                    dao.actualizarProducto(producto)
                }
            }
        } catch (_: Exception) {
            // Modo Offline-First: se mantiene el catálogo local de Room
        }
    }

    /**
     * Inserta en Room y sincroniza con MS-2 (`POST /api/productos`).
     * Si el código ya existe en el backend (HTTP 409), se actualiza en su lugar.
     */
    suspend fun insertar(producto: Producto): Long {
        val idLocal = dao.agregarProducto(producto)

        try {
            val respuesta = api.crearProducto(producto.aRemoto())
            if (respuesta.code() == 409) {
                val idRemoto = buscarIdRemoto(producto.codigoBarras)
                if (idRemoto != null) {
                    api.actualizarProducto(idRemoto, producto.aRemoto())
                }
            }
        } catch (_: Exception) {
            // Queda persistido localmente en Room
        }

        return idLocal
    }

    /**
     * Actualiza en Room y sincroniza con MS-2 (`PUT /api/productos/{id}`).
     *
     * El id remoto se resuelve por el código de barras anterior, ya que el
     * usuario puede haber modificado ese campo en el formulario.
     */
    suspend fun actualizar(producto: Producto) {
        val productoAnterior = dao.obtenerPorId(producto.id)
        dao.actualizarProducto(producto)

        try {
            val idRemoto = buscarIdRemoto(productoAnterior?.codigoBarras ?: producto.codigoBarras)
            if (idRemoto == null) {
                api.crearProducto(producto.aRemoto())
            } else {
                api.actualizarProducto(idRemoto, producto.aRemoto())
            }
        } catch (_: Exception) {
            // Queda persistido localmente en Room
        }
    }

    /**
     * Elimina en Room y sincroniza con MS-2 (`DELETE /api/productos/{id}`).
     */
    suspend fun eliminar(producto: Producto) {
        dao.eliminarProducto(producto)

        try {
            val idRemoto = buscarIdRemoto(producto.codigoBarras)
            if (idRemoto != null) {
                api.eliminarProducto(idRemoto)
            }
        } catch (_: Exception) {
            // Queda eliminado localmente en Room
        }
    }

    /**
     * Actualiza el stock en Room y sincroniza con MS-2 (`PATCH /api/productos/{id}/stock`).
     */
    suspend fun actualizarStock(id: Int, nuevoStock: Int) {
        dao.actualizarStock(id, nuevoStock)

        try {
            val local = dao.obtenerPorId(id) ?: return
            val idRemoto = buscarIdRemoto(local.codigoBarras)
            if (idRemoto != null) {
                api.actualizarStock(idRemoto, StockRequestDto(stock = nuevoStock))
            }
        } catch (_: Exception) {
            // Queda persistido localmente en Room
        }
    }

    /**
     * Resuelve el id del producto en MS-2 a partir de su código de barras.
     * Devuelve `null` si no existe o si el microservicio no está disponible.
     */
    private suspend fun buscarIdRemoto(codigo: String): Long? {
        if (codigo.isBlank()) return null

        return try {
            val respuesta = api.obtenerProductoPorCodigo(codigo.trim())
            if (respuesta.isSuccessful) respuesta.body()?.id else null
        } catch (_: Exception) {
            null
        }
    }

    private fun ProductoRemotoDto.aProducto(idLocal: Int): Producto = Producto(
        id = idLocal,
        codigoBarras = codigoBarras,
        nombre = nombre,
        categoria = categoria,
        precio = precio,
        stock = stock,
        stockMinimo = stockMinimo
    )

    private fun Producto.aRemoto(): ProductoRemotoDto = ProductoRemotoDto(
        id = id.toLong(),
        codigoBarras = codigoBarras,
        nombre = nombre,
        categoria = categoria,
        precio = precio,
        stock = stock,
        stockMinimo = stockMinimo
    )

    suspend fun sembrarSiVacio() {
        if (dao.contarProductos() == 0) {
            productosDeEjemplo.forEach { dao.agregarProducto(it) }
        }
    }

    companion object {
        val productosDeEjemplo = listOf(
            Producto(
                codigoBarras = "7801234567890",
                nombre = "Leche Entera 1L",
                categoria = "Lácteos",
                precio = 1290.0,
                stock = 24,
                stockMinimo = 10
            ),
            Producto(
                codigoBarras = "7809876543210",
                nombre = "Arroz Grado 1 1kg",
                categoria = "Abarrotes",
                precio = 1590.0,
                stock = 8,
                stockMinimo = 12
            ),
            Producto(
                codigoBarras = "7801112223334",
                nombre = "Aceite Vegetal 900ml",
                categoria = "Abarrotes",
                precio = 2490.0,
                stock = 3,
                stockMinimo = 6
            ),
            Producto(
                codigoBarras = "7805556667778",
                nombre = "Detergente 3kg",
                categoria = "Limpieza",
                precio = 7990.0,
                stock = 15,
                stockMinimo = 5
            ),
            Producto(
                codigoBarras = "7804443332221",
                nombre = "Agua Mineral 500ml",
                categoria = "Bebidas",
                precio = 790.0,
                stock = 0,
                stockMinimo = 20
            ),
            Producto(
                codigoBarras = "7807778889990",
                nombre = "Café Molido 250g",
                categoria = "Abarrotes",
                precio = 3990.0,
                stock = 11,
                stockMinimo = 6
            )
        )
    }
}
