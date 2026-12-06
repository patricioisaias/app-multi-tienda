package com.example.multitienda.data.repository

import com.example.multitienda.data.local.CategoriaDAO
import com.example.multitienda.data.local.ProductoDAO
import com.example.multitienda.data.remote.CategoriaApiService
import com.example.multitienda.data.remote.CategoriaRemotaDto
import com.example.multitienda.data.remote.RetrofitClient
import com.example.multitienda.modelo.Categoria
import kotlinx.coroutines.flow.Flow

sealed interface ResultadoCategoria {
    data class Exito(val mensaje: String) : ResultadoCategoria
    data class Error(val mensaje: String) : ResultadoCategoria
}

/**
 * Repositorio Offline-First de categorías de productos.
 * Garantiza nombres únicos (insensible a mayúsculas), actualización en cascada sobre productos
 * y protección al eliminar categorías que todavía estén en uso.
 */
class CategoriaRepository(
    private val categoriaDao: CategoriaDAO,
    private val productoDao: ProductoDAO,
    private val api: CategoriaApiService = RetrofitClient.categoriaApi
) {

    val categorias: Flow<List<Categoria>> = categoriaDao.listarCategorias()

    suspend fun sembrarSiVacio() {
        if (categoriaDao.contarCategorias() == 0) {
            categoriasIniciales.forEach { categoriaDao.insertar(it) }
        }
    }

    suspend fun sincronizarDesdeServidor() {
        try {
            val respuesta = api.listarCategorias()
            if (!respuesta.isSuccessful) return
            respuesta.body().orEmpty().forEach { remota ->
                val nombreLimpio = remota.nombre.trim()
                if (nombreLimpio.isBlank()) return@forEach
                val local = categoriaDao.obtenerPorNombre(nombreLimpio)
                if (local == null) {
                    categoriaDao.insertar(Categoria(nombre = nombreLimpio, descripcion = remota.descripcion.trim()))
                } else {
                    categoriaDao.actualizar(local.copy(descripcion = remota.descripcion.trim()))
                }
            }
        } catch (_: Exception) {
            // Modo Offline-First: continúa con Room local
        }
    }

    suspend fun crear(nombre: String, descripcion: String = ""): ResultadoCategoria {
        val nombreLimpio = nombre.trim()
        val descLimpia = descripcion.trim()
        if (nombreLimpio.length < 2) {
            return ResultadoCategoria.Error("El nombre debe tener al menos 2 caracteres.")
        }
        if (categoriaDao.obtenerPorNombre(nombreLimpio) != null) {
            return ResultadoCategoria.Error("Ya existe la categoría '$nombreLimpio'.")
        }

        categoriaDao.insertar(Categoria(nombre = nombreLimpio, descripcion = descLimpia))
        try {
            api.crearCategoria(CategoriaRemotaDto(nombre = nombreLimpio, descripcion = descLimpia))
        } catch (_: Exception) {
            // Persistida localmente en Room
        }
        return ResultadoCategoria.Exito("Categoría '$nombreLimpio' creada correctamente.")
    }

    suspend fun actualizar(categoria: Categoria, nuevoNombre: String, nuevaDescripcion: String): ResultadoCategoria {
        val nombreLimpio = nuevoNombre.trim()
        val descLimpia = nuevaDescripcion.trim()
        if (nombreLimpio.length < 2) {
            return ResultadoCategoria.Error("El nombre debe tener al menos 2 caracteres.")
        }
        val duplicada = categoriaDao.obtenerPorNombre(nombreLimpio)
        if (duplicada != null && duplicada.id != categoria.id) {
            return ResultadoCategoria.Error("Ya existe otra categoría llamada '$nombreLimpio'.")
        }

        val nombreAnterior = categoria.nombre
        categoriaDao.actualizar(categoria.copy(nombre = nombreLimpio, descripcion = descLimpia))
        if (!nombreAnterior.equals(nombreLimpio, ignoreCase = false)) {
            productoDao.renombrarCategoria(nombreAnterior, nombreLimpio)
        }

        try {
            val idRemoto = buscarIdRemoto(nombreAnterior)
            if (idRemoto != null) {
                api.actualizarCategoria(idRemoto, CategoriaRemotaDto(nombre = nombreLimpio, descripcion = descLimpia))
            } else {
                api.crearCategoria(CategoriaRemotaDto(nombre = nombreLimpio, descripcion = descLimpia))
            }
        } catch (_: Exception) {
            // Persistida localmente en Room
        }
        return ResultadoCategoria.Exito("Categoría actualizada a '$nombreLimpio'.")
    }

    suspend fun eliminar(categoria: Categoria, reasignarA: String? = null): ResultadoCategoria {
        val enUso = productoDao.contarPorCategoria(categoria.nombre)
        if (enUso > 0) {
            val destinoLimpio = reasignarA?.trim().orEmpty()
            if (destinoLimpio.isBlank()) {
                return ResultadoCategoria.Error(
                    "No se puede eliminar '${categoria.nombre}' porque tiene $enUso producto(s) asociado(s). Reasígnalos a otra categoría primero."
                )
            }
            if (destinoLimpio.equals(categoria.nombre, ignoreCase = true)) {
                return ResultadoCategoria.Error("Selecciona una categoría destino diferente.")
            }
            productoDao.renombrarCategoria(categoria.nombre, destinoLimpio)
        }

        categoriaDao.eliminar(categoria)
        try {
            val idRemoto = buscarIdRemoto(categoria.nombre)
            if (idRemoto != null) {
                api.eliminarCategoria(idRemoto, reasignarA?.trim()?.takeIf { it.isNotEmpty() })
            }
        } catch (_: Exception) {
            // Eliminada localmente en Room
        }
        val extra = if (enUso > 0 && !reasignarA.isNullOrBlank()) {
            " ($enUso producto(s) reasignados a '$reasignarA')"
        } else {
            ""
        }
        return ResultadoCategoria.Exito("Categoría '${categoria.nombre}' eliminada$extra.")
    }

    suspend fun contarProductosEnCategoria(nombre: String): Int =
        productoDao.contarPorCategoria(nombre)

    private suspend fun buscarIdRemoto(nombre: String): Long? {
        return try {
            val resp = api.listarCategorias()
            if (resp.isSuccessful) {
                resp.body().orEmpty().firstOrNull { it.nombre.equals(nombre, ignoreCase = true) }?.id
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        val categoriasIniciales = listOf(
            Categoria(nombre = "Lácteos", descripcion = "Leches, yogures, quesos y derivados"),
            Categoria(nombre = "Abarrotes", descripcion = "Arroz, pastas, aceites y despensa"),
            Categoria(nombre = "Bebidas", descripcion = "Aguas, jugos, gaseosas e isotónicas"),
            Categoria(nombre = "Limpieza", descripcion = "Detergentes, cloro y aseo"),
            Categoria(nombre = "Panadería", descripcion = "Panes de molde y repostería"),
            Categoria(nombre = "Snacks", descripcion = "Galletas, frutos secos y colaciones"),
            Categoria(nombre = "Higiene", descripcion = "Cuidado personal y baño"),
            Categoria(nombre = "Congelados", descripcion = "Verduras y alimentos congelados")
        )
    }
}
