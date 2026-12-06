package com.example.multitienda.data.local

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import com.example.multitienda.modelo.Categoria
import com.example.multitienda.modelo.Movimiento
import com.example.multitienda.modelo.Producto
import com.example.multitienda.modelo.Usuario

@Database(
    entities = [Producto::class, Movimiento::class, Usuario::class, Categoria::class],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun productoDAO(): ProductoDAO
    abstract fun movimientoDAO(): MovimientoDAO
    abstract fun usuarioDAO(): UsuarioDAO
    abstract fun categoriaDAO(): CategoriaDAO

    companion object {
        @Volatile
        private var INSTANCIA: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCIA ?: synchronized(this) {
                val instancia = Room.databaseBuilder(
                    context,
                    AppDatabase::class.java,
                    "base_productos"
                )
                    .addMigrations(MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5, MIGRACION_5_6)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCIA = instancia
                instancia
            }
        }

        private val MIGRACION_2_3 = object : Migration(2, 3) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare(
                    """
                    CREATE TABLE IF NOT EXISTS `usuarios` (
                        `email` TEXT NOT NULL,
                        `nombre` TEXT NOT NULL,
                        `puesto` TEXT NOT NULL,
                        `rol` TEXT NOT NULL,
                        `password` TEXT NOT NULL,
                        PRIMARY KEY(`email`)
                    )
                    """.trimIndent()
                ).use { it.step() }
            }
        }

        private val MIGRACION_3_4 = object : Migration(3, 4) {
            override suspend fun migrate(connection: SQLiteConnection) {
                val sentencias = listOf(
                    "ALTER TABLE `movimientos` ADD COLUMN `estado` TEXT NOT NULL DEFAULT 'ACREDITADO'",
                    "ALTER TABLE `movimientos` ADD COLUMN `solicitante` TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE `movimientos` ADD COLUMN `aprobadoPor` TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE `movimientos` ADD COLUMN `cantidadSolicitada` INTEGER NOT NULL DEFAULT 0",
                    "UPDATE `usuarios` SET `rol` = 'Admin', `puesto` = 'Administrador' WHERE `rol` = 'Auditor'",
                    "INSERT OR IGNORE INTO `usuarios` (`email`, `nombre`, `puesto`, `rol`, `password`) VALUES ('admin@bexai.cl', 'Sofía Morales', 'Administrador', 'Admin', '1234')"
                )
                sentencias.forEach { sql ->
                    connection.prepare(sql).use { it.step() }
                }
            }
        }

        /**
         * Migración real 4 -> 5:
         * - Agrega tabla `categorias` persistente.
         * - Agrega `activo` (soft delete) en `usuarios`.
         * - Agrega `sucursal` en `productos` para analítica real por sucursal.
         */
        private val MIGRACION_4_5 = object : Migration(4, 5) {
            override suspend fun migrate(connection: SQLiteConnection) {
                val sentencias = listOf(
                    """
                    CREATE TABLE IF NOT EXISTS `categorias` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nombre` TEXT NOT NULL,
                        `descripcion` TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent(),
                    "ALTER TABLE `usuarios` ADD COLUMN `activo` INTEGER NOT NULL DEFAULT 1",
                    "ALTER TABLE `productos` ADD COLUMN `sucursal` TEXT NOT NULL DEFAULT 'Bodega Pudahuel (Central)'"
                )
                sentencias.forEach { sql ->
                    connection.prepare(sql).use { it.step() }
                }
            }
        }

        /**
         * Migración real 5 -> 6:
         * - Agrega `imagenUrl` en `productos` para fotografías 1:1 del catálogo.
         * - Agrega auditoría completa en `movimientos` (`productoNombre`, `stockAnterior`, `stockNuevo`).
         */
        private val MIGRACION_5_6 = object : Migration(5, 6) {
            override suspend fun migrate(connection: SQLiteConnection) {
                val sentencias = listOf(
                    "ALTER TABLE `productos` ADD COLUMN `imagenUrl` TEXT",
                    "ALTER TABLE `movimientos` ADD COLUMN `productoNombre` TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE `movimientos` ADD COLUMN `stockAnterior` INTEGER NOT NULL DEFAULT 0",
                    "ALTER TABLE `movimientos` ADD COLUMN `stockNuevo` INTEGER NOT NULL DEFAULT 0"
                )
                sentencias.forEach { sql ->
                    connection.prepare(sql).use { it.step() }
                }
            }
        }
    }
}
