package io.github.arukoufx.vidalipe.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InputAndReportTest {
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

    @Test fun `lee un informe ficticio en espanol`() {
        val found = ReportParser.parse(
            """
            INFORME DE EJEMPLO - Persona ficticia
            Fecha 12/03/2026
            Peso: 70,4 kg
            Peso ideal: 60,0 kg
            Masa grasa 21,8 kg
            Porcentaje de grasa corporal 31,0 %
            Masa muscular esquelética 25.3 kg
            Agua corporal total 49,8 %
            Grasa visceral: nivel 8
            Metabolismo basal 1.345 kcal
            """.trimIndent(),
        )
        assertEquals(
            mapOf(
                Field.WEIGHT_KG to 70.4,
                Field.BODY_FAT_PERCENT to 31.0,
                Field.MUSCLE_MASS_KG to 25.3,
                Field.WATER_PERCENT to 49.8,
                Field.VISCERAL_FAT_LEVEL to 8.0,
                Field.RESTING_KCAL to 1345.0,
            ),
            found.mapValues { it.value.value },
        )
        assertTrue(found.values.none { it.isUncertain })
    }

    /** Texto real que devolvió Tesseract con el modelo incluido y una imagen inventada, inclinada y con ruido. */
    @Test fun `lee la salida real del OCR con rangos de referencia`() {
        val found = ReportParser.parse(
            """
            INFORME DE EJEMPLO E
            Persona ficticia Fecha 12/03/2026 E
            Peso 70,4 kg 45,0 - 61,0 |
            Masa grasa 21,8 kg 9,8 - 15,6 |
            Porcentaje de grasa corporal 31,0 % 18,0 - 28,0 |
            Masa muscular esquelética 25,3 kg 20,1 - 24,6 |
            Agua corporal total 49,8 % 45,0 - 60,0 |
            Grasa visceral 8 1-9
            Metabolismo basal 1345 kcal 1250 - 1450
            """.trimIndent(),
        )
        assertEquals(listOf(70.4, 31.0, 25.3, 49.8, 8.0, 1345.0), found.values.map { it.value })
        assertTrue(found.values.none { it.isUncertain })
    }

    @Test fun `lee un informe ficticio en portugues`() {
        val found = ReportParser.parse("Peso 82,1 kg\nGordura corporal 27,5 %\nMassa muscular 34,0 kg\nGordura visceral 9\nTMB 1650 kcal")
        assertEquals(listOf(82.1, 27.5, 34.0, 9.0, 1650.0), found.values.map { it.value })
    }

    @Test fun `ignora los rangos de referencia y toma el valor del renglon siguiente`() {
        val found = ReportParser.parse("Peso (45,0 - 61,0) 70,4 kg\nMasa muscular\n25,3 kg")
        assertEquals(70.4, found.getValue(Field.WEIGHT_KG).value, 1e-9)
        assertEquals(25.3, found.getValue(Field.MUSCLE_MASS_KG).value, 1e-9)
    }

    @Test fun `marca como dudoso un renglon con varios numeros`() {
        val weight = ReportParser.parse("Peso 55 70 85").getValue(Field.WEIGHT_KG)
        assertTrue(weight.isUncertain)
        assertEquals(listOf(70.0, 85.0), weight.alternatives)
    }

    @Test fun `no confunde unidades ni inventa valores`() {
        assertTrue(ReportParser.parse("Agua corporal 35,1 L").isEmpty())
        assertTrue(ReportParser.parse("Grasa corporal 21,8 kg").isEmpty())
        assertTrue(ReportParser.parse("Peso 704 kg").isEmpty())
        assertTrue(ReportParser.parse("Texto sin datos\n12345").isEmpty())
        assertNull(ReportParser.parse("Peso ideal 60 kg")[Field.WEIGHT_KG])
        assertTrue(ReportParser.parse("").isEmpty())
    }
}
