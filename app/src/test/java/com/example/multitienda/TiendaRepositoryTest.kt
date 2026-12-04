package com.example.multitienda

import android.content.Context
import android.content.SharedPreferences
import com.example.multitienda.data.remote.TiendaRemotaDto
import com.example.multitienda.data.remote.UsuarioApiService
import com.example.multitienda.data.repository.TiendaRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

/**
 * Pruebas unitarias de TiendaRepository validando persistencia local,
 * bloqueo al suspender la última sucursal activa y sincronización con ms-usuarios (IE 3.2.1).
 */
class TiendaRepositoryTest {

    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor
    private lateinit var almacenamiento: MutableMap<String, Boolean>

    @Before
    fun setUp() {
        almacenamiento = mutableMapOf()
        context = mockk(relaxed = true)
        prefs = mockk(relaxed = true)
        editor = mockk(relaxed = true)

        every { context.getSharedPreferences(any(), any()) } returns prefs
        every { prefs.edit() } returns editor
        every { prefs.getBoolean(any(), any()) } answers {
            almacenamiento[firstArg()] ?: secondArg()
        }
        every { editor.putBoolean(any(), any()) } answers {
            almacenamiento[firstArg()] = secondArg()
            editor
        }
        every { editor.apply() } returns Unit
    }

    @Test
    fun cargarTiendas_retornaCuatroSucursalesOperativasPorDefecto() {
        val lista = TiendaRepository.cargarTiendas(context)

        assertEquals(4, lista.size)
        assertTrue(lista.all { it.habilitada })
    }

    @Test
    fun cambiarEstadoTienda_impideDesactivarUltimaTiendaActiva() {
        assertTrue(TiendaRepository.cambiarEstadoTienda(context, "T-02", false))
        assertTrue(TiendaRepository.cambiarEstadoTienda(context, "T-03", false))
        assertTrue(TiendaRepository.cambiarEstadoTienda(context, "T-04", false))

        // Intentar suspender la única tienda restante (T-01) debe retornar false
        val resultadoUltima = TiendaRepository.cambiarEstadoTienda(context, "T-01", false)
        assertFalse(resultadoUltima)

        val habilitadas = TiendaRepository.cargarTiendas(context).filter { it.habilitada }
        assertEquals(1, habilitadas.size)
        assertEquals("T-01", habilitadas.first().id)
    }

    @Test
    fun obtenerTiendaActivaValida_reasignaSiPreferidaFueSuspendida() {
        TiendaRepository.cambiarEstadoTienda(context, "T-01", false)

        val activa = TiendaRepository.obtenerTiendaActivaValida(context, "Bodega Pudahuel (Central)")

        assertEquals("Sucursal Santiago Centro", activa)
    }

    @Test
    fun sincronizarDesdeServidor_actualizaEstadoLocalCuandoBackendResponde() = runTest {
        val api = mockk<UsuarioApiService>()
        val remotas = listOf(
            TiendaRemotaDto("T-01", "Bodega Pudahuel (Central)", "Parque Enea #1240", "Bodega Principal", true),
            TiendaRemotaDto("T-02", "Sucursal Santiago Centro", "Av. O'Higgins #450", "Tienda Retail", false)
        )
        coEvery { api.listarTiendas() } returns Response.success(remotas)

        val resultado = TiendaRepository.sincronizarDesdeServidor(context, api)

        assertEquals(2, resultado.size)
        assertTrue(resultado.first { it.id == "T-01" }.habilitada)
        assertFalse(resultado.first { it.id == "T-02" }.habilitada)
    }

    @Test
    fun cambiarEstadoTiendaRemoto_operaOfflineSinCaerSiServidorEstaApagado() = runTest {
        val api = mockk<UsuarioApiService>()
        coEvery { api.actualizarTienda(any(), any()) } throws IOException("Offline")

        val ok = TiendaRepository.cambiarEstadoTiendaRemoto(context, "T-03", false, api)

        assertTrue(ok)
        assertFalse(TiendaRepository.cargarTiendas(context).first { it.id == "T-03" }.habilitada)
        coVerify(exactly = 1) { api.actualizarTienda("T-03", any()) }
    }
}
