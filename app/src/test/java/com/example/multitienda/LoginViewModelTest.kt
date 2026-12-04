package com.example.multitienda

import android.app.Application
import com.example.multitienda.data.repository.ResultadoAutenticacion
import com.example.multitienda.data.repository.UsuarioRepository
import com.example.multitienda.modelo.Usuario
import com.example.multitienda.viewmodel.LoginViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias de LoginViewModel con JUnit 4, MockK y Coroutines Test (IE 3.2.1).
 * Valida autenticación, selección rápida de los 4 roles y flujo completo de registro.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var application: Application
    private lateinit var usuarioRepository: UsuarioRepository
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        application = mockk(relaxed = true)
        usuarioRepository = mockk(relaxed = true)
        coEvery { usuarioRepository.sembrarSiVacio() } returns Unit
        viewModel = LoginViewModel(application, usuarioRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun seleccionarPerfilRapido_actualizaCredencialesParaLosCuatroRoles() {
        viewModel.seleccionarPerfilRapido("Bodega")
        assertEquals("test2@bexai.cl", viewModel.state.value.email)
        assertEquals("Bodega", viewModel.state.value.rolSeleccionado)

        viewModel.seleccionarPerfilRapido("Auditor")
        assertEquals("test4@bexai.cl", viewModel.state.value.email)
        assertEquals("Auditor", viewModel.state.value.rolSeleccionado)

        viewModel.seleccionarPerfilRapido("Gerencial")
        assertEquals("test3@bexai.cl", viewModel.state.value.email)
        assertEquals("Gerencial", viewModel.state.value.rolSeleccionado)

        viewModel.seleccionarPerfilRapido("Operador")
        assertEquals("test1@bexai.cl", viewModel.state.value.email)
        assertEquals("Operador", viewModel.state.value.rolSeleccionado)
    }

    @Test
    fun login_conCamposVaciosOEmailInvalido_muestraErroresSinConsultarRepositorio() = runTest {
        viewModel.onEmailChange("")
        viewModel.onPasswordChange("")
        viewModel.login()
        advanceUntilIdle()

        assertEquals("El correo es obligatorio", viewModel.state.value.errorEmail)
        assertEquals("La contraseña es obligatoria", viewModel.state.value.errorPassword)
        assertNull(viewModel.loginExitoso.value)

        viewModel.onEmailChange("correo-sin-arroba")
        viewModel.onPasswordChange("1234")
        viewModel.login()
        advanceUntilIdle()

        assertEquals("Correo inválido", viewModel.state.value.errorEmail)
        assertNull(viewModel.state.value.errorPassword)
        coVerify(exactly = 0) { usuarioRepository.autenticar(any(), any()) }
    }

    @Test
    fun login_usuarioNoRegistrado_asignaErrorEmail() = runTest {
        coEvery { usuarioRepository.autenticar("nadie@bexai.cl", "1234") } returns
            ResultadoAutenticacion.UsuarioNoRegistrado

        viewModel.onEmailChange("nadie@bexai.cl")
        viewModel.onPasswordChange("1234")
        viewModel.login()
        advanceUntilIdle()

        assertEquals("Usuario no registrado", viewModel.state.value.errorEmail)
        assertNull(viewModel.state.value.errorPassword)
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.loginExitoso.value)
    }

    @Test
    fun login_passwordIncorrecta_asignaErrorPassword() = runTest {
        coEvery { usuarioRepository.autenticar("test1@bexai.cl", "9999") } returns
            ResultadoAutenticacion.PasswordIncorrecta

        viewModel.onEmailChange("test1@bexai.cl")
        viewModel.onPasswordChange("9999")
        viewModel.login()
        advanceUntilIdle()

        assertNull(viewModel.state.value.errorEmail)
        assertEquals("Contraseña incorrecta", viewModel.state.value.errorPassword)
        assertNull(viewModel.loginExitoso.value)
    }

    @Test
    fun login_credencialesValidas_emiteLoginExitosoYPermiteConsumir() = runTest {
        val usuario = Usuario(
            email = "test1@bexai.cl",
            nombre = "Patricio Céspedes",
            puesto = "Operador de Terreno",
            rol = "Operador",
            password = "1234"
        )
        coEvery { usuarioRepository.autenticar("test1@bexai.cl", "1234") } returns
            ResultadoAutenticacion.Exito(usuario)

        viewModel.onEmailChange("  TEST1@BEXAI.CL  ")
        viewModel.onPasswordChange("1234")
        viewModel.login()
        advanceUntilIdle()

        val credenciales = viewModel.loginExitoso.value
        assertNotNull(credenciales)
        assertEquals("Patricio Céspedes", credenciales?.nombre)
        assertEquals("Operador", credenciales?.rol)
        assertFalse(viewModel.state.value.isLoading)

        viewModel.consumirLogin()
        assertNull(viewModel.loginExitoso.value)
    }

    @Test
    fun registrarUsuario_conDatosInvalidos_marcaTodosLosErroresDeValidacion() = runTest {
        viewModel.onRegistroNombreChange("Jo")
        viewModel.onRegistroEmailChange("invalido")
        viewModel.onRegistroPasswordChange("12")
        viewModel.onRegistroConfirmarPasswordChange("34")
        viewModel.registrarUsuario()
        advanceUntilIdle()

        val r = viewModel.registroState.value
        assertEquals("Ingrese al menos 3 caracteres", r.errorNombre)
        assertEquals("Ingrese un correo electrónico válido", r.errorEmail)
        assertEquals("La contraseña debe tener mínimo 4 caracteres", r.errorPassword)
        assertEquals("Las contraseñas no coinciden", r.errorConfirmarPassword)
        assertFalse(r.registroCompletado)
        coVerify(exactly = 0) { usuarioRepository.registrar(any()) }
    }

    @Test
    fun registrarUsuario_conCorreoDuplicado_bloqueaAlta() = runTest {
        val existente = Usuario("test1@bexai.cl", "Patricio", "Operador de Terreno", "Operador", "1234")
        coEvery { usuarioRepository.obtenerPorEmail("test1@bexai.cl") } returns existente

        viewModel.onRegistroNombreChange("Nuevo Usuario")
        viewModel.onRegistroEmailChange("test1@bexai.cl")
        viewModel.onRegistroPasswordChange("abcd")
        viewModel.onRegistroConfirmarPasswordChange("abcd")
        viewModel.onRegistroRolChange("Auditor")
        viewModel.registrarUsuario()
        advanceUntilIdle()

        assertEquals("Ya existe una cuenta registrada con este correo", viewModel.registroState.value.errorEmail)
        assertFalse(viewModel.registroState.value.registroCompletado)
        coVerify(exactly = 0) { usuarioRepository.registrar(any()) }
    }

    @Test
    fun registrarUsuario_valido_registraConRolPolimorficoYCompletaFlujo() = runTest {
        coEvery { usuarioRepository.obtenerPorEmail("camila@bexai.cl") } returns null
        coEvery { usuarioRepository.registrar(any()) } returns Unit

        viewModel.onRegistroNombreChange("Camila Rojas")
        viewModel.onRegistroEmailChange("Camila@BexAI.cl")
        viewModel.onRegistroPasswordChange("5678")
        viewModel.onRegistroConfirmarPasswordChange("5678")
        viewModel.onRegistroRolChange("Auditor")
        viewModel.registrarUsuario()
        advanceUntilIdle()

        assertTrue(viewModel.registroState.value.registroCompletado)
        coVerify(exactly = 1) {
            usuarioRepository.registrar(
                Usuario(
                    email = "camila@bexai.cl",
                    nombre = "Camila Rojas",
                    puesto = "Auditor de Calidad",
                    rol = "Auditor",
                    password = "5678"
                )
            )
        }

        viewModel.consumirRegistroCompletado()
        assertFalse(viewModel.registroState.value.registroCompletado)
        assertEquals("", viewModel.registroState.value.nombre)
    }
}
