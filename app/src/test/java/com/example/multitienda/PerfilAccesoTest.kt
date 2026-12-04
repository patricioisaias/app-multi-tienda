package com.example.multitienda

import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.PerfilAuditor
import com.example.multitienda.modelo.PerfilBodega
import com.example.multitienda.modelo.PerfilGerencial
import com.example.multitienda.modelo.PerfilOperador
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias de la jerarquía POO con Herencia, Polimorfismo y Excepciones
 * (Indicadores IE 1.3.1 y IE 3.2.1).
 */
class PerfilAccesoTest {

    @Test
    fun obtenerTodosLosPerfiles_retornaLosCuatroRolesEnOrdenDeNivel() {
        val perfiles = PerfilAcceso.obtenerTodosLosPerfiles()

        assertEquals(4, perfiles.size)
        assertEquals(listOf(1, 2, 3, 4), perfiles.map { it.nivelAcceso })
        assertEquals(listOf("Operador", "Bodega", "Auditor", "Gerencial"), perfiles.map { it.codigoRol })
    }

    @Test
    fun desdeRol_resuelveSubclasesPolimorficasCorrectamente() {
        assertTrue(PerfilAcceso.desdeRol("Operador") is PerfilOperador)
        assertTrue(PerfilAcceso.desdeRol("Encargado de Bodega") is PerfilBodega)
        assertTrue(PerfilAcceso.desdeRol("Auditor de Calidad") is PerfilAuditor)
        assertTrue(PerfilAcceso.desdeRol("Gerencial") is PerfilGerencial)
        assertTrue(PerfilAcceso.desdeRol("Gerente General") is PerfilGerencial)
    }

    @Test
    fun desdeRol_conNuloOVacio_manejaExcepcionYRetornaOperadorPorDefecto() {
        val perfilNulo = PerfilAcceso.desdeRol(null)
        val perfilVacio = PerfilAcceso.desdeRol("   ")
        val perfilDesconocido = PerfilAcceso.desdeRol("RolInexistente")

        assertTrue(perfilNulo is PerfilOperador)
        assertTrue(perfilVacio is PerfilOperador)
        assertTrue(perfilDesconocido is PerfilOperador)
    }

    @Test
    fun polimorfismoPermisos_operadorSoloConteoFisico() {
        val perfil: PerfilAcceso = PerfilOperador()

        assertEquals("Herramientas de Operador", perfil.obtenerTituloSeccionMenu())
        assertTrue(perfil.obtenerDescripcionResponsabilidad().isNotBlank())
        assertTrue(perfil.obtenerPermisosHabilitados().isNotEmpty())
        assertTrue(perfil.puedeRegistrarConteoFisico())
        assertFalse(perfil.puedeCrearEditarEliminarProductos())
        assertFalse(perfil.puedeVerHistorialMovimientos())
        assertFalse(perfil.puedeAdministrarTiendas())
        assertFalse(perfil.puedeExportarReportes())
        assertFalse(perfil.operaEnRedGlobal())
    }

    @Test
    fun polimorfismoPermisos_bodegaAdministraCatalogoYConteo() {
        val perfil: PerfilAcceso = PerfilBodega()

        assertEquals("Herramientas de Bodega", perfil.obtenerTituloSeccionMenu())
        assertTrue(perfil.obtenerPermisosHabilitados().size >= 4)
        assertTrue(perfil.puedeCrearEditarEliminarProductos())
        assertTrue(perfil.puedeRegistrarConteoFisico())
        assertFalse(perfil.puedeAdministrarTiendas())
        assertFalse(perfil.operaEnRedGlobal())
    }

    @Test
    fun polimorfismoPermisos_auditorFiscalizaHistorialYReportesSinBorrarCatalogo() {
        val perfil: PerfilAcceso = PerfilAuditor()

        assertEquals("Herramientas de Auditoría", perfil.obtenerTituloSeccionMenu())
        assertTrue(perfil.obtenerPermisosHabilitados().size >= 4)
        assertTrue(perfil.puedeRegistrarConteoFisico())
        assertTrue(perfil.puedeVerHistorialMovimientos())
        assertTrue(perfil.puedeExportarReportes())
        assertFalse(perfil.puedeCrearEditarEliminarProductos())
        assertFalse(perfil.puedeAdministrarTiendas())
        assertFalse(perfil.operaEnRedGlobal())
    }

    @Test
    fun polimorfismoPermisos_gerencialOperaEnRedGlobalYAdministraTiendas() {
        val perfil: PerfilAcceso = PerfilGerencial()

        assertEquals("Herramientas Gerenciales", perfil.obtenerTituloSeccionMenu())
        assertTrue(perfil.obtenerPermisosHabilitados().size >= 5)
        assertTrue(perfil.puedeVerHistorialMovimientos())
        assertTrue(perfil.puedeAdministrarTiendas())
        assertTrue(perfil.puedeExportarReportes())
        assertTrue(perfil.operaEnRedGlobal())
        assertFalse(perfil.puedeCrearEditarEliminarProductos())
        assertFalse(perfil.puedeRegistrarConteoFisico())
    }
}
