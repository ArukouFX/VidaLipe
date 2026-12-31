package io.github.arukoufx.vidalipe.core

import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.roundToInt

/** Palabra que devolvió el OCR y su lugar en la imagen, en píxeles. */
data class OcrWord(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val centerY: Double get() = (top + bottom) / 2.0
    val centerX: Double get() = (left + right) / 2.0
    val height: Int get() = bottom - top
}

/** Número encontrado en un informe. Es una propuesta: la persona debe confirmarla. */
data class Candidate(
    val value: Double,
    /** Otros números leídos para el mismo dato. */
    val alternatives: List<Double> = emptyList(),
    /** Se leyó sin coma o no coincide con los demás datos del informe. */
    val doubtful: Boolean = false,
) {
    val isUncertain: Boolean get() = doubtful || alternatives.isNotEmpty()
}

/**
 * Busca números en las palabras que devuelve el OCR, según su lugar en la hoja: a la derecha de su nombre,
 * al final de su barra o debajo de su título. Si un dato no aparece, queda vacío para cargarlo a mano.
 *
 * No lee las metas del equipo (peso ideal, control de peso, calorías recomendadas), porque la app
 * no propone metas de terceros.
 */
object ReportParser {
    private enum class Unit { KG, LITERS, PERCENT, KCAL, CM }

    private class Label(val field: Field?, val words: List<String>)

    /** `null`: texto que se reconoce para no confundirlo con otro dato. */
    private val labels: List<Label> = listOf(
        Field.WEIGHT_KG to "peso|peso corporal|peso actual|peso atual|peso total|weight|body weight",
        Field.BODY_FAT_PERCENT to "pgc|pbf|grasa corporal|gordura corporal|porcentaje de grasa|porcentaje de grasa corporal|" +
            "porcentagem de gordura|porcentual de gordura|percent body fat|body fat",
        Field.MUSCLE_MASS_KG to "masa muscular|massa muscular|masa muscular esqueletica|massa muscular esqueletica|" +
            "masa de musculo esqueletico|musculo esqueletico|skeletal muscle mass|muscle mass|mme|smm",
        Field.WATER_PERCENT to "agua corporal|agua corporal total|agua total|corporal total|total body water|body water",
        Field.VISCERAL_FAT_LEVEL to "grasa visceral|gordura visceral|visceral fat|visceral fat level",
        Field.RESTING_KCAL to "metabolismo basal|tasa metabolica basal|taxa metabolica basal|taxa metabolica|" +
            "metabolismo en reposo|basal metabolic rate|tmb|bmr",
        Field.PROTEIN_KG to "proteina|proteinas|protein",
        Field.MINERALS_KG to "minerales|minerais|minerals",
        Field.FAT_MASS_KG to "masa grasa|masa de grasa|masa de grasa corporal|masa grasa corporal|massa de gordura|" +
            "massa gorda|body fat mass|fat mass",
        Field.FAT_FREE_MASS_KG to "masa libre de grasa|massa livre de gordura|peso libre de grasa|fat free mass",
        Field.MUSCLE_INDEX to "smi|indice de musculo esqueletico|indice de masa muscular esqueletica",
        Field.WAIST_HIP_RATIO to "cintura cadera|cintura quadril|waist hip",
        null to "peso ideal|peso objetivo|peso recomendado|peso meta|peso alvo|target weight|ideal weight|birth weight|" +
            "control de peso|controle de peso|weight control|control de grasa|controle de gordura|fat control|" +
            "control muscular|controle muscular|muscle control|masa grasa segmental|massa magra segmentar|" +
            "masa magra segmental|gordura segmentar|grasa segmental|segmental lean|segmental fat",
    ).flatMap { (field, names) -> names.split('|').map { Label(field, it.split(' ')) } }.sortedByDescending { it.words.size }

