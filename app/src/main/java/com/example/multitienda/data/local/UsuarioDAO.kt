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

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarTodos(usuarios: List<Usuario>)

    @Query("SELECT * FROM usuarios WHERE email = :email LIMIT 1")
    suspend fun obtenerPorEmail(email: String): Usuario?

    @Query("SELECT * FROM usuarios WHERE activo = 1 ORDER BY nombre ASC")
    fun listarUsuarios(): Flow<List<Usuario>>

    @Query("UPDATE usuarios SET password = :nuevaPassword WHERE email = :email AND activo = 1")
    suspend fun actualizarPassword(email: String, nuevaPassword: String): Int

    @Query(
        """
        UPDATE usuarios
        SET nombre = :nuevoNombre,
            puesto = :nuevoPuesto,
            rol = :nuevoRol,
            password = COALESCE(:nuevaPassword, password)
        WHERE nombre = :nombreOriginal AND rol = :rolOriginal AND activo = 1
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
        WHERE email = :email AND activo = 1
        """
    )
    suspend fun actualizarPorEmail(
        email: String,
        nuevoNombre: String,
        nuevoPuesto: String,
        nuevoRol: String,
        nuevaPassword: String?
    ): Int

    @Query("UPDATE usuarios SET activo = 0 WHERE email = :email")
    suspend fun desactivarPorEmail(email: String): Int

    @Query("SELECT COUNT(*) FROM usuarios WHERE activo = 1 AND LOWER(rol) = 'admin'")
    suspend fun contarAdminsActivos(): Int

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contarUsuarios(): Int
}
