package io.github.arukoufx.vidalipe

import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.test.core.app.ApplicationProvider
import io.github.arukoufx.vidalipe.core.Condition
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.Intensity
import io.github.arukoufx.vidalipe.core.Sex
import io.github.arukoufx.vidalipe.core.WorkoutType
import io.github.arukoufx.vidalipe.data.MeasurementEntity
import io.github.arukoufx.vidalipe.data.ProfileEntity
import io.github.arukoufx.vidalipe.data.SleepEntity
import io.github.arukoufx.vidalipe.data.WaterEntity
import io.github.arukoufx.vidalipe.data.WorkoutEntity
import io.github.arukoufx.vidalipe.report.SummaryPdf
import io.github.arukoufx.vidalipe.ui.Speaker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Datos inventados. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es")
class SummaryPdfTest {
    private val app = ApplicationProvider.getApplicationContext<VidaApp>()
    private val today = 20_460L
    private val profile = ProfileEntity(
        recordedAge = 40, recordedAgeDay = today, sex = Sex.FEMALE, heightCm = 160.0, conditions = emptySet(),
    )
    private val stored = Stored(
        profile,
        (0L..15L).map { MeasurementEntity(epochDay = today - 150 + it * 10, weightKg = 72.0 - it * 0.1, waistCm = 82.0 - it * 0.1) },
        sleep = listOf(SleepEntity(today, 23 * 60, 7 * 60)),
        workouts = listOf(WorkoutEntity(epochDay = today, type = WorkoutType.WALK, minutes = 25, intensity = Intensity.MODERATE)),
        water = listOf(WaterEntity(today, 1500)),
    )

    @Test fun `el resumen incluye lo registrado y su origen`() {
        val sections = SummaryPdf.sections(app, AppState.from(stored, today))
        assertEquals(
            listOf("Datos básicos", "Peso", "Cintura", "Resultados", "Promedios de los últimos 30 días", "Ejercicio"),
            sections.map { it.title },
        )
        assertEquals("70,5 kg", sections[1].rows.first().value)
        assertEquals("8 h 0 min", sections[4].rows[0].value)
        assertTrue(sections.drop(1).flatMap { it.rows }.all { it.origin != null })
    }

    @Test fun `el resumen incluye los datos del informe`() {
        val report = MeasurementEntity(
            epochDay = today, weightKg = 70.4, bodyFatPercent = 31.0, muscleMassKg = 26.3, waterPercent = 50.6,
            visceralFatLevel = 9.0, restingKcal = 1420.0, extras = mapOf(Field.MINERALS_KG to 3.41),
        )
        val section = SummaryPdf.sections(app, AppState.from(stored.copy(measurements = listOf(report)), today))
            .first { it.title.startsWith("Tu informe") }
        assertEquals(6, section.rows.size)
        assertTrue(section.rows.first().value.startsWith("31"))
        assertEquals("3,41", section.rows.last().value)
    }

    @Test fun `con antecedentes alimentarios no muestra peso, cintura ni resultados`() {
        val state = AppState.from(stored.copy(profile = profile.copy(conditions = setOf(Condition.EATING_DISORDER_HISTORY))), today)
        val sections = SummaryPdf.sections(app, state)
        assertEquals(listOf("Datos básicos", "Promedios de los últimos 30 días", "Ejercicio"), sections.map { it.title })
        assertFalse(sections.toString().contains("alimentario", ignoreCase = true))
    }

    @Test fun `la lectura solo acepta voces en espanol instaladas y sin conexion`() {
        fun voice(language: String, network: Boolean, features: Set<String> = emptySet()) =
            Voice("prueba", Locale.forLanguageTag(language), Voice.QUALITY_NORMAL, Voice.LATENCY_NORMAL, network, features)
        assertTrue(Speaker.isUsable(voice("es-US", false)))
        assertFalse(Speaker.isUsable(voice("es-US", true)))
        assertFalse(Speaker.isUsable(voice("en-US", false)))
        assertFalse(Speaker.isUsable(voice("es-ES", false, setOf(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))))
    }
}