    private val leanTitles = titles("massa magra segmentar|masa magra segmental|segmental lean")
    private val fatTitles = titles("gordura segmentar|grasa segmental|segmental fat")
    private val leanFields = listOf(
        Field.LEAN_LEFT_ARM_KG, Field.LEAN_RIGHT_ARM_KG, Field.LEAN_TRUNK_KG, Field.LEAN_LEFT_LEG_KG, Field.LEAN_RIGHT_LEG_KG,
    )
    private val fatFields = listOf(
        Field.FAT_LEFT_ARM_KG, Field.FAT_RIGHT_ARM_KG, Field.FAT_TRUNK_KG, Field.FAT_LEFT_LEG_KG, Field.FAT_RIGHT_LEG_KG,
    )

    /** Datos que se imprimen con dos decimales. El resto lleva uno. */
    private val twoDecimals = setOf(Field.MINERALS_KG, Field.WAIST_HIP_RATIO) + leanFields
    private val valueBelow = setOf(Field.VISCERAL_FAT_LEVEL, Field.WAIST_HIP_RATIO)

    private val numberPattern = Regex("""(\d{1,4})(?:[.,](\d{1,2}))?(kg|kcal|%|l|cm)?""")
    private val rangePattern = Regex("""\d+([.,]\d+)?[-~–—]\d+([.,]\d+)?""")
    private val thousandsPattern = Regex("""([1-3])[.,](\d{3})(kcal)?""")

    private class Token(val text: String, val box: OcrWord, val number: Double?, val hasDecimals: Boolean, var unit: Unit?) {
        /** Rango de referencia o escala de una barra: nunca es el valor. */
        var ignored = false
        val isWord: Boolean get() = text.count(Char::isLetter) >= 3 && unitOf(text) == null
    }

    private class Found(val value: Double, val repaired: Boolean)

    /** Cada lectura es una pasada del OCR sobre la misma imagen. Si no coinciden, el dato queda como dudoso. */
    fun parse(readings: List<List<OcrWord>>): Map<Field, Candidate> {
        val found = mutableMapOf<Field, MutableList<Found>>()
        readings.forEach { read(it) { field, value -> found.getOrPut(field) { mutableListOf() } += value } }
        val chosen = found.entries.sortedBy { it.key.ordinal }.associateTo(linkedMapOf()) { (field, all) ->
            val exact = all.filterNot { it.repaired }
            val counts = exact.ifEmpty { all }.groupingBy { it.value }.eachCount().entries.sortedByDescending { it.value }
            field to Candidate(counts.first().key, counts.drop(1).take(3).map { it.key }, doubtful = exact.isEmpty())
        }
        inconsistent(chosen).forEach { field -> chosen[field] = chosen.getValue(field).copy(doubtful = true) }
        return chosen
    }

    /** Las partes de un informe suman el peso. Si no, alguno de esos números se leyó mal. */
    private fun inconsistent(found: Map<Field, Candidate>): Set<Field> {
        fun value(field: Field) = found[field]?.value
        val weight = value(Field.WEIGHT_KG) ?: return emptySet()
        val fat = value(Field.FAT_MASS_KG) ?: return emptySet()
        val result = mutableSetOf<Field>()
        value(Field.BODY_FAT_PERCENT)?.let {
            if (abs(Formulas.fatMassKg(weight, it) - fat) > 0.5) result += listOf(Field.WEIGHT_KG, Field.FAT_MASS_KG, Field.BODY_FAT_PERCENT)
        }
        value(Field.FAT_FREE_MASS_KG)?.let {
            if (abs(it + fat - weight) > 0.3) result += listOf(Field.WEIGHT_KG, Field.FAT_MASS_KG, Field.FAT_FREE_MASS_KG)
        }
        val parts = listOf(Field.BODY_WATER_L, Field.PROTEIN_KG, Field.MINERALS_KG, Field.FAT_MASS_KG)
        val values = parts.mapNotNull(::value)
        if (values.size == parts.size && abs(values.sum() - weight) > 0.3) result += parts + Field.WEIGHT_KG
        // Brazos, tronco y piernas son casi todo el total: falta sobre todo la cabeza.
        for ((zones, total) in listOf(fatFields to fat, leanFields to value(Field.FAT_FREE_MASS_KG))) {
            val sum = zones.mapNotNull(::value).takeIf { it.size == zones.size }?.sum() ?: continue
            if (total != null && sum / total !in 0.75..1.03) result += zones
        }
        return result
    }

