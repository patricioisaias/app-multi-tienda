package com.example.multitienda.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.multitienda.data.local.AppDatabase
import com.example.multitienda.data.remote.RetrofitClient
import com.example.multitienda.data.repository.ResultadoAutenticacion
import com.example.multitienda.data.repository.UsuarioRepository
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.Usuario
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "test1@bexai.cl",
    val password: String = "1234",
    val rolSeleccionado: String = "Operador",
    val errorEmail: String? = null,
    val errorPassword: String? = null,
    val isLoading: Boolean = false
)

data class RegistroUiState(
    val nombre: String = "",
    val email: String = "",
    val password: String = "",
    val confirmarPassword: String = "",
    val rolSeleccionado: String = "Operador",
    val errorNombre: String? = null,
    val errorEmail: String? = null,
    val errorPassword: String? = null,
    val errorConfirmarPassword: String? = null,
    val isLoading: Boolean = false,
    val registroCompletado: Boolean = false
)

data class LoginCredenciales(
    val nombre: String,
    val puesto: String,
    val rol: String,
    val passwordPropia: String = "1234"
)

/**
 * ViewModel de autenticación y registro.
 *
 * Desde la Fase 1 (IE 2.3.1) los usuarios ya no viven en memoria: se leen,
 * insertan y siembran contra la tabla Room "usuarios" a través de
 * UsuarioRepository. En la Fase 2 se agregará la actualización de contraseña
 * sobre esa misma tabla.
 */
class LoginViewModel internal constructor(
    application: Application,
    private val usuarioRepository: UsuarioRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        UsuarioRepository(AppDatabase.getDatabase(application).usuarioDAO())
    )

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    private val _registroState = MutableStateFlow(RegistroUiState())
    val registroState: StateFlow<RegistroUiState> = _registroState.asStateFlow()

    private val _loginExitoso = MutableStateFlow<LoginCredenciales?>(null)
    val loginExitoso: StateFlow<LoginCredenciales?> = _loginExitoso.asStateFlow()

    init {
        viewModelScope.launch {
            usuarioRepository.sembrarSiVacio()
        }
    }

    fun onEmailChange(valor: String) {
        _state.update { it.copy(email = valor, errorEmail = null) }
    }

    fun onPasswordChange(valor: String) {
        _state.update { it.copy(password = valor, errorPassword = null) }
    }

    fun seleccionarPerfilRapido(rol: String) {
        val (email, pass) = when (rol) {
            "Operador" -> "test1@bexai.cl" to "1234"
            "Bodega" -> "test2@bexai.cl" to "1234"
            "Admin" -> "test4@bexai.cl" to "1234"
            "Gerencial" -> "test3@bexai.cl" to "1234"
            else -> "" to ""
        }
        _state.update {
            it.copy(
                rolSeleccionado = rol,
                email = email,
                password = pass,
                errorEmail = null,
                errorPassword = null
            )
        }
    }

    fun login() {
        val s = _state.value
        val email = s.email.trim().lowercase()
        val password = s.password.trim()

        val errorEmail = when {
            email.isEmpty() -> "El correo es obligatorio"
            !email.contains("@") -> "Correo inválido"
            else -> null
        }
        val errorPassword = if (password.isEmpty()) "La contraseña es obligatoria" else null

        if (errorEmail != null || errorPassword != null) {
            _state.update { it.copy(errorEmail = errorEmail, errorPassword = errorPassword) }
            return
        }

        _state.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            when (val resultado = usuarioRepository.autenticar(email, password)) {
                is ResultadoAutenticacion.UsuarioNoRegistrado -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorEmail = "Usuario no registrado",
                            errorPassword = null
                        )
                    }
                }

                is ResultadoAutenticacion.PasswordIncorrecta -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorEmail = null,
                            errorPassword = "Contraseña incorrecta"
                        )
                    }
                }

                is ResultadoAutenticacion.CuentaDesactivada -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorEmail = "Esta cuenta fue desactivada por un Administrador",
                            errorPassword = null
                        )
                    }
                }

                is ResultadoAutenticacion.Exito -> {
                    delay(250)
                    RetrofitClient.configurarSesion(
                        rol = resultado.usuario.rol,
                        email = resultado.usuario.email
                    )
                    _state.update { it.copy(isLoading = false) }
                    _loginExitoso.value = resultado.usuario.aCredenciales()
                }
            }
        }
    }

    // ==========================================
    // LÓGICA DE REGISTRO DE USUARIOS (FASE 2)
    // ==========================================

    fun onRegistroNombreChange(valor: String) {
        _registroState.update { it.copy(nombre = valor, errorNombre = null) }
    }

    fun onRegistroEmailChange(valor: String) {
        _registroState.update { it.copy(email = valor, errorEmail = null) }
    }

    fun onRegistroPasswordChange(valor: String) {
        _registroState.update { it.copy(password = valor, errorPassword = null) }
    }

    fun onRegistroConfirmarPasswordChange(valor: String) {
        _registroState.update { it.copy(confirmarPassword = valor, errorConfirmarPassword = null) }
    }

    fun onRegistroRolChange(rol: String) {
        _registroState.update { it.copy(rolSeleccionado = rol) }
    }

    fun registrarUsuario() {
        val r = _registroState.value
        val nombre = r.nombre.trim()
        val email = r.email.trim().lowercase()
        val pass = r.password.trim()
        val confirmar = r.confirmarPassword.trim()

        val errorNombre = when {
            nombre.isEmpty() -> "El nombre completo es obligatorio"
            nombre.length < 3 -> "Ingrese al menos 3 caracteres"
            else -> null
        }

        val errorEmail = when {
            email.isEmpty() -> "El correo es obligatorio"
            !email.contains("@") || !email.contains(".") -> "Ingrese un correo electrónico válido"
            else -> null
        }

        val errorPass = when {
            pass.isEmpty() -> "La contraseña es obligatoria"
            pass.length < 4 -> "La contraseña debe tener mínimo 4 caracteres"
            else -> null
        }

        val errorConfirmar = when {
            confirmar.isEmpty() -> "Confirme su contraseña"
            confirmar != pass -> "Las contraseñas no coinciden"
            else -> null
        }

        if (listOf(errorNombre, errorEmail, errorPass, errorConfirmar).any { it != null }) {
            _registroState.update {
                it.copy(
                    errorNombre = errorNombre,
                    errorEmail = errorEmail,
                    errorPassword = errorPass,
                    errorConfirmarPassword = errorConfirmar
                )
            }
            return
        }

        _registroState.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            if (usuarioRepository.obtenerPorEmail(email) != null) {
                _registroState.update {
                    it.copy(
                        isLoading = false,
                        errorEmail = "Ya existe una cuenta registrada con este correo"
                    )
                }
                return@launch
            }

            // Resolución polimórfica del puesto según el rol elegido
            val perfil = PerfilAcceso.desdeRol(r.rolSeleccionado)
            usuarioRepository.registrar(
                Usuario(
                    email = email,
                    nombre = nombre,
                    puesto = perfil.tituloPuesto,
                    rol = perfil.codigoRol,
                    password = pass
                )
            )

            delay(400)
            _registroState.update {
                it.copy(
                    isLoading = false,
                    registroCompletado = true
                )
            }
        }
    }

    fun consumirRegistroCompletado() {
        _registroState.value = RegistroUiState()
    }

    fun consumirLogin() {
        _loginExitoso.value = null
    }
}

private fun Usuario.aCredenciales() = LoginCredenciales(
    nombre = nombre,
    puesto = puesto,
    rol = rol,
    passwordPropia = password
)
