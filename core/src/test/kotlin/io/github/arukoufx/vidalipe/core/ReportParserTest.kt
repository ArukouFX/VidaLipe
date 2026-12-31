package io.github.arukoufx.vidalipe.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Todos los informes son inventados. */
class ReportParserTest {
    /** Coloca cada palabra según su columna en el texto: 10 píxeles por letra, 40 por renglón. */
    private fun words(text: String): List<OcrWord> = text.lines().flatMapIndexed { row, line ->
        Regex("""\S+""").findAll(line).map {
            OcrWord(it.value, it.range.first * 10, row * 40, (it.range.last + 1) * 10, row * 40 + 20)
        }
    }

    private fun parse(text: String) = ReportParser.parse(listOf(words(text)))
    private fun values(text: String) = parse(text).mapValues { it.value.value }

    @Test fun `lee un informe simple en espanol`() {
        val found = parse(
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
                Field.WEIGHT_KG to 70.4, Field.BODY_FAT_PERCENT to 31.0, Field.MUSCLE_MASS_KG to 25.3,
                Field.WATER_PERCENT to 49.8, Field.VISCERAL_FAT_LEVEL to 8.0, Field.RESTING_KCAL to 1345.0,
                Field.FAT_MASS_KG to 21.8,
            ),
            found.mapValues { it.value.value },
        )
        assertTrue(found.values.none { it.isUncertain })
    }

    @Test fun `lee un informe simple en portugues`() {
        assertEquals(
            listOf(82.1, 27.5, 34.0, 9.0, 1650.0),
            values("Peso 82,1 kg\nGordura corporal 27,5 %\nMassa muscular 34,0 kg\nGordura visceral 9\nTMB 1650 kcal").values.toList(),
        )
    }

    /** Palabras que devolvió Tesseract con tools/generate_test_report.py: columnas, barras, figuras, sombra y ruido. */
    private fun sheet() = listOf("0", "2").map { name ->
        checkNotNull(javaClass.getResource("/informe-columnas-$name.tsv")).readText().lines().filter { it.isNotEmpty() }.map {
            val (text, left, top, right, bottom) = it.split('\t')
            OcrWord(text, left.toInt(), top.toInt(), right.toInt(), bottom.toInt())
        }
    }

    @Test fun `lee la foto de una hoja con columnas, barras y figuras`() {
        val found = ReportParser.parse(sheet())
        val expected = mapOf(
            Field.WEIGHT_KG to 70.4, Field.BODY_FAT_PERCENT to 31.0, Field.MUSCLE_MASS_KG to 26.3, Field.RESTING_KCAL to 1420.0,
            Field.BODY_WATER_L to 35.6, Field.PROTEIN_KG to 9.6, Field.MINERALS_KG to 3.41, Field.FAT_MASS_KG to 21.8,
            Field.FAT_FREE_MASS_KG to 48.6, Field.MUSCLE_INDEX to 6.6, Field.WAIST_HIP_RATIO to 0.88,
            Field.LEAN_LEFT_ARM_KG to 2.45, Field.LEAN_RIGHT_ARM_KG to 2.51, Field.LEAN_TRUNK_KG to 21.3,
            Field.LEAN_LEFT_LEG_KG to 7.42, Field.LEAN_RIGHT_LEG_KG to 7.50,
            Field.FAT_LEFT_ARM_KG to 1.5, Field.FAT_RIGHT_ARM_KG to 1.6, Field.FAT_TRUNK_KG to 11.2,
            Field.FAT_LEFT_LEG_KG to 3.2, Field.FAT_RIGHT_LEG_KG to 3.3,
        )
        // En esta foto Tesseract confunde el 9 de la grasa visceral con un 3: por eso la app pide comparar cada número.
        assertEquals(expected, found.filterKeys { it != Field.VISCERAL_FAT_LEVEL }.mapValues { it.value.value })
    }

    @Test fun `los litros de agua no se guardan como porcentaje`() {
        assertEquals(mapOf(Field.BODY_WATER_L to 35.1), values("Agua corporal 35,1 L"))
        assertEquals(mapOf(Field.BODY_WATER_L to 35.1), values("Agua corporal total (L) 35,1"))
        assertEquals(mapOf(Field.WATER_PERCENT to 49.8), values("Agua corporal total (%) 49,8"))
        assertTrue("sin unidad no se adivina", values("Agua corporal 49,8").isEmpty())
    }

    @Test fun `ignora rangos y escalas, y toma el valor del renglon siguiente`() {
        assertEquals(70.4, values("Peso (45,0 - 61,0) 70,4 kg").getValue(Field.WEIGHT_KG), 1e-9)
        assertEquals(70.4, values("Peso 70,4 ( 45,0~61,0 )").getValue(Field.WEIGHT_KG), 1e-9)
        assertEquals(25.3, values("Masa muscular\n25,3 kg").getValue(Field.MUSCLE_MASS_KG), 1e-9)
        assertTrue("una escala no es un valor", values("Peso 55 70 85 100 115").isEmpty())
    }

    @Test fun `marca como dudoso lo que no coincide o perdio la coma`() {
        val twoReadings = ReportParser.parse(listOf(words("Peso 70,4 kg"), words("Peso 76,4 kg"))).getValue(Field.WEIGHT_KG)
        assertEquals(listOf(76.4), twoReadings.alternatives)
        assertTrue(twoReadings.isUncertain)

        val withoutComma = parse("Masa grasa 395 kg").getValue(Field.FAT_MASS_KG)
        assertEquals(39.5, withoutComma.value, 1e-9)
        assertTrue(withoutComma.doubtful)

        val parts = parse("Peso 70,4 kg\nMasa grasa 27,8 kg\nPGC 31,0 %")
        assertTrue("27,8 kg no es el 31 % de 70,4 kg", parts.values.all { it.doubtful })
        assertFalse(parse("Peso 70,4 kg\nMasa grasa 21,8 kg\nPGC 31,0 %").values.any { it.doubtful })
    }

    @Test fun `agua, proteinas, minerales y grasa deben sumar el peso`() {
        fun breakdown(water: String) = "Agua Corporal Total (?) $water\nProteína (kg) 9,6\nMinerais (kg) 3,41\nMassa de Gordura (kg) 21,8\nPeso (kg) 70,4"
        val right = parse(breakdown("35,6"))
        assertEquals("con la unidad ilegible, junto a proteínas y minerales son litros", 35.6, right.getValue(Field.BODY_WATER_L).value, 1e-9)
        assertFalse(right.values.any { it.doubtful })
        assertTrue(parse(breakdown("55,6")).getValue(Field.BODY_WATER_L).doubtful)
    }

    @Test fun `lee una hoja girada tres grados`() {
        val angle = Math.toRadians(3.0)
        fun rotate(word: OcrWord): OcrWord {
            val dx = (word.centerX * Math.cos(angle) - word.centerY * Math.sin(angle) - word.centerX).toInt()
            val dy = (word.centerX * Math.sin(angle) + word.centerY * Math.cos(angle) - word.centerY).toInt()
            return OcrWord(word.text, word.left + dx, word.top + dy, word.right + dx, word.bottom + dy)
        }
        val straight = ReportParser.parse(sheet())
        val rotated = ReportParser.parse(sheet().map { it.map(::rotate) })
        assertEquals(straight.mapValues { it.value.value }, rotated.mapValues { it.value.value })
    }

    @Test fun `marca las zonas que no suman el total`() {
        val wrong = ReportParser.parse(sheet().map { words -> words.map { if (it.text == "11,2kg") it.copy(text = "1,2kg") else it } })
        assertTrue(wrong.getValue(Field.FAT_TRUNK_KG).doubtful)
        assertFalse(wrong.getValue(Field.LEAN_TRUNK_KG).doubtful)
    }

    @Test fun `no lee metas del equipo ni confunde unidades`() {
        assertTrue(parse("Grasa corporal 21,8 kg").isEmpty())
        assertTrue(parse("Texto sin datos\n12345").isEmpty())
        assertTrue(parse("Peso ideal 60,0 kg\nControle de Peso -16,6 kg\nControle de Gordura - 16,6 kg").isEmpty())
        assertNull(parse("Con base en su peso actual 60,5")[Field.WEIGHT_KG])
        assertTrue(ReportParser.parse(emptyList()).isEmpty())
        assertTrue(parse("").isEmpty())
    }
}
