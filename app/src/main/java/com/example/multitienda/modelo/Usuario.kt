package com.example.multitienda.modelo

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Entidad Room que representa la tabla "usuarios" (IE 2.3.1).
 *
 * Persiste de forma real en SQLite a los 4 roles del sistema, a los usuarios
 * que se registran desde RegistroUsuarioScreen y a los que cambian su clave
 * en la Fase 2 (recuperación de contraseña).
 *
 * Se usa el correo como llave primaria porque todas las operaciones de
 * autenticación y recuperación se resuelven por email.
 */
@Entity(tableName = "usuarios")
data class Usuario(
    @PrimaryKey val email: String,
    val nombre: String,
    val puesto: String,
    val rol: String,
    val password: String
)
