package io.github.arukoufx.vidalipe.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class WaterAndSleepTest {
    private val plan = WaterPlan(startMinute = 8 * 60, endMinute = 20 * 60, intervalMinutes = 120, dailyMl = 1600)

    @Test fun `referencia de agua por sexo`() {
        assertEquals(1600, WaterRules.referenceMl(Fixtures.ana))
        assertEquals(2000, WaterRules.referenceMl(Fixtures.bruno))
    }

    @Test fun `sin cantidad recomendada cuando la app no calcula metas`() {
        Condition.entries.forEach { assertNull(WaterRules.referenceMl(Fixtures.ana.copy(conditions = setOf(it)))) }
        assertNull(WaterRules.referenceMl(Fixtures.ana.copy(conditions = null)))
        assertNull(WaterRules.referenceMl(Fixtures.ana.copy(ageYears = 17)))
    }

    @Test fun `reparte la cantidad entre las tomas`() {
        assertEquals(listOf(480, 600, 720, 840, 960, 1080, 1200), WaterRules.times(plan))
        assertEquals(230, WaterRules.doseMl(plan)) // 1600 / 7 = 228,6
        assertNull(WaterRules.doseMl(plan.copy(dailyMl = null)))
        assertNull(WaterRules.problem(plan))
    }

    @Test fun `avisa si queda demasiada agua por toma o el horario no sirve`() {
        assertEquals(WaterProblem.DOSE_TOO_LARGE, WaterRules.problem(plan.copy(endMinute = 10 * 60)))
        assertEquals(WaterProblem.SCHEDULE, WaterRules.problem(plan.copy(endMinute = 8 * 60)))
        assertEquals(WaterProblem.SCHEDULE, WaterRules.problem(plan.copy(endMinute = 7 * 60)))
    }

    @Test fun `ningun plan aceptado supera el maximo por hora de NIOSH`() {
        for (interval in WaterRules.INTERVALS) for (daily in 500..4000 step 100) for (end in 9..23) {
            val p = WaterPlan(8 * 60, end * 60, interval, daily)
            if (WaterRules.problem(p) == null) {
                assertTrue(checkNotNull(WaterRules.doseMl(p)) * 60 / interval <= 1400)
            }
        }
    }

    @Test fun `proxima alarma de agua`() {
        val day = LocalDate.of(2026, 5, 4)
        assertEquals(day.atTime(8, 0), WaterRules.next(plan, day.atTime(6, 0)))
        assertEquals(day.atTime(10, 0), WaterRules.next(plan, day.atTime(8, 0)))
        assertEquals(day.plusDays(1).atTime(8, 0), WaterRules.next(plan, day.atTime(20, 0)))
        assertNull(WaterRules.next(plan.copy(endMinute = 0), LocalDateTime.of(day, java.time.LocalTime.NOON)))
    }

    @Test fun `duracion del sueno con y sin cruce de medianoche`() {
        assertEquals(8 * 60, SleepRules.duration(23 * 60, 7 * 60))
        assertEquals(6 * 60 + 30, SleepRules.duration(30, 7 * 60))
        assertNull(SleepRules.duration(7 * 60, 7 * 60))
        assertNull("horas invertidas", SleepRules.duration(7 * 60, 6 * 60))
    }

    @Test fun `las noches sin anotar no cuentan como cero`() {
        val nights = listOf(
            SleepNight(100, 23 * 60, 7 * 60),
            SleepNight(98, 0, 6 * 60),
            SleepNight(90, 0, 60),
        )
        assertEquals(SleepAverage(7 * 60, 2), SleepRules.average(nights, today = 100, days = 7))
        assertNull(SleepRules.average(emptyList(), 100, 7))
    }

    @Test fun `referencia de sueno por edad`() {
        assertNull(SleepRules.reference(17))
        assertEquals(SleepReference(7, null), SleepRules.reference(18))
        assertEquals(SleepReference(7, null), SleepRules.reference(60))
        assertEquals(SleepReference(7, 9), SleepRules.reference(61))
        assertEquals(SleepReference(7, 8), SleepRules.reference(65))
    }

    @Test fun `proximo recordatorio de sueno`() {
        val day = LocalDate.of(2026, 5, 4)
        assertEquals(day.atTime(9, 30), SleepRules.nextReminder(570, day.atTime(9, 0)))
        assertEquals(day.plusDays(1).atTime(9, 30), SleepRules.nextReminder(570, day.atTime(9, 30)))
    }
}
