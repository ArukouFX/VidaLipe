package io.github.arukoufx.vidalipe.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.util.UUID

/** Fotos en la carpeta privada de la app. No se escriben en la galería. */
class PhotoStore(private val context: Context) {
    private val folder = File(context.filesDir, "photos")
    private val captures = File(context.cacheDir, "captures")

    /** Archivo temporal donde la cámara del teléfono deja la foto. */
    fun newCaptureUri(): Uri {
        clearCaptures()
        captures.mkdirs()
        val file = File(captures, "${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    fun clearCaptures() {
        captures.deleteRecursively()
    }

    /** Guarda una copia reducida, sin ubicación ni otros metadatos, y devuelve su nombre. */
    fun import(uri: Uri): String {
        val bitmap = decode(uri, MAX_SIDE)
        val name = "${UUID.randomUUID()}.jpg"
        folder.mkdirs()
        file(name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        bitmap.recycle()
        return name
    }

    fun restore(bytes: ByteArray): String {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        if (options.outWidth <= 0) throw IOException("La copia contiene una foto ilegible")
        val name = "${UUID.randomUUID()}.jpg"
        folder.mkdirs()
        file(name).writeBytes(bytes)
        return name
    }

    fun file(name: String) = File(folder, name)

    fun load(name: String, maxSide: Int): Bitmap? {
        val path = file(name).path
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0) return null
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample(bounds, maxSide) })
    }

    fun delete(name: String) {
        file(name).delete()
    }

    fun names(): Set<String> = folder.list().orEmpty().toSet()

    /** Lee una imagen sin cargarla entera en memoria y corrige su orientación. */
    fun decode(uri: Uri, maxSide: Int): Bitmap {
        val resolver = context.contentResolver
        fun open() = resolver.openInputStream(uri) ?: throw IOException("No se pudo abrir la imagen")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) throw IOException("El archivo no es una imagen")
        val options = BitmapFactory.Options().apply { inSampleSize = sample(bounds, maxSide) }
        val bitmap = open().use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("No se pudo leer la imagen")
        val degrees = open().use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            .also { if (it !== bitmap) bitmap.recycle() }
    }

    private fun sample(bounds: BitmapFactory.Options, maxSide: Int): Int {
        var size = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (size * 2) >= maxSide) size *= 2
        return size
    }

    private companion object {
        const val MAX_SIDE = 1000
    }
}
