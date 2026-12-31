package io.github.arukoufx.vidalipe.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class WeightPoint(val epochDay: Long, val kg: Double)

enum class WeightNotice {
    /** Baja de 5 % o más dentro de 12 meses. Fuente: [Source.AAFP_WEIGHT_LOSS]. */
    LOSS_OF_5_PERCENT,

    /** Baja promedio de más de 1 kg por semana. Fuente: [Source.PROJECT_RULE]. */
    FAST_LOSS,
}

object WeightTracking {
    private const val YEAR = 365L

    fun notices(points: List<WeightPoint>): Set<WeightNotice> {
        val sorted = points.sortedBy { it.epochDay }
        val last = sorted.lastOrNull() ?: return emptySet()
        val earlier = sorted.dropLast(1)
        return buildSet {
            val yearHighest = earlier.filter { last.epochDay - it.epochDay <= YEAR }.maxOfOrNull { it.kg }
            if (yearHighest != null && (yearHighest - last.kg) / yearHighest >= 0.05 - 1e-9) {
                add(WeightNotice.LOSS_OF_5_PERCENT)
            }
            // Menos de 14 días mezcla la baja real con los cambios normales de agua.
            val reference = earlier.lastOrNull { last.epochDay - it.epochDay in 14..42 }
            if (reference != null) {
                val weeks = (last.epochDay - reference.epochDay) / 7.0
                if ((reference.kg - last.kg) / weeks > 1.0 + 1e-9) add(WeightNotice.FAST_LOSS)
            }
        }
    }

    /** Diferencia entre el último registro y el primero. */
    fun totalChangeKg(points: List<WeightPoint>): Double? {
        val sorted = points.sortedBy { it.epochDay }
        if (sorted.size < 2) return null
        return Formulas.roundTo1(sorted.last().kg - sorted.first().kg)
    }
}

enum class WorkoutType { WALK, CARDIO, STRENGTH, BALANCE, OTHER }
enum class Intensity { GENTLE, MODERATE, VIGOROUS }

data class Workout(val epochDay: Long, val type: WorkoutType, val minutes: Int, val intensity: Intensity)

data class WeekSummary(
    val totalMinutes: Int,
    /** Minutos moderados equivalentes: un minuto intenso cuenta como dos. Fuente: [Source.WHO_ACTIVITY]. */
    val moderateEquivalentMinutes: Int,
    val strengthDays: Int,
    val balanceDays: Int,
)

/** Referencia general de la OMS para adultos sin restricciones médicas. */
data class ActivityReference(val minutes: Int, val strengthDays: Int, val balanceDays: Int?)

object WorkoutTracking {
    fun weekStart(epochDay: Long): Long =
        LocalDate.ofEpochDay(epochDay).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()

    fun summarizeWeek(workouts: List<Workout>, dayInWeek: Long): WeekSummary {
        val start = weekStart(dayInWeek)
        val week = workouts.filter { it.epochDay in start..start + 6 }
        val aerobic = week.filter { it.type == WorkoutType.WALK || it.type == WorkoutType.CARDIO }
        return WeekSummary(
            totalMinutes = week.sumOf { it.minutes },
            moderateEquivalentMinutes = aerobic.sumOf {
                when (it.intensity) {
                    Intensity.GENTLE -> 0
                    Intensity.MODERATE -> it.minutes
                    Intensity.VIGOROUS -> it.minutes * 2
                }
            },
            strengthDays = week.filter { it.type == WorkoutType.STRENGTH }.distinctBy { it.epochDay }.size,
            balanceDays = week.filter { it.type == WorkoutType.BALANCE }.distinctBy { it.epochDay }.size,
        )
    }

    /** `null` si [Safety] bloquea a la persona: en ese caso solo se muestran los minutos registrados. */
    fun reference(person: Person): ActivityReference? =
        if (Safety.check(person) is SafetyDecision.Blocked) null
        else ActivityReference(minutes = 150, strengthDays = 2, balanceDays = if (person.ageYears >= 65) 3 else null)
}