    private fun read(words: List<OcrWord>, add: (Field, Found) -> kotlin.Unit) {
        val tokens = tokenize(straighten(words))
        markIgnored(tokens)
        val used = mutableSetOf<Token>()
        val matches = labels.flatMap { label ->
            tokens.mapNotNull { start ->
                match(tokens, start, label.words, used)?.also { used += it }?.let { label to it }
            }
        }
        val isBreakdown = matches.any { (label, _) -> label.field == Field.PROTEIN_KG || label.field == Field.MINERALS_KG }
        for ((label, match) in matches) {
            val field = label.field ?: continue
            if (field == Field.WEIGHT_KG && hasNeighborWord(tokens, match)) continue
            val token = valueFor(tokens, field, match, used) ?: continue
            if (field == Field.WATER_PERCENT) {
                // El agua se informa en litros o como porcentaje del peso. Sin unidad no se adivina.
                val unit = token.unit ?: unitBetween(tokens, match.last(), token) ?: if (isBreakdown) Unit.LITERS else null
                when (unit) {
                    Unit.PERCENT -> accept(Field.WATER_PERCENT, token)?.let { add(Field.WATER_PERCENT, it) }
                    Unit.LITERS -> accept(Field.BODY_WATER_L, token)?.let { add(Field.BODY_WATER_L, it) }
                    else -> kotlin.Unit
                }
            } else {
                accept(field, token)?.let { add(field, it) }
            }
        }
        segments(tokens, leanTitles, leanFields, add)
        segments(tokens, fatTitles, fatFields, add)
    }

    // --- Inclinación ---

    /** Endereza las posiciones de una hoja fotografiada con hasta unos 5 grados de giro. */
    private fun straighten(words: List<OcrWord>): List<OcrWord> {
        val slope = slope(words)
        return words.map { word ->
            val dy = (word.centerX * slope).roundToInt()
            val dx = (word.centerY * slope).roundToInt()
            word.copy(left = word.left + dx, right = word.right + dx, top = word.top - dy, bottom = word.bottom - dy)
        }
    }

    /** Prueba varias inclinaciones y elige la que junta más palabras en los mismos renglones. */
    private fun slope(words: List<OcrWord>): Double {
        val readable = words.filter { word -> word.text.count(Char::isLetterOrDigit) >= 2 }
        if (readable.size < 20) return 0.0
        val step = (readable.map { it.height }.sorted()[readable.size / 2] / 3.0).coerceAtLeast(1.0)
        fun score(slope: Double) = readable.groupingBy { ((it.centerY - it.centerX * slope) / step).roundToInt() }
            .eachCount().values.sumOf { it * it }
        // Ante un empate gana la menos inclinada.
        return (0..45).flatMap { listOf(it * 0.002, -it * 0.002) }.maxBy(::score)
    }

    // --- Palabras y números ---

