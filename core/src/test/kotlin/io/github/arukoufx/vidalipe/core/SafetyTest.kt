package io.github.arukoufx.vidalipe.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SafetyTest {
    private val ana = Fixtures.ana

    @Test fun `adulta sin condiciones puede ver resultados`() {
        assertEquals(SafetyDecision.Allowed, Safety.check(ana))
    }

    @Test fun `menor de 18 no recibe calculos`() {
        assertEquals(Results.Blocked(listOf(BlockReason.UNDER_18)), ResultsEngine.evaluate(ana.copy(ageYears = 17)))
        assertTrue(ResultsEngine.evaluate(ana.copy(ageYears = 18)) is Results.Ready)
    }

    @Test fun `cada condicion bloquea por si sola`() {
        for (condition in Condition.entries) {
            val result = ResultsEngine.evaluate(ana.copy(conditions = setOf(condition)), goal = Goal.LOSE_GRADUALLY)
            assertEquals(Results.Blocked(listOf(BlockReason.valueOf(condition.name))), result)
        }
    }

    @Test fun `sin responder las preguntas no hay calculos`() {
        val result = ResultsEngine.evaluate(ana.copy(conditions = null))
        assertEquals(Results.Blocked(listOf(BlockReason.SCREENING_NOT_ANSWERED)), result)
    }

    @Test fun `se informan todos los motivos`() {
        val person = ana.copy(ageYears = 16, conditions = setOf(Condition.KIDNEY_DISEASE))
        assertEquals(
            SafetyDecision.Blocked(listOf(BlockReason.UNDER_18, BlockReason.KIDNEY_DISEASE)),
            Safety.check(person),
        )
    }

    @Test fun `con trastorno alimentario no se muestran cambios corporales`() {
        assertFalse(Safety.mayShowBodyTrend(ana.copy(conditions = setOf(Condition.EATING_DISORDER_HISTORY))))
        assertFalse(Safety.mayShowBodyTrend(ana.copy(conditions = null)))
        assertTrue(Safety.mayShowBodyTrend(ana))
        assertTrue(Safety.mayShowBodyTrend(ana.copy(conditions = setOf(Condition.KIDNEY_DISEASE))))
    }

    @Test fun `las fotos de cuerpo son solo para personas adultas sin antecedentes alimentarios`() {
        assertTrue(Safety.mayUseBodyPhotos(ana))
        assertFalse(Safety.mayUseBodyPhotos(ana.copy(ageYears = 17)))
        assertFalse(Safety.mayUseBodyPhotos(ana.copy(conditions = setOf(Condition.EATING_DISORDER_HISTORY))))
    }

    @Test fun `una persona bloqueada no recibe referencia de ejercicio`() {
        assertNull(WorkoutTracking.reference(ana.copy(conditions = setOf(Condition.PREGNANCY_OR_BREASTFEEDING))))
    }

    @Test fun `la edad no se adelanta`() {
        val recorded = java.time.LocalDate.of(2026, 3, 10).toEpochDay()
        fun ageOn(y: Int, m: Int, d: Int) =
            AgeRules.currentAge(17, recorded, java.time.LocalDate.of(y, m, d).toEpochDay())
        assertEquals(17, ageOn(2027, 3, 9))
        assertEquals(18, ageOn(2027, 3, 10))
        assertEquals("un reloj atrasado no resta edad", 17, ageOn(2020, 1, 1))
    }
}
