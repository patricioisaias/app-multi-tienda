package com.example.multitienda.data.repository

import android.content.Context
import com.example.multitienda.data.remote.ActualizarTiendaRequestDto
import com.example.multitienda.data.remote.RetrofitClient
import com.example.multitienda.data.remote.UsuarioApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SucursalTienda(
    val id: String,
    val nombre: String,
    val direccion: String,
    val tipo: String,
    val habilitada: Boolean = true
)

/**
 * Repositorio de sucursales/tiendas con estrategia Offline-First (IE 3.1.2).
 *
 * Sincroniza el estado de habilitación contra MS-1 (`ms-usuarios`, `/api/tiendas`)
 * mediante Retrofit y conserva copia local en SharedPreferences para operar
 * incluso si el backend no se encuentra activo.
 */
object TiendaRepository {

    private const val PREFS_NAME = "multitienda_sucursales_prefs"

    private val sucursalesBase = listOf(
        SucursalTienda(
            id = "T-01",
            nombre = "Bodega Pudahuel (Central)",
            direccion = "Parque Enea #1240",
            tipo = "Bodega Principal",
            habilitada = true
        ),
        SucursalTienda(
            id = "T-02",
            nombre = "Sucursal Santiago Centro",
            direccion = "Av. Libertador B. O'Higgins #450",
            tipo = "Tienda Retail",
            habilitada = true
        ),
        SucursalTienda(
            id = "T-03",
            nombre = "Tienda Providencia",
            direccion = "Av. Providencia #1890",
            tipo = "Tienda Retail",
            habilitada = true
        ),
        SucursalTienda(
            id = "T-04",
            nombre = "Bodega Logística Sur",
            direccion = "Camino Nos #500, San Bernardo",
            tipo = "Bodega Satélite",
            habilitada = true
        )
    )

    private val _tiendas = MutableStateFlow(sucursalesBase)
    val tiendas: StateFlow<List<SucursalTienda>> = _tiendas.asStateFlow()

    fun cargarTiendas(context: Context): List<SucursalTienda> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val actualizadas = sucursalesBase.map { tienda ->
            val habilitada = prefs.getBoolean("tienda_${tienda.id}", true)
            tienda.copy(habilitada = habilitada)
        }
        // Garantizar que al menos una tienda esté habilitada
        val listaSegura = if (actualizadas.none { it.habilitada }) {
            actualizadas.mapIndexed { index, t -> if (index == 0) t.copy(habilitada = true) else t }
        } else {
            actualizadas
        }
        _tiendas.value = listaSegura
        return listaSegura
    }

    /**
     * Consulta `GET /api/tiendas` en MS-1 y actualiza la caché local + StateFlow.
     * Si el microservicio está apagado, mantiene los datos locales sin lanzar error.
     */
    suspend fun sincronizarDesdeServidor(
        context: Context,
        api: UsuarioApiService = RetrofitClient.usuarioApi
    ): List<SucursalTienda> {
        return try {
            val respuesta = api.listarTiendas()
            val remotas = respuesta.body()
            if (respuesta.isSuccessful && !remotas.isNullOrEmpty()) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val editor = prefs.edit()
                val mapeadas = remotas.map { dto ->
                    editor.putBoolean("tienda_${dto.id}", dto.habilitada)
                    SucursalTienda(
                        id = dto.id,
                        nombre = dto.nombre,
                        direccion = dto.direccion,
                        tipo = dto.tipo,
                        habilitada = dto.habilitada
                    )
                }
                editor.apply()
                _tiendas.value = mapeadas
                mapeadas
            } else {
                cargarTiendas(context)
            }
        } catch (_: Exception) {
            cargarTiendas(context)
        }
    }

    fun cambiarEstadoTienda(context: Context, id: String, nuevoEstado: Boolean): Boolean {
        val actuales = cargarTiendas(context)
        val habilitadasCount = actuales.count { it.habilitada }
        // Impedir que se desactive la última tienda habilitada
        if (!nuevoEstado && habilitadasCount <= 1) {
            return false
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("tienda_$id", nuevoEstado).apply()
        cargarTiendas(context)
        return true
    }

    /**
     * Cambia el estado de una sucursal localmente y lo sincroniza con MS-1 (`PUT /api/tiendas/{id}`).
     */
    suspend fun cambiarEstadoTiendaRemoto(
        context: Context,
        id: String,
        nuevoEstado: Boolean,
        api: UsuarioApiService = RetrofitClient.usuarioApi
    ): Boolean {
        val permitidoLocal = cambiarEstadoTienda(context, id, nuevoEstado)
        if (!permitidoLocal) return false

        try {
            val respuesta = api.actualizarTienda(
                id = id,
                request = ActualizarTiendaRequestDto(habilitada = nuevoEstado)
            )
            if (respuesta.isSuccessful) {
                sincronizarDesdeServidor(context, api)
            }
        } catch (_: Exception) {
            // Modo Offline-First: el cambio ya quedó persistido localmente
        }
        return true
    }

    fun obtenerTiendaActivaValida(context: Context, tiendaPreferida: String): String {
        val lista = _tiendas.value.ifEmpty { cargarTiendas(context) }
        val encontrada = lista.find { it.nombre == tiendaPreferida && it.habilitada }
        return encontrada?.nombre
            ?: lista.firstOrNull { it.habilitada }?.nombre
            ?: "Bodega Pudahuel (Central)"
    }
}