    private fun tokenize(words: List<OcrWord>): List<Token> {
        val pieces = words.flatMap { word ->
            // «Cintura-Quadril» son dos palabras. «10,7~13,1» es un rango y queda entero.
            val clean = normalize(word.text)
            // «Total(L)» son el nombre y su unidad.
            val parts = if (clean.any(Char::isLetter) && clean.none(Char::isDigit)) clean.split('-', '/') else clean.split('|')
            parts.flatMap { it.split(Regex("""(?<=[a-z])(?=\()""")) }.map { it.trim('_', '.', ',', ';', ':', '*', '\'', '"', '“', '”', '«', '»', '|', '=') to word }
        }.filter { it.first.isNotEmpty() }
        val tokens = mutableListOf<Token>()
        var index = 0
        while (index < pieces.size) {
            var (text, box) = pieces[index]
            val next = pieces.getOrNull(index + 1)
            // «10, 78kg» o «10 78kg»: el OCR separó el número en la coma.
            val cut = next != null && sameRow(box, next.second) && next.second.left - box.right in 0..box.height / 2 &&
                Regex("""\d{1,3}[.,]?""").matches(normalize(box.text)) &&
                Regex(if (text == normalize(box.text)) """\d{1,2}kg""" else """\d{1,2}(kg|%)?""").matches(next.first)
            if (next != null && cut) {
                text = text + "," + next.first
                box = OcrWord(text, box.left, minOf(box.top, next.second.top), next.second.right, maxOf(box.bottom, next.second.bottom))
                index++
            }
            tokens += token(text, box)
            index++
        }
        // Unidad en una palabra aparte: «21,8 kg».
        tokens.filter { it.number != null && it.unit == null }.forEach { token ->
            token.unit = tokens.filter { unitOf(it.text) != null && isNext(token.box, it.box, 1.5) }
                .minByOrNull { it.box.left }?.let { unitOf(it.text) }
        }
        return tokens
    }

    private fun token(text: String, box: OcrWord): Token {
        val plain = text.trim('(', ')')
        thousandsPattern.matchEntire(plain)?.let { match ->
            return Token(text, box, (match.groupValues[1] + match.groupValues[2]).toDouble(), false, Unit.KCAL.takeIf { match.groupValues[3].isNotEmpty() })
        }
        val match = numberPattern.matchEntire(plain).takeIf { !text.startsWith("(") }
        val decimals = match?.groupValues?.get(2).orEmpty()
        return Token(
            text, box,
            number = match?.let { (it.groupValues[1] + if (decimals.isEmpty()) "" else ".$decimals").toDouble() },
            hasDecimals = decimals.isNotEmpty(),
            unit = match?.groupValues?.get(3)?.let(::unitOf),
        ).apply { ignored = rangePattern.matches(plain) }
    }

    private fun markIgnored(tokens: List<Token>) {
        // Rango escrito en tres palabras: «45,0 - 61,0».
        tokens.filter { it.text in setOf("-", "~", "–", "—", "a") }.forEach { dash ->
            val before = tokens.filter { it.isLimit && isNext(it.box, dash.box, 1.5) }.maxByOrNull { it.box.right }
            val after = tokens.filter { it.isLimit && isNext(dash.box, it.box, 1.5) }.minByOrNull { it.box.left }
            if (before != null && after != null) {
                before.ignored = true
                after.ignored = true
            }
        }
        // Escala de una barra o historial: varios números sin unidad en el mismo renglón.
        val row = mutableListOf<Token>()
        val pending = tokens.filter { it.number != null && it.unit == null && !it.ignored }.sortedBy { it.box.left }.toMutableList()
        while (pending.isNotEmpty()) {
            row.clear()
            row += pending.removeAt(0)
            pending.removeAll { next -> sameRow(row.last().box, next.box).also { if (it) row += next } }
            if (row.size >= 4) row.forEach { it.ignored = true }
        }
    }

    /** También «(45,0», que por el paréntesis no se toma como valor. */
    private val Token.isLimit: Boolean get() = numberPattern.matches(text.trim('(', ')'))

    private fun accept(field: Field, token: Token): Found? {
        val value = token.number ?: return null
        val expectsDecimals = field.allowsDecimals && field != Field.VISCERAL_FAT_LEVEL
        // Un entero donde se esperan decimales puede ser un número cortado: «10» por «4,10».
        if (field.accepts(value)) return Found(value, repaired = expectsDecimals && !token.hasDecimals)
        if (!expectsDecimals || token.hasDecimals) return null
        // «395» por «39,5»: se propone con la coma, siempre marcado como dudoso.
        val fixed = value / if (field in twoDecimals) 100 else 10
        return Found(fixed, repaired = true).takeIf { field.accepts(fixed) }
    }

