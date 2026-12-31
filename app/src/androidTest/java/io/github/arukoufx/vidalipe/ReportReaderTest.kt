package io.github.arukoufx.vidalipe

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.data.PhotoStore
import io.github.arukoufx.vidalipe.ocr.ReportReader
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Necesita un teléfono o emulador: usa el Tesseract real. La imagen es inventada. */
@RunWith(AndroidJUnit4::class)
class ReportReaderTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext

    private fun read(asset: String): Map<Field, Double> = runBlocking {
        val image = File(app.cacheDir, "captures/informe.jpg").apply { parentFile?.mkdirs() }
        instrumentation.context.assets.open(asset).use { input -> image.outputStream().use { input.copyTo(it) } }
        ReportReader(app, PhotoStore(app)).read(Uri.fromFile(image)).mapValues { it.value.value }
            .also { assertFalse("la foto se borra después de leerla", image.exists()) }
    }

    @Test fun leeUnInformeFicticio() = assertEquals(
        mapOf(
            Field.WEIGHT_KG to 70.4, Field.BODY_FAT_PERCENT to 31.0, Field.MUSCLE_MASS_KG to 25.3,
            Field.WATER_PERCENT to 49.8, Field.VISCERAL_FAT_LEVEL to 8.0, Field.RESTING_KCAL to 1345.0, Field.FAT_MASS_KG to 21.8,
        ),
        read("informe-ficticio.jpg"),
    )

    @Test fun leeUnaHojaConColumnas() {
        val found = read("informe-columnas.jpg")
        val expected = mapOf(
            Field.WEIGHT_KG to 70.4, Field.BODY_FAT_PERCENT to 31.0, Field.MUSCLE_MASS_KG to 26.3, Field.RESTING_KCAL to 1420.0,
            Field.BODY_WATER_L to 35.6, Field.FAT_MASS_KG to 21.8, Field.FAT_FREE_MASS_KG to 48.6, Field.LEAN_TRUNK_KG to 21.3,
            Field.FAT_TRUNK_KG to 11.2,
        )
        assertEquals(expected, found.filterKeys { it in expected })
        assertTrue("$found", found.size >= 20)
    }
}
