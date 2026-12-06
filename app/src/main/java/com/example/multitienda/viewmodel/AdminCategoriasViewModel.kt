package com.example.multitienda.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.multitienda.data.local.AppDatabase
import com.example.multitienda.data.repository.CategoriaRepository
import com.example.multitienda.data.repository.ProductoRepository
import com.example.multitienda.data.repository.ResultadoCategoria
import com.example.multitienda.modelo.Categoria
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoriaConConteo(
    val categoria: Categoria,
    val cantidadProductos: Int
)

data class AdminCategoriasUiState(
    val dialogoVisible: Boolean = false,
    val categoriaEditando: Categoria? = null,
    val nombre: String = "",
    val descripcion: String = "",
    val errorNombre: String? = null,
    val categoriaAEliminar: CategoriaConConteo? = null,
    val categoriaReasignacion: String = "",
    val procesando: Boolean = false,
    val mensajeExito: String? = null,
    val mensajeError: String? = null
)

class AdminCategoriasViewModel @JvmOverloads constructor(
    application: Application,
    private val categoriaRepository: CategoriaRepository = CategoriaRepository(
        AppDatabase.getDatabase(application).categoriaDAO(),
        AppDatabase.getDatabase(application).productoDAO()
    ),
    private val productoRepository: ProductoRepository = ProductoRepository(
        AppDatabase.getDatabase(application).productoDAO()
    )
) : AndroidViewModel(application) {

    val categoriasConConteo: StateFlow<List<CategoriaConConteo>> =
        combine(categoriaRepository.categorias, productoRepository.productos) { cats, prods ->
            cats.map { cat ->
                CategoriaConConteo(
                    categoria = cat,
                    cantidadProductos = prods.count { it.categoria.equals(cat.nombre, ignoreCase = true) }
                )
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    private val _uiState = MutableStateFlow(AdminCategoriasUiState())
    val uiState: StateFlow<AdminCategoriasUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            categoriaRepository.sembrarSiVacio()
            categoriaRepository.sincronizarDesdeServidor()
        }
    }

    fun sincronizar() {
        viewModelScope.launch {
            categoriaRepository.sincronizarDesdeServidor()
        }
    }

    fun abrirCrear() {
        _uiState.update {
            it.copy(
                dialogoVisible = true,
                categoriaEditando = null,
                nombre = "",
                descripcion = "",
                errorNombre = null
            )
        }
    }

    fun abrirEditar(categoria: Categoria) {
        _uiState.update {
            it.copy(
                dialogoVisible = true,
                categoriaEditando = categoria,
                nombre = categoria.nombre,
                descripcion = categoria.descripcion,
                errorNombre = null
            )
        }
    }

    fun cerrarDialogo() {
        _uiState.update { it.copy(dialogoVisible = false, categoriaEditando = null, errorNombre = null) }
    }

    fun onNombreChange(valor: String) {
        _uiState.update { it.copy(nombre = valor, errorNombre = null) }
    }

    fun onDescripcionChange(valor: String) {
        _uiState.update { it.copy(descripcion = valor) }
    }

    fun guardar() {
        val s = _uiState.value
        val nombreLimpio = s.nombre.trim()
        if (nombreLimpio.length < 2) {
            _uiState.update { it.copy(errorNombre = "Ingrese al menos 2 caracteres") }
            return
        }

        _uiState.update { it.copy(procesando = true) }
        viewModelScope.launch {
            val resultado = if (s.categoriaEditando == null) {
                categoriaRepository.crear(nombreLimpio, s.descripcion)
            } else {
                categoriaRepository.actualizar(s.categoriaEditando, nombreLimpio, s.descripcion)
            }

            when (resultado) {
                is ResultadoCategoria.Exito -> {
                    _uiState.value = AdminCategoriasUiState(mensajeExito = resultado.mensaje)
                }
                is ResultadoCategoria.Error -> {
                    _uiState.update { it.copy(procesando = false, errorNombre = resultado.mensaje) }
                }
            }
        }
    }

    fun solicitarEliminar(item: CategoriaConConteo) {
        val alternativas = categoriasConConteo.value
            .map { it.categoria.nombre }
            .filterNot { it.equals(item.categoria.nombre, ignoreCase = true) }
        _uiState.update {
            it.copy(
                categoriaAEliminar = item,
                categoriaReasignacion = alternativas.firstOrNull().orEmpty()
            )
        }
    }

    fun onCategoriaReasignacionChange(nombre: String) {
        _uiState.update { it.copy(categoriaReasignacion = nombre) }
    }

    fun cancelarEliminar() {
        _uiState.update { it.copy(categoriaAEliminar = null, categoriaReasignacion = "") }
    }

    fun confirmarEliminar() {
        val item = _uiState.value.categoriaAEliminar ?: return
        val destino = if (item.cantidadProductos > 0) _uiState.value.categoriaReasignacion else null
        _uiState.update { it.copy(procesando = true) }
        viewModelScope.launch {
            when (val res = categoriaRepository.eliminar(item.categoria, destino)) {
                is ResultadoCategoria.Exito -> {
                    _uiState.value = AdminCategoriasUiState(mensajeExito = res.mensaje)
                }
                is ResultadoCategoria.Error -> {
                    _uiState.update {
                        it.copy(
                            procesando = false,
                            categoriaAEliminar = null,
                            mensajeError = res.mensaje
                        )
                    }
                }
            }
        }
    }

    fun consumirMensajes() {
        _uiState.update { it.copy(mensajeExito = null, mensajeError = null) }
    }
}
