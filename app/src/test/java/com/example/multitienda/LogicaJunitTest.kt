package com.example.multitienda

import com.example.multitienda.data.remote.CurrencyExchangeProvider
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.PerfilAdmin
import com.example.multitienda.modelo.PerfilBodega
import com.example.multitienda.modelo.PerfilGerencial
import com.example.multitienda.modelo.PerfilOperador
import com.example.multitienda.modelo.Producto
import com.example.multitienda.modelo.ProductoFormModel
import com.example.multitienda.viewmodel.DashboardViewModel
import com.example.multitienda.viewmodel.ReposicionViewModel
import com.example.multitienda.viewmodel.SolicitudesBodegaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Suite 1 (adaptada del DOCX 4): pruebas de lógica pura con JUnit 4.
 *
 * No usa Android, MockK ni coroutines. Cada uno de los 3 tests agrupa varios
 * escenarios de negocio relacionados: perfiles polimórficos, métricas del dashboard,
 * cálculo de stock al acreditar solicitudes, conversión de moneda, validación de
 * reposición y estado del formulario de producto.
 */
class LogicaJunitTest {

    @Test
    fun perfiles_polimorfismoFallbackYPermisos() {
        // Escenario: resolución de los 4 roles y permisos diferenciados.
        val operador = PerfilAcceso.desdeRol("Operador")
        val bodega = PerfilAcceso.desdeRol("Encargado de Bodega")
        val admin = PerfilAcceso.desdeRol("Administrador")
        val gerencial = PerfilAcceso.desdeRol("Gerencial")

        assertTrue(operador is PerfilOperador)
        assertTrue(bodega is PerfilBodega)
        assertTrue(admin is PerfilAdmin)
        assertTrue(gerencial is PerfilGerencial)

        // Permisos del Admin (crea/edita productos, modifica stock directo, gestiona usuarios y tiendas; no solicita a bodega)
        assertTrue(admin.puedeCrearEditarEliminarProductos())
        assertTrue(admin.puedeModificarStockDirecto())
        assertFalse(admin.puedeSolicitarMovimientos())
        assertTrue(admin.puedeVerHistorialMovimientos())
        assertTrue(admin.puedeGestionarUsuarios())
        assertTrue(admin.puedeAdministrarTiendas())
        assertTrue(admin.puedeConsultarCatalogo())
        assertTrue(admin.operaEnRedGlobal())
        assertFalse(admin.puedeVerDashboard())

        // Permisos de Bodega (consulta stock, modifica stock directo, controla diferencias, acredita solicitudes; no solicita a bodega)
        assertFalse(bodega.puedeCrearEditarEliminarProductos())
        assertTrue(bodega.puedeConsultarCatalogo())
        assertTrue(bodega.puedeModificarStockDirecto())
        assertFalse(bodega.puedeSolicitarMovimientos())
        assertTrue(bodega.puedeControlarDiferencias())
        assertTrue(bodega.puedeAcreditarMovimientos())
        assertTrue(bodega.puedeVerHistorialMovimientos())
        assertTrue(bodega.puedeSeleccionarTienda())
        assertFalse(bodega.puedeAdministrarTiendas())

        // Permisos de Operador (consulta stock, elige sucursal, ÚNICO perfil que envía solicitudes; no modifica stock directo)
        assertFalse(operador.puedeCrearEditarEliminarProductos())
        assertTrue(operador.puedeConsultarCatalogo())
        assertFalse(operador.puedeModificarStockDirecto())
        assertTrue(operador.puedeSolicitarMovimientos())
        assertTrue(operador.puedeRegistrarConteoFisico())
        assertTrue(operador.puedeSeleccionarTienda())
        assertFalse(operador.puedeAdministrarTiendas())
        assertFalse(operador.puedeAcreditarMovimientos())

        // Permisos de Gerencia (solo Dashboard y Exportar Reportes)
        assertTrue(gerencial.puedeVerDashboard())
        assertTrue(gerencial.puedeExportarReportes())
        assertTrue(gerencial.operaEnRedGlobal())
        assertFalse(gerencial.puedeModificarStockDirecto())
        assertFalse(gerencial.puedeSolicitarMovimientos())
        assertFalse(gerencial.puedeAdministrarTiendas())
        assertFalse(gerencial.puedeSeleccionarTienda())
        assertFalse(gerencial.puedeConsultarCatalogo())
        assertFalse(gerencial.puedeVerHistorialMovimientos())
        assertFalse(gerencial.puedeCrearEditarEliminarProductos())

        // Escenario: rol nulo, vacío o desconocido cae en Operador.
        assertTrue(PerfilAcceso.desdeRol(null) is PerfilOperador)
        assertTrue(PerfilAcceso.desdeRol("   ") is PerfilOperador)
        assertTrue(PerfilAcceso.desdeRol("Rol inexistente") is PerfilOperador)

        // Escenario: menú, responsabilidad y permisos propios de cada perfil.
        val perfiles = PerfilAcceso.obtenerTodosLosPerfiles()

        assertEquals(4, perfiles.size)
        perfiles.forEach { perfil ->
            assertTrue(perfil.obtenerTituloSeccionMenu().isNotBlank())
            assertTrue(perfil.obtenerDescripcionResponsabilidad().isNotBlank())
            assertTrue(perfil.obtenerPermisosHabilitados().isNotEmpty())
        }
    }

