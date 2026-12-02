package com.example.multitienda.data.repository

import com.example.multitienda.data.local.UsuarioDAO
import com.example.multitienda.modelo.Usuario
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio de usuarios (IE 2.3.1).
 *
 * Es la única fuente de verdad entre la tabla Room "usuarios" y los
 * ViewModels de autenticación, registro y recuperación de contraseña.
 */
class UsuarioRepository(private val dao: UsuarioDAO) {

    val usuarios: Flow<List<Usuario>> = dao.listarUsuarios()

    suspend fun obtenerPorEmail(email: String): Usuario? =
        dao.obtenerPorEmail(email.trim().lowercase())

    suspend fun registrar(usuario: Usuario) = dao.insertar(usuario)

    /**
     * Actualiza la contraseña de un usuario ya registrado.
     * Devuelve false si el correo no existe en la tabla.
     */
    suspend fun actualizarPassword(email: String, nuevaPassword: String): Boolean =
        dao.actualizarPassword(email.trim().lowercase(), nuevaPassword) > 0

    /**
     * Siembra los 4 roles del sistema la primera vez que se abre la app,
     * replicando el patrón de ProductoRepository.sembrarSiVacio().
     */
    suspend fun sembrarSiVacio() {
        if (dao.contarUsuarios() == 0) {
            dao.insertarTodos(usuariosDeEjemplo)
        }
    }

    companion object {
        /**
         * Semilla inicial de los 4 roles. Cada rol queda accesible por su
         * correo "testN@bexai.cl" y por su alias descriptivo, tal como se
         * documenta en la guía de estudio del equipo.
         */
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
                puesto = "Auditor de Calidad",
                rol = "Auditor",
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
                email = "auditor@bexai.cl",
                nombre = "Sofía Morales",
                puesto = "Auditor de Calidad",
                rol = "Auditor",
                password = "1234"
            )
        )
    }
}
