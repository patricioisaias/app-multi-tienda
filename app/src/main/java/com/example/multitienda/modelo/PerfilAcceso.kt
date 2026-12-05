package com.example.multitienda.modelo

/**
 * Jerarquía de Programación Orientada a Objetos (POO) que implementa
 * Abstracción, Herencia, Polimorfismo y Manejo de Excepciones (Indicador IE 1.3.1)
 * para gestionar los 4 roles de usuario con privilegios diferenciados.
 */
abstract class PerfilAcceso(
    val codigoRol: String,
    val tituloPuesto: String,
    val nivelAcceso: Int
) {
    abstract fun obtenerTituloSeccionMenu(): String
    abstract fun obtenerDescripcionResponsabilidad(): String
    abstract fun obtenerPermisosHabilitados(): List<String>

    open fun puedeCrearEditarEliminarProductos(): Boolean = false
    open fun puedeRegistrarConteoFisico(): Boolean = false
    open fun puedeVerHistorialMovimientos(): Boolean = false
    open fun puedeAdministrarTiendas(): Boolean = false
    open fun puedeExportarReportes(): Boolean = false
    open fun operaEnRedGlobal(): Boolean = false

    companion object {
        fun obtenerTodosLosPerfiles(): List<PerfilAcceso> = listOf(
            PerfilOperador(),
            PerfilBodega(),
            PerfilAuditor(),
            PerfilGerencial()
        )

        fun desdeRol(rolTexto: String?): PerfilAcceso {
            return try {
                val limpio = rolTexto?.trim().orEmpty()
                if (limpio.isEmpty()) {
                    throw IllegalArgumentException("El rol de usuario no puede estar vacío")
                }
                when {
                    limpio.contains("Gerencial", ignoreCase = true) ||
                            limpio.contains("Gerente", ignoreCase = true) -> PerfilGerencial()

                    limpio.contains("Auditor", ignoreCase = true) -> PerfilAuditor()
                    limpio.contains("Bodega", ignoreCase = true) -> PerfilBodega()
                    else -> PerfilOperador()
                }
            } catch (e: Exception) {
                // Manejo seguro de excepciones: retorno por defecto con privilegios mínimos
                PerfilOperador()
            }
        }
    }
}

/**
 * Rol 1: Operador de Terreno
 */
class PerfilOperador : PerfilAcceso(
    codigoRol = "Operador",
    tituloPuesto = "Operador de Terreno",
    nivelAcceso = 1
) {
    override fun obtenerTituloSeccionMenu(): String = "Herramientas de Operador"

    override fun obtenerDescripcionResponsabilidad(): String =
        "Escaneo de productos en pasillo, registro de movimientos directos y conteo físico."

    override fun obtenerPermisosHabilitados(): List<String> = listOf(
        "Seleccionar tienda o bodega activa",
        "Escanear productos con cámara (CameraX + ML Kit)",
        "Registrar movimientos de entrada, salida y ajuste",
        "Registrar conteo físico en terreno"
    )

    override fun puedeRegistrarConteoFisico(): Boolean = true
}

/**
 * Rol 2: Encargado de Bodega
 */
class PerfilBodega : PerfilAcceso(
    codigoRol = "Bodega",
    tituloPuesto = "Encargado de Bodega",
    nivelAcceso = 2
) {
    override fun obtenerTituloSeccionMenu(): String = "Herramientas de Bodega"

    override fun obtenerDescripcionResponsabilidad(): String =
        "Administración del catálogo maestro de productos, control de diferencias y alertas de reposición."

    override fun obtenerPermisosHabilitados(): List<String> = listOf(
        "Seleccionar tienda o bodega activa",
        "Crear, editar y eliminar productos del catálogo",
        "Consultar stock disponible e identificar diferencias",
        "Declarar órdenes de reposición por bajo stock"
    )

    override fun puedeCrearEditarEliminarProductos(): Boolean = true
    override fun puedeRegistrarConteoFisico(): Boolean = true
}

/**
 * Rol 3 (4° Rol exigido por EFT): Auditor de Calidad e Inventario
 */
class PerfilAuditor : PerfilAcceso(
    codigoRol = "Auditor",
    tituloPuesto = "Auditor de Calidad",
    nivelAcceso = 3
) {
    override fun obtenerTituloSeccionMenu(): String = "Herramientas de Auditoría"

    override fun obtenerDescripcionResponsabilidad(): String =
        "Fiscalización cruzada de descalces de stock, trazabilidad de movimientos y exportación de informes."

    override fun obtenerPermisosHabilitados(): List<String> = listOf(
        "Seleccionar sucursal auditada",
        "Auditar diferencias entre stock teórico y físico",
        "Consultar historial completo de modificaciones",
        "Verificar existencias y exportar reportes de auditoría"
    )

    override fun puedeRegistrarConteoFisico(): Boolean = true
    override fun puedeVerHistorialMovimientos(): Boolean = true
    override fun puedeExportarReportes(): Boolean = true
}

/**
 * Rol 4: Perfil Gerencial
 */
class PerfilGerencial : PerfilAcceso(
    codigoRol = "Gerencial",
    tituloPuesto = "Gerencial",
    nivelAcceso = 4
) {
    override fun obtenerTituloSeccionMenu(): String = "Herramientas Gerenciales"

    override fun obtenerDescripcionResponsabilidad(): String =
        "Supervisión ejecutiva de la red comercial, KPIs analíticos, administración de tiendas y reportes."

    override fun obtenerPermisosHabilitados(): List<String> = listOf(
        "Visualizar Tablero Analítico (Dashboard) en tiempo real",
        "Auditar existencias globales y alertas de quiebre",
        "Consultar historial de modificaciones de toda la red",
        "Habilitar o suspender tiendas operativas",
        "Exportar reportes gerenciales en Excel / CSV"
    )

    override fun puedeVerHistorialMovimientos(): Boolean = true
    override fun puedeAdministrarTiendas(): Boolean = true
    override fun puedeExportarReportes(): Boolean = true
    override fun operaEnRedGlobal(): Boolean = true
}
