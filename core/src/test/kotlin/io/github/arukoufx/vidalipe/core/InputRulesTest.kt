package io.github.arukoufx.vidalipe.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputRulesTest {
    @Test fun `acepta coma y punto`() {
        assertEquals(ParsedNumber.Valid(70.5), InputRules.parse(Field.WEIGHT_KG, "70,5"))
        assertEquals(ParsedNumber.Valid(70.5), InputRules.parse(Field.WEIGHT_KG, " 70.5 "))
    }

    @Test fun `rechaza texto, negativos y valores imposibles`() {
        assertEquals(ParsedNumber.Empty, InputRules.parse(Field.WEIGHT_KG, "  "))
        listOf("abc", "-70", "7e1", "70,5,1", "NaN").forEach {
            assertEquals(ParsedNumber.NotANumber, InputRules.parse(Field.WEIGHT_KG, it))
        }
        assertTrue(InputRules.parse(Field.HEIGHT_CM, "1,70") is ParsedNumber.OutOfRange)
        assertEquals(ParsedNumber.NotANumber, InputRules.parse(Field.AGE, "40,5"))
    }

    @Test fun `pide confirmar un cambio brusco de peso`() {
        assertTrue(InputRules.weightNeedsConfirmation(70.0, 5, 60.0))
        assertFalse(InputRules.weightNeedsConfirmation(70.0, 5, 69.0))
        assertFalse(InputRules.weightNeedsConfirmation(70.0, 200, 60.0))
        assertFalse(InputRules.weightNeedsConfirmation(null, 0, 60.0))
    }
}