    private fun Field.accepts(value: Double) = value in min..max && (allowsDecimals || value % 1.0 == 0.0)

    // --- Nombres ---

    private fun match(tokens: List<Token>, start: Token, words: List<String>, used: Set<Token>): List<Token>? {
        if (start in used || !similar(start.text, words.first())) return null
        val result = mutableListOf(start)
        for (word in words.drop(1)) {
            result += tokens.filter { it !in used && it !in result && similar(it.text, word) && isNext(result.last().box, it.box, 1.5) }
                .minByOrNull { it.box.left } ?: return null
        }
        return result
    }

    /** «Peso» solo vale como nombre completo: no en «con base en su peso actual». */
    private fun hasNeighborWord(tokens: List<Token>, match: List<Token>): Boolean = tokens.any {
        it !in match && it.isWordOrShort && unitOf(it.text) == null && (isNext(it.box, match.first().box, 0.8) || isNext(match.last().box, it.box, 0.8))
    }

    /** Tolera una o dos letras mal leídas en palabras largas. */
    private fun similar(text: String, word: String): Boolean {
        val plain = text.trim('(', ')')
        val allowed = when {
            word.length < 5 -> 0
            word.length < 9 -> 1
            else -> 2
        }
        return plain == word || allowed > 0 && abs(plain.length - word.length) <= allowed && distance(plain, word) <= allowed
    }

