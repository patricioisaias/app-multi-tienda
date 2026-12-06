package com.example.multitienda.data.repository

import com.example.multitienda.data.local.UsuarioDAO
import com.example.multitienda.data.remote.ActualizarPerfilRequestDto
import com.example.multitienda.data.remote.LoginRequestDto
import com.example.multitienda.data.remote.RecuperarPasswordRequestDto
import com.example.multitienda.data.remote.RegistroUsuarioRequestDto
import com.example.multitienda.data.remote.RetrofitClient
import com.example.multitienda.data.remote.UsuarioApiService
import com.example.multitienda.modelo.Usuario
import kotlinx.coroutines.flow.Flow

sealed class ResultadoAutenticacion {
    data class Exito(val usuario: Usuario) : ResultadoAutenticacion()
    data object UsuarioNoRegistrado : ResultadoAutenticacion()
    data object PasswordIncorrecta : ResultadoAutenticacion()
    data object CuentaDesactivada : ResultadoAutenticacion()
}

/**
 * Repositorio de usuarios con estrategia Offline-First (IE 2.3.1 + IE 3.1.2).
 *
 * Sincroniza las operaciones CRUD con el Microservicio 1 (`ms-usuarios`, puerto 8081)
 * mediante Retrofit y mantiene la tabla Room "usuarios" como caché local reactiva
 * para garantizar continuidad incluso sin conexión al backend.
 */
