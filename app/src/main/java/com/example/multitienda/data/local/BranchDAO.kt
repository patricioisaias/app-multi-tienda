package com.example.multitienda.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.example.multitienda.modelo.Branch
import kotlinx.coroutines.flow.Flow

@Dao
interface BranchDAO {

    @Query("SELECT * FROM branches ORDER BY id ASC")
    fun listarSucursales(): Flow<List<Branch>>

    @Query("SELECT * FROM branches WHERE habilitada = 1 ORDER BY id ASC")
    fun listarHabilitadas(): Flow<List<Branch>>

    @Query("SELECT * FROM branches WHERE id = :id LIMIT 1")
    suspend fun obtenerPorId(id: String): Branch?

    @Query("SELECT * FROM branches WHERE LOWER(nombre) = LOWER(:nombre) LIMIT 1")
    suspend fun obtenerPorNombre(nombre: String): Branch?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarOActualizar(branch: Branch)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarSiNoExiste(branches: List<Branch>)

    @Query("UPDATE branches SET habilitada = :habilitada WHERE id = :id")
    suspend fun actualizarEstado(id: String, habilitada: Boolean)
}
