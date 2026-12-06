package com.example.multitienda.modelo

/**
 * Jerarquía de Programación Orientada a Objetos (POO) que implementa
 * Abstracción, Herencia, Polimorfismo y Manejo de Excepciones (Indicador IE 1.3.1)
 * para gestionar los 4 roles de usuario con privilegios diferenciados.
 *
 * Nota sobre [nivelAcceso]: es una clasificación interna de jerarquía de permisos
 * (1 = Operador, 2 = Bodega, 3 = Admin, 4 = Gerencial) usada exclusivamente por la
 * lógica de dominio y pruebas; no se expone como etiqueta técnica en la interfaz.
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
    open fun puedeConsultarCatalogo(): Boolean = false
    open fun puedeModificarStockDirecto(): Boolean = false
    open fun puedeRegistrarConteoFisico(): Boolean = false
    open fun puedeSolicitarMovimientos(): Boolean = false
    open fun puedeAcreditarMovimientos(): Boolean = false
    open fun puedeControlarDiferencias(): Boolean = false
    open fun puedeVerHistorialMovimientos(): Boolean = false
    open fun puedeGestionarUsuarios(): Boolean = false
    open fun puedeAdministrarTiendas(): Boolean = false
    open fun puedeSeleccionarTienda(): Boolean = false
    open fun puedeVerDashboard(): Boolean = false
    open fun puedeExportarReportes(): Boolean = false
    open fun operaEnRedGlobal(): Boolean = false

    companion object {
        fun obtenerTodosLosPerfiles(): List<PerfilAcceso> = listOf(
            PerfilOperador(),
            PerfilBodega(),
            PerfilAdmin(),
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

                    limpio.contains("Admin", ignoreCase = true) -> PerfilAdmin()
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
        "Control de stock en terreno: consulta existencias y envía solicitudes de movimiento, conteo o reposición al Encargado de Bodega."

    override fun obtenerPermisosHabilitados(): List<String> = listOf(
        "Seleccionar tienda o bodega activa (solo entre las habilitadas)",
        "Escanear productos con cámara (CameraX + ML Kit)",
        "Consultar stock disponible en catálogo",
        "Enviar solicitudes de movimiento, conteo físico y reposición al Encargado de Bodega"
    )

    override fun puedeConsultarCatalogo(): Boolean = true
    override fun puedeModificarStockDirecto(): Boolean = false
    override fun puedeRegistrarConteoFisico(): Boolean = true
    override fun puedeSolicitarMovimientos(): Boolean = true
    override fun puedeSeleccionarTienda(): Boolean = true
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
        "Consulta el stock disponible, controla diferencias y acredita o modifica las solicitudes de movimiento y reposición enviadas por el Operador."

    override fun obtenerPermisosHabilitados(): List<String> = listOf(
        "Seleccionar tienda o bodega activa",
        "Revisar historial de solicitudes de movimiento y reposición",
        "Confirmar, modificar o rechazar cambios solicitados por el Operador",
        "Consultar stock disponible y controlar diferencias"
    )

    override fun puedeConsultarCatalogo(): Boolean = true
    override fun puedeModificarStockDirecto(): Boolean = true
    override fun puedeRegistrarConteoFisico(): Boolean = true
    override fun puedeAcreditarMovimientos(): Boolean = true
    override fun puedeControlarDiferencias(): Boolean = true
    override fun puedeVerHistorialMovimientos(): Boolean = true
    override fun puedeSeleccionarTienda(): Boolean = true
}

/**
 * Rol 3: Administrador del Sistema
 */
class PerfilAdmin : PerfilAcceso(
    codigoRol = "Admin",
    tituloPuesto = "Administrador",
    nivelAcceso = 3
) {
    override fun obtenerTituloSeccionMenu(): String = "Herramientas de Administración"

    override fun obtenerDescripcionResponsabilidad(): String =
        "Administra usuarios (alta y modificación), ingresa productos con escáner, verifica el catálogo y habilita o suspende tiendas."

    override fun obtenerPermisosHabilitados(): List<String> = listOf(
        "Agregar nuevos usuarios y modificar cuentas existentes",
        "Ingresar productos nuevos utilizando el escáner y fotografías",
        "Consultar stock disponible y modificar existencias directamente",
        "Editar y eliminar productos, categorías y tiendas habilitadas"
    )

    override fun puedeCrearEditarEliminarProductos(): Boolean = true
    override fun puedeConsultarCatalogo(): Boolean = true
    override fun puedeModificarStockDirecto(): Boolean = true
    override fun puedeVerHistorialMovimientos(): Boolean = true
    override fun puedeGestionarUsuarios(): Boolean = true
    override fun puedeAdministrarTiendas(): Boolean = true
    override fun operaEnRedGlobal(): Boolean = true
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
        "Supervisión ejecutiva mediante tablero analítico en CLP y exportación de reportes consolidados."

    override fun obtenerPermisosHabilitados(): List<String> = listOf(
        "Visualizar Tablero Analítico (Dashboard) en tiempo real (CLP)",
        "Exportar reportes consolidados en formato Excel / CSV"
    )

    override fun puedeVerDashboard(): Boolean = true
    override fun puedeExportarReportes(): Boolean = true
    override fun operaEnRedGlobal(): Boolean = true
}
