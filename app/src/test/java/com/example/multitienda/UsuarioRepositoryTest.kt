package com.example.multitienda

import com.example.multitienda.data.local.UsuarioDAO
import com.example.multitienda.data.remote.LoginRequestDto
import com.example.multitienda.data.remote.UsuarioApiService
import com.example.multitienda.data.remote.UsuarioRemotoDto
import com.example.multitienda.data.repository.ResultadoAutenticacion
import com.example.multitienda.data.repository.UsuarioRepository
import com.example.multitienda.modelo.Usuario
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

/**
 * Pruebas unitarias de UsuarioRepository verificando estrategia Offline-First
 * entre Retrofit (ms-usuarios) y Room (UsuarioDAO) (IE 3.2.1).
 */
class UsuarioRepositoryTest {

    private lateinit var dao: UsuarioDAO
    private lateinit var api: UsuarioApiService
    private lateinit var repository: UsuarioRepository

    @Before
    fun setUp() {
        dao = mockk(relaxed = true)
        api = mockk(relaxed = true)
        repository = UsuarioRepository(dao = dao, api = api)
    }

    @Test
    fun autenticar_onlineExitoso_sincronizaRoomYRetornaExito() = runTest {
        val remoto = UsuarioRemotoDto(
            id = 1L,
            email = "test1@bexai.cl",
            nombre = "Patricio Céspedes",
            puesto = "Operador de Terreno",
            rol = "Operador"
        )
        coEvery { api.login(LoginRequestDto("test1@bexai.cl", "1234")) } returns Response.success(remoto)

        val resultado = repository.autenticar("TEST1@BEXAI.CL", "1234")

        assertTrue(resultado is ResultadoAutenticacion.Exito)
        val usuario = (resultado as ResultadoAutenticacion.Exito).usuario
        assertEquals("Patricio Céspedes", usuario.nombre)
        coVerify(exactly = 1) { dao.guardarOActualizar(usuario) }
    }

    @Test
    fun autenticar_online401ConUsuarioEnRoom_retornaPasswordIncorrecta() = runTest {
        val errorBody = """{"error":"Contrasena incorrecta"}""".toResponseBody("application/json".toMediaType())
        coEvery { api.login(any()) } returns Response.error(401, errorBody)
        coEvery { dao.obtenerPorEmail("test1@bexai.cl") } returns
            Usuario("test1@bexai.cl", "Patricio", "Operador de Terreno", "Operador", "1234")

        val resultado = repository.autenticar("test1@bexai.cl", "mal-pass")

        assertEquals(ResultadoAutenticacion.PasswordIncorrecta, resultado)
    }

    @Test
    fun autenticar_backendSinConexion_usaRespaldoOfflineFirstEnRoom() = runTest {
        coEvery { api.login(any()) } throws IOException("Sin conexión al servidor 8081")
        val local = Usuario("test2@bexai.cl", "Daniel Aedo", "Encargado de Bodega", "Bodega", "1234")
        coEvery { dao.obtenerPorEmail("test2@bexai.cl") } returns local

        val exito = repository.autenticar("test2@bexai.cl", "1234")
        val fallo = repository.autenticar("test2@bexai.cl", "0000")

        assertEquals(ResultadoAutenticacion.Exito(local), exito)
        assertEquals(ResultadoAutenticacion.PasswordIncorrecta, fallo)
    }

    @Test
    fun registrar_guardaEnRoomYEnviaAMicroservicioSinFallarSiEstaOffline() = runTest {
        coEvery { api.registrarUsuario(any()) } throws IOException("Offline")
        val nuevo = Usuario("Nuevo@Bexai.cl", "Lucas Díaz", "Auditor de Calidad", "Auditor", "5555")

        repository.registrar(nuevo)

        coVerify(exactly = 1) { dao.guardarOActualizar(nuevo.copy(email = "nuevo@bexai.cl")) }
        coVerify(exactly = 1) { api.registrarUsuario(any()) }
    }

    @Test
    fun actualizarPassword_actualizaEnRoomYMicroservicio() = runTest {
        val remoto = UsuarioRemotoDto(2L, "test2@bexai.cl", "Daniel Aedo", "Encargado de Bodega", "Bodega")
        coEvery { api.recuperarPassword(any()) } returns Response.success(remoto)
        coEvery { dao.actualizarPassword("test2@bexai.cl", "9999") } returns 1

        val actualizado = repository.actualizarPassword("TEST2@BEXAI.CL", "9999")

        assertTrue(actualizado)
        coVerify(exactly = 1) { dao.actualizarPassword("test2@bexai.cl", "9999") }
        coVerify(exactly = 1) { api.recuperarPassword(any()) }
    }

    @Test
    fun sembrarSiVacio_insertaSemillaSoloCuandoTablaEstaVacia() = runTest {
        coEvery { dao.contarUsuarios() } returns 0
        repository.sembrarSiVacio()
        coVerify(exactly = 1) { dao.insertarTodos(UsuarioRepository.usuariosDeEjemplo) }

        coEvery { dao.contarUsuarios() } returns 8
        repository.sembrarSiVacio()
        coVerify(exactly = 1) { dao.insertarTodos(any()) }
    }

    @Test
    fun actualizarPassword_correoInexistenteOffline_retornaFalse() = runTest {
        coEvery { api.recuperarPassword(any()) } throws IOException("Offline")
        coEvery { dao.actualizarPassword("noexiste@bexai.cl", "9999") } returns 0

        val actualizado = repository.actualizarPassword("noexiste@bexai.cl", "9999")

        assertFalse(actualizado)
    }
}
