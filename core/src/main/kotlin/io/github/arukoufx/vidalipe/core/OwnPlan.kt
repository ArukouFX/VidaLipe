package io.github.arukoufx.vidalipe.core

import java.text.Normalizer

/** Un plan escrito por la persona o por su profesional. [unplaced]: renglones sin una comida clara. */
data class OwnPlan(val meals: Map<MealSlot, String>, val unplaced: List<String>)

/**
 * Ordena un plan pegado como texto. Solo reconoce títulos de días y de comidas: no cambia,
 * no completa ni evalúa lo que dice cada una.
 */
object PlanText {
    const val MAX_MEAL_LENGTH = 500

    private val days = listOf(
        listOf("lunes", "segunda", "segunda-feira"), listOf("martes", "terca", "terca-feira"),
        listOf("miercoles", "quarta", "quarta-feira"), listOf("jueves", "quinta", "quinta-feira"),
        listOf("viernes", "sexta", "sexta-feira"), listOf("sabado"), listOf("domingo"),
    )
    private val everyDay = setOf("todos los dias", "cada dia", "diario", "todos os dias")
    private val meals = mapOf(
        "desayuno" to MealType.BREAKFAST, "cafe da manha" to MealType.BREAKFAST,
        "almuerzo" to MealType.LUNCH, "almoco" to MealType.LUNCH,
        "merienda" to MealType.SNACK, "media tarde" to MealType.SNACK, "lanche" to MealType.SNACK, "lanche da tarde" to MealType.SNACK,
        "cena" to MealType.DINNER, "jantar" to MealType.DINNER,
    )

    /** Comidas sin lugar propio en la app: quedan escritas, con su nombre, en la comida anterior. */
    private val between = mapOf(
        "media manana" to MealType.BREAKFAST, "colacion" to null, "colaciones" to null, "snack" to null, "snacks" to null,
        "lanche da manha" to MealType.BREAKFAST, "ceia" to MealType.DINNER,
    )

    fun parse(text: String): OwnPlan {
        val found = linkedMapOf<MealSlot, MutableList<String>>()
        val unplaced = mutableListOf<String>()
        // Sin días, el plan vale para toda la semana.
        var current = days.indices.toSet()
        var meal: MealType? = null

        fun add(content: String) {
            val target = meal
            if (target == null) unplaced += content
            else current.forEach { found.getOrPut(MealSlot(it, target)) { mutableListOf() } += content }
        }

        for (raw in text.lines()) {
            var rest = raw.trim().trimStart('-', '•', '*', '·', '#', '–').trim().replace("**", "")
            if (rest.isEmpty()) continue
            val (dayTitle, afterDay) = split(rest)
            val named = daysIn(dayTitle)
            if (named != null) {
                current = named
                meal = null
                rest = afterDay
                if (rest.isEmpty()) continue
            }
            val (title, content) = split(rest)
            val key = plain(title)
            when {
                key in meals -> {
                    meal = meals.getValue(key)
                    if (content.isNotEmpty()) add(content)
                }
                key in between -> {
                    meal = between.getValue(key) ?: meal
                    add(if (content.isEmpty()) "$title:" else "$title: $content")
                }
                else -> add(rest)
            }
        }
        return OwnPlan(found.mapValues { it.value.joinToString("\n").take(MAX_MEAL_LENGTH) }, unplaced)
    }

    /** «Desayuno: café» o «Desayuno - café». Sin separador, todo el renglón es el título. */
    private fun split(line: String): Pair<String, String> {
        val match = Regex("""\s*:\s*|\s+[-–—]\s+""").find(line) ?: return line.trim() to ""
        return line.substring(0, match.range.first).trim() to line.substring(match.range.last + 1).trim()
    }

    /** «Lunes», «Lunes y jueves», «Lunes a viernes» o «Día 1». `null` si no es un título de día. */
    private fun daysIn(title: String): Set<Int>? {
        val text = plain(title)
        if (text in everyDay) return days.indices.toSet()
        Regex("""dia ([1-7])""").matchEntire(text)?.let { return setOf(it.groupValues[1].toInt() - 1) }
        val words = text.split(Regex("""[\s,/]+""")).filter { it.isNotEmpty() }
        val result = linkedSetOf<Int>()
        var range = false
        for (word in words) {
            val day = days.indexOfFirst { word in it || word.removeSuffix("s") in it }
            when {
                day >= 0 && range && result.isNotEmpty() -> {
                    var next = result.last()
                    while (next != day) {
                        next = (next + 1) % days.size
                        result += next
                    }
                    range = false
                }
                day >= 0 -> result += day
                word == "a" || word == "al" -> range = true
                word in setOf("y", "e", "de", "el", "los") || word.all(Char::isDigit) -> Unit
                else -> return null
            }
        }
        return result.takeIf { it.isNotEmpty() }
    }

    private fun plain(text: String) =
        Normalizer.normalize(text.lowercase().trim(), Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "").trim('.', '*', '_', ' ')
}

object ShoppingText {
    const val MAX_NAME_LENGTH = 60
    const val MAX_ITEMS = 200

    private const val UNITS = "kg|kilos?|gr?|gramos?|l|lts?|litros?|ml|cc|cm3|unidad(?:es)?|u|docenas?|medidas?|paquetes?|latas?|botellas?|bolsas?|frascos?|cajas?"

    /** Una cantidad sola, como «1,5 kg» o «6», hasta el próximo separador. */
    private const val AMOUNT = """[ \t]*\d+(?:[.,]\d+)?[ \t]*(?:$UNITS)?\.?[ \t]*(?=[,;\n]|$)"""

    /** La coma no separa los decimales («1,5 kg») ni la cantidad de su producto («Harina, 1 kg»). */
    private val separator = Regex("""[\n;]|(?<!\d),(?!$AMOUNT)|,(?!\d)(?!$AMOUNT)""", RegexOption.IGNORE_CASE)

    /** Un producto por renglón, o separados por coma o punto y coma. No repite los que ya están en [existing]. */
    fun items(text: String, existing: List<String> = emptyList()): List<String> {
        val seen = existing.map(::key).toMutableSet()
        return text.split(separator)
            .map { it.replace(Regex("""^\s*(?:[-•*·–]|\[[ xX]?]|\d{1,2}[.)]\s)\s*"""), "").trim().take(MAX_NAME_LENGTH) }
            .filter { it.any(Char::isLetter) && seen.add(key(it)) }
            .take(MAX_ITEMS)
    }

    private fun key(name: String) = name.lowercase().trim()
}
