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
import io.github.arukoufx.vidalipe.core.OcrWord
import io.github.arukoufx.vidalipe.core.ReportParser
import io.github.arukoufx.vidalipe.data.PhotoStore
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Lee números de la foto de un informe dentro del teléfono. No guarda la foto ni el texto.
 *
 * Hace dos lecturas con distinto contraste: la segunda tolera mejor las sombras.
 * Si no coinciden, el dato queda como dudoso.
 */
class ReportReader(private val context: Context, private val photos: PhotoStore) {

    suspend fun read(uri: Uri): Map<Field, Candidate> = withContext(Dispatchers.Default) {
        try {
            val image = grayscale(photos.decode(uri, MAX_SIDE))
            try {
                val model = prepareModel().path
                // `coroutineScope` espera a las dos lecturas antes de liberar la imagen, también si una falla.
                ReportParser.parse(coroutineScope { THRESHOLDS.map { async { words(model, image, it) } }.awaitAll() })
            } finally {
                image.recycle()
            }
        } finally {
            photos.clearCaptures()
        }
    }

    private fun words(model: String, image: Bitmap, threshold: String): List<OcrWord> {
        val api = TessBaseAPI()
        try {
            if (!api.init(model, LANGUAGE)) throw IOException("No se pudo iniciar el lector")
            // Palabras sueltas en cualquier lugar de la hoja: los informes tienen columnas, barras y figuras.
            api.pageSegMode = TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT
            api.setVariable("thresholding_method", threshold)
            api.setImage(image)
            api.utF8Text // Ejecuta la lectura.
            val iterator = api.resultIterator ?: return emptyList()
            try {
                return buildList {
                    iterator.begin()
                    do {
                        val text = iterator.getUTF8Text(WORD)?.trim()
                        if (!text.isNullOrEmpty()) {
                            val box = iterator.getBoundingRect(WORD)
                            add(OcrWord(text, box.left, box.top, box.right, box.bottom))
                        }
                    } while (iterator.next(WORD))
                }
            } finally {
                iterator.delete()
            }
        } finally {
            api.recycle()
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
        const val MAX_SIDE = 2000
        const val WORD = TessBaseAPI.PageIteratorLevel.RIL_WORD

        /** Métodos de Tesseract para separar tinta y papel: «0», general (Otsu); «2», por zonas (Sauvola). */
        val THRESHOLDS = listOf("0", "2")
    }
}
