package io.github.arukoufx.vidalipe.core

enum class LossUnavailable { AGE_65_OR_MORE, BMI_BELOW_25, NO_SAFE_MARGIN }

enum class Referral { UNDERWEIGHT, HIGH_BMI, HIGH_WAIST }

/** Gasto diario estimado. Siempre se muestra como rango. */
data class EnergyEstimate(
    val restingKcal: Int,
    val dailyLowKcal: Int,
    val dailyHighKcal: Int,
    /** `true` si la persona no indicó su actividad y se usó la más baja. */
    val assumedActivity: Boolean,
    /** `true` si la edad queda fuera del estudio de la fórmula. */
    val outsideStudiedAges: Boolean,
) {
    val dailyMidKcal: Int get() = (dailyLowKcal + dailyHighKcal) / 2
}

/**
 * Energía orientativa para armar menús.
 * El constructor es interno: solo [ResultsEngine] puede crearla, después de pasar por [Safety].
 */
class EnergyTarget internal constructor(val goal: Goal, val kcal: Int, val floorKcal: Int)

data class Bmi(val value: Double, val band: BmiBand)
data class Waist(val ratio: Double, val band: WaistBand)

sealed interface Results {
    data class Blocked(val reasons: List<BlockReason>) : Results

    data class Ready(
        val bmi: Bmi,
        /** `null` si no hay cintura cargada o si el IMC es de 35 o más, donde la fuente no aplica la relación. */
        val waist: Waist?,
        val energy: EnergyEstimate,
        val proteinReferenceGrams: Int,
        val fatMassKg: Double?,
        val target: EnergyTarget,
        /** Por qué no se ofrece bajar de peso. Vacío si se puede elegir. */
        val lossUnavailable: List<LossUnavailable>,
        val referrals: List<Referral>,
    ) : Results
}

object ResultsEngine {
    /** Reducción máxima que usa la app. Fuente: [Source.AHA_WEIGHT] (500 a 750 kcal por día). */
    const val MAX_DEFICIT_KCAL = 500

    /** Piso diario por sexo. Fuente: [Source.AHA_WEIGHT] (1200 a 1500 en mujeres, 1500 a 1800 en hombres). */
    fun floorKcal(sex: Sex): Int = when (sex) {
        Sex.FEMALE -> 1200
        Sex.MALE -> 1500
    }

    fun evaluate(
        person: Person,
        waistCm: Double? = null,
        report: BodyReport? = null,
        goal: Goal = Goal.MAINTAIN,
    ): Results {
        when (val decision = Safety.check(person)) {
            is SafetyDecision.Blocked -> return Results.Blocked(decision.reasons)
            SafetyDecision.Allowed -> Unit
        }

        val bmiValue = Formulas.roundTo1(Formulas.bmi(person.weightKg, person.heightCm))
        val bmi = Bmi(bmiValue, Formulas.bmiBand(bmiValue))
        val waist = waistCm?.takeIf { bmiValue < 35.0 }?.let {
            val ratio = Formulas.waistToHeight(it, person.heightCm)
            Waist(ratio, Formulas.waistBand(ratio))
        }

        val resting = Formulas.restingKcal(person.weightKg, person.heightCm, person.ageYears, person.sex)
        val activity = person.activity ?: ActivityLevel.LIGHT
        val energy = EnergyEstimate(
            restingKcal = Formulas.roundTo50(resting),
            dailyLowKcal = Formulas.roundTo50(resting * activity.palLow),
            dailyHighKcal = Formulas.roundTo50(resting * activity.palHigh),
            assumedActivity = person.activity == null,
            outsideStudiedAges = !Formulas.restingFormulaCoversAge(person.ageYears),
        )

        val floor = maxOf(floorKcal(person.sex), energy.restingKcal)
        val maintain = maxOf(energy.dailyMidKcal, floor)
        val lossUnavailable = buildList {
            if (person.ageYears >= 65) add(LossUnavailable.AGE_65_OR_MORE)
            if (bmiValue < 25.0) add(LossUnavailable.BMI_BELOW_25)
            if (maintain - floor < 100) add(LossUnavailable.NO_SAFE_MARGIN)
        }
        val appliedGoal = if (lossUnavailable.isEmpty()) goal else Goal.MAINTAIN
        val kcal = when (appliedGoal) {
            Goal.MAINTAIN -> maintain
            Goal.LOSE_GRADUALLY -> maxOf(maintain - MAX_DEFICIT_KCAL, floor)
        }

        return Results.Ready(
            bmi = bmi,
            waist = waist,
            energy = energy,
            proteinReferenceGrams = Math.round(Formulas.proteinReferenceGrams(person.weightKg)).toInt(),
            fatMassKg = report?.bodyFatPercent?.let {
                Formulas.roundTo1(Formulas.fatMassKg(person.weightKg, it))
            },
            target = EnergyTarget(appliedGoal, kcal, floor),
            lossUnavailable = lossUnavailable,
            referrals = buildList {
                if (bmi.band == BmiBand.UNDERWEIGHT) add(Referral.UNDERWEIGHT)
                if (bmiValue >= 35.0) add(Referral.HIGH_BMI)
                if (waist?.band == WaistBand.HIGH) add(Referral.HIGH_WAIST)
            },
        )
    }
}
