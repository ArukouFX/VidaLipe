package io.github.arukoufx.vidalipe.core

import kotlin.math.abs

/** Campos numéricos y el rango que la app acepta. Son límites contra errores de tipeo, no valores de salud. */
enum class Field(val min: Double, val max: Double, val allowsDecimals: Boolean = true) {
    AGE(1.0, 120.0, allowsDecimals = false),
    HEIGHT_CM(100.0, 230.0),
    WEIGHT_KG(25.0, 300.0),
    WAIST_CM(40.0, 200.0),
    BODY_FAT_PERCENT(2.0, 70.0),
    MUSCLE_MASS_KG(5.0, 120.0),
    WATER_PERCENT(20.0, 80.0),
    VISCERAL_FAT_LEVEL(1.0, 60.0),
    RESTING_KCAL(500.0, 4000.0, allowsDecimals = false),
    WATER_LITERS(0.5, 4.0),
    WORKOUT_MINUTES(1.0, 600.0, allowsDecimals = false),

    // Otros datos de un informe de composición corporal.
    BODY_WATER_L(10.0, 100.0),
    PROTEIN_KG(3.0, 30.0),
    MINERALS_KG(1.0, 10.0),
    FAT_MASS_KG(1.0, 200.0),
    FAT_FREE_MASS_KG(15.0, 150.0),
    MUSCLE_INDEX(3.0, 20.0),
    WAIST_HIP_RATIO(0.5, 1.6),
    LEAN_LEFT_ARM_KG(0.3, 15.0),
    LEAN_RIGHT_ARM_KG(0.3, 15.0),
    LEAN_TRUNK_KG(5.0, 80.0),
    LEAN_LEFT_LEG_KG(1.0, 30.0),
    LEAN_RIGHT_LEG_KG(1.0, 30.0),
    FAT_LEFT_ARM_KG(0.1, 30.0),
    FAT_RIGHT_ARM_KG(0.1, 30.0),
    FAT_TRUNK_KG(0.2, 100.0),
    FAT_LEFT_LEG_KG(0.2, 40.0),
    FAT_RIGHT_LEG_KG(0.2, 40.0);

    companion object {
        /** Datos del informe que no usan las fórmulas de la app: solo se guardan y se muestran. */
        val reportExtras: List<Field> = entries.subList(BODY_WATER_L.ordinal, entries.size)
    }
}

sealed interface ParsedNumber {
    data object Empty : ParsedNumber
    data object NotANumber : ParsedNumber
    data class OutOfRange(val min: Double, val max: Double) : ParsedNumber
    data class Valid(val value: Double) : ParsedNumber
}

object InputRules {
    private val number = Regex("""\d{1,4}([.,]\d{1,2})?""")

    /** Acepta coma o punto decimal, porque ambos se usan en la región. */
    fun parse(field: Field, text: String): ParsedNumber {
        val clean = text.trim()
        if (clean.isEmpty()) return ParsedNumber.Empty
        if (!number.matches(clean)) return ParsedNumber.NotANumber
        val value = clean.replace(',', '.').toDouble()
        if (!field.allowsDecimals && value % 1.0 != 0.0) return ParsedNumber.NotANumber
        if (value < field.min || value > field.max) return ParsedNumber.OutOfRange(field.min, field.max)
        return ParsedNumber.Valid(value)
    }

    /** Un cambio de más del 10 % en menos de 30 días suele ser un error de carga: la app pide confirmar. */
    fun weightNeedsConfirmation(previousKg: Double?, daysSince: Long, newKg: Double): Boolean =
        previousKg != null && daysSince in 0..30 && abs(newKg - previousKg) / previousKg > 0.10
}

object AgeRules {
    /**
     * Edad actual a partir de la edad que la persona cargó y la fecha de carga.
     * Suma solo años completos, así que nunca adelanta la mayoría de edad.
     */
    fun currentAge(recordedAge: Int, recordedEpochDay: Long, todayEpochDay: Long): Int {
        val recorded = java.time.LocalDate.ofEpochDay(recordedEpochDay)
        val today = java.time.LocalDate.ofEpochDay(todayEpochDay)
        val years = java.time.temporal.ChronoUnit.YEARS.between(recorded, today)
        return recordedAge + years.coerceAtLeast(0).toInt()
    }
}
