package com.example.multitienda.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.example.multitienda.modelo.Usuario
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDAO {

    @Insert
    suspend fun insertar(usuario: Usuario)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarOActualizar(usuario: Usuario)

    /**
     * Inserción idempotente usada por la semilla inicial: si la tabla ya
     * contiene los correos, no lanza excepción ni duplica filas.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarTodos(usuarios: List<Usuario>)

    @Query("SELECT * FROM usuarios WHERE email = :email LIMIT 1")
    suspend fun obtenerPorEmail(email: String): Usuario?

    @Query("SELECT * FROM usuarios ORDER BY nombre ASC")
    fun listarUsuarios(): Flow<List<Usuario>>

    @Query("UPDATE usuarios SET password = :nuevaPassword WHERE email = :email")
    suspend fun actualizarPassword(email: String, nuevaPassword: String): Int

    /**
     * Actualiza nombre, puesto y rol del usuario (y opcionalmente su clave)
     * en todas las cuentas que coincidan con el nombre y rol originales.
     * Se usa desde la pantalla "Editar Mi Perfil".
     */
    @Query(
        """
        UPDATE usuarios
        SET nombre = :nuevoNombre,
            puesto = :nuevoPuesto,
            rol = :nuevoRol,
            password = COALESCE(:nuevaPassword, password)
        WHERE nombre = :nombreOriginal AND rol = :rolOriginal
        """
    )
    suspend fun actualizarPerfil(
        nombreOriginal: String,
        rolOriginal: String,
        nuevoNombre: String,
        nuevoPuesto: String,
        nuevoRol: String,
        nuevaPassword: String?
    ): Int

    @Query(
        """
        UPDATE usuarios
        SET nombre = :nuevoNombre,
            puesto = :nuevoPuesto,
            rol = :nuevoRol,
            password = COALESCE(:nuevaPassword, password)
        WHERE email = :email
        """
    )
    suspend fun actualizarPorEmail(
        email: String,
        nuevoNombre: String,
        nuevoPuesto: String,
        nuevoRol: String,
        nuevaPassword: String?
    ): Int

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contarUsuarios(): Int
}
