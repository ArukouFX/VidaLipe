package io.github.arukoufx.vidalipe.core

enum class BlockReason {
    SCREENING_NOT_ANSWERED,
    UNDER_18,
    PREGNANCY_OR_BREASTFEEDING,
    KIDNEY_DISEASE,
    EATING_DISORDER_HISTORY,
    MEDICAL_DIET,
}

sealed interface SafetyDecision {
    /** Se pueden calcular resultados, metas y menús. */
    data object Allowed : SafetyDecision

    /** No se calcula nada personalizado. [reasons] nunca está vacío. */
    data class Blocked(val reasons: List<BlockReason>) : SafetyDecision
}

/** Única puerta de entrada a cualquier cálculo personalizado. */
object Safety {
    const val ADULT_AGE = 18

    fun check(person: Person): SafetyDecision {
        val reasons = buildList {
            if (person.ageYears < ADULT_AGE) add(BlockReason.UNDER_18)
            val conditions = person.conditions
            if (conditions == null) {
                add(BlockReason.SCREENING_NOT_ANSWERED)
            } else {
                conditions.sorted().forEach { add(it.toReason()) }
            }
        }
        return if (reasons.isEmpty()) SafetyDecision.Allowed else SafetyDecision.Blocked(reasons)
    }

    /**
     * Con antecedentes de trastornos alimentarios la app guarda los registros,
     * pero no muestra gráficos ni cambios de peso o cintura.
     * Sin respuesta a las preguntas de seguridad se aplica el mismo cuidado.
     */
    fun mayShowBodyTrend(person: Person): Boolean =
        person.conditions != null && Condition.EATING_DISORDER_HISTORY !in person.conditions

    /** Las fotos de cuerpo completo son solo para personas adultas que pueden ver sus cambios corporales. */
    fun mayUseBodyPhotos(person: Person): Boolean = person.ageYears >= ADULT_AGE && mayShowBodyTrend(person)

    private fun Condition.toReason() = when (this) {
        Condition.PREGNANCY_OR_BREASTFEEDING -> BlockReason.PREGNANCY_OR_BREASTFEEDING
        Condition.KIDNEY_DISEASE -> BlockReason.KIDNEY_DISEASE
        Condition.EATING_DISORDER_HISTORY -> BlockReason.EATING_DISORDER_HISTORY
        Condition.MEDICAL_DIET -> BlockReason.MEDICAL_DIET
    }
}
