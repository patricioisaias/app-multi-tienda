package com.example.multitienda.modelo

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Entidad Room que representa la tabla "usuarios".
 * Incluye bandera [activo] para desactivación lógica (soft delete) sin perder
 * trazabilidad de movimientos ni auditorías históricas.
 */
@Entity(tableName = "usuarios")
data class Usuario(
    @PrimaryKey val email: String,
    val nombre: String,
    val puesto: String,
    val rol: String,
    val password: String,
    val activo: Boolean = true
)
