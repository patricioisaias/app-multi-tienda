package com.example.multitienda.viewmodel

import android.app.Application
import com.example.multitienda.data.repository.UsuarioRepository
import com.example.multitienda.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas unitarias de la recuperación de contraseña (IE 3.2.1 — Fase 5).
 * Cubre validaciones del formulario, actualización exitosa y correo no registrado.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecuperarPasswordViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val application: Application = mockk(relaxed = true)
    private lateinit var usuarioRepository: UsuarioRepository
    private lateinit var viewModel: RecuperarPasswordViewModel

    @Before
    fun setUp() {
        usuarioRepository = mockk(relaxed = true)
        viewModel = RecuperarPasswordViewModel(application, usuarioRepository)
    }

    @Test
    fun `correo vacio muestra error sin llamar al repositorio`() =
        runTest(mainDispatcherRule.dispatcher) {
            llenarFormulario(email = "", nueva = "1234", confirmar = "1234")
            viewModel.recuperar()

            assertNotNull(viewModel.state.value.errorEmail)
            coVerify(exactly = 0) { usuarioRepository.actualizarPassword(any(), any()) }
        }

    @Test
    fun `correo invalido muestra error`() =
        runTest(mainDispatcherRule.dispatcher) {
            llenarFormulario(email = "correo-sin-arroba", nueva = "1234", confirmar = "1234")
            viewModel.recuperar()

            assertNotNull(viewModel.state.value.errorEmail)
            coVerify(exactly = 0) { usuarioRepository.actualizarPassword(any(), any()) }
        }

    @Test
    fun `password corta muestra error`() =
        runTest(mainDispatcherRule.dispatcher) {
            llenarFormulario(email = "ana@duoc.cl", nueva = "12", confirmar = "12")
            viewModel.recuperar()

            assertNotNull(viewModel.state.value.errorPassword)
            coVerify(exactly = 0) { usuarioRepository.actualizarPassword(any(), any()) }
        }

    @Test
    fun `confirmacion distinta muestra error`() =
        runTest(mainDispatcherRule.dispatcher) {
            llenarFormulario(email = "ana@duoc.cl", nueva = "1234", confirmar = "5678")
            viewModel.recuperar()

            assertNotNull(viewModel.state.value.errorConfirmar)
            coVerify(exactly = 0) { usuarioRepository.actualizarPassword(any(), any()) }
        }

    @Test
    fun `recuperacion exitosa marca actualizado`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery {
                usuarioRepository.actualizarPassword("ana@duoc.cl", "1234")
            } returns true

            llenarFormulario(email = " Ana@Duoc.cl ", nueva = "1234", confirmar = "1234")
            viewModel.recuperar()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state.actualizado)
            assertFalse(state.isLoading)
            assertNull(state.errorEmail)
            coVerify {
                usuarioRepository.actualizarPassword("ana@duoc.cl", "1234")
            }
        }

    @Test
    fun `correo no registrado muestra error y no marca actualizado`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery {
                usuarioRepository.actualizarPassword("desconocido@duoc.cl", "1234")
            } returns false

            llenarFormulario(
                email = "desconocido@duoc.cl",
                nueva = "1234",
                confirmar = "1234"
            )
            viewModel.recuperar()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertNotNull(state.errorEmail)
            assertFalse(state.isLoading)
            assertFalse(state.actualizado)
        }

    @Test
    fun `consumir actualizado reinicia el formulario`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery {
                usuarioRepository.actualizarPassword("ana@duoc.cl", "1234")
            } returns true

            llenarFormulario(email = "ana@duoc.cl", nueva = "1234", confirmar = "1234")
            viewModel.recuperar()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.actualizado)

            viewModel.consumirActualizado()

            val state = viewModel.state.value
            assertFalse(state.actualizado)
            assertEquals("", state.email)
            assertEquals("", state.nuevaPassword)
        }

    private fun llenarFormulario(email: String, nueva: String, confirmar: String) {
        viewModel.onEmailChange(email)
        viewModel.onNuevaPasswordChange(nueva)
        viewModel.onConfirmarPasswordChange(confirmar)
    }
}
