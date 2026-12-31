package io.github.arukoufx.vidalipe

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.arukoufx.vidalipe.core.Intensity
import io.github.arukoufx.vidalipe.core.Sex
import io.github.arukoufx.vidalipe.core.WorkoutType
import io.github.arukoufx.vidalipe.data.MeasurementEntity
import io.github.arukoufx.vidalipe.data.ProfileEntity
import io.github.arukoufx.vidalipe.data.SleepEntity
import io.github.arukoufx.vidalipe.data.WaterEntity
import io.github.arukoufx.vidalipe.data.WorkoutEntity
import io.github.arukoufx.vidalipe.report.SummaryPdf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** El PDF necesita un Android real o emulado. Datos inventados. */
@RunWith(AndroidJUnit4::class)
class SummaryPdfFileTest {
    @Test fun creaUnPdfLegible() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val today = 20_460L
        val stored = Stored(
            ProfileEntity(recordedAge = 40, recordedAgeDay = today, sex = Sex.FEMALE, heightCm = 160.0, conditions = emptySet()),
            (0L..15L).map {
                MeasurementEntity(
                    epochDay = today - 150 + it * 10, weightKg = 72.0 - it * 0.1, waistCm = 82.0 - it * 0.1,
                    bodyFatPercent = if (it == 15L) 31.5 else null, muscleMassKg = if (it == 15L) 24.8 else null,
                )
            },
            sleep = listOf(SleepEntity(today, 23 * 60, 7 * 60)),
            workouts = listOf(WorkoutEntity(epochDay = today, type = WorkoutType.WALK, minutes = 25, intensity = Intensity.MODERATE)),
            water = listOf(WaterEntity(today, 1500)),
        )
        val folder = File(app.filesDir, "prueba-pdf").apply { mkdirs() }
        val file = File(folder, "resumen.pdf")
        file.outputStream().use { SummaryPdf.write(app, AppState.from(stored, today), it) }

        PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { pdf ->
            assertEquals(2, pdf.pageCount)
            repeat(pdf.pageCount) { index ->
                pdf.openPage(index).use { page ->
                    val image = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
                    page.render(image, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val pixels = IntArray(image.width * image.height)
                    image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
                    assertTrue("página $index vacía", pixels.count { it != Color.WHITE } > 1000)
                }
            }
        }
    }
}
