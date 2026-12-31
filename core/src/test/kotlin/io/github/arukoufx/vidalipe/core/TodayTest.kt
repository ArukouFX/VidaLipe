package io.github.arukoufx.vidalipe.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class TodayTest {
    @Test fun `cada hora muestra una comida`() {
        assertEquals(MealType.BREAKFAST, MealClock.mealAt(0))
        assertEquals(MealType.BREAKFAST, MealClock.mealAt(629))
        assertEquals(MealType.LUNCH, MealClock.mealAt(630))
        assertEquals(MealType.SNACK, MealClock.mealAt(900))
        assertEquals(MealType.DINNER, MealClock.mealAt(1110))
        assertEquals(MealType.DINNER, MealClock.mealAt(1439))
    }

    @Test fun `el proximo cambio siempre es posterior`() {
        val day = LocalDateTime.of(2026, 1, 5, 0, 0)
        assertEquals(day.withHour(10).withMinute(30), MealClock.nextChange(day))
        assertEquals(day.withHour(15), MealClock.nextChange(day.withHour(10).withMinute(30)))
        assertEquals(day.plusDays(1), MealClock.nextChange(day.withHour(23).withMinute(59)))
        (0L until 1440L).forEach { assertTrue(MealClock.nextChange(day.plusMinutes(it)).isAfter(day.plusMinutes(it))) }
    }

    @Test fun `recuerda la copia a los 30 dias y respeta la espera de una semana`() {
        assertFalse(BackupRules.isDue(since = 100, snoozedOn = null, today = 129))
        assertTrue(BackupRules.isDue(since = 100, snoozedOn = null, today = 130))
        assertFalse(BackupRules.isDue(since = 100, snoozedOn = 130, today = 136))
        assertTrue(BackupRules.isDue(since = 100, snoozedOn = 130, today = 137))
    }

    @Test fun `bloquea despues de un minuto afuera o si el reloj retrocede`() {
        assertFalse(LockRules.mustLock(1_000, 1_000))
        assertFalse(LockRules.mustLock(1_000, 61_000))
        assertTrue(LockRules.mustLock(1_000, 61_001))
        assertTrue(LockRules.mustLock(1_000, 0))
    }
}
