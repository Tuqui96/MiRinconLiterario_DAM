/**
 * Mi Rincón Literario
 * Fichero: CoverUtils.kt
 * Funcionalidad: Utilidades de portadas: validación de enlaces, conversión de una foto de la galería en una imagen
 *                reducida guardada como "data URI" (así se guarda en Firestore sin necesitar Firebase Storage)
 *                y decodificación para mostrarla.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

object CoverUtils {
    /** Tamaño máximo de la portada guardada (suficiente para una ficha y pequeña para Firestore: ~30-60 KB). */
    const val MAX_WIDTH = 400
    const val MAX_HEIGHT = 600
    private const val JPEG_QUALITY = 80
    private const val DATA_PREFIX = "data:image/jpeg;base64,"

    fun isDataUri(url: String) = url.startsWith("data:image")

    /** Factor de reducción (potencia de 2) para decodificar sin cargar la foto entera en memoria. */
    fun inSampleSize(width: Int, height: Int, reqWidth: Int = MAX_WIDTH, reqHeight: Int = MAX_HEIGHT): Int {
        var size = 1
        while (width / (size * 2) >= reqWidth && height / (size * 2) >= reqHeight) size *= 2
        return size
    }

    /**
     * Valida el enlace escrito por la persona. Solo se admiten direcciones http(s) (se fuerza https, porque
     * Android bloquea el tráfico en claro). Devuelve null si no es válido.
     */
    fun normalizeUrl(input: String): String? {
        val t = input.trim()
        val url = when {
            t.startsWith("https://") -> t
            t.startsWith("http://") -> "https://" + t.removePrefix("http://")
            else -> return null
        }
        return url.takeIf { it.length > 10 && !it.contains(' ') && it.substringAfter("://").contains('.') }
    }

    /** Decodifica una portada guardada como data URI. */
    fun decodeDataUri(url: String): Bitmap? = runCatching {
        val bytes = Base64.decode(url.substringAfter("base64,"), Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()

    /** Lee una imagen de la galería, la reduce y la devuelve como data URI JPEG (o null si no se puede leer). */
    suspend fun readAsDataUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaled(context, uri) ?: return@runCatching null
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            DATA_PREFIX + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

    private fun decodeScaled(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // ImageDecoder respeta la orientación EXIF (fotos de cámara) y reduce al decodificar
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                val scale = minOf(1f, MAX_WIDTH.toFloat() / info.size.width, MAX_HEIGHT.toFloat() / info.size.height)
                decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) return null
        val options = BitmapFactory.Options().apply { inSampleSize = inSampleSize(bounds.outWidth, bounds.outHeight) }
        val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        val scale = minOf(1f, MAX_WIDTH.toFloat() / bmp.width, MAX_HEIGHT.toFloat() / bmp.height)
        return if (scale < 1f)
            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt().coerceAtLeast(1),
                (bmp.height * scale).toInt().coerceAtLeast(1), true)
        else bmp
    }
}
