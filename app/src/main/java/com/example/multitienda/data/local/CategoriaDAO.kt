package com.example.multitienda.data.local

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import com.example.multitienda.modelo.Categoria
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoriaDAO {

    @Query("SELECT * FROM categorias ORDER BY nombre ASC")
    fun listarCategorias(): Flow<List<Categoria>>

    @Query("SELECT * FROM categorias WHERE LOWER(nombre) = LOWER(:nombre) LIMIT 1")
    suspend fun obtenerPorNombre(nombre: String): Categoria?

    @Query("SELECT * FROM categorias WHERE id = :id LIMIT 1")
    suspend fun obtenerPorId(id: Int): Categoria?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertar(categoria: Categoria): Long

    @Update
    suspend fun actualizar(categoria: Categoria)

    @Delete
    suspend fun eliminar(categoria: Categoria)

    @Query("SELECT COUNT(*) FROM categorias")
    suspend fun contarCategorias(): Int
}
