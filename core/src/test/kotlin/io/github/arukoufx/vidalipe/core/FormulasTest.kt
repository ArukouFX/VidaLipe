package io.github.arukoufx.vidalipe.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormulasTest {
    @Test fun `imc divide el peso por la altura al cuadrado`() {
        assertEquals(25.0, Formulas.bmi(100.0, 200.0), 1e-9)
        assertEquals(27.34, Formulas.bmi(70.0, 160.0), 0.01)
    }

    @Test fun `limites de las categorias de imc`() {
        assertEquals(BmiBand.UNDERWEIGHT, Formulas.bmiBand(18.4))
        assertEquals(BmiBand.REFERENCE, Formulas.bmiBand(18.5))
        assertEquals(BmiBand.REFERENCE, Formulas.bmiBand(24.9))
        assertEquals(BmiBand.OVERWEIGHT, Formulas.bmiBand(25.0))
        assertEquals(BmiBand.OVERWEIGHT, Formulas.bmiBand(29.9))
        assertEquals(BmiBand.OBESITY, Formulas.bmiBand(30.0))
    }

    @Test fun `la categoria coincide con el numero que se muestra`() {
        assertEquals(BmiBand.OVERWEIGHT, Formulas.bmiBand(24.96)) // se muestra 25,0
        assertEquals(BmiBand.REFERENCE, Formulas.bmiBand(24.94)) // se muestra 24,9
    }

    @Test fun `mifflin en hombres y mujeres`() {
        // 10*75 + 6,25*175 - 5*30 + 5
        assertEquals(1698.75, Formulas.restingKcal(75.0, 175.0, 30, Sex.MALE), 1e-9)
        // 10*70 + 6,25*160 - 5*40 - 161
        assertEquals(1339.0, Formulas.restingKcal(70.0, 160.0, 40, Sex.FEMALE), 1e-9)
    }

    @Test fun `mifflin cubre de 19 a 78 anos`() {
        assertFalse(Formulas.restingFormulaCoversAge(18))
        assertTrue(Formulas.restingFormulaCoversAge(19))
        assertTrue(Formulas.restingFormulaCoversAge(78))
        assertFalse(Formulas.restingFormulaCoversAge(79))
    }

    @Test fun `relacion cintura altura y sus limites`() {
        assertEquals(0.5, Formulas.waistToHeight(80.0, 160.0), 1e-9)
        assertEquals(WaistBand.BELOW_REFERENCE, Formulas.waistBand(0.39))
        assertEquals(WaistBand.REFERENCE, Formulas.waistBand(0.40))
        assertEquals(WaistBand.REFERENCE, Formulas.waistBand(0.49))
        assertEquals(WaistBand.INCREASED, Formulas.waistBand(0.50))
        assertEquals(WaistBand.INCREASED, Formulas.waistBand(0.59))
        assertEquals(WaistBand.HIGH, Formulas.waistBand(0.60))
    }

    @Test fun `proteinas y masa grasa`() {
        assertEquals(58.1, Formulas.proteinReferenceGrams(70.0), 1e-9)
        assertEquals(21.0, Formulas.fatMassKg(70.0, 30.0), 1e-9)
    }

    @Test fun `niveles de actividad de la FAO`() {
        assertEquals(1.40 to 1.69, ActivityLevel.LIGHT.palLow to ActivityLevel.LIGHT.palHigh)
        assertEquals(1.70 to 1.99, ActivityLevel.ACTIVE.palLow to ActivityLevel.ACTIVE.palHigh)
        assertEquals(2.00 to 2.40, ActivityLevel.VIGOROUS.palLow to ActivityLevel.VIGOROUS.palHigh)
    }
}