    @Test
    fun dashboard_metricasConDatosYCatalogoVacio() {
        // Escenario: KPIs con productos normales y uno bajo el stock mínimo.
        val productos = listOf(
            Producto(
                id = 1,
                codigoBarras = "111",
                nombre = "Leche",
                precio = 1000.0,
                stock = 20,
                stockMinimo = 10
            ),
            Producto(
                id = 2,
                codigoBarras = "222",
                nombre = "Aceite",
                precio = 2000.0,
                stock = 3,
                stockMinimo = 5
            )
        )

        val metricas = DashboardViewModel.calcularMetricas(productos)

        assertEquals(2, metricas.totalSkus)
        assertEquals(23, metricas.totalUnidades)
        assertEquals(1, metricas.totalQuiebres)
        assertEquals(50.0f, metricas.porcentajeQuiebre, 0.1f)
        assertEquals(26000.0, metricas.valorizacionTotalClp, 0.01)

        // Escenario: catálogo vacío devuelve métricas en cero.
        val metricasVacias = DashboardViewModel.calcularMetricas(emptyList())

        assertEquals(0, metricasVacias.totalSkus)
        assertEquals(0, metricasVacias.totalUnidades)
        assertEquals(0, metricasVacias.totalQuiebres)
        assertEquals(0.0f, metricasVacias.porcentajeQuiebre, 0.0f)
        assertEquals(0.0, metricasVacias.valorizacionTotalClp, 0.0)
    }

    @Test
    fun modelos_monedaReposicionYFormulario() {
        // Escenario: conversión CLP -> USD con dólar observado.
        val resultadoUsd = CurrencyExchangeProvider.convertirClpAUsd(
            montoClp = 95000.0,
            valorDolar = 950.0
        )

        assertEquals(100.0, resultadoUsd, 0.01)

        // Escenario: montos inválidos devuelven cero.
        assertEquals(0.0, CurrencyExchangeProvider.convertirClpAUsd(0.0, 950.0), 0.0)
        assertEquals(0.0, CurrencyExchangeProvider.convertirClpAUsd(95000.0, 0.0), 0.0)
        assertEquals(0.0, CurrencyExchangeProvider.convertirClpAUsd(-10.0, 950.0), 0.0)

        // Escenario: reposición solo acepta enteros mayores a cero.
        assertNull(ReposicionViewModel.validarCantidad("15"))
        assertNull(ReposicionViewModel.validarCantidad(" 1 "))

        assertEquals(
            "Ingrese una cantidad válida mayor a 0",
            ReposicionViewModel.validarCantidad("0")
        )
        assertEquals(
            "Ingrese una cantidad válida mayor a 0",
            ReposicionViewModel.validarCantidad("-3")
        )
        assertEquals(
            "Ingrese una cantidad válida mayor a 0",
            ReposicionViewModel.validarCantidad("abc")
        )
        assertEquals(
            "Ingrese una cantidad válida mayor a 0",
            ReposicionViewModel.validarCantidad("")
        )

        // Escenario: cálculo de stock al acreditar solicitudes en Bodega.
        val prod = Producto(id = 1, codigoBarras = "7801", nombre = "Leche", stock = 10)
        val entrada = SolicitudesBodegaViewModel.calcularNuevoStock(prod, "Entrada", 5)
        assertNull(entrada.error)
        assertEquals(15, entrada.nuevoStock)
        assertEquals(5, entrada.delta)

        val salidaOk = SolicitudesBodegaViewModel.calcularNuevoStock(prod, "Salida", 4)
        assertNull(salidaOk.error)
        assertEquals(6, salidaOk.nuevoStock)
        assertEquals(-4, salidaOk.delta)

        val salidaExceso = SolicitudesBodegaViewModel.calcularNuevoStock(prod, "Salida", 15)
        assertNotNull(salidaExceso.error)

        val conteo = SolicitudesBodegaViewModel.calcularNuevoStock(prod, "Conteo", 7)
        assertNull(conteo.error)
        assertEquals(7, conteo.nuevoStock)
        assertEquals(-3, conteo.delta)

        val conteoNegativo = SolicitudesBodegaViewModel.calcularNuevoStock(prod, "Conteo", -1)
        assertNotNull(conteoNegativo.error)

        // Escenario: el formulario detecta modo edición según el id.
        assertFalse(ProductoFormModel().esEdicion)
        assertTrue(ProductoFormModel(id = 12).esEdicion)
    }
}
