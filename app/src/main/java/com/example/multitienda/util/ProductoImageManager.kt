package com.example.multitienda.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.LruCache
import androidx.core.content.FileProvider
import com.example.multitienda.data.remote.RetrofitClient
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * Gestor de fotografías 1:1 para productos:
 * - Almacena copias optimizadas en almacenamiento privado (`filesDir/product_images`)
 *   para garantizar persistencia offline y evitar pérdida por permisos temporales de URI.
 * - Soporta captura con cámara vía [FileProvider], selección desde galería, caché en
 *   memoria [LruCache] y descarga/caché de imágenes servidas por `ms-productos`.
 */
object ProductoImageManager {

    private const val DIR_PRODUCT_IMAGES = "product_images"
    private const val DIR_CAMERA_CAPTURES = "camera_captures"
    private const val DIR_REMOTE_CACHE = "product_image_cache"
    private const val MAX_DIM_GUARDADO = 1024
    private const val CALIDAD_JPEG = 85

    // Caché en memoria (máx ~12 MB) para desplazamiento fluido en listas 1:1
    private val memoriaCache = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    data class CapturaCamara(
        val archivo: File,
        val uri: Uri
    )

    fun crearArchivoCapturaCamara(context: Context): CapturaCamara {
        val carpeta = File(context.cacheDir, DIR_CAMERA_CAPTURES).apply { mkdirs() }
        val archivo = File(carpeta, "cam_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            archivo
        )
        return CapturaCamara(archivo = archivo, uri = uri)
    }

    /**
     * Procesa y persiste una imagen seleccionada (galería o cámara) en almacenamiento privado
     * optimizado como JPEG, devolviendo la ruta local absoluta lista para guardar y sincronizar.
     */
    suspend fun guardarImagenDesdeUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodificarBitmapDesdeUri(context, uri, MAX_DIM_GUARDADO) ?: return@runCatching null
            val bitmapFinal = escalarProporcional(bitmap, MAX_DIM_GUARDADO)

            val carpeta = File(context.filesDir, DIR_PRODUCT_IMAGES).apply { mkdirs() }
            val destino = File(carpeta, "prod_${UUID.randomUUID().toString().replace("-", "")}.jpg")
            FileOutputStream(destino).use { out ->
                bitmapFinal.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, out)
            }
            if (bitmapFinal !== bitmap) {
                bitmap.recycle()
            }
            val ruta = destino.absolutePath
            invalidarCache(ruta)
            ruta
        }.getOrNull()
    }

    fun esArchivoLocalProducto(referencia: String?): Boolean {
        val limpia = referencia?.trim().orEmpty()
        if (limpia.isEmpty()) return false
        if (limpia.startsWith("http://", true) ||
            limpia.startsWith("https://", true) ||
            limpia.startsWith("/api/") ||
            limpia.startsWith("content://")
        ) {
            return false
        }
        return File(limpia).isFile
    }

    fun eliminarArchivoLocalSiAplica(context: Context, referencia: String?) {
        val limpia = referencia?.trim().orEmpty()
        if (limpia.isEmpty()) return
        invalidarCache(limpia)
        runCatching {
            val archivo = File(limpia)
            val dirPrivado = File(context.filesDir, DIR_PRODUCT_IMAGES).canonicalPath
            if (archivo.exists() && archivo.canonicalPath.startsWith(dirPrivado)) {
                archivo.delete()
            }
        }
    }

    fun invalidarCache(referencia: String?) {
        if (referencia.isNullOrBlank()) return
        val snapshot = memoriaCache.snapshot()
        snapshot.keys.filter { it.startsWith("$referencia@") }.forEach { memoriaCache.remove(it) }
    }

    /**
     * Carga el [Bitmap] desde caché en memoria, almacenamiento local, URI o servidor remoto.
     * Devuelve `null` si no existe imagen o falla la carga (se muestra placeholder genérico).
     */
    suspend fun cargarBitmap(
        context: Context,
        referencia: String?,
        tamanoObjetivoPx: Int = 512
    ): Bitmap? {
        val limpia = referencia?.trim().orEmpty()
        if (limpia.isEmpty()) return null

        val clave = "$limpia@$tamanoObjetivoPx"
        memoriaCache.get(clave)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        return withContext(Dispatchers.IO) {
            val bitmap = runCatching {
                when {
                    limpia.startsWith("content://") || limpia.startsWith("file://") -> {
                        decodificarBitmapDesdeUri(context, Uri.parse(limpia), tamanoObjetivoPx)
                    }
                    File(limpia).isFile -> {
                        decodificarBitmapDesdeArchivo(File(limpia), tamanoObjetivoPx)
                    }
                    else -> {
                        val urlRemota = RetrofitClient.resolverUrlImagenProducto(limpia) ?: return@runCatching null
                        cargarDesdeUrlConCacheDisco(context, urlRemota, tamanoObjetivoPx)
                    }
                }
            }.getOrNull()

            if (bitmap != null && !bitmap.isRecycled) {
                memoriaCache.put(clave, bitmap)
            }
            bitmap
        }
    }

    private fun cargarDesdeUrlConCacheDisco(
        context: Context,
        url: String,
        maxDim: Int
    ): Bitmap? {
        val carpetaCache = File(context.cacheDir, DIR_REMOTE_CACHE).apply { mkdirs() }
        val archivoCache = File(carpetaCache, "${hashSha256(url)}.img")

        if (archivoCache.isFile && archivoCache.length() > 0L) {
            decodificarBitmapDesdeArchivo(archivoCache, maxDim)?.let { return it }
        }

        val request = Request.Builder().url(url).get().build()
        RetrofitClient.httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val bytes = response.body?.bytes() ?: return null
            if (bytes.isEmpty()) return null
            runCatching {
                FileOutputStream(archivoCache).use { it.write(bytes) }
            }
            return decodificarBitmapDesdeBytes(bytes, maxDim)
        }
    }

    private fun decodificarBitmapDesdeUri(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calcularInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private fun decodificarBitmapDesdeArchivo(archivo: File, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(archivo.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calcularInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        }
        return BitmapFactory.decodeFile(archivo.absolutePath, decodeOpts)
    }

    private fun decodificarBitmapDesdeBytes(bytes: ByteArray, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calcularInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    private fun calcularInSampleSize(ancho: Int, alto: Int, maxDim: Int): Int {
        var inSampleSize = 1
        var mitadAncho = ancho / 2
        var mitadAlto = alto / 2
        while (mitadAncho / inSampleSize >= maxDim && mitadAlto / inSampleSize >= maxDim) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun escalarProporcional(origen: Bitmap, maxDim: Int): Bitmap {
        val mayor = maxOf(origen.width, origen.height)
        if (mayor <= maxDim) return origen
        val factor = maxDim.toFloat() / mayor.toFloat()
        val matrix = Matrix().apply { postScale(factor, factor) }
        return Bitmap.createBitmap(origen, 0, 0, origen.width, origen.height, matrix, true)
    }

    private fun hashSha256(texto: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(texto.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}
