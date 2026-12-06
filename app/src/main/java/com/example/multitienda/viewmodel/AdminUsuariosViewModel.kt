package com.example.multitienda.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.multitienda.data.local.AppDatabase
import com.example.multitienda.data.remote.RetrofitClient
import com.example.multitienda.data.repository.UsuarioRepository
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditarUsuarioAdminState(
    val visible: Boolean = false,
    val email: String = "",
    val nombre: String = "",
    val rolOriginal: String = "Operador",
    val rolSeleccionado: String = "Operador",
    val esCuentaPropia: Boolean = false,
    val nuevaPassword: String = "",
    val errorNombre: String? = null,
    val errorPassword: String? = null,
    val guardando: Boolean = false,
    val mensajeExito: String? = null,
    val mensajeError: String? = null,
    val usuarioAEliminar: Usuario? = null
)

/**
 * ViewModel para que el rol Administrador gestione cuentas del sistema:
 * listar, buscar, modificar y desactivar usuarios (soft delete),
 * impidiendo auto-eliminación o cambio de rol propio.
 */
class AdminUsuariosViewModel @JvmOverloads constructor(
    application: Application,
    private val usuarioRepository: UsuarioRepository = UsuarioRepository(
        AppDatabase.getDatabase(application).usuarioDAO()
    )
) : AndroidViewModel(application) {

    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    val usuarios: StateFlow<List<Usuario>> =
        combine(usuarioRepository.usuarios, _busqueda) { lista, filtro ->
            val q = filtro.trim()
            if (q.isEmpty()) {
                lista
            } else {
                lista.filter {
                    it.nombre.contains(q, ignoreCase = true) ||
                        it.email.contains(q, ignoreCase = true) ||
                        it.rol.contains(q, ignoreCase = true) ||
                        it.puesto.contains(q, ignoreCase = true)
                }
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    private val _edicionState = MutableStateFlow(EditarUsuarioAdminState())
    val edicionState: StateFlow<EditarUsuarioAdminState> = _edicionState.asStateFlow()

    init {
        viewModelScope.launch {
            usuarioRepository.sembrarSiVacio()
            usuarioRepository.sincronizarDesdeServidor()
        }
    }

    fun sincronizar() {
        viewModelScope.launch {
            usuarioRepository.sincronizarDesdeServidor()
        }
    }

    fun onBusquedaChange(texto: String) {
        _busqueda.value = texto
    }

    fun iniciarEdicion(usuario: Usuario, emailActual: String = RetrofitClient.emailSesionActual.orEmpty()) {
        val perfil = PerfilAcceso.desdeRol(usuario.rol)
        val esPropia = emailActual.isNotBlank() && usuario.email.equals(emailActual.trim(), ignoreCase = true)
        _edicionState.value = EditarUsuarioAdminState(
            visible = true,
            email = usuario.email,
            nombre = usuario.nombre,
            rolOriginal = perfil.codigoRol,
            rolSeleccionado = perfil.codigoRol,
            esCuentaPropia = esPropia
        )
    }

    fun cerrarEdicion() {
        _edicionState.update {
            it.copy(
                visible = false,
                errorNombre = null,
                errorPassword = null,
                nuevaPassword = ""
            )
        }
    }

    fun onNombreChange(valor: String) {
        _edicionState.update { it.copy(nombre = valor, errorNombre = null) }
    }

    fun onRolChange(rol: String) {
        _edicionState.update { actual ->
            if (actual.esCuentaPropia) actual else actual.copy(rolSeleccionado = rol)
        }
    }

    fun onNuevaPasswordChange(valor: String) {
        _edicionState.update { it.copy(nuevaPassword = valor, errorPassword = null) }
    }

    fun guardarEdicion() {
        val s = _edicionState.value
        val nombreLimpio = s.nombre.trim()
        val passLimpia = s.nuevaPassword.trim()

        val errorNombre = when {
            nombreLimpio.isEmpty() -> "El nombre completo es obligatorio"
            nombreLimpio.length < 3 -> "Ingrese al menos 3 caracteres"
            else -> null
        }

        val errorPassword = if (passLimpia.isNotEmpty() && passLimpia.length < 4) {
            "La contraseña debe tener mínimo 4 caracteres"
        } else {
            null
        }

        if (errorNombre != null || errorPassword != null) {
            _edicionState.update {
                it.copy(errorNombre = errorNombre, errorPassword = errorPassword)
            }
            return
        }

        _edicionState.update { it.copy(guardando = true) }

        viewModelScope.launch {
            val rolFinal = if (s.esCuentaPropia) s.rolOriginal else s.rolSeleccionado
            val perfil = PerfilAcceso.desdeRol(rolFinal)
            usuarioRepository.actualizarUsuarioPorEmail(
                email = s.email,
                nuevoNombre = nombreLimpio,
                nuevoPuesto = perfil.tituloPuesto,
                nuevoRol = perfil.codigoRol,
                nuevaPassword = passLimpia.takeIf { it.isNotEmpty() }
            )
            _edicionState.value = EditarUsuarioAdminState(
                mensajeExito = "Usuario '$nombreLimpio' actualizado como ${perfil.tituloPuesto}."
            )
        }
    }

    fun solicitarDesactivar(usuario: Usuario, emailActual: String = RetrofitClient.emailSesionActual.orEmpty()) {
        if (emailActual.isNotBlank() && usuario.email.equals(emailActual.trim(), ignoreCase = true)) {
            _edicionState.update {
                it.copy(mensajeError = "No puedes desactivar tu propia cuenta activa.")
            }
            return
        }
        _edicionState.update { it.copy(usuarioAEliminar = usuario) }
    }

    fun cancelarDesactivar() {
        _edicionState.update { it.copy(usuarioAEliminar = null) }
    }

    fun confirmarDesactivar() {
        val objetivo = _edicionState.value.usuarioAEliminar ?: return
        _edicionState.update { it.copy(guardando = true) }
        viewModelScope.launch {
            if (objetivo.rol.equals("Admin", ignoreCase = true) &&
                usuarioRepository.contarAdminsActivos() <= 1
            ) {
                _edicionState.update {
                    it.copy(
                        guardando = false,
                        usuarioAEliminar = null,
                        mensajeError = "Debe permanecer al menos un Administrador activo en el sistema."
                    )
                }
                return@launch
            }

            usuarioRepository.desactivarUsuario(objetivo.email)
            _edicionState.value = EditarUsuarioAdminState(
                mensajeExito = "Usuario '${objetivo.nombre}' desactivado correctamente (historial preservado)."
            )
        }
    }

    fun consumirMensajeExito() {
        _edicionState.update { it.copy(mensajeExito = null, mensajeError = null) }
    }
}