class UsuarioRepository(
    private val dao: UsuarioDAO,
    private val api: UsuarioApiService = RetrofitClient.usuarioApi
) {

    val usuarios: Flow<List<Usuario>> = dao.listarUsuarios()

    suspend fun obtenerPorEmail(email: String): Usuario? {
        val emailLimpio = email.trim().lowercase()
        val local = dao.obtenerPorEmail(emailLimpio)
        if (local != null) return local

        // Si no existe localmente, intentar consultar en ms-usuarios
        return try {
            val respuesta = api.obtenerUsuarioPorEmail(emailLimpio)
            val remoto = respuesta.body()
            if (respuesta.isSuccessful && remoto != null) {
                Usuario(
                    email = remoto.email.trim().lowercase(),
                    nombre = remoto.nombre,
                    puesto = remoto.puesto,
                    rol = remoto.rol,
                    password = ""
                )
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Autentica contra MS-1 (`POST /api/usuarios/login`).
     * Si el microservicio responde 200 OK, sincroniza el usuario en Room.
     * Si el microservicio no está disponible (error de red), valida contra Room (Offline-First).
     */
    suspend fun autenticar(email: String, password: String): ResultadoAutenticacion {
        val emailLimpio = email.trim().lowercase()
        val passwordLimpia = password.trim()

        try {
            val respuesta = api.login(LoginRequestDto(email = emailLimpio, password = passwordLimpia))
            if (respuesta.isSuccessful) {
                val remoto = respuesta.body()
                if (remoto != null) {
                    val usuarioSincronizado = Usuario(
                        email = remoto.email.trim().lowercase(),
                        nombre = remoto.nombre,
                        puesto = remoto.puesto,
                        rol = remoto.rol,
                        password = passwordLimpia
                    )
                    dao.guardarOActualizar(usuarioSincronizado)
                    return ResultadoAutenticacion.Exito(usuarioSincronizado)
                }
            } else if (respuesta.code() == 403) {
                return ResultadoAutenticacion.CuentaDesactivada
            } else if (respuesta.code() == 401) {
                val local = dao.obtenerPorEmail(emailLimpio)
                return if (local == null) {
                    ResultadoAutenticacion.UsuarioNoRegistrado
                } else {
                    ResultadoAutenticacion.PasswordIncorrecta
                }
            }
        } catch (_: Exception) {
            // Respaldo Offline-First: continuar con validación en Room si ms-usuarios está apagado
        }

        val cuentaLocal = dao.obtenerPorEmail(emailLimpio)
            ?: return ResultadoAutenticacion.UsuarioNoRegistrado

        if (!cuentaLocal.activo) {
            return ResultadoAutenticacion.CuentaDesactivada
        }

        return if (cuentaLocal.password == passwordLimpia) {
            ResultadoAutenticacion.Exito(cuentaLocal)
        } else {
            ResultadoAutenticacion.PasswordIncorrecta
        }
    }

    /**
     * Registra un usuario en Room y lo sincroniza con MS-1 (`POST /api/usuarios/registro`).
     */
    suspend fun registrar(usuario: Usuario) {
        val limpio = usuario.copy(email = usuario.email.trim().lowercase())
        dao.guardarOActualizar(limpio)
        try {
            api.registrarUsuario(
                RegistroUsuarioRequestDto(
                    nombre = limpio.nombre,
                    email = limpio.email,
                    password = limpio.password,
                    rol = limpio.rol,
                    puesto = limpio.puesto
                )
            )
        } catch (_: Exception) {
            // Modo Offline-First: queda persistido localmente en Room
        }
    }

    /**
     * Actualiza la contraseña en Room y sincroniza con MS-1 (`PUT /api/usuarios/recuperar`).
     */
    suspend fun actualizarPassword(email: String, nuevaPassword: String): Boolean {
        val emailLimpio = email.trim().lowercase()
        var actualizadoRemoto = false
        try {
            val respuesta = api.recuperarPassword(
                RecuperarPasswordRequestDto(
                    email = emailLimpio,
                    nuevaPassword = nuevaPassword
                )
            )
            if (respuesta.isSuccessful) {
                actualizadoRemoto = true
                respuesta.body()?.let { remoto ->
                    dao.guardarOActualizar(
                        Usuario(
                            email = remoto.email.trim().lowercase(),
                            nombre = remoto.nombre,
                            puesto = remoto.puesto,
                            rol = remoto.rol,
                            password = nuevaPassword
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Continuar con Room en modo Offline-First
        }

        val actualizadoLocal = dao.actualizarPassword(emailLimpio, nuevaPassword) > 0
        return actualizadoLocal || actualizadoRemoto
    }

    /**
     * Persiste los cambios de perfil en Room y sincroniza con MS-1 (`PUT /api/usuarios/{id}`).
     */
    suspend fun actualizarPerfil(
        nombreOriginal: String,
        rolOriginal: String,
        nuevoNombre: String,
        nuevoPuesto: String,
        nuevoRol: String,
        nuevaPassword: String?
    ): Boolean {
        val actualizadoLocal = dao.actualizarPerfil(
            nombreOriginal = nombreOriginal.trim(),
            rolOriginal = rolOriginal.trim(),
            nuevoNombre = nuevoNombre.trim(),
            nuevoPuesto = nuevoPuesto.trim(),
            nuevoRol = nuevoRol.trim(),
            nuevaPassword = nuevaPassword
        ) > 0

        try {
            val listaRemota = api.listarUsuarios().body().orEmpty()
            val coincidentes = listaRemota.filter {
                it.nombre.equals(nombreOriginal.trim(), ignoreCase = true) &&
                    it.rol.equals(rolOriginal.trim(), ignoreCase = true)
            }
            coincidentes.forEach { remoto ->
                // Endpoint seguro de edición propia: nunca altera el rol
                api.actualizarMiPerfil(
                    id = remoto.id,
                    request = ActualizarPerfilRequestDto(
                        nombre = nuevoNombre.trim(),
                        rol = rolOriginal.trim(),
                        puesto = nuevoPuesto.trim(),
                        nuevaPassword = nuevaPassword
                    )
                )
            }
        } catch (_: Exception) {
            // Continuar sin fallar si ms-usuarios está desconectado
        }

        return actualizadoLocal
    }

    /**
     * Desactivación lógica (soft delete) de un usuario en Room y MS-1 (`DELETE /api/usuarios/{id}`).
     * Preserva el historial de movimientos y auditorías asociadas al usuario.
     */
    suspend fun desactivarUsuario(email: String): Boolean {
        val emailLimpio = email.trim().lowercase()
        val desactivadoLocal = dao.desactivarPorEmail(emailLimpio) > 0

        try {
            val resp = api.obtenerUsuarioPorEmail(emailLimpio)
            val remoto = resp.body()
            if (resp.isSuccessful && remoto != null) {
                api.eliminarUsuario(remoto.id)
            }
        } catch (_: Exception) {
            // Modo Offline-First: queda desactivado en Room
        }

        return desactivadoLocal
    }

    suspend fun contarAdminsActivos(): Int = dao.contarAdminsActivos()

    /**
     * Actualiza un usuario específico por su correo (usado por el rol Administrador)
     * y sincroniza los cambios con MS-1 (`PUT /api/usuarios/{id}`).
     */
    suspend fun actualizarUsuarioPorEmail(
        email: String,
        nuevoNombre: String,
        nuevoPuesto: String,
        nuevoRol: String,
        nuevaPassword: String?
    ): Boolean {
        val emailLimpio = email.trim().lowercase()
        val actualizadoLocal = dao.actualizarPorEmail(
            email = emailLimpio,
            nuevoNombre = nuevoNombre.trim(),
            nuevoPuesto = nuevoPuesto.trim(),
            nuevoRol = nuevoRol.trim(),
            nuevaPassword = nuevaPassword?.trim()?.takeIf { it.isNotEmpty() }
        ) > 0

        try {
            val respuesta = api.obtenerUsuarioPorEmail(emailLimpio)
            val remoto = respuesta.body()
            if (respuesta.isSuccessful && remoto != null) {
                api.actualizarPerfil(
                    id = remoto.id,
                    request = ActualizarPerfilRequestDto(
                        nombre = nuevoNombre.trim(),
                        rol = nuevoRol.trim(),
                        puesto = nuevoPuesto.trim(),
                        nuevaPassword = nuevaPassword?.trim()?.takeIf { it.isNotEmpty() }
                    )
                )
            }
        } catch (_: Exception) {
            // Modo Offline-First: los cambios ya quedaron persistidos en Room
        }

        return actualizadoLocal
    }

    /**
     * Trae la lista de usuarios desde MS-1 (`GET /api/usuarios`) y actualiza la caché local Room
     * sin perder las contraseñas guardadas localmente.
     */
    suspend fun sincronizarDesdeServidor() {
        try {
            val respuesta = api.listarUsuarios()
            if (respuesta.isSuccessful) {
                respuesta.body().orEmpty().forEach { remoto ->
                    val emailLimpio = remoto.email.trim().lowercase()
                    val existente = dao.obtenerPorEmail(emailLimpio)
                    if (existente != null) {
                        dao.actualizarPorEmail(
                            email = emailLimpio,
                            nuevoNombre = remoto.nombre,
                            nuevoPuesto = remoto.puesto,
                            nuevoRol = remoto.rol,
                            nuevaPassword = null
                        )
                    } else {
                        dao.guardarOActualizar(
                            Usuario(
                                email = emailLimpio,
                                nombre = remoto.nombre,
                                puesto = remoto.puesto,
                                rol = remoto.rol,
                                password = "1234"
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Modo Offline-First: continúa usando la tabla local Room
        }
    }

    /**
     * Siembra los 4 roles del sistema en Room si la tabla está vacía.
     */
    suspend fun sembrarSiVacio() {
        if (dao.contarUsuarios() == 0) {
            dao.insertarTodos(usuariosDeEjemplo)
        }
    }

    companion object {
        val usuariosDeEjemplo = listOf(
            Usuario(
                email = "test1@bexai.cl",
                nombre = "Patricio Céspedes",
                puesto = "Operador de Terreno",
                rol = "Operador",
                password = "1234"
            ),
            Usuario(
                email = "test2@bexai.cl",
                nombre = "Daniel Aedo",
                puesto = "Encargado de Bodega",
                rol = "Bodega",
                password = "1234"
            ),
            Usuario(
                email = "test3@bexai.cl",
                nombre = "Angelo Ponce",
                puesto = "Gerencial",
                rol = "Gerencial",
                password = "1234"
            ),
            Usuario(
                email = "test4@bexai.cl",
                nombre = "Sofía Morales",
                puesto = "Administrador",
                rol = "Admin",
                password = "1234"
            ),
            Usuario(
                email = "operador@bexai.cl",
                nombre = "Patricio Céspedes",
                puesto = "Operador de Terreno",
                rol = "Operador",
                password = "1234"
            ),
            Usuario(
                email = "bodega@bexai.cl",
                nombre = "Daniel Aedo",
                puesto = "Encargado de Bodega",
                rol = "Bodega",
                password = "1234"
            ),
            Usuario(
                email = "gerente@bexai.cl",
                nombre = "Angelo Ponce",
                puesto = "Gerencial",
                rol = "Gerencial",
                password = "1234"
            ),
            Usuario(
                email = "admin@bexai.cl",
                nombre = "Sofía Morales",
                puesto = "Administrador",
                rol = "Admin",
                password = "1234"
            )
        )
    }
}
