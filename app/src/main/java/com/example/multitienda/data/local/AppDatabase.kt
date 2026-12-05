package com.example.multitienda.data.local

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import com.example.multitienda.modelo.Movimiento
import com.example.multitienda.modelo.Producto
import com.example.multitienda.modelo.Usuario

@Database(
    entities = [Producto::class, Movimiento::class, Usuario::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun productoDAO(): ProductoDAO
    abstract fun movimientoDAO(): MovimientoDAO
    abstract fun usuarioDAO(): UsuarioDAO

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
                    .addMigrations(MIGRACION_2_3, MIGRACION_3_4)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCIA = instancia
                instancia
            }
        }

        /**
         * Migración real 2 -> 3: agrega la tabla "usuarios" conservando los
         * productos y movimientos que ya existían en el teléfono.
         */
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

        /**
         * Migración real 3 -> 4: agrega campos de solicitud/acreditación en "movimientos"
         * y actualiza el rol semilla "Auditor" a "Admin".
         */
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
    }
}
