package com.example.multitienda.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.multitienda.data.local.AppDatabase
import com.example.multitienda.data.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecuperarPasswordUiState(
    val email: String = "",
    val nuevaPassword: String = "",
    val confirmarPassword: String = "",
    val errorEmail: String? = null,
    val errorPassword: String? = null,
    val errorConfirmar: String? = null,
    val isLoading: Boolean = false,
    val actualizado: Boolean = false
)

/**
 * ViewModel de recuperación de contraseña (Fase 2).
 *
 * Valida el correo y la nueva clave en el ViewModel y persiste el cambio en
 * la tabla Room "usuarios" mediante UsuarioRepository.actualizarPassword().
 */
class RecuperarPasswordViewModel @JvmOverloads constructor(
    application: Application,
    private val usuarioRepository: UsuarioRepository = UsuarioRepository(
        AppDatabase.getDatabase(application).usuarioDAO()
    )
) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(RecuperarPasswordUiState())
    val state: StateFlow<RecuperarPasswordUiState> = _state.asStateFlow()

    fun onEmailChange(valor: String) {
        _state.update { it.copy(email = valor, errorEmail = null) }
    }

    fun onNuevaPasswordChange(valor: String) {
        _state.update { it.copy(nuevaPassword = valor, errorPassword = null) }
    }

    fun onConfirmarPasswordChange(valor: String) {
        _state.update { it.copy(confirmarPassword = valor, errorConfirmar = null) }
    }

    fun recuperar() {
        val s = _state.value
        val email = s.email.trim().lowercase()
        val nueva = s.nuevaPassword.trim()
        val confirmar = s.confirmarPassword.trim()

        val errorEmail = when {
            email.isEmpty() -> "El correo es obligatorio"
            !email.contains("@") || !email.contains(".") -> "Ingrese un correo electrónico válido"
            else -> null
        }

        val errorPassword = when {
            nueva.isEmpty() -> "La nueva contraseña es obligatoria"
            nueva.length < 4 -> "La contraseña debe tener mínimo 4 caracteres"
            else -> null
        }

        val errorConfirmar = when {
            confirmar.isEmpty() -> "Confirme la nueva contraseña"
            confirmar != nueva -> "Las contraseñas no coinciden"
            else -> null
        }

        if (listOf(errorEmail, errorPassword, errorConfirmar).any { it != null }) {
            _state.update {
                it.copy(
                    errorEmail = errorEmail,
                    errorPassword = errorPassword,
                    errorConfirmar = errorConfirmar
                )
            }
            return
        }

        _state.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            val actualizado = usuarioRepository.actualizarPassword(email, nueva)
            if (!actualizado) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorEmail = "No existe una cuenta registrada con este correo"
                    )
                }
                return@launch
            }
            _state.update { it.copy(isLoading = false, actualizado = true) }
        }
    }

    fun consumirActualizado() {
        _state.value = RecuperarPasswordUiState()
    }
}
