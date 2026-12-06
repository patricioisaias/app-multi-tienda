package com.example.multitienda.data.local

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import com.example.multitienda.modelo.Branch
import com.example.multitienda.modelo.BranchInventory
import com.example.multitienda.modelo.Categoria
import com.example.multitienda.modelo.Movimiento
import com.example.multitienda.modelo.Producto
import com.example.multitienda.modelo.Usuario

@Database(
    entities = [
        Producto::class,
        Movimiento::class,
        Usuario::class,
        Categoria::class,
        Branch::class,
        BranchInventory::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun productoDAO(): ProductoDAO
    abstract fun movimientoDAO(): MovimientoDAO
    abstract fun usuarioDAO(): UsuarioDAO
    abstract fun categoriaDAO(): CategoriaDAO
    abstract fun branchDAO(): BranchDAO
    abstract fun branchInventoryDAO(): BranchInventoryDAO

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
                    .addMigrations(MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5, MIGRACION_5_6, MIGRACION_6_7)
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

        /**
         * Migración segura 6 -> 7 (Inventario independiente por sucursal + marca Open Food Facts):
         * - Agrega `marca` en `productos` (catálogo compartido).
         * - Crea tabla `branches` con las 4 sucursales oficiales.
         * - Crea tabla `branch_inventory` con FKs y restricción UNIQUE(productoId, sucursalId).
         * - Reconcilia los registros existentes de `productos` creando EXACTAMENTE 1 fila en
         *   `branch_inventory` para la sucursal que el producto ya tenía asignada, sin duplicar
         *   productos ni inventar existencias para otras sucursales.
         * - Agrega `sucursalId` en `movimientos` y reconcilia los registros históricos.
         */
        private val MIGRACION_6_7 = object : Migration(6, 7) {
            override suspend fun migrate(connection: SQLiteConnection) {
                val ahora = System.currentTimeMillis()
                val sentencias = listOf(
                    "ALTER TABLE `productos` ADD COLUMN `marca` TEXT NOT NULL DEFAULT ''",
                    "ALTER TABLE `movimientos` ADD COLUMN `sucursalId` TEXT NOT NULL DEFAULT ''",
                    """
                    CREATE TABLE IF NOT EXISTS `branches` (
                        `id` TEXT NOT NULL,
                        `nombre` TEXT NOT NULL,
                        `direccion` TEXT NOT NULL,
                        `tipo` TEXT NOT NULL,
                        `habilitada` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_branches_nombre` ON `branches` (`nombre`)",
                    "INSERT OR IGNORE INTO `branches` (`id`, `nombre`, `direccion`, `tipo`, `habilitada`) VALUES ('T-01', 'Bodega Pudahuel (Central)', 'Parque Enea #1240', 'Bodega Principal', 1)",
                    "INSERT OR IGNORE INTO `branches` (`id`, `nombre`, `direccion`, `tipo`, `habilitada`) VALUES ('T-02', 'Sucursal Santiago Centro', 'Av. Libertador B. O''Higgins #450', 'Tienda Retail', 1)",
                    "INSERT OR IGNORE INTO `branches` (`id`, `nombre`, `direccion`, `tipo`, `habilitada`) VALUES ('T-03', 'Tienda Providencia', 'Av. Providencia #1890', 'Tienda Retail', 1)",
                    "INSERT OR IGNORE INTO `branches` (`id`, `nombre`, `direccion`, `tipo`, `habilitada`) VALUES ('T-04', 'Bodega Logística Sur', 'Camino Nos #500, San Bernardo', 'Bodega Satélite', 1)",
                    """
                    CREATE TABLE IF NOT EXISTS `branch_inventory` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `productoId` INTEGER NOT NULL,
                        `sucursalId` TEXT NOT NULL,
                        `stockActual` INTEGER NOT NULL,
                        `stockMinimo` INTEGER NOT NULL,
                        `fechaActualizacion` INTEGER NOT NULL,
                        FOREIGN KEY(`productoId`) REFERENCES `productos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`sucursalId`) REFERENCES `branches`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_branch_inventory_productoId_sucursalId` ON `branch_inventory` (`productoId`, `sucursalId`)",
                    "CREATE INDEX IF NOT EXISTS `index_branch_inventory_productoId` ON `branch_inventory` (`productoId`)",
                    "CREATE INDEX IF NOT EXISTS `index_branch_inventory_sucursalId` ON `branch_inventory` (`sucursalId`)",
                    """
                    INSERT OR IGNORE INTO `branch_inventory` (`productoId`, `sucursalId`, `stockActual`, `stockMinimo`, `fechaActualizacion`)
                    SELECT
                        p.`id`,
                        CASE
                            WHEN p.`sucursal` LIKE '%Santiago%' THEN 'T-02'
                            WHEN p.`sucursal` LIKE '%Providencia%' THEN 'T-03'
                            WHEN p.`sucursal` LIKE '%Sur%' OR p.`sucursal` LIKE '%Bernardo%' THEN 'T-04'
                            ELSE 'T-01'
                        END,
                        p.`stock`,
                        p.`stockMinimo`,
                        $ahora
                    FROM `productos` p
                    """.trimIndent(),
                    """
                    UPDATE `movimientos`
                    SET `sucursalId` = CASE
                        WHEN `tienda` LIKE '%Santiago%' THEN 'T-02'
                        WHEN `tienda` LIKE '%Providencia%' THEN 'T-03'
                        WHEN `tienda` LIKE '%Sur%' OR `tienda` LIKE '%Bernardo%' THEN 'T-04'
                        ELSE 'T-01'
                    END
                    WHERE `sucursalId` = ''
                    """.trimIndent()
                )
                sentencias.forEach { sql ->
                    connection.prepare(sql).use { it.step() }
                }
            }
        }
    }
}
