package io.github.arukoufx.vidalipe.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TrackingTest {
    private fun notices(vararg p: Pair<Long, Double>) = WeightTracking.notices(p.map { WeightPoint(it.first, it.second) })

    @Test fun `avisa con una baja de 5 por ciento en un ano`() {
        assertTrue(WeightNotice.LOSS_OF_5_PERCENT in notices(0L to 80.0, 200L to 76.0))
        assertFalse(WeightNotice.LOSS_OF_5_PERCENT in notices(0L to 80.0, 200L to 76.1))
        assertFalse(WeightNotice.LOSS_OF_5_PERCENT in notices(0L to 80.0, 400L to 76.0))
    }

    @Test fun `avisa con una baja rapida sostenida, no con cambios de pocos dias`() {
        assertTrue(WeightNotice.FAST_LOSS in notices(0L to 80.0, 14L to 77.9))
        assertFalse(WeightNotice.FAST_LOSS in notices(0L to 80.0, 14L to 78.0))
        assertFalse(WeightNotice.FAST_LOSS in notices(0L to 80.0, 3L to 78.0))
    }

    @Test fun `subir de peso no genera avisos y el orden no importa`() {
        assertTrue(notices(0L to 80.0, 60L to 90.0).isEmpty())
        assertEquals(notices(0L to 80.0, 14L to 70.0), notices(14L to 70.0, 0L to 80.0))
        assertTrue(notices().isEmpty())
    }

    @Test fun `cambio total`() {
        assertEquals(-1.5, WeightTracking.totalChangeKg(listOf(WeightPoint(5, 70.0), WeightPoint(0, 71.5)))!!, 1e-9)
        assertNull(WeightTracking.totalChangeKg(listOf(WeightPoint(0, 70.0))))
    }

    @Test fun `resumen semanal de lunes a domingo`() {
        val monday = LocalDate.of(2026, 1, 5).toEpochDay()
        val summary = WorkoutTracking.summarizeWeek(
            listOf(
                Workout(monday - 1, WorkoutType.WALK, 100, Intensity.MODERATE),
                Workout(monday, WorkoutType.WALK, 30, Intensity.MODERATE),
                Workout(monday + 1, WorkoutType.WALK, 20, Intensity.GENTLE),
                Workout(monday + 2, WorkoutType.CARDIO, 15, Intensity.VIGOROUS),
                Workout(monday + 3, WorkoutType.STRENGTH, 20, Intensity.MODERATE),
                Workout(monday + 3, WorkoutType.STRENGTH, 10, Intensity.MODERATE),
                Workout(monday + 6, WorkoutType.BALANCE, 10, Intensity.GENTLE),
                Workout(monday + 7, WorkoutType.WALK, 100, Intensity.MODERATE),
            ),
            monday + 4,
        )
        assertEquals(WeekSummary(105, 60, 1, 1), summary)
    }

    @Test fun `referencia de la OMS segun la edad`() {
        assertEquals(ActivityReference(150, 2, null), WorkoutTracking.reference(Fixtures.ana))
        assertEquals(ActivityReference(150, 2, 3), WorkoutTracking.reference(Fixtures.ana.copy(ageYears = 65)))
    }
}
