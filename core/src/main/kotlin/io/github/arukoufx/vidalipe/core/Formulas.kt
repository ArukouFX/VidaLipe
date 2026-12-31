package io.github.arukoufx.vidalipe.core

import kotlin.math.roundToInt

enum class BmiBand { UNDERWEIGHT, REFERENCE, OVERWEIGHT, OBESITY }

enum class WaistBand { BELOW_REFERENCE, REFERENCE, INCREASED, HIGH }

/** Fórmulas puras. Quien las llama debe pasar antes por [Safety]. */
object Formulas {
    /** IMC = peso (kg) / altura (m)². Fuente: [Source.WHO_BMI]. */
    fun bmi(weightKg: Double, heightCm: Double): Double {
        val meters = heightCm / 100.0
        return weightKg / (meters * meters)
    }

    /** Clasifica con el IMC redondeado a un decimal, que es el que ve la persona. Fuente: [Source.WHO_BMI]. */
    fun bmiBand(bmi: Double): BmiBand = when (roundTo1(bmi)) {
        in 0.0..<18.5 -> BmiBand.UNDERWEIGHT
        in 18.5..<25.0 -> BmiBand.REFERENCE
        in 25.0..<30.0 -> BmiBand.OVERWEIGHT
        else -> BmiBand.OBESITY
    }

    /** Cintura / altura. Fuente: [Source.NICE_WAIST]. */
    fun waistToHeight(waistCm: Double, heightCm: Double): Double = waistCm / heightCm

    /** Fuente: [Source.NICE_WAIST]. */
    fun waistBand(ratio: Double): WaistBand = when ((ratio * 100).roundToInt()) {
        in 0..39 -> WaistBand.BELOW_REFERENCE
        in 40..49 -> WaistBand.REFERENCE
        in 50..59 -> WaistBand.INCREASED
        else -> WaistBand.HIGH
    }

    /** Gasto en reposo, Mifflin-St Jeor. Fuente: [Source.MIFFLIN]. */
    fun restingKcal(weightKg: Double, heightCm: Double, ageYears: Int, sex: Sex): Double {
        val base = 10 * weightKg + 6.25 * heightCm - 5 * ageYears
        return when (sex) {
            Sex.MALE -> base + 5
            Sex.FEMALE -> base - 161
        }
    }

    /** El estudio original incluyó personas de 19 a 78 años. Fuera de ese rango hay más margen de error. */
    fun restingFormulaCoversAge(ageYears: Int): Boolean = ageYears in 19..78

    /** Mínimo de referencia de proteínas para adultos: 0,83 g por kg por día. Fuente: [Source.WHO_PROTEIN]. */
    fun proteinReferenceGrams(weightKg: Double): Double = 0.83 * weightKg

    /** Peso × porcentaje de grasa. Depende de un dato estimado por el equipo del informe. */
    fun fatMassKg(weightKg: Double, bodyFatPercent: Double): Double = weightKg * bodyFatPercent / 100.0

    fun roundTo1(value: Double): Double = (value * 10).roundToInt() / 10.0
    internal fun roundTo50(value: Double): Int = (value / 50.0).roundToInt() * 50
}
