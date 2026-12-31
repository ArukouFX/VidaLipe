package io.github.arukoufx.vidalipe.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import com.googlecode.tesseract.android.TessBaseAPI
import io.github.arukoufx.vidalipe.core.Candidate
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.ReportParser
import io.github.arukoufx.vidalipe.data.PhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Lee números de la foto de un informe dentro del teléfono. No guarda la foto ni el texto. */
class ReportReader(private val context: Context, private val photos: PhotoStore) {

    suspend fun read(uri: Uri): Map<Field, Candidate> = withContext(Dispatchers.Default) {
        try {
            val image = grayscale(photos.decode(uri, MAX_SIDE))
            val api = TessBaseAPI()
            try {
                if (!api.init(prepareModel().path, LANGUAGE)) throw IOException("No se pudo iniciar el lector")
                // Lee renglón por renglón: así cada etiqueta queda junto a su número.
                api.pageSegMode = TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK
                api.setImage(image)
                ReportParser.parse(api.utF8Text.orEmpty())
            } finally {
                api.recycle()
                image.recycle()
            }
        } finally {
            photos.clearCaptures()
        }
    }

    /** Tesseract necesita el modelo como archivo. Se copia una vez desde la propia app. */
    private fun prepareModel(): File {
        val root = File(context.noBackupFilesDir, "tesseract")
        val target = File(root, "tessdata/$LANGUAGE.traineddata")
        if (!target.exists()) {
            target.parentFile?.mkdirs()
            val partial = File(target.path + ".tmp")
            context.assets.open("tessdata/$LANGUAGE.traineddata").use { input ->
                partial.outputStream().use { input.copyTo(it) }
            }
            if (!partial.renameTo(target)) throw IOException("No se pudo preparar el lector")
        }
        return root
    }

    private fun grayscale(source: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) }) }
        Canvas(result).drawBitmap(source, 0f, 0f, paint)
        source.recycle()
        return result
    }

    private companion object {
        const val LANGUAGE = "spa"
        const val MAX_SIDE = 1800
    }
}
