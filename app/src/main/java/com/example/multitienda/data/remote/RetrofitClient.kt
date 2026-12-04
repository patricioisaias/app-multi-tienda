package com.example.multitienda.data.remote

import android.os.Build
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Cliente Retrofit centralizado para la Fase 4 (IE 3.1.2 y IE 3.1.3).
 *
 * Detecta automáticamente si la aplicación corre en un Emulador de Android Studio
 * (usa 10.0.2.2) o en un Celular Físico conectado por cable USB con `adb reverse`
 * (usa 127.0.0.1).
 *
 * Expone los 4 clientes Retrofit listos para todo el equipo:
 * - [usuarioApi] / [retrofitUsuarios] -> MS-1 ms-usuarios (Puerto 8081 - Patricio)
 * - [retrofitProductos]               -> MS-2 ms-productos (Puerto 8082 - Daniel)
 * - [retrofitMovimientos]             -> MS-3 ms-movimientos (Puerto 8083 - Angelo)
 * - [retrofitApiExterna]              -> API Pública mindicador.cl (HTTPS - Angelo)
 */
object RetrofitClient {

    private const val PUERTO_USUARIOS = 8081
    private const val PUERTO_PRODUCTOS = 8082
    private const val PUERTO_MOVIMIENTOS = 8083
    private const val BASE_URL_MINDICADOR = "https://mindicador.cl/"

    /**
     * Si se requiere probar por Wi-Fi sin cable USB, basta asignar aquí la IP LAN del PC
     * (por ejemplo: "192.168.1.50"). Si es null, usa detección automática Emulador/USB.
     */
    @Volatile
    var hostPersonalizado: String? = null

    fun esEmulador(): Boolean {
        return try {
            val fingerprint = Build.FINGERPRINT.orEmpty()
            val model = Build.MODEL.orEmpty()
            val manufacturer = Build.MANUFACTURER.orEmpty()
            val brand = Build.BRAND.orEmpty()
            val device = Build.DEVICE.orEmpty()
            val product = Build.PRODUCT.orEmpty()

            fingerprint.startsWith("generic") ||
                fingerprint.startsWith("unknown") ||
                model.contains("google_sdk") ||
                model.contains("Emulator") ||
                model.contains("Android SDK built for x86") ||
                manufacturer.contains("Genymotion") ||
                (brand.startsWith("generic") && device.startsWith("generic")) ||
                product == "google_sdk" ||
                product.contains("sdk_gphone")
        } catch (_: Throwable) {
            // En pruebas unitarias JVM donde Build.* no está inicializado
            true
        }
    }

    fun obtenerHostBackend(): String {
        val custom = hostPersonalizado?.trim()
        if (!custom.isNullOrEmpty()) return custom
        return if (esEmulador()) "10.0.2.2" else "127.0.0.1"
    }

    fun baseUrlUsuarios(): String = "http://${obtenerHostBackend()}:$PUERTO_USUARIOS/"
    fun baseUrlProductos(): String = "http://${obtenerHostBackend()}:$PUERTO_PRODUCTOS/"
    fun baseUrlMovimientos(): String = "http://${obtenerHostBackend()}:$PUERTO_MOVIMIENTOS/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    /**
     * Timeouts breves (3s conexión, 5s lectura) para que si un microservicio local
     * está apagado, el respaldo Offline-First con Room responda casi al instante.
     */
    private val okHttpLocalClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    private val okHttpExternoClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private fun crearRetrofitLocal(baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpLocalClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    /** Retrofit para MS-1: ms-usuarios (Puerto 8081 - Patricio) */
    val retrofitUsuarios: Retrofit by lazy { crearRetrofitLocal(baseUrlUsuarios()) }

    /** Retrofit para MS-2: ms-productos (Puerto 8082 - Daniel) */
    val retrofitProductos: Retrofit by lazy { crearRetrofitLocal(baseUrlProductos()) }

    /** Retrofit para MS-3: ms-movimientos (Puerto 8083 - Angelo) */
    val retrofitMovimientos: Retrofit by lazy { crearRetrofitLocal(baseUrlMovimientos()) }

    /** Retrofit para API Externa Pública: https://mindicador.cl/ (Angelo - IE 3.1.3) */
    val retrofitApiExterna: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_MINDICADOR)
            .client(okHttpExternoClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    /** Servicio listo para consumir MS-1 (Usuarios, Auth y Tiendas) */
    val usuarioApi: UsuarioApiService by lazy {
        retrofitUsuarios.create(UsuarioApiService::class.java)
    }

    /** Servicio listo para consumir MS-2 (Catálogo de Productos e Inventario) */
    val productoApi: ProductoApiService by lazy {
        retrofitProductos.create(ProductoApiService::class.java)
    }

    /** Servicio listo para consumir MS-3 (Movimientos, Auditoría y Alertas) */
    val movimientoApi: MovimientoApiService by lazy {
        retrofitMovimientos.create(MovimientoApiService::class.java)
    }
}
