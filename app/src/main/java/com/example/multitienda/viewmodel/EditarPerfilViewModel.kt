package com.example.multitienda.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.multitienda.modelo.PerfilAcceso
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
 * ViewModel dedicado a la modificación del perfil del usuario activo (Fase 2 - Angelo).
 * Valida cambios de nombre, rol polimórfico y cambio opcional de contraseña.
 */
class EditarPerfilViewModel : ViewModel() {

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

    fun onRolChange(rol: String) {
        _state.update { it.copy(rolSeleccionado = rol) }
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
            delay(300)
            val perfilNuevo = PerfilAcceso.desdeRol(s.rolSeleccionado)

            // Sincronizar cambios con el directorio de usuarios en memoria para sesiones futuras
            sincronizarDirectorioUsuarios(
                nuevoNombre = nombreLimpio,
                perfilNuevo = perfilNuevo,
                nuevaPassword = if (intentaCambiarPass) nuevaPass else null
            )

            nombreOriginal = nombreLimpio
            rolOriginal = perfilNuevo.codigoRol

            onPerfilActualizado(nombreLimpio, perfilNuevo.tituloPuesto)

            val detallePass = if (intentaCambiarPass) "\n• Contraseña actualizada correctamente." else ""
            _state.update {
                it.copy(
                    isLoading = false,
                    guardadoExitoso = true,
                    nuevaPassword = "",
                    confirmarPassword = "",
                    mensajeResumen = "Perfil actualizado para $nombreLimpio.\n• Rol activo: ${perfilNuevo.tituloPuesto} (Nivel ${perfilNuevo.nivelAcceso}).$detallePass"
                )
            }
        }
    }

    private fun sincronizarDirectorioUsuarios(
        nuevoNombre: String,
        perfilNuevo: PerfilAcceso,
        nuevaPassword: String?
    ) {
        try {
            val emailsBase = listOf(
                "test1@bexai.cl",
                "test2@bexai.cl",
                "test3@bexai.cl",
                "test4@bexai.cl",
                "operador@bexai.cl",
                "bodega@bexai.cl",
                "gerente@bexai.cl",
                "auditor@bexai.cl"
            )
            emailsBase.forEach { email ->
                val existente = DirectorioUsuariosMem.buscarPorEmail(email)
                if (existente != null &&
                    existente.nombre.equals(nombreOriginal, ignoreCase = true) &&
                    existente.rol.equals(rolOriginal, ignoreCase = true)
                ) {
                    DirectorioUsuariosMem.registrarCuenta(
                        email = email,
                        credenciales = existente.copy(
                            nombre = nuevoNombre,
                            puesto = perfilNuevo.tituloPuesto,
                            rol = perfilNuevo.codigoRol,
                            passwordPropia = nuevaPassword ?: existente.passwordPropia
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Manejo seguro: la actualización de la sesión activa continúa normalmente
        }
    }

    fun consumirGuardadoExitoso() {
        _state.update { it.copy(guardadoExitoso = false) }
    }
}
