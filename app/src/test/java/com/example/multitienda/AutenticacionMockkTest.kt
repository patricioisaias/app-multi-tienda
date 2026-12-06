package com.example.multitienda

import android.app.Application
import com.example.multitienda.data.repository.ResultadoAutenticacion
import com.example.multitienda.data.repository.UsuarioRepository
import com.example.multitienda.modelo.Usuario
import com.example.multitienda.util.MainDispatcherRule
import com.example.multitienda.viewmodel.LoginCredenciales
import com.example.multitienda.viewmodel.LoginViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Suite 2 (adaptada del DOCX 1): JUnit 4 + MockK + coroutines.
 *
 * Prueba el flujo real de LoginViewModel, incluyendo autenticación remota
 * simulada (ResultadoAutenticacion), validaciones locales y el estado que
 * consume la pantalla de login. Se organiza en 3 tests que agrupan 12 escenarios.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AutenticacionMockkTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repositorio: UsuarioRepository
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        val application = mockk<Application>(relaxed = true)
        repositorio = mockk(relaxed = true)
        coEvery { repositorio.sembrarSiVacio() } returns Unit
        viewModel = LoginViewModel(application, repositorio)
    }

    // =========================================================================
    // Casos consolidados: cada helper reinicia el repositorio y el ViewModel
    // para que las verificaciones de MockK no se acumulen entre escenarios.
    // =========================================================================

    @Test
    fun login_rechazaCredencialesInvalidas() = runTest {
        escenario01_login_conCorreoSinArroba_muestraErrorSinConsultarRepositorio()
        escenario02_login_conCorreoVacio_muestraErrorObligatorio()
        escenario03_login_conPasswordVacia_muestraErrorObligatorio()
        escenario04_login_conUsuarioNoRegistrado_muestraErrorEnCorreo()
        escenario05_login_conPasswordIncorrecta_muestraErrorEnPassword()
    }

    @Test
    fun login_exitosoPerfilRapidoYLimpieza() = runTest {
        escenario06_login_exitoso_exponeCredencialesYApagaCarga()
        escenario07_seleccionarPerfilRapido_cargaCredencialesDelRol()
        escenario08_consumirLogin_limpiaElResultadoExitoso()
    }

    @Test
    fun registro_validaDuplicadoCreaYLimpia() = runTest {
        escenario09_registro_conDatosInvalidos_marcaTodosLosErrores()
        escenario10_registro_conCorreoDuplicado_bloqueaLaCuenta()
        escenario11_registro_valido_creaUsuarioConPuestoPolimorfico()
        escenario12_consumirRegistroCompletado_limpiaElEstado()
    }


    private suspend fun TestScope.escenario01_login_conCorreoSinArroba_muestraErrorSinConsultarRepositorio() {
        setUp()
        viewModel.onEmailChange("correo-sin-arroba")
        viewModel.onPasswordChange("1234")

        viewModel.login()
        advanceUntilIdle()

        assertEquals("Correo inválido", viewModel.state.value.errorEmail)
        assertNull(viewModel.state.value.errorPassword)
        assertNull(viewModel.loginExitoso.value)
        coVerify(exactly = 0) { repositorio.autenticar(any(), any()) }
    }

    private suspend fun TestScope.escenario02_login_conCorreoVacio_muestraErrorObligatorio() {
        setUp()
        viewModel.onEmailChange("")
        viewModel.onPasswordChange("1234")

        viewModel.login()
        advanceUntilIdle()

        assertEquals("El correo es obligatorio", viewModel.state.value.errorEmail)
        coVerify(exactly = 0) { repositorio.autenticar(any(), any()) }
    }

    private suspend fun TestScope.escenario03_login_conPasswordVacia_muestraErrorObligatorio() {
        setUp()
        viewModel.onEmailChange("test1@bexai.cl")
        viewModel.onPasswordChange("")

        viewModel.login()
        advanceUntilIdle()

        assertNull(viewModel.state.value.errorEmail)
        assertEquals("La contraseña es obligatoria", viewModel.state.value.errorPassword)
        coVerify(exactly = 0) { repositorio.autenticar(any(), any()) }
    }

    private suspend fun TestScope.escenario04_login_conUsuarioNoRegistrado_muestraErrorEnCorreo() {
        setUp()
        coEvery {
            repositorio.autenticar("nuevo@bexai.cl", "1234")
        } returns ResultadoAutenticacion.UsuarioNoRegistrado

        viewModel.onEmailChange("nuevo@bexai.cl")
        viewModel.onPasswordChange("1234")
        viewModel.login()
        advanceUntilIdle()

        assertEquals("Usuario no registrado", viewModel.state.value.errorEmail)
        assertNull(viewModel.state.value.errorPassword)
        assertNull(viewModel.loginExitoso.value)
        assertFalse(viewModel.state.value.isLoading)
    }

    private suspend fun TestScope.escenario05_login_conPasswordIncorrecta_muestraErrorEnPassword() {
        setUp()
        coEvery {
            repositorio.autenticar("test1@bexai.cl", "9999")
        } returns ResultadoAutenticacion.PasswordIncorrecta

        viewModel.onEmailChange("test1@bexai.cl")
        viewModel.onPasswordChange("9999")
        viewModel.login()
        advanceUntilIdle()

        assertNull(viewModel.state.value.errorEmail)
        assertEquals("Contraseña incorrecta", viewModel.state.value.errorPassword)
        assertNull(viewModel.loginExitoso.value)
        assertFalse(viewModel.state.value.isLoading)
    }

    private suspend fun TestScope.escenario06_login_exitoso_exponeCredencialesYApagaCarga() {
        setUp()
        val usuario = Usuario(
            email = "test2@bexai.cl",
            nombre = "Daniel Aedo",
            puesto = "Encargado de Bodega",
            rol = "Bodega",
            password = "1234"
        )
        coEvery {
            repositorio.autenticar("test2@bexai.cl", "1234")
        } returns ResultadoAutenticacion.Exito(usuario)

        viewModel.onEmailChange("  TEST2@BEXAI.CL  ")
        viewModel.onPasswordChange(" 1234 ")
        viewModel.login()
        advanceUntilIdle()

        assertEquals(
            LoginCredenciales(
                nombre = "Daniel Aedo",
                puesto = "Encargado de Bodega",
                rol = "Bodega",
                passwordPropia = "1234"
            ),
            viewModel.loginExitoso.value
        )
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.errorEmail)
        assertNull(viewModel.state.value.errorPassword)
        coVerify(exactly = 1) { repositorio.autenticar("test2@bexai.cl", "1234") }
    }

    private fun escenario07_seleccionarPerfilRapido_cargaCredencialesDelRol() {
        setUp()
        viewModel.seleccionarPerfilRapido("Admin")
        assertEquals("Admin", viewModel.state.value.rolSeleccionado)
        assertEquals("test4@bexai.cl", viewModel.state.value.email)

        viewModel.seleccionarPerfilRapido("Gerencial")

        assertEquals("Gerencial", viewModel.state.value.rolSeleccionado)
        assertEquals("test3@bexai.cl", viewModel.state.value.email)
        assertEquals("1234", viewModel.state.value.password)
    }

    private suspend fun TestScope.escenario08_consumirLogin_limpiaElResultadoExitoso() {
        setUp()
        val usuario = Usuario(
            email = "test4@bexai.cl",
            nombre = "Sofía Morales",
            puesto = "Administrador",
            rol = "Admin",
            password = "1234"
        )
        coEvery {
            repositorio.autenticar("test4@bexai.cl", "1234")
        } returns ResultadoAutenticacion.Exito(usuario)

        viewModel.onEmailChange("test4@bexai.cl")
        viewModel.onPasswordChange("1234")
        viewModel.login()
        advanceUntilIdle()

        viewModel.consumirLogin()

        assertNull(viewModel.loginExitoso.value)
    }

    private suspend fun TestScope.escenario09_registro_conDatosInvalidos_marcaTodosLosErrores() {
        setUp()
        viewModel.onRegistroNombreChange("Ab")
        viewModel.onRegistroEmailChange("correo-sin-punto")
        viewModel.onRegistroPasswordChange("12")
        viewModel.onRegistroConfirmarPasswordChange("99")

        viewModel.registrarUsuario()
        advanceUntilIdle()

        val state = viewModel.registroState.value
        assertEquals("Ingrese al menos 3 caracteres", state.errorNombre)
        assertEquals("Ingrese un correo electrónico válido", state.errorEmail)
        assertEquals("La contraseña debe tener mínimo 4 caracteres", state.errorPassword)
        assertEquals("Las contraseñas no coinciden", state.errorConfirmarPassword)
        assertFalse(state.registroCompletado)
        coVerify(exactly = 0) { repositorio.registrar(any()) }
    }

    private suspend fun TestScope.escenario10_registro_conCorreoDuplicado_bloqueaLaCuenta() {
        setUp()
        coEvery { repositorio.obtenerPorEmail("test1@bexai.cl") } returns Usuario(
            email = "test1@bexai.cl",
            nombre = "Patricio",
            puesto = "Operador",
            rol = "Operador",
            password = "1234"
        )

        viewModel.onRegistroNombreChange("Patricio Duplicado")
        viewModel.onRegistroEmailChange("test1@bexai.cl")
        viewModel.onRegistroPasswordChange("1234")
        viewModel.onRegistroConfirmarPasswordChange("1234")
        viewModel.registrarUsuario()
        advanceUntilIdle()

        assertEquals(
            "Ya existe una cuenta registrada con este correo",
            viewModel.registroState.value.errorEmail
        )
        assertFalse(viewModel.registroState.value.registroCompletado)
        coVerify(exactly = 0) { repositorio.registrar(any()) }
    }

    private suspend fun TestScope.escenario11_registro_valido_creaUsuarioConPuestoPolimorfico() {
        setUp()
        coEvery { repositorio.obtenerPorEmail("nuevo@bexai.cl") } returns null
        coEvery { repositorio.registrar(any()) } returns Unit

        viewModel.onRegistroNombreChange("  Sofía Nueva  ")
        viewModel.onRegistroEmailChange("  NUEVO@BEXAI.CL  ")
        viewModel.onRegistroPasswordChange("clave123")
        viewModel.onRegistroConfirmarPasswordChange("clave123")
        viewModel.onRegistroRolChange("Admin")
        viewModel.registrarUsuario()
        advanceUntilIdle()

        val usuario = slot<Usuario>()
        coVerify(exactly = 1) { repositorio.registrar(capture(usuario)) }
        assertEquals("nuevo@bexai.cl", usuario.captured.email)
        assertEquals("Sofía Nueva", usuario.captured.nombre)
        assertEquals("Administrador", usuario.captured.puesto)
        assertEquals("Admin", usuario.captured.rol)
        assertTrue(viewModel.registroState.value.registroCompletado)
        assertFalse(viewModel.registroState.value.isLoading)
    }

    private suspend fun TestScope.escenario12_consumirRegistroCompletado_limpiaElEstado() {
        setUp()
        coEvery { repositorio.obtenerPorEmail(any()) } returns null
        coEvery { repositorio.registrar(any()) } returns Unit

        viewModel.onRegistroNombreChange("Usuario Prueba")
        viewModel.onRegistroEmailChange("prueba@bexai.cl")
        viewModel.onRegistroPasswordChange("1234")
        viewModel.onRegistroConfirmarPasswordChange("1234")
        viewModel.registrarUsuario()
        advanceUntilIdle()

        viewModel.consumirRegistroCompletado()

        assertEquals("", viewModel.registroState.value.nombre)
        assertEquals("", viewModel.registroState.value.email)
        assertFalse(viewModel.registroState.value.registroCompletado)
    }
}
