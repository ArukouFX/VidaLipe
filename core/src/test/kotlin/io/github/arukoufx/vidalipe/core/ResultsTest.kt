package io.github.arukoufx.vidalipe.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultsTest {
    private val ana = Fixtures.ana

    @Test fun `resultado de un perfil conocido`() {
        val r = ResultsEngine.evaluate(ana, waistCm = 88.0, report = BodyReport(bodyFatPercent = 30.0)).ready()
        assertEquals(27.3, r.bmi.value, 1e-9)
        assertEquals(BmiBand.OVERWEIGHT, r.bmi.band)
        assertEquals(WaistBand.INCREASED, r.waist?.band)
        assertEquals(1350, r.energy.restingKcal)
        assertEquals(1850, r.energy.dailyLowKcal) // 1339 * 1,40 = 1874,6
        assertEquals(2250, r.energy.dailyHighKcal) // 1339 * 1,69 = 2262,9
        assertEquals(2050, r.target.kcal)
        assertEquals(58, r.proteinReferenceGrams)
        assertEquals(21.0, r.fatMassKg!!, 1e-9)
    }

    @Test fun `bajar de peso resta como maximo 500`() {
        val r = ResultsEngine.evaluate(ana, goal = Goal.LOSE_GRADUALLY).ready()
        assertEquals(Goal.LOSE_GRADUALLY, r.target.goal)
        assertEquals(1550, r.target.kcal)
    }

    @Test fun `sin actividad usa la mas baja y lo avisa`() {
        val r = ResultsEngine.evaluate(ana.copy(activity = null)).ready()
        assertTrue(r.energy.assumedActivity)
        assertEquals(1850, r.energy.dailyLowKcal)
        assertFalse(ResultsEngine.evaluate(ana).ready().energy.assumedActivity)
    }

    @Test fun `no ofrece bajar de peso desde los 65 ni con imc menor a 25`() {
        val older = ResultsEngine.evaluate(ana.copy(ageYears = 65), goal = Goal.LOSE_GRADUALLY).ready()
        assertEquals(Goal.MAINTAIN, older.target.goal)
        assertTrue(LossUnavailable.AGE_65_OR_MORE in older.lossUnavailable)
        val lean = ResultsEngine.evaluate(ana.copy(weightKg = 60.0), goal = Goal.LOSE_GRADUALLY).ready()
        assertEquals(Goal.MAINTAIN, lean.target.goal)
        assertTrue(LossUnavailable.BMI_BELOW_25 in lean.lossUnavailable)
    }

    @Test fun `deriva con peso bajo, imc alto y cintura alta`() {
        assertTrue(Referral.UNDERWEIGHT in ResultsEngine.evaluate(ana.copy(weightKg = 44.0)).ready().referrals)
        assertTrue(Referral.HIGH_BMI in ResultsEngine.evaluate(ana.copy(weightKg = 90.0)).ready().referrals)
        assertTrue(Referral.HIGH_WAIST in ResultsEngine.evaluate(ana, waistCm = 97.0).ready().referrals)
    }

    @Test fun `la cintura no se clasifica con imc de 35 o mas`() {
        assertNull(ResultsEngine.evaluate(ana.copy(weightKg = 90.0), waistCm = 100.0).ready().waist)
        assertNotNull(ResultsEngine.evaluate(ana, waistCm = 80.0).ready().waist)
    }

    /** Recorre todo el rango de personas adultas que la app acepta. */
    @Test fun `ninguna meta baja del piso ni del gasto en reposo`() {
        var checked = 0
        for (sex in Sex.entries) for (age in 18..120 step 6) for (height in 100..230 step 10)
            for (weight in 25..300 step 5) for (activity in ActivityLevel.entries + null) for (goal in Goal.entries) {
                val person = Person(age, sex, height.toDouble(), weight.toDouble(), activity, emptySet())
                val r = ResultsEngine.evaluate(person, goal = goal).ready()
                assertTrue("$person", r.target.kcal >= if (sex == Sex.FEMALE) 1200 else 1500)
                assertTrue("$person", r.target.kcal >= r.energy.restingKcal)
                assertTrue("$person", r.target.kcal >= r.energy.dailyMidKcal - 500)
                checked++
            }
        assertTrue(checked > 100_000)
    }
}