    private fun distance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val current = IntArray(b.length + 1)
            current[0] = i
            for (j in 1..b.length) {
                current[j] = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            previous = current
        }
        return previous[b.length]
    }

    // --- Lugar del valor ---

    private fun valueFor(tokens: List<Token>, field: Field, match: List<Token>, used: Set<Token>): Token? {
        val label = match.last().box
        val height = match.maxOf { it.box.height }
        val left = match.first().box.left
        fun usable(token: Token): Boolean =
            token.number != null && !token.ignored && (token.unit == null || field.unit() == null || token.unit == field.unit())

        val right = tokens.filter { it.box.left > label.right - height / 3 && it !in match }
        val row = right.filter { abs(it.box.centerY - label.centerY) < height * 0.7 + (it.box.left - label.right) * SLOPE }
            .sortedBy { it.box.left }
        // Otro texto corta el renglón: lo que sigue pertenece a otra columna.
        row.takeWhile { (!it.isWord || it.isLevel) && it !in used }.firstOrNull(::usable)?.let { return it }

        // Barra: la escala está a la altura del nombre y el valor, al final de la barra, un poco más abajo.
        val scale = right.filter { it.ignored && it.number != null && abs(it.box.centerY - label.centerY) < height * 1.5 }
        if (scale.size >= 3) {
            val end = scale.maxOf { it.box.right }
            right.filter { usable(it) && it.box.right < end + height * 3 }.firstOrNull { value ->
                val mark = scale.minBy { abs(it.box.centerX - value.box.centerX) }.box
                value.box.centerY - mark.centerY in mark.height * 0.8..mark.height * 3.0
            }?.let { return it }
        }

        // Debajo del título. En «Nivel 9», el valor sigue a la palabra «nivel».
        val isTitle = field in valueBelow
        val below = tokens.filter {
            it.box.centerY - label.centerY in height * 0.7..height * (if (isTitle) 4.5 else 2.2) &&
                it.box.left < label.right && it.box.right > left - if (isTitle) height * 8 else 0
        }.sortedBy { it.box.centerY }
        if (!isTitle) return below.takeWhile { !it.isWord }.firstOrNull(::usable)
        val level = below.firstOrNull { field == Field.VISCERAL_FAT_LEVEL && it.isLevel } ?: return below.firstOrNull(::usable)
        return below.filter { usable(it) && it.box.left >= level.box.right && sameRow(level.box, it.box) }.minByOrNull { it.box.left }
    }

    private fun Field.unit(): Unit? = when (this) {
        Field.BODY_FAT_PERCENT -> Unit.PERCENT
        Field.RESTING_KCAL -> Unit.KCAL
        Field.WATER_PERCENT -> null
        Field.VISCERAL_FAT_LEVEL, Field.WAIST_HIP_RATIO -> Unit.LITERS // Sin unidad: descarta kg, % y cm.
        else -> Unit.KG
    }

    private fun unitBetween(tokens: List<Token>, label: Token, value: Token): Unit? = tokens.firstOrNull {
        it.text.startsWith("(") && it.box.left > label.box.left && it.box.right <= value.box.left && sameRow(label.box, it.box)
    }?.let { if (it.text in setOf("(1)", "(i)", "(|)")) Unit.LITERS else unitOf(it.text) }

    // --- Datos por zona del cuerpo ---

    private fun titles(names: String) = names.split('|').map { it.split(' ') }

    /** Brazos arriba, tronco al centro y piernas abajo, a cada lado de la figura. */
    private fun segments(tokens: List<Token>, titles: List<List<String>>, fields: List<Field>, add: (Field, Found) -> kotlin.Unit) {
        val title = titles.firstNotNullOfOrNull { words -> tokens.firstNotNullOfOrNull { match(tokens, it, words, emptySet()) } } ?: return
        // El título completo empieza antes: «Análise da ...».
        var first = title.first()
        while (true) first = tokens.filter { it.isWordOrShort && it.box.left < first.box.left && isNext(it.box, first.box, 0.8) && !it.text.startsWith("segment") }
            .maxByOrNull { it.box.right } ?: break
        val left = first.box.left
        val width = title.last().box.right - left
        val top = title.last().box
        val values = tokens.filter {
            it.number != null && it.hasDecimals && it.unit == Unit.KG && it.box.centerX > left && it.box.centerX < left + width &&
                it.box.centerY - top.centerY in 0.0..width.toDouble()
        }
        val center = values.filter { (it.box.centerX - left) / width in 0.37..0.63 }
        val trunk = center.singleOrNull()
        val middle = trunk?.box?.centerY ?: (top.centerY + width * 0.44)
        fun side(isLeft: Boolean, isArm: Boolean) = values.filter {
            it !in center && ((it.box.centerX - left) / width < 0.5) == isLeft && (it.box.centerY < middle) == isArm
        }.singleOrNull()
        listOf(side(true, true), side(false, true), trunk, side(true, false), side(false, false)).forEachIndexed { index, token ->
            token?.let { accept(fields[index], it) }?.let { add(fields[index], it) }
        }
    }

    private val Token.isLevel: Boolean get() = text == "nivel" || text == "level"
    private val Token.isWordOrShort: Boolean get() = text.length >= 2 && text.all(Char::isLetter)

    // --- Geometría ---

    /** Una foto a mano puede quedar algo inclinada. */
    private const val SLOPE = 0.02

    private fun sameRow(a: OcrWord, b: OcrWord): Boolean =
        abs(a.centerY - b.centerY) < maxOf(a.height, b.height) * 0.5 + maxOf(0, b.left - a.right) * SLOPE

    private fun isNext(a: OcrWord, b: OcrWord, gaps: Double): Boolean {
        val height = maxOf(a.height, b.height)
        // Dos palabras separadas por un guion comparten la misma caja.
        return a === b || b.left >= a.right - height / 2 && b.left - a.right < height * gaps && sameRow(a, b)
    }

    private fun unitOf(text: String): Unit? = when (text.trim('(', ')')) {
        "kg" -> Unit.KG
        "l", "litros", "lt" -> Unit.LITERS
        "%" -> Unit.PERCENT
        "kcal" -> Unit.KCAL
        "cm" -> Unit.CM
        else -> null
    }

    private fun normalize(text: String): String = Normalizer.normalize(text.lowercase().trim(), Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "")
}
