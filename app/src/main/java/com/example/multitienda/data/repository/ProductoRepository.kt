package com.example.multitienda.data.repository

import com.example.multitienda.BuildConfig
import com.example.multitienda.data.local.ProductoDAO
import com.example.multitienda.data.remote.ProductoApiService
import com.example.multitienda.data.remote.ProductoRemotoDto
import com.example.multitienda.data.remote.RetrofitClient
import com.example.multitienda.data.remote.StockRequestDto
import com.example.multitienda.modelo.Producto
import java.io.File
import kotlinx.coroutines.flow.Flow
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody

/**
 * Repositorio del catálogo con estrategia Offline-First (IE 3.1.2).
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

    suspend fun sincronizarDesdeServidor() {
        try {
            val respuesta = api.listarProductos()
            if (!respuesta.isSuccessful) return

            respuesta.body().orEmpty().forEach { remoto ->
                if (remoto.codigoBarras.isBlank()) return@forEach

                val local = dao.obtenerPorCodigo(remoto.codigoBarras)
                val imagenConservada = remoto.imagenUrl?.takeIf { it.isNotBlank() }
                    ?: local?.imagenUrl?.takeIf { ruta ->
                        ruta.isNotBlank() && File(ruta).isFile
                    }
                val producto = remoto.aProducto(idLocal = local?.id ?: 0)
                    .copy(imagenUrl = imagenConservada)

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

    suspend fun insertar(producto: Producto): Long {
        val idLocal = dao.agregarProducto(producto)

        try {
            val imagenRemota = subirImagenSiEsLocal(producto.imagenUrl)
            val productoSync = if (imagenRemota != null && imagenRemota != producto.imagenUrl) {
                producto.copy(id = idLocal.toInt(), imagenUrl = imagenRemota).also {
                    dao.actualizarProducto(it)
                }
            } else {
                producto
            }

            val respuesta = api.crearProducto(productoSync.aRemoto())
            if (respuesta.code() == 409) {
                val idRemoto = buscarIdRemoto(productoSync.codigoBarras)
                if (idRemoto != null) {
                    api.actualizarProducto(idRemoto, productoSync.aRemoto())
                }
            }
        } catch (_: Exception) {
            // Queda persistido localmente en Room (incluyendo ruta local de fotografía)
        }

        return idLocal
    }

    suspend fun actualizar(producto: Producto) {
        val productoAnterior = dao.obtenerPorId(producto.id)
        dao.actualizarProducto(producto)

        try {
            val imagenRemota = subirImagenSiEsLocal(producto.imagenUrl)
            val productoSync = if (imagenRemota != null && imagenRemota != producto.imagenUrl) {
                producto.copy(imagenUrl = imagenRemota).also {
                    dao.actualizarProducto(it)
                }
            } else {
                producto
            }

            val idRemoto = buscarIdRemoto(productoAnterior?.codigoBarras ?: productoSync.codigoBarras)
            if (idRemoto == null) {
                api.crearProducto(productoSync.aRemoto())
            } else {
                api.actualizarProducto(idRemoto, productoSync.aRemoto())
            }
        } catch (_: Exception) {
            // Queda persistido localmente en Room
        }
    }

    /**
     * Si la fotografía apunta a un archivo local en el dispositivo, la sube al backend
     * `ms-productos` (`POST /api/productos/imagenes`) para persistir su referencia remota.
     */
    private suspend fun subirImagenSiEsLocal(imagenUrl: String?): String? {
        val ruta = imagenUrl?.trim().orEmpty()
        if (ruta.isEmpty()) return null
        if (ruta.startsWith("http://", true) ||
            ruta.startsWith("https://", true) ||
            ruta.startsWith("/api/")
        ) {
            return ruta
        }
        val archivo = File(ruta)
        if (!archivo.isFile) return ruta

        return try {
            val requestBody = archivo.asRequestBody("image/jpeg".toMediaTypeOrNull())
            val part = MultipartBody.Part.createFormData("archivo", archivo.name, requestBody)
            val respuesta = api.subirImagen(part)
            if (respuesta.isSuccessful) {
                respuesta.body()?.imagenUrl?.takeIf { it.isNotBlank() } ?: ruta
            } else {
                ruta
            }
        } catch (_: Exception) {
            ruta
        }
    }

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
        marca = marca,
        categoria = categoria,
        precio = precio,
        stock = stock,
        stockMinimo = stockMinimo,
        sucursal = sucursal.ifBlank { SUCURSAL_PUDAHUEL },
        imagenUrl = imagenUrl?.takeIf { it.isNotBlank() }
    )

    private fun Producto.aRemoto(): ProductoRemotoDto = ProductoRemotoDto(
        id = id.toLong(),
        codigoBarras = codigoBarras,
        nombre = nombre,
        marca = marca,
        categoria = categoria,
        precio = precio,
        stock = stock,
        stockMinimo = stockMinimo,
        sucursal = sucursal.ifBlank { SUCURSAL_PUDAHUEL },
        imagenUrl = imagenUrl?.takeIf { it.isNotBlank() }
    )

    /**
     * Semilla controlada de 21 productos de prueba distribuidos en las 4 sucursales.
     * - No se ejecuta automáticamente en compilaciones release/producción ([permitirDatosPrueba]).
     * - Es idempotente: evita duplicados comprobando por código de barras.
     */
    suspend fun sembrarSiVacio(permitirDatosPrueba: Boolean = BuildConfig.DEBUG) {
        if (!permitirDatosPrueba) return
        val totalActual = dao.contarProductos()
        if (totalActual == 0) {
            productosDeEjemplo.forEach { dao.agregarProducto(it) }
        } else if (totalActual < productosDeEjemplo.size) {
            // Completar idempotentemente los nuevos productos de prueba sin duplicar existentes
            productosDeEjemplo.forEach { prod ->
                if (dao.obtenerPorCodigo(prod.codigoBarras) == null) {
                    dao.agregarProducto(prod)
                }
            }
        }
    }

    companion object {
        const val SUCURSAL_PUDAHUEL = "Bodega Pudahuel (Central)"
        const val SUCURSAL_SANTIAGO = "Sucursal Santiago Centro"
        const val SUCURSAL_PROVIDENCIA = "Tienda Providencia"
        const val SUCURSAL_SUR = "Bodega Logística Sur"

        /**
         * Catálogo de 21 productos realistas (6 originales + 15 adicionales)
         * cubriendo stock suficiente, bajo mínimo, sin stock y stock elevado
         * distribuidos entre las 4 sucursales existentes.
         */
        val productosDeEjemplo = listOf(
            // 6 productos originales
            Producto(codigoBarras = "7801234567890", nombre = "Leche Entera 1L", categoria = "Lácteos", precio = 1290.0, stock = 24, stockMinimo = 10, sucursal = SUCURSAL_PUDAHUEL),
            Producto(codigoBarras = "7809876543210", nombre = "Arroz Grado 1 1kg", categoria = "Abarrotes", precio = 1590.0, stock = 8, stockMinimo = 12, sucursal = SUCURSAL_SANTIAGO),
            Producto(codigoBarras = "7801112223334", nombre = "Aceite Vegetal 900ml", categoria = "Abarrotes", precio = 2490.0, stock = 3, stockMinimo = 6, sucursal = SUCURSAL_PROVIDENCIA),
            Producto(codigoBarras = "7805556667778", nombre = "Detergente 3kg", categoria = "Limpieza", precio = 7990.0, stock = 15, stockMinimo = 5, sucursal = SUCURSAL_SUR),
            Producto(codigoBarras = "7804443332221", nombre = "Agua Mineral 500ml", categoria = "Bebidas", precio = 790.0, stock = 0, stockMinimo = 20, sucursal = SUCURSAL_SANTIAGO),
            Producto(codigoBarras = "7807778889990", nombre = "Café Molido 250g", categoria = "Abarrotes", precio = 3990.0, stock = 11, stockMinimo = 6, sucursal = SUCURSAL_PROVIDENCIA),
            // 15 productos adicionales para BI, alertas, diferencias y catálogo
            Producto(codigoBarras = "7802001000011", nombre = "Yogurt Natural 150g", categoria = "Lácteos", precio = 590.0, stock = 42, stockMinimo = 15, sucursal = SUCURSAL_PUDAHUEL),
            Producto(codigoBarras = "7802001000028", nombre = "Queso Gauda Laminado 250g", categoria = "Lácteos", precio = 3290.0, stock = 4, stockMinimo = 10, sucursal = SUCURSAL_PROVIDENCIA),
            Producto(codigoBarras = "7802001000035", nombre = "Fideos Espagueti 400g", categoria = "Abarrotes", precio = 1190.0, stock = 85, stockMinimo = 20, sucursal = SUCURSAL_PUDAHUEL),
            Producto(codigoBarras = "7802001000042", nombre = "Azúcar Granulada 1kg", categoria = "Abarrotes", precio = 1450.0, stock = 28, stockMinimo = 12, sucursal = SUCURSAL_SUR),
            Producto(codigoBarras = "7802001000059", nombre = "Bebida Cola 1.5L", categoria = "Bebidas", precio = 1890.0, stock = 70, stockMinimo = 15, sucursal = SUCURSAL_PUDAHUEL),
            Producto(codigoBarras = "7802001000066", nombre = "Jugo Naranja Natural 1L", categoria = "Bebidas", precio = 1690.0, stock = 5, stockMinimo = 12, sucursal = SUCURSAL_SANTIAGO),
            Producto(codigoBarras = "7802001000073", nombre = "Cloro Gel 1L", categoria = "Limpieza", precio = 2190.0, stock = 0, stockMinimo = 8, sucursal = SUCURSAL_SUR),
            Producto(codigoBarras = "7802001000080", nombre = "Lavalozas Limón 750ml", categoria = "Limpieza", precio = 1990.0, stock = 22, stockMinimo = 8, sucursal = SUCURSAL_SANTIAGO),
            Producto(codigoBarras = "7802001000097", nombre = "Pan Molde Integral 600g", categoria = "Panadería", precio = 2390.0, stock = 0, stockMinimo = 10, sucursal = SUCURSAL_PROVIDENCIA),
            Producto(codigoBarras = "7802001000103", nombre = "Pan Blanco Familiar 550g", categoria = "Panadería", precio = 2090.0, stock = 6, stockMinimo = 10, sucursal = SUCURSAL_SANTIAGO),
            Producto(codigoBarras = "7802001000110", nombre = "Galletas de Avena 200g", categoria = "Snacks", precio = 1390.0, stock = 34, stockMinimo = 10, sucursal = SUCURSAL_PROVIDENCIA),
            Producto(codigoBarras = "7802001000127", nombre = "Mix Frutos Secos 150g", categoria = "Snacks", precio = 2890.0, stock = 2, stockMinimo = 8, sucursal = SUCURSAL_PROVIDENCIA),
            Producto(codigoBarras = "7802001000134", nombre = "Jabón Líquido 500ml", categoria = "Higiene", precio = 2690.0, stock = 65, stockMinimo = 12, sucursal = SUCURSAL_SUR),
            Producto(codigoBarras = "7802001000141", nombre = "Shampoo Hidratante 400ml", categoria = "Higiene", precio = 4290.0, stock = 4, stockMinimo = 8, sucursal = SUCURSAL_SANTIAGO),
            Producto(codigoBarras = "7802001000158", nombre = "Choclo Desgranado 500g", categoria = "Congelados", precio = 1850.0, stock = 18, stockMinimo = 8, sucursal = SUCURSAL_SUR)
        )
    }
}
