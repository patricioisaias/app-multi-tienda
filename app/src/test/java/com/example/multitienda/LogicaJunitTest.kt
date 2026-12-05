package com.example.multitienda

import com.example.multitienda.data.remote.CurrencyExchangeProvider
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.PerfilAuditor
import com.example.multitienda.modelo.PerfilBodega
import com.example.multitienda.modelo.PerfilGerencial
import com.example.multitienda.modelo.PerfilOperador
import com.example.multitienda.modelo.Producto
import com.example.multitienda.modelo.ProductoFormModel
import com.example.multitienda.viewmodel.DashboardViewModel
import com.example.multitienda.viewmodel.ReposicionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Suite 1 (adaptada del DOCX 4): pruebas de lógica pura con JUnit 4.
 *
 * No usa Android, MockK ni coroutines. Verifica reglas de negocio que pueden
 * ejecutarse en la JVM sin emulador: perfiles polimórficos, métricas del
 * dashboard, conversión de moneda, validación de reposición y estado del
 * formulario de producto.
 */
class LogicaJunitTest {

    @Test
    fun test01_perfiles_resuelvenLosCuatroRolesYFallbackSeguro() {
        val operador = PerfilAcceso.desdeRol("Operador")
        val bodega = PerfilAcceso.desdeRol("Encargado de Bodega")
        val auditor = PerfilAcceso.desdeRol("Auditor de Calidad")
        val gerencial = PerfilAcceso.desdeRol("Gerencial")

        assertTrue(operador is PerfilOperador)
        assertTrue(bodega is PerfilBodega)
        assertTrue(auditor is PerfilAuditor)
        assertTrue(gerencial is PerfilGerencial)

        assertTrue(bodega.puedeCrearEditarEliminarProductos())
        assertFalse(operador.puedeCrearEditarEliminarProductos())
        assertTrue(auditor.puedeVerHistorialMovimientos())
        assertTrue(gerencial.puedeAdministrarTiendas())
        assertTrue(gerencial.operaEnRedGlobal())
    }

    @Test
    fun test02_perfiles_conRolNuloVacioODesconocido_caenEnOperador() {
        assertTrue(PerfilAcceso.desdeRol(null) is PerfilOperador)
        assertTrue(PerfilAcceso.desdeRol("   ") is PerfilOperador)
        assertTrue(PerfilAcceso.desdeRol("Rol inexistente") is PerfilOperador)
    }

    @Test
    fun test03_dashboard_calculaSkusUnidadesQuiebresYValorizacion() {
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
    }

    @Test
    fun test04_dashboard_conCatalogoVacio_devuelveMetricasEnCero() {
        val metricas = DashboardViewModel.calcularMetricas(emptyList())

        assertEquals(0, metricas.totalSkus)
        assertEquals(0, metricas.totalUnidades)
        assertEquals(0, metricas.totalQuiebres)
        assertEquals(0.0f, metricas.porcentajeQuiebre, 0.0f)
        assertEquals(0.0, metricas.valorizacionTotalClp, 0.0)
    }

    @Test
    fun test05_apiExterna_convierteClpAUsdConDolarObservado() {
        val resultadoUsd = CurrencyExchangeProvider.convertirClpAUsd(
            montoClp = 95000.0,
            valorDolar = 950.0
        )

        assertEquals(100.0, resultadoUsd, 0.01)
    }

    @Test
    fun test06_apiExterna_conMontosInvalidos_devuelveCero() {
        assertEquals(0.0, CurrencyExchangeProvider.convertirClpAUsd(0.0, 950.0), 0.0)
        assertEquals(0.0, CurrencyExchangeProvider.convertirClpAUsd(95000.0, 0.0), 0.0)
        assertEquals(0.0, CurrencyExchangeProvider.convertirClpAUsd(-10.0, 950.0), 0.0)
    }

    @Test
    fun test07_reposicion_validaSoloCantidadesEnterasMayoresACero() {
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
    }

    @Test
    fun test09_perfiles_exponenMenuResponsabilidadYPermisosPropios() {
        val perfiles = PerfilAcceso.obtenerTodosLosPerfiles()

        assertEquals(4, perfiles.size)
        perfiles.forEach { perfil ->
            assertTrue(perfil.obtenerTituloSeccionMenu().isNotBlank())
            assertTrue(perfil.obtenerDescripcionResponsabilidad().isNotBlank())
            assertTrue(perfil.obtenerPermisosHabilitados().isNotEmpty())
        }

        assertTrue(PerfilOperador().puedeRegistrarConteoFisico())
        assertTrue(PerfilBodega().puedeRegistrarConteoFisico())
        assertTrue(PerfilAuditor().puedeExportarReportes())
        assertTrue(PerfilGerencial().puedeExportarReportes())
        assertFalse(PerfilOperador().puedeAdministrarTiendas())
        assertFalse(PerfilBodega().puedeVerHistorialMovimientos())
    }

    @Test
    fun test10_productoFormModel_detectaModoEdicionSegunId() {
        assertFalse(ProductoFormModel().esEdicion)
        assertTrue(ProductoFormModel(id = 12).esEdicion)
    }
}
