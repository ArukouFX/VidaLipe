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
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Necesita un teléfono o emulador: usa el Tesseract real. La imagen es inventada. */
@RunWith(AndroidJUnit4::class)
class ReportReaderTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext

    @Test fun leeUnInformeFicticio() = runBlocking {
        val image = File(app.cacheDir, "captures/informe.jpg").apply { parentFile?.mkdirs() }
        instrumentation.context.assets.open("informe-ficticio.jpg").use { input ->
            image.outputStream().use { input.copyTo(it) }
        }
        val found = ReportReader(app, PhotoStore(app)).read(Uri.fromFile(image))
        assertEquals(
            mapOf(
                Field.WEIGHT_KG to 70.4, Field.BODY_FAT_PERCENT to 31.0, Field.MUSCLE_MASS_KG to 25.3,
                Field.WATER_PERCENT to 49.8, Field.VISCERAL_FAT_LEVEL to 8.0, Field.RESTING_KCAL to 1345.0,
            ),
            found.mapValues { it.value.value },
        )
        assertFalse("la foto se borra después de leerla", image.exists())
    }
}
