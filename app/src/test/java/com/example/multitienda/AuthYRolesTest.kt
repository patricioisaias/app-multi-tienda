package com.example.multitienda

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import com.example.multitienda.data.repository.TiendaRepository
import com.example.multitienda.data.repository.UsuarioRepository
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.PerfilAuditor
import com.example.multitienda.modelo.PerfilBodega
import com.example.multitienda.modelo.PerfilGerencial
import com.example.multitienda.modelo.PerfilOperador
import com.example.multitienda.util.MainDispatcherRule
import com.example.multitienda.viewmodel.LoginViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas unitarias de Autenticación, POO Polimórfico y Sucursales (Tests 1 al 3 de 10).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthYRolesTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun test01_polimorfismo_resuelveLosCuatroRolesYPermisosDiferenciados() {
        // 1. Arrange & 2. Act: Resolver los 4 perfiles desde la clase abstracta PerfilAcceso
        val operador = PerfilAcceso.desdeRol("Operador")
        val bodega = PerfilAcceso.desdeRol("Encargado de Bodega")
        val auditor = PerfilAcceso.desdeRol("Auditor de Calidad")
        val gerencial = PerfilAcceso.desdeRol("Gerencial")
        val invalido = PerfilAcceso.desdeRol(null) // Manejo seguro de excepciones

        // 3. Assert: Verificar herencia, subclases y permisos polimórficos
        assertTrue(operador is PerfilOperador)
        assertTrue(bodega is PerfilBodega)
        assertTrue(auditor is PerfilAuditor)
        assertTrue(gerencial is PerfilGerencial)
        assertTrue(invalido is PerfilOperador)

        assertTrue(bodega.puedeCrearEditarEliminarProductos())
        assertFalse(operador.puedeCrearEditarEliminarProductos())
        assertTrue(auditor.puedeVerHistorialMovimientos())
        assertTrue(gerencial.puedeAdministrarTiendas())
    }

    @Test
    fun test02_login_conCorreoInvalido_muestraErrorSinConsultarRepositorio() = runTest {
        // 1. Arrange
        val app = mockk<Application>(relaxed = true)
        val repo = mockk<UsuarioRepository>(relaxed = true)
        coEvery { repo.sembrarSiVacio() } returns Unit
        val viewModel = LoginViewModel(app, repo)

        // 2. Act
        viewModel.onEmailChange("correo-sin-arroba")
        viewModel.onPasswordChange("1234")
        viewModel.login()
        advanceUntilIdle()

        // 3. Assert
        assertEquals("Correo inválido", viewModel.state.value.errorEmail)
        assertNull(viewModel.loginExitoso.value)
        coVerify(exactly = 0) { repo.autenticar(any(), any()) }
    }

    @Test
    fun test03_tiendas_impideDesactivarLaUltimaSucursalActiva() {
        // 1. Arrange: Simular SharedPreferences en memoria
        val almacenamiento = mutableMapOf<String, Boolean>()
        val context = mockk<Context>(relaxed = true)
        val prefs = mockk<SharedPreferences>(relaxed = true)
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { context.getSharedPreferences(any(), any()) } returns prefs
        every { prefs.edit() } returns editor
        every { prefs.getBoolean(any(), any()) } answers { almacenamiento[firstArg()] ?: secondArg() }
        every { editor.putBoolean(any(), any()) } answers { almacenamiento[firstArg()] = secondArg(); editor }
        every { editor.apply() } returns Unit

        // 2. Act: Suspender 3 de las 4 tiendas e intentar suspender la última (T-01)
        assertTrue(TiendaRepository.cambiarEstadoTienda(context, "T-02", false))
        assertTrue(TiendaRepository.cambiarEstadoTienda(context, "T-03", false))
        assertTrue(TiendaRepository.cambiarEstadoTienda(context, "T-04", false))
        val intentoUltima = TiendaRepository.cambiarEstadoTienda(context, "T-01", false)

        // 3. Assert: Debe bloquear la acción y conservar T-01 habilitada
        assertFalse(intentoUltima)
        val activas = TiendaRepository.cargarTiendas(context).filter { it.habilitada }
        assertEquals(1, activas.size)
        assertEquals("T-01", activas.first().id)
    }
}
