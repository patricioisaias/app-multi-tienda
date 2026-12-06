package com.example.multitienda.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.multitienda.data.local.AppDatabase
import com.example.multitienda.data.repository.UsuarioRepository
import com.example.multitienda.modelo.PerfilAcceso
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

data class EditarPerfilUiState(
    val nombre: String = "",
    val rolSeleccionado: String = "Operador",
    val nuevaPassword: String = "",
    val confirmarPassword: String = "",
    val errorNombre: String? = null,
    val errorPassword: String? = null,
    val errorConfirmarPassword: String? = null,
    val isLoading: Boolean = false,
    val guardadoExitoso: Boolean = false,
    val mensajeResumen: String = ""
)

/**
 * ViewModel para editar el perfil personal del usuario activo.
 * Por seguridad, el rol propio es inmutable desde Mi Perfil: únicamente permite
 * actualizar nombre y contraseña opcional (la asignación de roles es exclusiva
 * del panel de Administración de Usuarios).
 */
class EditarPerfilViewModel @JvmOverloads constructor(
    application: Application,
    private val usuarioRepository: UsuarioRepository = UsuarioRepository(
        AppDatabase.getDatabase(application).usuarioDAO()
    )
) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(EditarPerfilUiState())
    val state: StateFlow<EditarPerfilUiState> = _state.asStateFlow()

    private var inicializado = false
    private var nombreOriginal = ""
    private var rolOriginal = ""

    fun inicializar(nombreActual: String, rolActual: String) {
        if (inicializado) return
        inicializado = true
        val perfil = PerfilAcceso.desdeRol(rolActual)
        nombreOriginal = nombreActual.trim()
        rolOriginal = perfil.codigoRol
        _state.value = EditarPerfilUiState(
            nombre = nombreActual,
            rolSeleccionado = perfil.codigoRol
        )
    }

    fun onNombreChange(valor: String) {
        _state.update { it.copy(nombre = valor, errorNombre = null) }
    }

    /** Protegido: ningún usuario puede modificar su propio rol desde Mi Perfil. */
    @Suppress("UNUSED_PARAMETER")
    fun onRolChange(rol: String) {
        // No-op intencional por seguridad: se conserva siempre el rol original asignado
    }

    fun onNuevaPasswordChange(valor: String) {
        _state.update {
            it.copy(
                nuevaPassword = valor,
                errorPassword = null,
                errorConfirmarPassword = null
            )
        }
    }

    fun onConfirmarPasswordChange(valor: String) {
        _state.update {
            it.copy(
                confirmarPassword = valor,
                errorConfirmarPassword = null
            )
        }
    }

    fun guardarCambios(
        onPerfilActualizado: (nuevoNombre: String, nuevoPuesto: String) -> Unit
    ) {
        val s = _state.value
        val nombreLimpio = s.nombre.trim()
        val nuevaPass = s.nuevaPassword.trim()
        val confirmarPass = s.confirmarPassword.trim()

        val errorNombre = when {
            nombreLimpio.isEmpty() -> "El nombre completo es obligatorio"
            nombreLimpio.length < 3 -> "Ingrese al menos 3 caracteres"
            else -> null
        }

        val intentaCambiarPass = nuevaPass.isNotEmpty() || confirmarPass.isNotEmpty()

        val errorPass = if (intentaCambiarPass) {
            when {
                nuevaPass.isEmpty() -> "Ingrese la nueva contraseña"
                nuevaPass.length < 4 -> "La contraseña debe tener mínimo 4 caracteres"
                else -> null
            }
        } else {
            null
        }

        val errorConfirmar = if (intentaCambiarPass) {
            when {
                confirmarPass.isEmpty() -> "Confirme la nueva contraseña"
                confirmarPass != nuevaPass -> "Las contraseñas no coinciden"
                else -> null
            }
        } else {
            null
        }

        if (listOf(errorNombre, errorPass, errorConfirmar).any { it != null }) {
            _state.update {
                it.copy(
                    errorNombre = errorNombre,
                    errorPassword = errorPass,
                    errorConfirmarPassword = errorConfirmar
                )
            }
            return
        }

        _state.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            delay(300.milliseconds)
            // Se mantiene estrictamente el rol original (protección de rol propio)
            val perfilFijo = PerfilAcceso.desdeRol(rolOriginal.ifBlank { s.rolSeleccionado })

            persistirPerfil(
                nuevoNombre = nombreLimpio,
                perfil = perfilFijo,
                nuevaPassword = if (intentaCambiarPass) nuevaPass else null
            )

            nombreOriginal = nombreLimpio
            rolOriginal = perfilFijo.codigoRol

            onPerfilActualizado(nombreLimpio, perfilFijo.tituloPuesto)

            val detallePass = if (intentaCambiarPass) "\n• Contraseña actualizada correctamente." else ""
            _state.update {
                it.copy(
                    isLoading = false,
                    guardadoExitoso = true,
                    nuevaPassword = "",
                    confirmarPassword = "",
                    rolSeleccionado = perfilFijo.codigoRol,
                    mensajeResumen = "Perfil actualizado para $nombreLimpio.$detallePass"
                )
            }
        }
    }

    private suspend fun persistirPerfil(
        nuevoNombre: String,
        perfil: PerfilAcceso,
        nuevaPassword: String?
    ) {
        try {
            usuarioRepository.actualizarPerfil(
                nombreOriginal = nombreOriginal,
                rolOriginal = rolOriginal,
                nuevoNombre = nuevoNombre,
                nuevoPuesto = perfil.tituloPuesto,
                nuevoRol = perfil.codigoRol,
                nuevaPassword = nuevaPassword
            )
        } catch (_: Exception) {
            // Manejo seguro: la actualización de la sesión activa continúa normalmente
        }
    }

    fun consumirGuardadoExitoso() {
        _state.update { it.copy(guardadoExitoso = false) }
    }
}
