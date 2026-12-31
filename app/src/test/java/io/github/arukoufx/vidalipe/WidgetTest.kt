package io.github.arukoufx.vidalipe

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import io.github.arukoufx.vidalipe.core.Condition
import io.github.arukoufx.vidalipe.core.Intensity
import io.github.arukoufx.vidalipe.core.MealType
import io.github.arukoufx.vidalipe.core.Sex
import io.github.arukoufx.vidalipe.core.WorkoutType
import io.github.arukoufx.vidalipe.data.MeasurementEntity
import io.github.arukoufx.vidalipe.data.OwnMealEntity
import io.github.arukoufx.vidalipe.data.ProfileEntity
import io.github.arukoufx.vidalipe.data.ReminderEntity
import io.github.arukoufx.vidalipe.data.WorkoutEntity
import io.github.arukoufx.vidalipe.widget.TodayWidget
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es-w360dp-h800dp-xhdpi")
class WidgetTest {
    private val app = ApplicationProvider.getApplicationContext<VidaApp>()
    private val day = LocalDate.of(2026, 1, 7)
    private val profile = ProfileEntity(
        recordedAge = 40, recordedAgeDay = day.toEpochDay(), sex = Sex.FEMALE, heightCm = 160.0, conditions = emptySet(),
    )
    private val stored = Stored(
        profile, listOf(MeasurementEntity(epochDay = day.toEpochDay(), weightKg = 73.4, waistCm = 81.6)),
        workouts = listOf(
            WorkoutEntity(epochDay = day.toEpochDay(), type = WorkoutType.WALK, minutes = 25, intensity = Intensity.MODERATE),
        ),
        reminders = ReminderEntity(waterEnabled = true),
    )

    @Test fun `con un plan propio muestra lo que se escribio`() {
        val own = stored.copy(
            profile = profile.copy(usesOwnPlan = true),
            ownMeals = listOf(OwnMealEntity(day.dayOfWeek.value - 1, MealType.LUNCH, "Guiso de lentejas\nFruta")),
        )
        assertTrue("Guiso de lentejas, Fruta" in texts(own, "64-widget-plan-propio"))
    }

    private fun texts(stored: Stored, name: String, soft: Boolean = false): List<String> {
        val state = AppState.from(stored, day.toEpochDay())
        val parent = FrameLayout(app)
        val view = TodayWidget.views(app, state, soft, day.atTime(12, 5)).apply(app, parent)
        val width = 640
        val height = 300
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, width, height)
        val image = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(image))
        File("build/capturas").mkdirs()
        File("build/capturas/$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return visibleTexts(view)
    }

    private fun visibleTexts(view: View): List<String> = when {
        view.visibility != View.VISIBLE -> emptyList()
        view is TextView -> listOf(view.text.toString())
        view is ViewGroup -> (0 until view.childCount).flatMap { visibleTexts(view.getChildAt(it)) }
        else -> emptyList()
    }

    @Test fun `muestra comida, agua y ejercicio, sin datos del cuerpo`() {
        val shown = texts(stored, "40-widget")
        assertEquals(listOf("Almuerzo", "Agua", "Ejercicio"), shown.filterIndexed { i, _ -> i % 2 == 0 })
        assertTrue("$shown", shown[3].startsWith("Próxima alarma: ") && shown[5] == "25 min")
        assertTrue("$shown", shown.none { "73" in it || "81" in it || "kg" in it })
        texts(stored, "41-widget-suave", soft = true)
    }

    @Test fun `con una condicion de salud no muestra comida ni el motivo`() {
        val shown = texts(stored.copy(profile = profile.copy(conditions = setOf(Condition.KIDNEY_DISEASE))), "42-widget-sin-menu")
        assertEquals(listOf("Agua", "Ejercicio"), shown.filterIndexed { i, _ -> i % 2 == 0 })
        assertTrue("$shown", shown.none { "profesional" in it || "renal" in it })
    }
}
