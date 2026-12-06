package com.example.multitienda.data.remote

import android.os.Build
import com.example.multitienda.BuildConfig
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Cliente Retrofit centralizado para la Fase 4 (IE 3.1.2 y IE 3.1.3).
 *
 * En build **debug** detecta automáticamente si la aplicación corre en un
 * Emulador de Android Studio (usa 10.0.2.2) o en un Celular Físico conectado
 * por cable USB con `adb reverse` (usa 127.0.0.1).
 *
 * En build **release** usa las URLs HTTPS de Render configuradas en
 * `BuildConfig` (variables `MULTITIENDA_*_URL` al compilar), pensadas para la
 * demo con backend en la nube.
 *
 * Expone los 4 clientes Retrofit listos para todo el equipo:
 * - [usuarioApi] / [retrofitUsuarios] -> MS-1 ms-usuarios (Puerto local 8081)
 * - [retrofitProductos]               -> MS-2 ms-productos (Puerto local 8082)
 * - [retrofitMovimientos]             -> MS-3 ms-movimientos (Puerto local 8083)
 * - [retrofitApiExterna]              -> API Pública mindicador.cl (HTTPS)
 */
object RetrofitClient {

    private const val PUERTO_USUARIOS = 8081
    private const val PUERTO_PRODUCTOS = 8082
    private const val PUERTO_MOVIMIENTOS = 8083
    private const val BASE_URL_MINDICADOR = "https://mindicador.cl/"
    private const val BASE_URL_OPEN_FOOD_FACTS = "https://world.openfoodfacts.org/"

    /** En release siempre se consume el backend desplegado en Render. */
    private val usandoBackendNube: Boolean = !BuildConfig.DEBUG

    /**
     * Si se requiere probar por Wi-Fi sin cable USB, basta asignar aquí la IP LAN del PC
     * (por ejemplo: "192.168.1.50"). Si es null, usa detección automática Emulador/USB.
     */
    @Volatile
    var hostPersonalizado: String? = null

    /** Contexto de sesión activo enviado en encabezados HTTP X-User-Role / X-User-Email al backend. */
    @Volatile
    var rolSesionActual: String? = null

    @Volatile
    var emailSesionActual: String? = null

    fun configurarSesion(rol: String?, email: String?) {
        rolSesionActual = rol?.trim()?.takeIf { it.isNotEmpty() }
        emailSesionActual = email?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    }

    fun limpiarSesion() {
        rolSesionActual = null
        emailSesionActual = null
    }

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

    fun baseUrlUsuarios(): String =
        if (usandoBackendNube) {
            BuildConfig.BACKEND_USUARIOS_URL
        } else {
            "http://${obtenerHostBackend()}:$PUERTO_USUARIOS/"
        }

    fun baseUrlProductos(): String =
        if (usandoBackendNube) {
            BuildConfig.BACKEND_PRODUCTOS_URL
        } else {
            "http://${obtenerHostBackend()}:$PUERTO_PRODUCTOS/"
        }

    fun baseUrlMovimientos(): String =
        if (usandoBackendNube) {
            BuildConfig.BACKEND_MOVIMIENTOS_URL
        } else {
            "http://${obtenerHostBackend()}:$PUERTO_MOVIMIENTOS/"
        }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    /**
     * En local los timeouts son breves (3s/5s) para que el respaldo Offline-First
     * con Room responda casi al instante. En Render se amplían (30s/60s) porque
     * los servicios gratuitos pueden tardar en despertar tras un periodo inactivo.
     */
    private val okHttpBackendClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val builder = chain.request().newBuilder()
                rolSesionActual?.let { builder.header("X-User-Role", it) }
                emailSesionActual?.let { builder.header("X-User-Email", it) }
                chain.proceed(builder.build())
            }
            .addInterceptor(loggingInterceptor)
            .connectTimeout(if (usandoBackendNube) 30L else 3L, TimeUnit.SECONDS)
            .readTimeout(if (usandoBackendNube) 60L else 5L, TimeUnit.SECONDS)
            .writeTimeout(if (usandoBackendNube) 30L else 5L, TimeUnit.SECONDS)
            .build()
    }

    private val okHttpExternoClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private fun crearRetrofitBackend(baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpBackendClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    /** Retrofit para MS-1: ms-usuarios (local 8081 / Render en release) */
    val retrofitUsuarios: Retrofit by lazy { crearRetrofitBackend(baseUrlUsuarios()) }

    /** Retrofit para MS-2: ms-productos (local 8082 / Render en release) */
    val retrofitProductos: Retrofit by lazy { crearRetrofitBackend(baseUrlProductos()) }

    /** Retrofit para MS-3: ms-movimientos (local 8083 / Render en release) */
    val retrofitMovimientos: Retrofit by lazy { crearRetrofitBackend(baseUrlMovimientos()) }

    /** Retrofit para API Externa Pública: https://mindicador.cl/ (Angelo - IE 3.1.3) */
    val retrofitApiExterna: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_MINDICADOR)
            .client(okHttpExternoClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    /** Retrofit para API Externa Pública de Productos: https://world.openfoodfacts.org/ */
    val retrofitOpenFoodFacts: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_OPEN_FOOD_FACTS)
            .client(okHttpExternoClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    /** Servicio listo para consumir Open Food Facts v2 por código de barras */
    val openFoodFactsApi: OpenFoodFactsApiService by lazy {
        retrofitOpenFoodFacts.create(OpenFoodFactsApiService::class.java)
    }

    /** Servicio listo para consumir MS-1 (Usuarios, Auth y Tiendas) */
    val usuarioApi: UsuarioApiService by lazy {
        retrofitUsuarios.create(UsuarioApiService::class.java)
    }

    /** Cliente OkHttp compartido para cargas de recursos e imágenes autenticadas. */
    val httpClient: OkHttpClient
        get() = okHttpBackendClient

    fun resolverUrlImagenProducto(referencia: String?): String? {
        val limpia = referencia?.trim().orEmpty()
        if (limpia.isEmpty()) return null
        return when {
            limpia.startsWith("http://", ignoreCase = true) ||
                limpia.startsWith("https://", ignoreCase = true) -> limpia
            limpia.startsWith("/") -> baseUrlProductos().trimEnd('/') + limpia
            else -> null
        }
    }

    /** Servicio listo para consumir MS-2 (Catálogo de Productos e Inventario) */
    val productoApi: ProductoApiService by lazy {
        retrofitProductos.create(ProductoApiService::class.java)
    }

    /** Servicio listo para consumir MS-2 (Categorías de Productos) */
    val categoriaApi: CategoriaApiService by lazy {
        retrofitProductos.create(CategoriaApiService::class.java)
    }

    /** Servicio listo para consumir MS-2 (Inventario independiente por sucursal) */
    val inventarioApi: InventarioSucursalApiService by lazy {
        retrofitProductos.create(InventarioSucursalApiService::class.java)
    }

    /** Servicio listo para consumir MS-3 (Movimientos, Auditoría y Alertas) */
    val movimientoApi: MovimientoApiService by lazy {
        retrofitMovimientos.create(MovimientoApiService::class.java)
    }
}
