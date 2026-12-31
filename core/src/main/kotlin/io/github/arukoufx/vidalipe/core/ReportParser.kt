package io.github.arukoufx.vidalipe.core

import java.text.Normalizer

/** Número encontrado en el texto de un informe. Es una propuesta: la persona debe confirmarla. */
data class Candidate(
    val value: Double,
    /** Otros números posibles en el mismo renglón. */
    val alternatives: List<Double> = emptyList(),
) {
    val isUncertain: Boolean get() = alternatives.isNotEmpty()
}

/**
 * Busca números en el texto que devuelve el OCR. No interpreta ni completa datos:
 * si un renglón no es claro, deja el campo vacío para cargarlo a mano.
 */
object ReportParser {
    private class Rule(val field: Field, val label: Regex, val exclude: Regex? = null, val unit: String? = null, val otherUnits: Regex? = null)

    private val rules = listOf(
        Rule(
            Field.WEIGHT_KG,
            Regex("""\b(peso( corporal| actual| total)?|weight|body weight)\b"""),
            exclude = Regex("""ideal|objetivo|meta|control|recomendado|alvo|target|sin grasa|libre|birth|under|over"""),
            unit = "kg",
            otherUnits = Regex("""%|kcal"""),
        ),
        Rule(
            Field.BODY_FAT_PERCENT,
            Regex("""(porcentaje|porcentagem|%|indice) (de )?(grasa|gordura)( corporal)?|(grasa|gordura) corporal|\bpgc\b|\bpbf\b|percent body fat|body fat"""),
            exclude = Regex("""visceral|masa|massa|mass\b"""),
            unit = "%",
            otherUnits = Regex("""\bkg\b|kcal"""),
        ),
        Rule(
            Field.MUSCLE_MASS_KG,
            Regex("""(masa|massa) (muscular|musculo)( esqueletica| esqueletico)?|musculo esqueletico|muscle mass|\bmme\b|\bsmm\b"""),
            unit = "kg",
            otherUnits = Regex("""%|kcal"""),
        ),
        Rule(
            Field.WATER_PERCENT,
            Regex("""agua( corporal)?( total)?|body water|total body water"""),
            unit = "%",
            otherUnits = Regex("""\bkg\b|\bl\b|\blitros?\b"""),
        ),
        Rule(
            Field.VISCERAL_FAT_LEVEL,
            Regex("""(grasa|gordura) visceral|visceral fat"""),
            otherUnits = Regex("""cm|\bkg\b"""),
        ),
        Rule(
            Field.RESTING_KCAL,
            Regex("""(tasa )?metabol(ismo|ica) basal|taxa metabolica|\btmb\b|\bbmr\b|basal metabolic rate|metabolismo en reposo"""),
            unit = "kcal",
            otherUnits = Regex("""\bkg\b|%"""),
        ),
    )

    private val rangePattern = Regex("""\(?\d+([.,]\d+)?\s*(-|~|–|—|\ba\b)\s*\d+([.,]\d+)?\)?""")
    private val numberPattern = Regex("""(?<![\d.,/])\d{1,4}([.,]\d{1,2})?(?![\d/]|[.,]\d)""")
    private val thousands = Regex("""\b([1-3])[., ](\d{3})(?=\s*kcal)""")

    fun parse(text: String): Map<Field, Candidate> {
        val lines = text.lines().map(::normalize).filter { it.isNotBlank() }
        val found = linkedMapOf<Field, Candidate>()
        lines.forEachIndexed { index, line ->
            for (rule in rules) {
                if (rule.field in found) continue
                val match = rule.label.find(line) ?: continue
                if (rule.exclude?.containsMatchIn(line) == true) continue
                val rest = line.substring(match.range.last + 1)
                val candidate = pick(rule, rest)
                // Algunos informes ponen el valor en el renglón siguiente, sin otro texto.
                    ?: lines.getOrNull(index + 1)
                        ?.takeIf { rest.none(Char::isDigit) && isOnlyValue(it) }
                        ?.let { pick(rule, it) }
                if (candidate != null) found[rule.field] = candidate
            }
        }
        return found
    }

    private fun pick(rule: Rule, raw: String): Candidate? {
        val text = rangePattern.replace(raw, " ")
        val all = numberPattern.findAll(text).toList()
        val inRange = all.mapNotNull { m ->
            val value = m.value.replace(',', '.').toDouble()
            val after = text.substring(m.range.last + 1).trimStart().take(8)
            val wrongUnit = rule.otherUnits?.find(after)?.range?.first == 0
            val ok = !wrongUnit && value in rule.field.min..rule.field.max &&
                (rule.field.allowsDecimals || value % 1.0 == 0.0)
            if (ok) Triple(value, rule.unit != null && after.startsWith(rule.unit), m) else null
        }
        val withUnit = inRange.filter { it.second }
        val pool = withUnit.ifEmpty { inRange }.map { it.first }.distinct()
        val first = pool.firstOrNull() ?: return null
        return Candidate(first, pool.drop(1).take(3))
    }

    private fun isOnlyValue(line: String): Boolean =
        line.any(Char::isDigit) && line.replace(Regex("""kcal|kg|%|[\d.,\s]"""), "").isEmpty()

    private fun normalize(line: String): String {
        val plain = Normalizer.normalize(line.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("""\p{Mn}+"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return thousands.replace(plain, "$1$2")
    }
}
